package com.mohamedgamil.r3player.audio

import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.media.AudioManager
import androidx.media3.common.AudioAttributes
import androidx.media3.common.C
import androidx.media3.common.MediaItem
import androidx.media3.common.Player
import androidx.media3.common.util.UnstableApi
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.session.DefaultMediaNotificationProvider
import androidx.media3.session.MediaSession
import androidx.media3.session.MediaSessionService
import com.mohamedgamil.r3player.MainActivity
import com.mohamedgamil.r3player.R
import com.mohamedgamil.r3player.data.db.StatsDao
import com.mohamedgamil.r3player.data.settings.SessionStore
import com.mohamedgamil.r3player.data.settings.SettingsRepository
import com.mohamedgamil.r3player.data.settings.ThemeRepository
import com.mohamedgamil.r3player.domain.model.AppSettings
import com.mohamedgamil.r3player.floating.CapsuleController
import com.mohamedgamil.r3player.widget.PlayerWidgetProvider
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import javax.inject.Inject

// 3R Player - Copyright (c) 2026 Mohamed Gamil. All Rights Reserved.

/**
 * Foreground media-playback service (Media3 MediaSessionService). Owns the ExoPlayer, the MediaSession
 * (lock screen / notification / Bluetooth / headset buttons), the audio-focus logic, the audio effects,
 * the floating capsule and the home-screen widget updates.
 */
@UnstableApi
@AndroidEntryPoint
class PlaybackService : MediaSessionService() {

    @Inject lateinit var settingsRepo: SettingsRepository
    @Inject lateinit var themeRepo: ThemeRepository
    @Inject lateinit var statsDao: StatsDao
    @Inject lateinit var sessionStore: SessionStore
    @Inject lateinit var equalizer: EqualizerController
    @Inject lateinit var sleepTimer: SleepTimer

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private val ioScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    private lateinit var player: ExoPlayer
    private lateinit var volume: VolumeCoordinator
    private lateinit var focus: AudioFocusController
    private lateinit var capsule: CapsuleController
    private var mediaSession: MediaSession? = null
    private val balance = BalanceAudioProcessor()
    private var shake: ShakeDetector? = null
    private var settings = AppSettings()
    private var firstSettings = true
    private var fadeJob: Job? = null

    override fun onCreate() {
        super.onCreate()

        player = ExoPlayer.Builder(this, R3RenderersFactory(this, balance))
            .setAudioAttributes(
                AudioAttributes.Builder()
                    .setUsage(C.USAGE_MEDIA)
                    .setContentType(C.AUDIO_CONTENT_TYPE_MUSIC)
                    .build(),
                /* handleAudioFocus = */ false,          // handled by AudioFocusController
            )
            .setHandleAudioBecomingNoisy(true)          // pause when headphones / Bluetooth disconnect
            .setWakeMode(C.WAKE_MODE_LOCAL)
            .build()
        player.audioSessionId =
            (getSystemService(Context.AUDIO_SERVICE) as AudioManager).generateAudioSessionId()

        volume = VolumeCoordinator(player)
        focus = AudioFocusController(this, player, volume) { settings }
        sleepTimer.bind(player, volume)
        equalizer.attach(player.audioSessionId)

        val activityIntent = PendingIntent.getActivity(
            this, 0, Intent(this, MainActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_SINGLE_TOP),
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT,
        )
        mediaSession = MediaSession.Builder(this, player).setSessionActivity(activityIntent).build()
        setMediaNotificationProvider(
            DefaultMediaNotificationProvider.Builder(this).build().also {
                it.setSmallIcon(R.drawable.ic_notification)
            }
        )

        capsule = CapsuleController(this, player)

        shake = ShakeDetector(this, { settings.shakeThreshold }) {
            if (player.isPlaying) player.seekToNextMediaItem()
        }

        player.addListener(object : Player.Listener {
            override fun onPlayWhenReadyChanged(playWhenReady: Boolean, reason: Int) {
                if (focus.consumeSelfChange(playWhenReady)) return
                focus.onUserChanged(playWhenReady)
                if (playWhenReady && !focus.requestFocus()) player.pause()
            }

            override fun onIsPlayingChanged(isPlaying: Boolean) {
                updateShake()
                updateWidget()
                if (!isPlaying) saveSession()
                restartFadeTicker()
            }

            override fun onMediaItemTransition(mediaItem: MediaItem?, reason: Int) {
                updateWidget()
                saveSession()
                mediaItem?.mediaId?.toLongOrNull()?.let { id ->
                    ioScope.launch { statsDao.increment(id, false, System.currentTimeMillis()) }
                }
            }

            override fun onPlaybackStateChanged(state: Int) {
                if (state == Player.STATE_ENDED) focus.abandon()
            }
        })

        scope.launch {
            settingsRepo.settings.collect { s ->
                settings = s
                balance.balance = s.balance
                player.skipSilenceEnabled = s.skipSilence
                player.setHandleAudioBecomingNoisy(s.pauseOnUnplug)
                if (firstSettings) {
                    firstSettings = false
                    player.setPlaybackSpeed(s.defaultSpeed)
                }
                equalizer.apply(s)
                updateShake()
                restartFadeTicker()
            }
        }
    }

