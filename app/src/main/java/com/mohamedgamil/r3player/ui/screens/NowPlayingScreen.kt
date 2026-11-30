package com.mohamedgamil.r3player.ui.screens

import android.content.ContentValues
import android.net.Uri
import android.os.Build
import android.provider.MediaStore
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.IntentSenderRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.QueueMusic
import androidx.compose.material.icons.rounded.ArrowDownward
import androidx.compose.material.icons.rounded.ArrowUpward
import androidx.compose.material.icons.rounded.Timer
import androidx.compose.material.icons.rounded.VolumeOff
import androidx.compose.material.icons.rounded.VolumeUp
import kotlin.math.roundToInt
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.FavoriteBorder
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.Notes
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Repeat
import androidx.compose.material.icons.rounded.RepeatOne
import androidx.compose.material.icons.rounded.Shuffle
import androidx.compose.material.icons.rounded.SkipNext
import androidx.compose.material.icons.rounded.SkipPrevious
import androidx.compose.material.icons.rounded.Speed
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import com.mohamedgamil.r3player.ui.viewmodel.SettingsViewModel
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.draw.blur
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.media3.common.Player
import androidx.navigation.NavHostController
import coil.compose.AsyncImage
import com.mohamedgamil.r3player.R
import com.mohamedgamil.r3player.domain.LibraryOps
import com.mohamedgamil.r3player.domain.LrcParser
import com.mohamedgamil.r3player.ui.components.ActionRow
import com.mohamedgamil.r3player.ui.components.ArtImage
import com.mohamedgamil.r3player.ui.components.AudioWave
import com.mohamedgamil.r3player.ui.components.EmptyState
import com.mohamedgamil.r3player.ui.components.R3Chip
import com.mohamedgamil.r3player.ui.components.R3IconButton
import com.mohamedgamil.r3player.ui.components.R3Progress
import com.mohamedgamil.r3player.ui.components.glass
import com.mohamedgamil.r3player.ui.theme.LocalR3
import com.mohamedgamil.r3player.ui.viewmodel.PlayerViewModel

// 3R Player - Copyright (c) 2026 Mohamed Gamil. All Rights Reserved.

private enum class Panel { NONE, QUEUE, LYRICS }

private val NeonBg = listOf(Color(0xFF0B0620), Color(0xFF231040), Color(0xFF0B0620))
private val NeonPurple = Color(0xFFA855F7)
private val NeonPink = Color(0xFFE044C8)
private val NeonDeep = Color(0xFF7C3AED)
private val NeonSubText = Color(0xFFB9A7E8)

