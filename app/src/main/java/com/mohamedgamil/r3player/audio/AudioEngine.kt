package com.mohamedgamil.r3player.audio

import android.content.Context
import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import android.media.AudioAttributes
import android.media.AudioFocusRequest
import android.media.AudioManager
import android.media.audiofx.BassBoost
import android.media.audiofx.Equalizer
import android.media.audiofx.LoudnessEnhancer
import android.media.audiofx.PresetReverb
import android.media.audiofx.Virtualizer
import android.os.Handler
import android.os.Looper
import androidx.media3.common.C
import androidx.media3.common.Player
import androidx.media3.common.audio.AudioProcessor
import androidx.media3.common.audio.BaseAudioProcessor
import androidx.media3.common.util.UnstableApi
import androidx.media3.exoplayer.DefaultRenderersFactory
import androidx.media3.exoplayer.audio.AudioSink
import androidx.media3.exoplayer.audio.DefaultAudioSink
import com.mohamedgamil.r3player.domain.model.AppSettings
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import java.nio.ByteBuffer
import java.nio.ByteOrder
import javax.inject.Inject
import javax.inject.Singleton
import kotlin.math.abs
import kotlin.math.sqrt

// 3R Player - Copyright (c) 2026 Mohamed Gamil. All Rights Reserved.

/** Combines every independent "volume factor" so they never fight each other. */
class VolumeCoordinator(private val player: Player) {
    @Volatile var duck = 1f
    @Volatile var fade = 1f
    @Volatile var sleep = 1f
    fun apply() {
        player.volume = (duck * fade * sleep).coerceIn(0f, 1f)
    }
}

/** Recent loudness history written by the audio thread, read by the UI. Process-local; nothing leaves the device. */
object AudioLevels {
    private const val SIZE = 48
    private val history = FloatArray(SIZE)
    @Volatile private var head = 0
    @Volatile private var lastNanos = 0L

    fun push(rms: Float) {
        val h = (head + 1) % SIZE
        history[h] = (rms * 4f).coerceIn(0f, 1f)
        head = h
        lastNanos = System.nanoTime()
    }

    /** True while the audio thread is feeding us fresh data. */
    fun isLive(): Boolean = System.nanoTime() - lastNanos < 300_000_000L

    /** Level 0..1 from [age] chunks ago (0 = newest). */
    fun sample(age: Int): Float = history[((head - age) % SIZE + SIZE) % SIZE]

    const val HISTORY = SIZE
}

/** Left/right balance as a real PCM processor (16-bit stereo only; other formats pass through untouched). */
@UnstableApi
class BalanceAudioProcessor : BaseAudioProcessor() {
    @Volatile var balance = 0f   // -1..+1
    private var acc = 0.0
    private var frames = 0

    override fun onConfigure(inputAudioFormat: AudioProcessor.AudioFormat): AudioProcessor.AudioFormat {
        return if (inputAudioFormat.encoding == C.ENCODING_PCM_16BIT && inputAudioFormat.channelCount == 2)
            inputAudioFormat
        else AudioProcessor.AudioFormat.NOT_SET   // inactive for this stream
    }

    override fun queueInput(inputBuffer: ByteBuffer) {
        val size = inputBuffer.remaining()
        if (size == 0) return
        val out = replaceOutputBuffer(size).order(ByteOrder.nativeOrder())
        val (l, r) = gains(balance)
        val inp = inputBuffer.order(ByteOrder.nativeOrder())
        while (inp.remaining() >= 4) {
            val sl = inp.short
            val sr = inp.short
            // Level metering for the artwork ring (no RECORD_AUDIO needed: we read our own PCM).
            acc += sl.toDouble() * sl + sr.toDouble() * sr
            if (++frames >= 1024) {
                AudioLevels.push(sqrt(acc / (frames * 2.0)).toFloat() / 32768f)
                acc = 0.0; frames = 0
            }
            val left = sl * l
            val right = sr * r
            out.putShort(left.toInt().coerceIn(-32768, 32767).toShort())
            out.putShort(right.toInt().coerceIn(-32768, 32767).toShort())
        }
        while (inp.hasRemaining()) out.put(inp.get())
        out.flip()
    }