    private fun updateShake() {
        if (settings.shakeToChange && player.isPlaying) shake?.start() else shake?.stop()
    }

    /** Fade in at the start / fade out at the end of each track (gain-ramp "crossfade"; see docs for limits). */
    private fun restartFadeTicker() {
        fadeJob?.cancel()
        val fadeMs = settings.crossfadeMs
        if (fadeMs <= 0 || !player.isPlaying) {
            volume.fade = 1f
            volume.apply()
            return
        }
        fadeJob = scope.launch {
            while (true) {
                val pos = player.currentPosition
                val dur = player.duration
                var f = 1f
                if (pos < fadeMs) f = minOf(f, 0.15f + 0.85f * pos / fadeMs)
                if (dur > 0 && dur - pos < fadeMs && player.hasNextMediaItem()) {
                    f = minOf(f, 0.15f + 0.85f * (dur - pos).coerceAtLeast(0) / fadeMs)
                }
                volume.fade = f
                volume.apply()
                delay(100)
            }
        }
    }

    private fun saveSession() {
        if (player.mediaItemCount == 0) return
        val ids = (0 until player.mediaItemCount).map { player.getMediaItemAt(it).mediaId }
        val idx = player.currentMediaItemIndex
        val pos = player.currentPosition
        ioScope.launch { sessionStore.save(ids, idx, pos) }
    }

    private fun updateWidget() {
        val md = player.mediaMetadata
        PlayerWidgetProvider.push(
            this, md.title?.toString(), md.artist?.toString(), player.isPlaying,
        )
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        when (intent?.action) {
            ACTION_TOGGLE -> if (player.isPlaying) player.pause() else if (player.mediaItemCount > 0) player.play()
            ACTION_NEXT -> player.seekToNextMediaItem()
            ACTION_PREV -> player.seekToPreviousMediaItem()
        }
        return super.onStartCommand(intent, flags, startId)
    }

    override fun onGetSession(controllerInfo: MediaSession.ControllerInfo): MediaSession? = mediaSession

    override fun onTaskRemoved(rootIntent: Intent?) {
        // Keep playing when the UI is swiped away; stop only when nothing is playing.
        if (!player.playWhenReady || player.mediaItemCount == 0) stopSelf()
    }

    override fun onDestroy() {
        saveSession()
        fadeJob?.cancel()
        shake?.stop()
        capsule.release()
        focus.release()
        sleepTimer.bind(null, null)
        sleepTimer.cancel()
        equalizer.release()
        mediaSession?.run {
            player.release()
            release()
        }
        mediaSession = null
        scope.cancel()
        super.onDestroy()
    }

    companion object {
        const val ACTION_TOGGLE = "com.mohamedgamil.r3player.TOGGLE"
        const val ACTION_NEXT = "com.mohamedgamil.r3player.NEXT"
        const val ACTION_PREV = "com.mohamedgamil.r3player.PREV"
    }
}
