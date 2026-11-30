package com.mohamedgamil.r3player.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Equalizer
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Radio
import androidx.compose.material.icons.rounded.VideoLibrary
import androidx.compose.material.icons.rounded.LibraryMusic
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.PlaylistPlay
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.SkipNext
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavHostController
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.mohamedgamil.r3player.R
import com.mohamedgamil.r3player.ui.components.ArtImage
import com.mohamedgamil.r3player.ui.components.AudioWave
import com.mohamedgamil.r3player.ui.components.R3Progress
import com.mohamedgamil.r3player.ui.components.glass
import com.mohamedgamil.r3player.ui.theme.LocalR3
import com.mohamedgamil.r3player.ui.theme.R3Background
import com.mohamedgamil.r3player.ui.viewmodel.PlayerViewModel
import com.mohamedgamil.r3player.ui.viewmodel.SettingsViewModel

// 3R Player - Copyright (c) 2026 Mohamed Gamil. All Rights Reserved.

object Routes {
    const val ONBOARDING = "onboarding"
    const val LANDING = "landing"
    const val HOME = "home"
    const val RADIO = "radio"
    const val VIDEOS = "videos"
    const val PLAYLISTS = "playlists"
    const val NOW_PLAYING = "now_playing"
    const val EQUALIZER = "equalizer"
    const val SETTINGS = "settings"
    const val SETTINGS_PAGE = "settings/{page}"
    const val THEMES = "themes"
    const val GROUP = "group/{kind}/{key}"
    const val PLAYLIST = "playlist/{id}"
    const val VIDEO = "video/{id}"
    const val RINGTONE = "ringtone/{id}"
    const val ABOUT = "about"
    const val DEVELOPER = "developer"
    const val VIDEO_EXTERNAL = "videoext/{uri}"

    fun settingsPage(page: String) = "settings/$page"
    fun group(kind: String, key: String) = "group/$kind/${android.net.Uri.encode(key)}"
    fun playlist(id: Long) = "playlist/$id"
    fun video(id: Long) = "video/$id"
    fun ringtone(id: Long) = "ringtone/$id"
    fun videoExternal(uri: String) = "videoext/${android.net.Uri.encode(uri)}"
}

private val barRoutes = setOf(Routes.LANDING, Routes.HOME, Routes.RADIO, Routes.SETTINGS, Routes.VIDEOS, Routes.PLAYLISTS)

/** Set on the main tabs so their top bar can show the settings gear; null elsewhere. */
val LocalOpenSettings = androidx.compose.runtime.staticCompositionLocalOf<(() -> Unit)?> { null }