    companion object {
        /** Returns (leftGain, rightGain) for a balance in -1..1. Center = unity on both. */
        fun gains(balance: Float): Pair<Float, Float> {
            val b = balance.coerceIn(-1f, 1f)
            return if (b >= 0f) (1f - b) to 1f else 1f to (1f + b)
        }
    }
}

@UnstableApi
class R3RenderersFactory(context: Context, private val balance: BalanceAudioProcessor) :
    DefaultRenderersFactory(context) {
    override fun buildAudioSink(
        context: Context,
        enableFloatOutput: Boolean,
        enableAudioTrackPlaybackParams: Boolean,
    ): AudioSink =
        DefaultAudioSink.Builder(context)
            .setEnableFloatOutput(false)
            .setEnableAudioTrackPlaybackParams(enableAudioTrackPlaybackParams)
            .setAudioProcessors(arrayOf(balance))
            .build()
}

/**
 * Handles audio focus by hand so the user's settings (pause on call, ducking %, restore volume, focus mode) are real.
 * Calls are detected through AudioManager.mode (no READ_PHONE_STATE permission needed).
 */
class AudioFocusController(
    context: Context,
    private val player: Player,
    private val volume: VolumeCoordinator,
    private val settings: () -> AppSettings,
) {
    private val am = context.getSystemService(Context.AUDIO_SERVICE) as AudioManager
    private val handler = Handler(Looper.getMainLooper())
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private var request: AudioFocusRequest? = null
    private var pausedByFocus = false
    private var pausedByCall = false
    private var expectedPlayWhenReady: Boolean? = null
    private var restoreJob: Job? = null

    private val listener = AudioManager.OnAudioFocusChangeListener { change -> onFocusChange(change) }

    private fun cfg(): FocusConfig {
        val s = settings()
        return FocusConfig(FocusMode.from(s.focusMode), s.pauseOnCall, s.duckOnFocusLoss)
    }

    private fun inCall(): Boolean = am.mode == AudioManager.MODE_IN_CALL ||
        am.mode == AudioManager.MODE_IN_COMMUNICATION || am.mode == AudioManager.MODE_RINGTONE

    fun requestFocus(): Boolean {
        if (cfg().mode == FocusMode.IGNORE) return true
        val req = request ?: AudioFocusRequest.Builder(AudioManager.AUDIOFOCUS_GAIN)
            .setAudioAttributes(
                AudioAttributes.Builder()
                    .setUsage(AudioAttributes.USAGE_MEDIA)
                    .setContentType(AudioAttributes.CONTENT_TYPE_MUSIC).build()
            )
            .setWillPauseWhenDucked(true)   // we do our own ducking
            .setOnAudioFocusChangeListener(listener, handler)
            .build().also { request = it }
        return am.requestAudioFocus(req) == AudioManager.AUDIOFOCUS_REQUEST_GRANTED
    }

    fun abandon() {
        request?.let { am.abandonAudioFocusRequest(it) }
        pausedByFocus = false
        pausedByCall = false
    }

    /** True if the playWhenReady change was caused by us (so it must not be treated as a user action). */
    fun consumeSelfChange(playWhenReady: Boolean): Boolean {
        val e = expectedPlayWhenReady ?: return false
        if (e != playWhenReady) return false
        expectedPlayWhenReady = null
        return true
    }

    fun onUserChanged(playWhenReady: Boolean) {
        pausedByFocus = false
        pausedByCall = false
        if (!playWhenReady) abandon()
    }

    private fun setPlay(b: Boolean) {
        if (player.playWhenReady != b) {
            expectedPlayWhenReady = b
            player.playWhenReady = b
        }
    }

    private fun onFocusChange(change: Int) {
        when (change) {
            AudioManager.AUDIOFOCUS_GAIN -> regain()
            AudioManager.AUDIOFOCUS_LOSS -> act(FocusLoss.PERMANENT)
            AudioManager.AUDIOFOCUS_LOSS_TRANSIENT -> act(FocusLoss.TRANSIENT)
            AudioManager.AUDIOFOCUS_LOSS_TRANSIENT_CAN_DUCK -> act(FocusLoss.TRANSIENT_CAN_DUCK)
        }
    }

    private fun act(loss: FocusLoss) {
        val call = inCall()
        when (FocusPolicy.decide(loss, call, cfg())) {
            FocusAction.NONE -> Unit
            FocusAction.PAUSE_FOR_GOOD -> { setPlay(false); abandon() }
            FocusAction.PAUSE_RESUMABLE -> if (player.playWhenReady) {
                pausedByFocus = true
                pausedByCall = call
                setPlay(false)
            }
            FocusAction.DUCK -> {
                restoreJob?.cancel()
                volume.duck = FocusPolicy.duckLevel(settings().duckPercent)
                volume.apply()
            }
        }
    }

    private fun regain() {
        if (volume.duck < 1f) restoreVolume()
        if (pausedByFocus) {
            val canResume = if (pausedByCall) settings().resumeAfterCall else true
            pausedByFocus = false
            pausedByCall = false
            if (canResume) setPlay(true)
        }
    }

    private fun restoreVolume() {
        restoreJob?.cancel()
        if (settings().restorePreviousVolume) {
            volume.duck = 1f
            volume.apply()
        } else {
            restoreJob = scope.launch {
                val start = volume.duck
                for (i in 1..12) {
                    volume.duck = start + (1f - start) * i / 12f
                    volume.apply()
                    delay(100)
                }
                volume.duck = 1f
                volume.apply()
            }
        }
    }

    fun release() {
        restoreJob?.cancel()
        abandon()
    }
}