@OptIn(androidx.compose.material3.ExperimentalMaterial3Api::class)
@Composable
fun NowPlayingScreen(nav: NavHostController) {
    val vm: PlayerViewModel = hiltViewModel()
    val r3 = LocalR3.current
    val ctx = LocalContext.current
    val np by vm.state.collectAsStateWithLifecycle()
    val fav by vm.isFavorite.collectAsStateWithLifecycle()
    val sleep by vm.sleepRemaining.collectAsStateWithLifecycle()
    val lyrics by vm.lyrics.collectAsStateWithLifecycle()
    var panel by remember { mutableStateOf(Panel.NONE) }
    var speedDialog by remember { mutableStateOf(false) }
    var sleepDialog by remember { mutableStateOf(false) }
    var tagDialog by remember { mutableStateOf(false) }
    val frac = if (np.durationMs > 0) np.positionMs.toFloat() / np.durationMs else 0f
    val audioManager = remember { ctx.getSystemService(android.content.Context.AUDIO_SERVICE) as android.media.AudioManager }
    val maxVol = remember { audioManager.getStreamMaxVolume(android.media.AudioManager.STREAM_MUSIC).toFloat() }
    var vol by remember { mutableFloatStateOf(audioManager.getStreamVolume(android.media.AudioManager.STREAM_MUSIC).toFloat()) }
    val compact = r3.config.playerLayout == "compact"
    val sVm: SettingsViewModel = hiltViewModel()
    val st by sVm.settings.collectAsStateWithLifecycle()

    // Optional: keep the screen on while the player is open.
    DisposableEffect(st.keepScreenOnPlayer) {
        val w = (ctx as? android.app.Activity)?.window
        if (st.keepScreenOnPlayer) w?.addFlags(android.view.WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        onDispose { if (st.keepScreenOnPlayer) w?.clearFlags(android.view.WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON) }
    }
    // Vinyl-style rotation for round artwork.
    var spinAngle by remember { mutableFloatStateOf(0f) }
    LaunchedEffect(np.isPlaying, r3.animScale) {
        if (!(np.isPlaying && r3.animScale < 8f)) return@LaunchedEffect
        var last = withFrameNanos { it }
        while (true) {
            val n = withFrameNanos { it }
            spinAngle = (spinAngle + (n - last) / 1e9f * 24f) % 360f
            last = n
        }
    }

    val pickLyrics = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri -> if (uri != null) vm.linkLyrics(uri) }

    // System back behaves like the down arrow: always lands on the main Home tab.
    BackHandler { goHome(nav) }

    Box(Modifier.fillMaxSize()) {
        // Neon-glass backdrop (Mohamed's chosen look), always on for this screen.
        Box(Modifier.fillMaxSize().background(Brush.verticalGradient(NeonBg)))
        if (r3.config.albumArtBackground && np.artUri != null) {
            AsyncImage(
                model = np.artUri, contentDescription = null, contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize().alpha(0.35f).blur(r3.config.blurDp.dp),
            )
            Box(Modifier.fillMaxSize().background(androidx.compose.ui.graphics.Brush.verticalGradient(listOf(Color.Transparent, r3.background))))
        }
        Column(Modifier.fillMaxSize().statusBarsPadding().padding(horizontal = 20.dp), horizontalAlignment = Alignment.CenterHorizontally) {
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                R3IconButton(Icons.Rounded.KeyboardArrowDown, { goHome(nav) }, description = stringResource(R.string.cd_back))
                Spacer(Modifier.weight(1f))
                if (sleep != null) Text("💤 " + LibraryOps.formatDuration(sleep!!), color = r3.primary, fontSize = 13.sp)
                R3IconButton(
                    if (fav) Icons.Rounded.Favorite else Icons.Rounded.FavoriteBorder, { vm.toggleFavorite() },
                    tint = if (fav) NeonPink else Color.White, description = stringResource(R.string.favorites),
                )
                R3IconButton(Icons.Rounded.Edit, { tagDialog = true }, description = stringResource(R.string.edit_tags))
            }

            when (panel) {
                Panel.NONE -> {
                    Spacer(Modifier.weight(0.3f))
                    // Neon hero: static frame (headphones, EQ bars, halo) + vinyl disc that spins
                    // while playing and stops on pause. Album art fills the label when available.
                    Box(Modifier.fillMaxWidth(if (compact) 0.8f else 0.98f).aspectRatio(1f), contentAlignment = Alignment.Center) {
                        Image(painterResource(R.drawable.hero_frame), null, Modifier.fillMaxSize())
                        if (st.ringStyle != "off") {
                            com.mohamedgamil.r3player.ui.components.AudioRing(
                                np.isPlaying, r3.primary, r3.accent, 999f, 0f,
                                Modifier.align(androidx.compose.ui.BiasAlignment(0f, 0.12f)).fillMaxSize(0.76f), style = st.ringStyle, intensity = st.ringIntensity,
                            )
                        }
                        Image(
                            painterResource(R.drawable.hero_disc), null,
                            Modifier.align(androidx.compose.ui.BiasAlignment(0f, 0.12f)).fillMaxSize(0.72f).graphicsLayer { rotationZ = spinAngle },
                        )
                        if (np.artUri != null) {
                            ArtImage(
                                np.artUri,
                                Modifier.align(androidx.compose.ui.BiasAlignment(0f, 0.12f)).fillMaxSize(0.22f).graphicsLayer { rotationZ = spinAngle },
                                shape = androidx.compose.foundation.shape.CircleShape,
                            )
                        }
                    }
                    Spacer(Modifier.weight(0.3f))
                }
                Panel.QUEUE -> QueuePanel(vm, Modifier.weight(1f))
                Panel.LYRICS -> Box(Modifier.weight(1f).fillMaxWidth()) {
                    if (lyrics.isEmpty()) {
                        Column(Modifier.fillMaxSize(), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center) {
                            Text(stringResource(R.string.no_lyrics), color = r3.subtleText, textAlign = TextAlign.Center)
                            TextButton({ pickLyrics.launch(arrayOf("*/*")) }) { Text(stringResource(R.string.link_lrc), color = r3.primary) }
                        }
                    } else {
                        val active = LrcParser.activeIndex(lyrics, np.positionMs)
                        val st = rememberLazyListState()
                        LaunchedEffect(active) { if (active >= 0) st.animateScrollToItem((active - 2).coerceAtLeast(0)) }
                        LazyColumn(state = st, modifier = Modifier.fillMaxSize()) {
                            itemsIndexed(lyrics) { i, l ->
                                Text(
                                    l.text.ifBlank { "♪" }, color = if (i == active) r3.primary else r3.subtleText,
                                    fontSize = if (i == active) 20.sp else 16.sp, textAlign = TextAlign.Center,
                                    modifier = Modifier.fillMaxWidth().padding(vertical = 8.dp),
                                )
                            }
                        }
                    }
                }
            }

            Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
                Text(np.title, color = Color.White, fontSize = 24.sp, maxLines = 1, overflow = TextOverflow.Ellipsis, textAlign = TextAlign.Center)
                Text(np.artist, color = NeonSubText, fontSize = 15.sp, maxLines = 1, overflow = TextOverflow.Ellipsis, textAlign = TextAlign.Center)
            }
            Spacer(Modifier.height(8.dp))
            Slider(
                value = frac.coerceIn(0f, 1f), onValueChange = { vm.seekFraction(it) },
                colors = SliderDefaults.colors(activeTrackColor = NeonPink, inactiveTrackColor = Color.White.copy(alpha = 0.14f)),
                thumb = {
                    Box(
                        Modifier.size(18.dp)
                            .shadow(10.dp, androidx.compose.foundation.shape.CircleShape, ambientColor = NeonPink, spotColor = NeonPink)
                            .background(Color.White, androidx.compose.foundation.shape.CircleShape),
                    )
                },
            )
            Row(Modifier.fillMaxWidth()) {
                Text(LibraryOps.formatDuration(np.positionMs), color = r3.subtleText, fontSize = 12.sp, modifier = Modifier.weight(1f))
                Text(LibraryOps.formatDuration(np.durationMs), color = r3.subtleText, fontSize = 12.sp)
            }
            Spacer(Modifier.height(8.dp))
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceEvenly, verticalAlignment = Alignment.CenterVertically) {
                NeonCircle(46, { vm.setShuffle(!np.shuffle) }) {
                    Icon(Icons.Rounded.Shuffle, stringResource(R.string.shuffle), tint = if (np.shuffle) NeonPink else Color.White.copy(alpha = 0.85f), modifier = Modifier.size(22.dp))
                }
                NeonCircle(58, { vm.previous() }) {
                    Icon(Icons.Rounded.SkipPrevious, stringResource(R.string.cd_previous), tint = Color.White, modifier = Modifier.size(30.dp))
                }
                Box(
                    Modifier.size(84.dp)
                        .shadow(26.dp, androidx.compose.foundation.shape.CircleShape, ambientColor = NeonPurple, spotColor = NeonPink)
                        .clip(androidx.compose.foundation.shape.CircleShape)
                        .background(Brush.linearGradient(listOf(NeonDeep, NeonPink)))
                        .clickable { vm.togglePlay() },
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        if (np.isPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                        stringResource(R.string.cd_play_pause), tint = Color.White, modifier = Modifier.size(40.dp),
                    )
                }
                NeonCircle(58, { vm.next() }) {
                    Icon(Icons.Rounded.SkipNext, stringResource(R.string.cd_next), tint = Color.White, modifier = Modifier.size(30.dp))
                }
                NeonCircle(46, { vm.cycleRepeat() }) {
                    Icon(
                        if (np.repeatMode == Player.REPEAT_MODE_ONE) Icons.Rounded.RepeatOne else Icons.Rounded.Repeat,
                        stringResource(R.string.repeat),
                        tint = if (np.repeatMode != Player.REPEAT_MODE_OFF) NeonPink else Color.White.copy(alpha = 0.85f),
                        modifier = Modifier.size(22.dp),
                    )
                }
            }
            Spacer(Modifier.height(10.dp))
            // Volume slider (system music stream), matching the reference look.
            Row(Modifier.fillMaxWidth().padding(horizontal = 6.dp), verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Rounded.VolumeOff, null, tint = Color.White.copy(alpha = 0.7f), modifier = Modifier.size(20.dp))
                Slider(
                    value = vol.coerceIn(0f, maxVol),
                    onValueChange = {
                        vol = it
                        audioManager.setStreamVolume(android.media.AudioManager.STREAM_MUSIC, it.roundToInt().coerceIn(0, maxVol.toInt()), 0)
                    },
                    valueRange = 0f..maxVol,
                    modifier = Modifier.weight(1f).padding(horizontal = 10.dp),
                    colors = SliderDefaults.colors(activeTrackColor = NeonPurple, inactiveTrackColor = Color.White.copy(alpha = 0.14f)),
                    thumb = { Box(Modifier.size(14.dp).background(Color(0xFFD9B8FF), androidx.compose.foundation.shape.CircleShape)) },
                )
                Icon(Icons.Rounded.VolumeUp, null, tint = Color.White.copy(alpha = 0.7f), modifier = Modifier.size(20.dp))
            }
            Spacer(Modifier.height(6.dp))
            Row(Modifier.fillMaxWidth().padding(bottom = 10.dp), horizontalArrangement = Arrangement.SpaceEvenly) {
                R3IconButton(Icons.AutoMirrored.Rounded.QueueMusic, { panel = if (panel == Panel.QUEUE) Panel.NONE else Panel.QUEUE }, tint = if (panel == Panel.QUEUE) r3.primary else r3.text, description = stringResource(R.string.queue))
                R3IconButton(Icons.Rounded.Notes, { panel = if (panel == Panel.LYRICS) Panel.NONE else Panel.LYRICS }, tint = if (panel == Panel.LYRICS) r3.primary else r3.text, description = stringResource(R.string.lyrics))
                R3IconButton(Icons.Rounded.Speed, { speedDialog = true }, description = stringResource(R.string.speed))
                R3IconButton(Icons.Rounded.Timer, { sleepDialog = true }, tint = if (sleep != null) r3.primary else r3.text, description = stringResource(R.string.sleep_timer))
            }
        }
    }

    if (speedDialog) AlertDialog(
        onDismissRequest = { speedDialog = false }, containerColor = r3.background,
        title = { Text(stringResource(R.string.speed), color = r3.text) },
        confirmButton = { TextButton({ speedDialog = false }) { Text(stringResource(R.string.close)) } },
        text = {
            Column {
                listOf(0.5f, 0.75f, 1f, 1.25f, 1.5f, 2f).forEach { s ->
                    ActionRow("${s}x" + if (np.speed == s) "  ✓" else "") { vm.setSpeed(s); speedDialog = false }
                }
            }
        },
    )
    if (sleepDialog) AlertDialog(
        onDismissRequest = { sleepDialog = false }, containerColor = r3.background,
        title = { Text(stringResource(R.string.sleep_timer), color = r3.text) },
        confirmButton = { TextButton({ sleepDialog = false }) { Text(stringResource(R.string.close)) } },
        text = {
            Column {
                listOf(5, 10, 15, 30, 45, 60, 90).forEach { m ->
                    ActionRow(stringResource(R.string.n_minutes, m)) { vm.startSleep(m); sleepDialog = false }
                }
                if (sleep != null) ActionRow(stringResource(R.string.cancel_timer)) { vm.cancelSleep(); sleepDialog = false }
            }
        },
    )
    if (tagDialog) TagEditorDialog(np.mediaId?.toLongOrNull(), np.title, np.artist) { tagDialog = false }
}

