package com.mohamedgamil.r3player.ui.screens

import android.app.Activity
import android.content.Context
import android.content.pm.ActivityInfo
import android.media.AudioManager
import android.view.WindowManager
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.AspectRatio
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.FavoriteBorder
import androidx.compose.material.icons.rounded.FastForward
import androidx.compose.material.icons.rounded.FastRewind
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.ScreenRotation
import androidx.compose.material.icons.rounded.Speed
import androidx.compose.material.icons.rounded.Subtitles
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.media3.common.C
import androidx.media3.common.MediaItem
import androidx.media3.common.Player
import androidx.media3.common.util.UnstableApi
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.ui.AspectRatioFrameLayout
import androidx.media3.ui.PlayerView
import androidx.navigation.NavHostController
import com.mohamedgamil.r3player.R
import com.mohamedgamil.r3player.domain.LibraryOps
import com.mohamedgamil.r3player.ui.components.EmptyState
import com.mohamedgamil.r3player.ui.components.R3IconButton
import com.mohamedgamil.r3player.ui.components.R3Progress
import com.mohamedgamil.r3player.ui.theme.LocalR3
import com.mohamedgamil.r3player.ui.viewmodel.LibraryViewModel
import com.mohamedgamil.r3player.ui.viewmodel.PlayerViewModel
import com.mohamedgamil.r3player.ui.viewmodel.SettingsViewModel
import kotlinx.coroutines.delay
import kotlin.math.abs

// 3R Player - Copyright (c) 2026 Mohamed Gamil. All Rights Reserved.

private val resizeModes = listOf(
    AspectRatioFrameLayout.RESIZE_MODE_FIT, AspectRatioFrameLayout.RESIZE_MODE_FILL, AspectRatioFrameLayout.RESIZE_MODE_ZOOM,
)