data class EqCaps(
    val available: Boolean = false,
    val deviceBands: Int = 0,
    val minDb: Float = EqMath.MIN_DB,
    val maxDb: Float = EqMath.MAX_DB,
    val bassSupported: Boolean = false,
    val virtSupported: Boolean = false,
    val loudSupported: Boolean = false,
    val reverbSupported: Boolean = false,
)

/** Wraps android.media.audiofx effects attached to the music player's audio session. */
@Singleton
class EqualizerController @Inject constructor() {
    private var eq: Equalizer? = null
    private var bass: BassBoost? = null
    private var virt: Virtualizer? = null
    private var loud: LoudnessEnhancer? = null
    private var reverb: PresetReverb? = null
    private var last: AppSettings? = null

    private val _caps = MutableStateFlow(EqCaps())
    val caps: StateFlow<EqCaps> = _caps.asStateFlow()

    private inline fun <T> tryOrNull(block: () -> T): T? = try { block() } catch (_: Throwable) { null }

    fun attach(sessionId: Int) {
        release()
        if (sessionId == 0) return
        eq = tryOrNull { Equalizer(0, sessionId) }
        bass = tryOrNull { BassBoost(0, sessionId) }
        virt = tryOrNull { Virtualizer(0, sessionId) }
        loud = tryOrNull { LoudnessEnhancer(sessionId) }
        reverb = tryOrNull { PresetReverb(0, sessionId) }
        val range = eq?.let { tryOrNull { it.bandLevelRange } }
        _caps.value = EqCaps(
            available = eq != null,
            deviceBands = eq?.numberOfBands?.toInt() ?: 0,
            minDb = (range?.getOrNull(0)?.toInt() ?: -1200) / 100f,
            maxDb = (range?.getOrNull(1)?.toInt() ?: 1200) / 100f,
            bassSupported = bass?.strengthSupported == true,
            virtSupported = virt?.strengthSupported == true,
            loudSupported = loud != null,
            reverbSupported = reverb != null,
        )
        last?.let { apply(it) }
    }