@Composable
fun AppNav(externalIntent: android.content.Intent? = null, onExternalHandled: () -> Unit = {}) {
    val nav = rememberNavController()
    val ctx = androidx.compose.ui.platform.LocalContext.current
    val settingsVm: SettingsViewModel = hiltViewModel()
    val playerVm: PlayerViewModel = hiltViewModel()
    val settings by settingsVm.settings.collectAsStateWithLifecycle()
    val np by playerVm.state.collectAsStateWithLifecycle()
    val backEntry by nav.currentBackStackEntryAsState()
    val route = backEntry?.destination?.route
    val loaded by settingsVm.loadedSettings.collectAsStateWithLifecycle()
    var startRoute by remember { mutableStateOf<String?>(null) }

    LaunchedEffect(Unit) { playerVm.connect() }
    // The start destination is decided once, from the real stored settings (not the defaults).
    LaunchedEffect(loaded != null) {
        val l = loaded
        if (startRoute == null && l != null) startRoute = if (l.onboardingDone) Routes.LANDING else Routes.ONBOARDING
    }

    // "Open with 3R Player": audio plays through the service, video opens the video screen.
    LaunchedEffect(externalIntent, startRoute) {
        val i = externalIntent ?: return@LaunchedEffect
        val uri = i.data ?: return@LaunchedEffect
        if (startRoute == null) return@LaunchedEffect
        val type = i.type ?: try { ctx.contentResolver.getType(uri) } catch (_: Exception) { null } ?: ""
        if (type.startsWith("video")) nav.navigate(Routes.videoExternal(uri.toString()))
        else {
            val name = displayNameOf(ctx, uri)
            playerVm.playExternal(uri, name)
            nav.navigate(Routes.NOW_PLAYING)
        }
        onExternalHandled()
    }

    // One-time suggestion to make 3R Player the default music/video app.
    var askDefault by remember { mutableStateOf(false) }
    LaunchedEffect(loaded, route) {
        val l = loaded
        if (l != null && l.onboardingDone && !l.defaultPromptShown && route == Routes.HOME && !isDefaultMediaApp(ctx)) askDefault = true
    }
    if (askDefault) DefaultAppDialog(
        onOpenSettings = { askDefault = false; settingsVm.update { it.copy(defaultPromptShown = true) }; openDefaultAppsSettings(ctx) },
        onLater = { askDefault = false; settingsVm.update { it.copy(defaultPromptShown = true) } },
    )

    R3Background {
        val start = startRoute ?: return@R3Background
        Column(Modifier.fillMaxSize()) {
            Box(Modifier.weight(1f)) {
                val openSettings: (() -> Unit)? =
                    if (route in barRoutes) ({ nav.navigate(Routes.SETTINGS) { launchSingleTop = true } }) else null
                androidx.compose.runtime.CompositionLocalProvider(LocalOpenSettings provides openSettings) {
                NavHost(nav, startDestination = start) {
                    composable(Routes.ONBOARDING) {
                        OnboardingScreen(onDone = {
                            settingsVm.update { it.copy(onboardingDone = true) }
                            nav.navigate(Routes.HOME) { popUpTo(Routes.ONBOARDING) { inclusive = true } }
                        })
                    }
                    composable(Routes.LANDING) { HomeLandingScreen(nav) }
                    composable(Routes.HOME) { HomeScreen(nav) }
                    composable(Routes.RADIO) { RadioScreen() }
                    composable(Routes.VIDEOS) { VideosScreen(nav) }
                    composable(Routes.PLAYLISTS) { PlaylistsScreen(nav) }
                    composable(Routes.PLAYLIST) { e -> PlaylistDetailScreen(nav, e.arguments?.getString("id")?.toLongOrNull() ?: -1L) }
                    composable(Routes.GROUP) { e ->
                        GroupDetailScreen(
                            nav, e.arguments?.getString("kind") ?: "", e.arguments?.getString("key") ?: "",
                        )
                    }
                    composable(Routes.NOW_PLAYING) { NowPlayingScreen(nav) }
                    composable(Routes.EQUALIZER) { EqualizerScreen(nav) }
                    composable(Routes.THEMES) { ThemeStudioScreen(nav) }
                    composable(Routes.SETTINGS) { SettingsHubScreen(nav) }
                    composable(Routes.SETTINGS_PAGE) { e -> SettingsPageScreen(nav, e.arguments?.getString("page") ?: "") }
                    composable(Routes.VIDEO) { e -> VideoPlayerScreen(nav, e.arguments?.getString("id")?.toLongOrNull() ?: -1L) }
                    composable(Routes.VIDEO_EXTERNAL) { e -> VideoPlayerScreen(nav, -1L, externalUri = e.arguments?.getString("uri")) }
                    composable(Routes.DEVELOPER) { DeveloperScreen(nav) }
                    composable(Routes.RINGTONE) { e -> RingtoneScreen(nav, e.arguments?.getString("id")?.toLongOrNull() ?: -1L) }
                }
                }
            }
            val showBars = route in barRoutes
            AnimatedVisibility(
                visible = showBars && np.hasMedia,
                enter = slideInVertically { it }, exit = slideOutVertically { it },
            ) { MiniPlayer(nav) }
            if (showBars) BottomBar(nav, route)
        }
    }
}