@Composable
private fun QueuePanel(vm: PlayerViewModel, modifier: Modifier) {
    val r3 = LocalR3.current
    val np by vm.state.collectAsStateWithLifecycle()
    if (np.queue.isEmpty()) { Box(modifier) { EmptyState(stringResource(R.string.empty_list)) }; return }
    LazyColumn(modifier.fillMaxWidth()) {
        itemsIndexed(np.queue, key = { i, q -> "$i-${q.mediaId}" }) { i, q ->
            Row(
                Modifier.fillMaxWidth().clickable { vm.skipTo(i) }.padding(vertical = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                ArtImage(q.artUri, Modifier.size(40.dp))
                Column(Modifier.weight(1f).padding(horizontal = 10.dp)) {
                    Text(q.title, color = if (i == np.queueIndex) r3.primary else r3.text, fontSize = 14.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    Text(q.artist, color = r3.subtleText, fontSize = 12.sp, maxLines = 1)
                }
                R3IconButton(Icons.Rounded.ArrowUpward, { vm.moveInQueue(i, i - 1) }, size = 32)
                R3IconButton(Icons.Rounded.ArrowDownward, { vm.moveInQueue(i, i + 1) }, size = 32)
                R3IconButton(Icons.Rounded.Close, { vm.removeFromQueue(i) }, size = 32)
            }
        }
    }
}

/**
 * Edits title/artist/album in the Android media database (MediaStore). On Android 11+ the system asks the user
 * to approve the write. NOTE: this changes how the track appears in the library; it does not rewrite the tags
 * embedded inside the audio file (that needs a tagging library and direct file access).
 */
@Composable
private fun TagEditorDialog(mediaId: Long?, title: String, artist: String, onDismiss: () -> Unit) {
    val ctx = LocalContext.current
    val r3 = LocalR3.current
    var t by remember { mutableStateOf(title) }
    var a by remember { mutableStateOf(artist) }
    var album by remember { mutableStateOf("") }
    val uri = mediaId?.let { Uri.withAppendedPath(MediaStore.Audio.Media.EXTERNAL_CONTENT_URI, it.toString()) }

    fun doUpdate(): Boolean = try {
        val cv = ContentValues().apply {
            put(MediaStore.Audio.Media.TITLE, t); put(MediaStore.Audio.Media.ARTIST, a)
            if (album.isNotBlank()) put(MediaStore.Audio.Media.ALBUM, album)
        }
        uri != null && ctx.contentResolver.update(uri, cv, null, null) > 0
    } catch (_: Exception) { false }

    val writeLauncher = rememberLauncherForActivityResult(ActivityResultContracts.StartIntentSenderForResult()) { res ->
        if (res.resultCode == android.app.Activity.RESULT_OK) doUpdate()
        onDismiss()
    }
    AlertDialog(
        onDismissRequest = onDismiss, containerColor = r3.background,
        title = { Text(stringResource(R.string.edit_tags), color = r3.text) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(t, { t = it }, singleLine = true, label = { Text(stringResource(R.string.title)) })
                OutlinedTextField(a, { a = it }, singleLine = true, label = { Text(stringResource(R.string.artist)) })
                OutlinedTextField(album, { album = it }, singleLine = true, label = { Text(stringResource(R.string.album)) })
                Text(stringResource(R.string.tag_note), color = r3.subtleText, fontSize = 11.sp)
            }
        },
        confirmButton = {
            TextButton({
                if (uri == null) { onDismiss(); return@TextButton }
                if (Build.VERSION.SDK_INT >= 30) {
                    try { writeLauncher.launch(IntentSenderRequest.Builder(MediaStore.createWriteRequest(ctx.contentResolver, listOf(uri)).intentSender).build()) }
                    catch (_: Exception) { onDismiss() }
                } else { doUpdate(); onDismiss() }
            }) { Text(stringResource(R.string.save)) }
        },
        dismissButton = { TextButton(onDismiss) { Text(stringResource(R.string.cancel)) } },
    )
}


@Composable
private fun NeonCircle(sizeDp: Int, onClick: () -> Unit, content: @Composable () -> Unit) {
    Box(
        Modifier.size(sizeDp.dp).clip(androidx.compose.foundation.shape.CircleShape)
            .background(Color.White.copy(alpha = 0.09f))
            .border(1.dp, Color.White.copy(alpha = 0.25f), androidx.compose.foundation.shape.CircleShape)
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center,
    ) { content() }
}

/** Leave the player back to the main Home tab, even if the back stack lost it. */
private fun goHome(nav: NavHostController) {
    if (!nav.popBackStack(Routes.LANDING, inclusive = false)) {
        nav.navigate(Routes.LANDING) { popUpTo(0) { inclusive = true } }
    }
}