    fun apply(s: AppSettings) {
        last = s
        val e = eq
        if (e != null) tryOrNull {
            e.enabled = s.eqEnabled
            val n = e.numberOfBands.toInt()
            val centers = (0 until n).map { e.getCenterFreq(it.toShort()) / 1000f }
            val gains = EqMath.deviceBandGainsDb(s.eqGains, centers)
            val caps = _caps.value
            for (i in 0 until n) {
                val mb = EqMath.dbToMillibel(gains[i].coerceIn(caps.minDb, caps.maxDb))
                e.setBandLevel(i.toShort(), mb.toShort())
            }
        }
        bass?.let { b ->
            tryOrNull {
                b.enabled = s.eqEnabled && s.bassStrength > 0
                if (b.strengthSupported) b.setStrength(s.bassStrength.coerceIn(0, 1000).toShort())
            }
        }
        virt?.let { v ->
            tryOrNull {
                v.enabled = s.eqEnabled && s.virtStrength > 0
                if (v.strengthSupported) v.setStrength(s.virtStrength.coerceIn(0, 1000).toShort())
            }
        }
        loud?.let { l ->
            tryOrNull {
                l.enabled = s.eqEnabled && s.loudnessMb > 0
                l.setTargetGain(s.loudnessMb.coerceIn(0, 1500))
            }
        }
        reverb?.let { r ->
            tryOrNull {
                r.enabled = s.eqEnabled && s.reverbPreset > 0
                r.preset = s.reverbPreset.coerceIn(0, 6).toShort()
            }
        }
    }

    fun release() {
        tryOrNull { eq?.release() }; eq = null
        tryOrNull { bass?.release() }; bass = null
        tryOrNull { virt?.release() }; virt = null
        tryOrNull { loud?.release() }; loud = null
        tryOrNull { reverb?.release() }; reverb = null
        _caps.value = EqCaps()
    }
}

/** Sleep timer shared between the UI and the playback service (same process). */
@Singleton
class SleepTimer @Inject constructor() {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private var player: Player? = null
    private var volume: VolumeCoordinator? = null
    private var job: Job? = null
    private val _remaining = MutableStateFlow<Long?>(null)
    val remainingMs: StateFlow<Long?> = _remaining.asStateFlow()

    fun bind(p: Player?, v: VolumeCoordinator?) { player = p; volume = v }

    fun start(minutes: Int) {
        cancel()
        job = scope.launch {
            var left = minutes * 60_000L
            while (left > 0) {
                _remaining.value = left
                delay(1000)
                left -= 1000
            }
            fadeOutAndPause()
        }
    }

    fun cancel() {
        job?.cancel()
        job = null
        _remaining.value = null
        volume?.let { it.sleep = 1f; it.apply() }
    }

    private suspend fun fadeOutAndPause() {
        val p = player
        val v = volume
        if (p != null && v != null) {
            for (i in 1..10) {
                v.sleep = 1f - i / 10f
                v.apply()
                delay(300)
            }
            p.pause()
            v.sleep = 1f
            v.apply()
        }
        _remaining.value = null
    }
}

class ShakeDetector(
    context: Context,
    private val threshold: () -> Float,
    private val onShake: () -> Unit,
) : SensorEventListener {
    private val sm = context.getSystemService(Context.SENSOR_SERVICE) as SensorManager
    private var lastShake = 0L
    private var running = false

    fun start() {
        if (running) return
        sm.getDefaultSensor(Sensor.TYPE_ACCELEROMETER)?.let {
            sm.registerListener(this, it, SensorManager.SENSOR_DELAY_UI)
            running = true
        }
    }

    fun stop() {
        if (!running) return
        sm.unregisterListener(this)
        running = false
    }

    override fun onSensorChanged(e: SensorEvent) {
        val g = sqrt(e.values[0] * e.values[0] + e.values[1] * e.values[1] + e.values[2] * e.values[2])
        val now = System.currentTimeMillis()
        if (abs(g - SensorManager.GRAVITY_EARTH) > threshold() && now - lastShake > 1200) {
            lastShake = now
            onShake()
        }
    }

    override fun onAccuracyChanged(sensor: Sensor?, accuracy: Int) = Unit
}
