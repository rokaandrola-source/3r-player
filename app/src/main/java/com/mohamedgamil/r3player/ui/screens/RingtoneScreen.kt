package com.mohamedgamil.r3player.ui.screens

import android.content.Intent
import android.media.AudioFocusRequest
import android.media.AudioManager
import android.media.MediaPlayer
import android.net.Uri
import android.provider.Settings
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Stop
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.media3.common.util.UnstableApi
import androidx.navigation.NavHostController
import com.mohamedgamil.r3player.R
import com.mohamedgamil.r3player.data.media.Envelope
import com.mohamedgamil.r3player.data.media.RingKind
import com.mohamedgamil.r3player.domain.LibraryOps
import com.mohamedgamil.r3player.ui.components.GoldButton
import com.mohamedgamil.r3player.ui.components.R3Chip
import com.mohamedgamil.r3player.ui.components.glass
import com.mohamedgamil.r3player.ui.theme.LocalR3
import com.mohamedgamil.r3player.ui.viewmodel.RingStatus
import com.mohamedgamil.r3player.ui.viewmodel.RingtoneViewModel
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

// 3R Player - Copyright (c) 2026 Mohamed Gamil. All Rights Reserved.

/**
 * Ringtone maker: shows the song's loudness wave, pre-selects the part the app thinks sounds best
 * (where the song gets loud and starts on a strong beat), lets the user move/resize it, preview it and save it.
 */
@UnstableApi
@Composable
fun RingtoneScreen(nav: NavHostController, songId: Long) {
    val vm: RingtoneViewModel = hiltViewModel()
    val ui by vm.ui.collectAsStateWithLifecycle()
    val r3 = LocalR3.current
    val ctx = LocalContext.current
    val scope = rememberCoroutineScope()
    LaunchedEffect(songId) { vm.load(songId) }

    // ---- preview ----
    val audioManager = remember { ctx.getSystemService(AudioManager::class.java) }
    val focusRequest = remember { AudioFocusRequest.Builder(AudioManager.AUDIOFOCUS_GAIN_TRANSIENT).build() }
    var previewing by remember { mutableStateOf(false) }
    var player by remember { mutableStateOf<MediaPlayer?>(null) }
    var job by remember { mutableStateOf<Job?>(null) }

    fun stopPreview() {
        job?.cancel(); job = null
        try { player?.release() } catch (_: Exception) {}
        player = null
        if (previewing) audioManager?.abandonAudioFocusRequest(focusRequest)
        previewing = false
    }
    DisposableEffect(Unit) { onDispose { stopPreview() } }

    fun startPreview() {
        val song = ui.song ?: return
        stopPreview()
        job = scope.launch {
            try {
                audioManager?.requestAudioFocus(focusRequest)   // the main player pauses while we preview
                val mp = MediaPlayer()
                player = mp
                mp.setDataSource(ctx, Uri.parse(song.uri))
                mp.prepare()
                mp.seekTo(ui.startMs.toInt())
                mp.start()
                previewing = true
                delay(ui.effectiveLengthMs)
            } catch (_: Exception) {
            } finally {
                stopPreview()
            }
        }
    }

    ScreenScaffold(stringResource(R.string.ringtone_title), { nav.popBackStack() }) {
        when {
            ui.notFound -> Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                Text(stringResource(R.string.ring_not_found), color = r3.subtleText)
            }
            ui.loading -> Column(Modifier.fillMaxSize(), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center) {
                CircularProgressIndicator(color = r3.primary)
                Text(stringResource(R.string.ring_analyzing), color = r3.subtleText, fontSize = 14.sp, modifier = Modifier.padding(top = 16.dp), textAlign = TextAlign.Center)
            }
            else -> Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(16.dp)) {
                val song = ui.song
                Text(song?.title.orEmpty(), color = r3.text, fontSize = 18.sp, maxLines = 2)
                Text(song?.artist.orEmpty(), color = r3.subtleText, fontSize = 13.sp, modifier = Modifier.padding(bottom = 12.dp))

                val env = ui.envelope
                if (env == null) {
                    Text(stringResource(R.string.ring_failed), color = r3.subtleText)
                } else {
                    Waveform(
                        env, ui.startMs, ui.effectiveLengthMs,
                        onPick = { vm.setStart(it); if (previewing) stopPreview() },
                        modifier = Modifier.fillMaxWidth().height(150.dp).glass().padding(8.dp),
                    )
                    Row(Modifier.fillMaxWidth().padding(top = 8.dp), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text(LibraryOps.formatDuration(ui.startMs), color = r3.primary, fontSize = 13.sp)
                        Text(
                            stringResource(R.string.ring_seconds, (ui.effectiveLengthMs / 1000).toInt()),
                            color = r3.subtleText, fontSize = 13.sp,
                        )
                        Text(LibraryOps.formatDuration(ui.startMs + ui.effectiveLengthMs), color = r3.primary, fontSize = 13.sp)
                    }
                    Text(stringResource(R.string.ring_hint), color = r3.subtleText, fontSize = 12.sp, modifier = Modifier.padding(top = 8.dp, bottom = 14.dp))

                    // suggestion + preview
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        GoldButton(stringResource(R.string.ring_suggested), { if (previewing) stopPreview(); vm.suggest() }, Modifier.weight(1f))
                        GoldButton(
                            stringResource(if (previewing) R.string.ring_stop else R.string.ring_preview),
                            { if (previewing) stopPreview() else startPreview() }, Modifier.weight(1f),
                        )
                    }

                    // length
                    Text(stringResource(R.string.ring_length), color = r3.text, fontSize = 14.sp, modifier = Modifier.padding(top = 16.dp, bottom = 6.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        listOf(15, 20, 30, 40).forEach { sec ->
                            R3Chip(stringResource(R.string.ring_seconds, sec), ui.lengthMs == sec * 1000L) {
                                if (previewing) stopPreview()
                                vm.setLength(sec * 1000L)
                            }
                        }
                    }

                    // type
                    Row(Modifier.padding(top = 14.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        R3Chip(stringResource(R.string.ring_kind_ringtone), ui.kind == RingKind.RINGTONE) { vm.setKind(RingKind.RINGTONE) }
                        R3Chip(stringResource(R.string.ring_kind_notification), ui.kind == RingKind.NOTIFICATION) { vm.setKind(RingKind.NOTIFICATION) }
                        R3Chip(stringResource(R.string.ring_kind_alarm), ui.kind == RingKind.ALARM) { vm.setKind(RingKind.ALARM) }
                    }

                    Box(Modifier.padding(top = 18.dp)) {
                        GoldButton(
                            stringResource(if (ui.status == RingStatus.SAVING) R.string.ring_saving else R.string.ring_save),
                            { if (ui.status != RingStatus.SAVING) { stopPreview(); vm.save() } },
                            Modifier.fillMaxWidth(),
                        )
                    }

                    when (ui.status) {
                        RingStatus.SET -> StatusText(stringResource(R.string.ring_done_set))
                        RingStatus.FAILED -> StatusText(stringResource(R.string.ring_failed))
                        RingStatus.UNSUPPORTED -> StatusText(stringResource(R.string.ring_unsupported))
                        RingStatus.SAVED_ONLY -> Column {
                            StatusText(stringResource(R.string.ring_saved_only))
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                TextButton({
                                    ctx.startActivity(
                                        Intent(Settings.ACTION_MANAGE_WRITE_SETTINGS, Uri.parse("package:" + ctx.packageName))
                                            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                                    )
                                }) { Text(stringResource(R.string.ring_allow), color = r3.primary) }
                                TextButton({ vm.applySaved() }) { Text(stringResource(R.string.ring_apply), color = r3.primary) }
                            }
                        }
                        else -> Unit
                    }
                }
            }
        }
    }
}