@Composable
private fun MiniPlayer(nav: NavHostController) {
    val vm: PlayerViewModel = hiltViewModel()
    val np by vm.state.collectAsStateWithLifecycle()
    val r3 = LocalR3.current
    Column(
        Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 4.dp)
            .glass(RoundedCornerShape(22.dp), 1.4f)
            .border(
                1.dp,
                Brush.linearGradient(listOf(Color(0xFF7C3AED).copy(alpha = 0.7f), Color(0xFF22D3EE).copy(alpha = 0.7f))),
                RoundedCornerShape(22.dp),
            )
            .clickable { nav.navigate(Routes.NOW_PLAYING) }
            .padding(horizontal = 10.dp, vertical = 8.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            ArtImage(np.artUri, Modifier.size(42.dp))
            Column(Modifier.weight(1f).padding(horizontal = 10.dp)) {
                Text(np.title, color = r3.text, fontSize = 14.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                Text(np.artist, color = r3.subtleText, fontSize = 12.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
            AudioWave(np.isPlaying, r3.primary, Modifier.size(width = 24.dp, height = 18.dp))
            Icon(
                if (np.isPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow, stringResource(R.string.cd_play_pause),
                tint = r3.primary, modifier = Modifier.padding(start = 8.dp).size(34.dp).clip(r3.buttonShape).clickable { vm.togglePlay() },
            )
            Icon(
                Icons.Rounded.SkipNext, stringResource(R.string.cd_next), tint = r3.text,
                modifier = Modifier.size(34.dp).clip(r3.buttonShape).clickable { vm.next() },
            )
            Icon(
                Icons.Rounded.Close, stringResource(R.string.close_player), tint = r3.subtleText,
                modifier = Modifier.padding(start = 2.dp).size(30.dp).clip(CircleShape).clickable { vm.close() }.padding(4.dp),
            )
        }
        val frac = if (np.durationMs > 0) np.positionMs.toFloat() / np.durationMs else 0f
        R3Progress(frac, onSeek = { vm.seekFraction(it) }, style = "line", modifier = Modifier.padding(top = 2.dp))
    }
}

@Composable
private fun BottomBar(nav: NavHostController, route: String?) {
    val r3 = LocalR3.current
    data class Item(val route: String, val icon: androidx.compose.ui.graphics.vector.ImageVector, val label: Int)
    val items = listOf(
        Item(Routes.LANDING, Icons.Rounded.Home, R.string.nav_home),
        Item(Routes.HOME, Icons.Rounded.LibraryMusic, R.string.nav_library),
        Item(Routes.RADIO, Icons.Rounded.Radio, R.string.nav_radio),
        Item(Routes.SETTINGS, Icons.Rounded.Settings, R.string.nav_settings),
    )
    // Floating glass pill; the selected destination gets its own tinted capsule.
    Box(Modifier.fillMaxWidth().navigationBarsPadding().padding(horizontal = 14.dp, vertical = 8.dp)) {
        Row(Modifier.fillMaxWidth().glass(RoundedCornerShape(34.dp), 1.7f).padding(6.dp)) {
            items.forEach { it ->
                val sel = route == it.route
                val capsule = RoundedCornerShape(28.dp)
                Column(
                    Modifier.weight(1f).clip(capsule)
                        .then(
                            if (sel) Modifier
                                .shadow(14.dp, capsule, ambientColor = Color(0xFFA855F7), spotColor = Color(0xFFE044C8))
                                .background(Brush.linearGradient(listOf(Color(0xFF7C3AED), Color(0xFFE044C8))), capsule)
                            else Modifier,
                        )
                        .clickable {
                            if (!sel) nav.navigate(it.route) {
                                popUpTo(Routes.LANDING) { saveState = true }
                                launchSingleTop = true
                                restoreState = true
                            }
                        }.padding(vertical = 8.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    Icon(it.icon, null, tint = if (sel) r3.text else r3.subtleText, modifier = Modifier.size(r3.iconSize))
                    Text(stringResource(it.label), fontSize = 11.sp, maxLines = 1, color = if (sel) r3.text else r3.subtleText)
                }
            }
        }
    }
}

@Composable
fun ScreenScaffold(title: String, onBack: (() -> Unit)?, actions: @Composable () -> Unit = {}, content: @Composable () -> Unit) {
    val r3 = LocalR3.current
    Column(Modifier.fillMaxSize().statusBarsPadding()) {
        Row(Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) {
            if (onBack != null) {
                com.mohamedgamil.r3player.ui.components.R3IconButton(
                    androidx.compose.material.icons.Icons.AutoMirrored.Rounded.ArrowBack, onBack,
                    description = stringResource(R.string.cd_back),
                )
            }
            Text(title, color = r3.text, fontSize = 22.sp, modifier = Modifier.weight(1f).padding(horizontal = 8.dp), maxLines = 1, overflow = TextOverflow.Ellipsis)
            actions()
            val openSettings = LocalOpenSettings.current
            if (onBack == null && openSettings != null) {
                com.mohamedgamil.r3player.ui.components.R3IconButton(
                    Icons.Rounded.Settings, openSettings, description = stringResource(R.string.nav_settings),
                )
            }
        }
        Box(Modifier.weight(1f)) { content() }
    }
}
 