@UnstableApi
@Composable
fun VideoPlayerScreen(nav: NavHostController, id: Long, externalUri: String? = null) {
    val ctx = LocalContext.current
    val activity = ctx as? Activity
    val lib: LibraryViewModel = hiltViewModel()
    val audioVm: PlayerViewModel = hiltViewModel()
    val settingsVm: SettingsViewModel = hiltViewModel()
    val settings by settingsVm.settings.collectAsStateWithLifecycle()
    val videos by lib.videos.collectAsStateWithLifecycle()
    val favKeys by lib.favoriteKeys.collectAsStateWithLifecycle()
    val video = if (externalUri != null) {
        remember(externalUri) {
            com.mohamedgamil.r3player.domain.model.VideoItem(
                id = -1L, title = displayNameOf(ctx, android.net.Uri.parse(externalUri)) ?: "", durationMs = 0L, uri = externalUri,
                path = "", folderPath = "", dateAddedSec = 0L, sizeBytes = 0L, mime = "video/*", width = 0, height = 0,
            )
        }
    } else videos.firstOrNull { it.id == id }
    val stepMs = settings.seekStepSec.coerceIn(5, 60) * 1000L
    val r3 = LocalR3.current

    if (video == null) { EmptyState(stringResource(R.string.missing_file)); return }

    // Stop music in the service so two things never play at once.
    LaunchedEffect(id, externalUri) { audioVm.pause(); if (id >= 0) lib.markVideoPlayed(id) }

    val player = remember(id) {
        ExoPlayer.Builder(ctx).build().apply {
            setAudioAttributes(
                androidx.media3.common.AudioAttributes.Builder().setUsage(C.USAGE_MEDIA).setContentType(C.AUDIO_CONTENT_TYPE_MOVIE).build(),
                true,   // video player handles audio focus normally
            )
            setHandleAudioBecomingNoisy(true)
            setMediaItem(MediaItem.fromUri(video.uri))
            prepare()
            playWhenReady = true
        }
    }
    var error by remember { mutableStateOf<String?>(null) }
    var playing by remember { mutableStateOf(true) }
    var pos by remember { mutableLongStateOf(0L) }
    var dur by remember { mutableLongStateOf(0L) }
    var controls by remember { mutableStateOf(true) }
    var resizeIdx by remember { mutableIntStateOf(0) }
    var speed by remember { mutableFloatStateOf(1f) }
    var hud by remember { mutableStateOf<String?>(null) }
    var subsOn by remember { mutableStateOf(false) }

    DisposableEffect(player) {
        val l = object : Player.Listener {
            override fun onIsPlayingChanged(isPlaying: Boolean) { playing = isPlaying }
            override fun onPlayerError(e: androidx.media3.common.PlaybackException) {
                error = ctx.getString(R.string.video_cannot_play)
            }
        }
        player.addListener(l)
        activity?.window?.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        onDispose {
            player.removeListener(l)
            player.release()
            activity?.window?.clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
            activity?.requestedOrientation = ActivityInfo.SCREEN_ORIENTATION_UNSPECIFIED
            // restore app brightness
            activity?.window?.let { w -> val lp = w.attributes; lp.screenBrightness = WindowManager.LayoutParams.BRIGHTNESS_OVERRIDE_NONE; w.attributes = lp }
        }
    }
    // Immersive: hide clock / battery / navigation bar while the video is open (setting "videoImmersive").
    DisposableEffect(settings.videoImmersive) {
        val insets = activity?.window?.let { w -> androidx.core.view.WindowCompat.getInsetsController(w, w.decorView) }
        if (settings.videoImmersive) {
            insets?.systemBarsBehavior = androidx.core.view.WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
            insets?.hide(androidx.core.view.WindowInsetsCompat.Type.systemBars())
        }
        onDispose { insets?.show(androidx.core.view.WindowInsetsCompat.Type.systemBars()) }
    }
    LaunchedEffect(player) {
        while (true) { pos = player.currentPosition; dur = player.duration.coerceAtLeast(0); delay(400) }
    }
    LaunchedEffect(controls, playing) { if (controls && playing) { delay(3500); controls = false } }
    LaunchedEffect(hud) { if (hud != null) { delay(900); hud = null } }
    BackHandler { nav.popBackStack() }

    val am = remember { ctx.getSystemService(Context.AUDIO_SERVICE) as AudioManager }
    var brightness by remember { mutableFloatStateOf(0.5f) }

    val exo: ExoPlayer = player
    Box(Modifier.fillMaxSize().background(Color.Black)) {
        AndroidView(
            factory = { c -> PlayerView(c).apply { useController = false; setPlayer(exo); resizeMode = resizeModes[0] } },
            update = { it.resizeMode = resizeModes[resizeIdx] },
            modifier = Modifier.fillMaxSize(),
        )
        // Gesture layer: tap toggles controls, double tap seeks, vertical drag left = brightness, right = volume, horizontal = seek
        Box(
            Modifier.fillMaxSize()
                .pointerInput(Unit) {
                    detectTapGestures(
                        onTap = { controls = !controls },
                        onDoubleTap = { o ->
                            val back = o.x < size.width / 2
                            player.seekTo((player.currentPosition + if (back) -stepMs else stepMs).coerceIn(0, player.duration.coerceAtLeast(0)))
                            hud = (if (back) "-" else "+") + (stepMs / 1000) + "s"
                        },
                    )
                }
                .pointerInput(settings.videoGestures) {
                    if (!settings.videoGestures) return@pointerInput
                    var startX = 0f; var mode = 0; var acc = 0f; var seekBase = 0L
                    detectDragGestures(
                        onDragStart = { o ->
                            startX = o.x; mode = 0; acc = 0f; seekBase = player.currentPosition
                        },
                        onDragEnd = { if (mode == 3) player.seekTo(seekBase.coerceIn(0, player.duration.coerceAtLeast(0))) },
                    ) { change, drag ->
                        if (mode == 0) mode = if (abs(drag.x) > abs(drag.y)) 3 else if (startX < size.width / 2) 1 else 2
                        when (mode) {
                            1 -> {   // brightness
                                brightness = (brightness - drag.y / size.height).coerceIn(0.02f, 1f)
                                activity?.window?.let { w -> val lp = w.attributes; lp.screenBrightness = brightness; w.attributes = lp }
                                hud = "☀ ${(brightness * 100).toInt()}%"
                            }
                            2 -> {   // volume
                                acc -= drag.y / size.height * am.getStreamMaxVolume(AudioManager.STREAM_MUSIC)
                                if (abs(acc) >= 1f) {
                                    val step = acc.toInt(); acc -= step
                                    val v = (am.getStreamVolume(AudioManager.STREAM_MUSIC) + step).coerceIn(0, am.getStreamMaxVolume(AudioManager.STREAM_MUSIC))
                                    am.setStreamVolume(AudioManager.STREAM_MUSIC, v, 0)
                                }
                                hud = "🔊 ${am.getStreamVolume(AudioManager.STREAM_MUSIC) * 100 / am.getStreamMaxVolume(AudioManager.STREAM_MUSIC)}%"
                            }
                            3 -> {   // seek
                                seekBase += (drag.x * 60).toLong()
                                hud = LibraryOps.formatDuration(seekBase.coerceIn(0, player.duration.coerceAtLeast(0)))
                            }
                        }
                        change.consume()
                    }
                }
        )

        hud?.let { Text(it, color = Color.White, fontSize = 26.sp, modifier = Modifier.align(Alignment.Center).background(Color.Black.copy(0.55f)).padding(horizontal = 18.dp, vertical = 10.dp)) }
        error?.let { Text(it, color = Color.White, modifier = Modifier.align(Alignment.Center).padding(24.dp)) }

        if (controls) {
            Column(Modifier.fillMaxSize().background(Color.Black.copy(alpha = 0.35f))) {
                Row(Modifier.fillMaxWidth().statusBarsPadding().padding(8.dp), verticalAlignment = Alignment.CenterVertically) {
                    R3IconButton(Icons.AutoMirrored.Rounded.ArrowBack, { nav.popBackStack() }, tint = Color.White, description = stringResource(R.string.cd_back))
                    Text(video.title, color = Color.White, fontSize = 16.sp, maxLines = 1, modifier = Modifier.weight(1f).padding(horizontal = 8.dp))
                    if (video.id >= 0) R3IconButton(
                        if ("v:${video.id}" in favKeys) Icons.Rounded.Favorite else Icons.Rounded.FavoriteBorder, { lib.toggleFavoriteVideo(video) },
                        tint = r3.primary,
                    )
                }
                Box(Modifier.weight(1f).fillMaxWidth(), contentAlignment = Alignment.Center) {
                    Row(horizontalArrangement = Arrangement.spacedBy(28.dp), verticalAlignment = Alignment.CenterVertically) {
                        R3IconButton(Icons.Rounded.FastRewind, { player.seekTo((player.currentPosition - stepMs).coerceAtLeast(0)) }, tint = Color.White, size = 52)
                        R3IconButton(if (playing) Icons.Rounded.Pause else Icons.Rounded.PlayArrow, { if (playing) player.pause() else player.play() }, size = 76, filled = true)
                        R3IconButton(Icons.Rounded.FastForward, { player.seekTo(player.currentPosition + stepMs) }, tint = Color.White, size = 52)
                    }
                }
                Column(Modifier.padding(horizontal = 16.dp, vertical = 8.dp)) {
                    R3Progress(if (dur > 0) pos.toFloat() / dur else 0f, { f -> player.seekTo((dur * f).toLong()) })
                    Row(Modifier.fillMaxWidth()) {
                        Text(LibraryOps.formatDuration(pos), color = Color.White, fontSize = 12.sp, modifier = Modifier.weight(1f))
                        Text(LibraryOps.formatDuration(dur), color = Color.White, fontSize = 12.sp)
                    }
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceEvenly) {
                        R3IconButton(Icons.Rounded.AspectRatio, { resizeIdx = (resizeIdx + 1) % resizeModes.size; hud = ctx.getString(listOf(R.string.resize_fit, R.string.resize_stretch, R.string.resize_zoom)[resizeIdx]) }, tint = Color.White)
                        R3IconButton(Icons.Rounded.Speed, {
                            val opts = listOf(0.5f, 0.75f, 1f, 1.25f, 1.5f, 2f)
                            speed = opts[(opts.indexOf(speed).let { if (it < 0) 2 else it } + 1) % opts.size]
                            player.setPlaybackSpeed(speed); hud = "${speed}x"
                        }, tint = Color.White)
                        R3IconButton(Icons.Rounded.Subtitles, {
                            val group = player.currentTracks.groups.firstOrNull { it.type == C.TRACK_TYPE_TEXT && it.isSupported }
                            if (group == null) hud = ctx.getString(R.string.no_subtitles)
                            else {
                                subsOn = !subsOn
                                val b = player.trackSelectionParameters.buildUpon().setTrackTypeDisabled(C.TRACK_TYPE_TEXT, !subsOn)
                                if (subsOn) b.setOverrideForType(androidx.media3.common.TrackSelectionOverride(group.mediaTrackGroup, 0))
                                player.trackSelectionParameters = b.build()
                                hud = ctx.getString(if (subsOn) R.string.subtitles_on else R.string.subtitles_off)
                            }
                        }, tint = if (subsOn) r3.primary else Color.White)
                        R3IconButton(Icons.Rounded.ScreenRotation, {
                            val land = activity?.requestedOrientation == ActivityInfo.SCREEN_ORIENTATION_SENSOR_LANDSCAPE
                            activity?.requestedOrientation = if (land) ActivityInfo.SCREEN_ORIENTATION_SENSOR_PORTRAIT else ActivityInfo.SCREEN_ORIENTATION_SENSOR_LANDSCAPE
                        }, tint = Color.White)
                    }
                }
            }
        }
    }
}