@Composable
private fun StatusText(text: String) {
    val r3 = LocalR3.current
    Row(Modifier.padding(top = 12.dp), verticalAlignment = Alignment.CenterVertically) {
        Icon(Icons.Rounded.AutoAwesome, null, tint = r3.primary, modifier = Modifier.size(18.dp))
        Text(text, color = r3.text, fontSize = 13.sp, modifier = Modifier.padding(start = 8.dp))
    }
}

/** Loudness bars of the whole song; the chosen clip is highlighted. Touch or drag to move the clip. */
@Composable
private fun Waveform(env: Envelope, startMs: Long, lengthMs: Long, onPick: (Long) -> Unit, modifier: Modifier = Modifier) {
    val r3 = LocalR3.current
    Canvas(
        modifier.pointerInput(env, lengthMs) {
            awaitPointerEventScope {
                while (true) {
                    val change = awaitPointerEvent().changes.firstOrNull()
                    if (change != null && change.pressed && size.width > 0) {
                        val frac = (change.position.x / size.width).coerceIn(0f, 1f)
                        onPick((frac * env.durationMs - lengthMs / 2).toLong())
                        change.consume()
                    }
                }
            }
        }
    ) {
        val barW = 4.dp.toPx()
        val gap = 2.dp.toPx()
        val count = (size.width / (barW + gap)).toInt().coerceAtLeast(1)
        val dur = env.durationMs.coerceAtLeast(1L).toFloat()
        val selFrom = startMs / dur
        val selTo = (startMs + lengthMs) / dur
        for (i in 0 until count) {
            val f = i.toFloat() / count
            val from = (f * env.values.size).toInt().coerceIn(0, env.values.size - 1)
            val to = (((i + 1).toFloat() / count) * env.values.size).toInt().coerceIn(from + 1, env.values.size)
            var peak = 0f
            for (k in from until to) if (env.values[k] > peak) peak = env.values[k]
            val h = (peak * size.height).coerceAtLeast(3.dp.toPx())
            val inside = f >= selFrom && f <= selTo
            drawRoundRect(
                color = if (inside) r3.primary else r3.text.copy(alpha = 0.28f),
                topLeft = Offset(i * (barW + gap), (size.height - h) / 2f),
                size = Size(barW, h),
                cornerRadius = CornerRadius(barW / 2f),
            )
        }
    }
}
