package com.mohamedgamil.r3player.ui.screens

import android.content.Intent
import android.net.Uri
import android.provider.Settings
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.PlayCircle
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material.icons.rounded.PictureInPictureAlt
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.LibraryMusic
import androidx.compose.material.icons.rounded.TouchApp
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.Notifications
import androidx.compose.material.icons.rounded.Storage
import androidx.compose.material.icons.rounded.PrivacyTip
import androidx.compose.material.icons.rounded.Speed
import androidx.compose.material.icons.rounded.Build
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.Code
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material3.Icon
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.style.TextOverflow
import com.mohamedgamil.r3player.ui.viewmodel.ThemeViewModel
import kotlinx.coroutines.delay
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.draw.clip
import androidx.compose.foundation.layout.size
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.compose.runtime.DisposableEffect
import androidx.navigation.NavHostController
import android.widget.Toast
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.text.AnnotatedString
import com.mohamedgamil.r3player.BuildConfig
import com.mohamedgamil.r3player.support.Support
import com.mohamedgamil.r3player.update.UpdateDialog
import com.mohamedgamil.r3player.update.Updater
import com.mohamedgamil.r3player.R
import com.mohamedgamil.r3player.domain.LibraryOps
import com.mohamedgamil.r3player.ui.components.ActionRow
import com.mohamedgamil.r3player.ui.components.ChoiceRow
import com.mohamedgamil.r3player.ui.components.InfoRow
import com.mohamedgamil.r3player.ui.components.SettingsGroupTitle
import com.mohamedgamil.r3player.ui.components.SliderRow
import com.mohamedgamil.r3player.ui.components.SwitchRow
import com.mohamedgamil.r3player.ui.components.glass
import com.mohamedgamil.r3player.ui.theme.LocalR3
import com.mohamedgamil.r3player.ui.viewmodel.LibraryViewModel
import com.mohamedgamil.r3player.ui.viewmodel.SettingsViewModel
import kotlin.math.roundToInt

// 3R Player - Copyright (c) 2026 Mohamed Gamil. All Rights Reserved.

private data class SettingsEntry(val page: String, val title: Int, val sub: Int, val icon: ImageVector)

private val entries = listOf(
    SettingsEntry("appearance", R.string.set_appearance, R.string.set_appearance_sub, Icons.Rounded.Palette),
    SettingsEntry("nowplaying", R.string.set_nowplaying, R.string.set_nowplaying_sub, Icons.Rounded.GraphicEq),
    SettingsEntry("playback", R.string.set_playback, R.string.set_playback_sub, Icons.Rounded.PlayCircle),
    SettingsEntry("audio", R.string.set_audio, R.string.set_audio_sub, Icons.Rounded.Tune),
    SettingsEntry("capsule", R.string.set_capsule, R.string.set_capsule_sub, Icons.Rounded.PictureInPictureAlt),
    SettingsEntry("lockscreen", R.string.set_lock, R.string.set_lock_sub, Icons.Rounded.Lock),
    SettingsEntry("library", R.string.set_library, R.string.set_library_sub, Icons.Rounded.LibraryMusic),
    SettingsEntry("gestures", R.string.set_gestures, R.string.set_gestures_sub, Icons.Rounded.TouchApp),
    SettingsEntry("defaultapp", R.string.set_default, R.string.set_default_sub, Icons.Rounded.Star),
    SettingsEntry("notifications", R.string.set_notifications, R.string.set_notifications_sub, Icons.Rounded.Notifications),
    SettingsEntry("storage", R.string.set_storage, R.string.set_storage_sub, Icons.Rounded.Storage),
    SettingsEntry("privacy", R.string.set_privacy, R.string.set_privacy_sub, Icons.Rounded.PrivacyTip),
    SettingsEntry("performance", R.string.set_performance, R.string.set_performance_sub, Icons.Rounded.Speed),
    SettingsEntry("advanced", R.string.set_advanced, R.string.set_advanced_sub, Icons.Rounded.Build),
    SettingsEntry("about", R.string.set_about, R.string.set_about_sub, Icons.Rounded.Info),
)

@Composable
fun SettingsHubScreen(nav: NavHostController) {
    val r3 = LocalR3.current
    ScreenScaffold(stringResource(R.string.nav_settings), { nav.popBackStack() }) {
        Column(Modifier.verticalScroll(rememberScrollState()).padding(horizontal = 16.dp).padding(bottom = 16.dp)) {
            // Brand header
            Row(Modifier.fillMaxWidth().padding(vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                androidx.compose.foundation.Image(
                    painterResource(R.drawable.r3_logo), null,
                    modifier = Modifier.size(60.dp).clip(RoundedCornerShape(16.dp)),
                )
                Column(Modifier.padding(horizontal = 14.dp)) {
                    Text(stringResource(R.string.app_name), color = r3.primary, fontSize = 24.sp)
                    Text(stringResource(R.string.tagline), color = r3.subtleText, fontSize = 12.sp)
                }
            }

            // Support the Developer + Top Supporters (card on top, mockup 6)
            SupportSection()

            // Theme Studio banner with the active palette
            val tvm: ThemeViewModel = hiltViewModel()
            val themes by tvm.themes.collectAsStateWithLifecycle()
            val activeId by tvm.activeId.collectAsStateWithLifecycle()
            val active = themes.firstOrNull { it.id == activeId }
            Row(
                Modifier.fillMaxWidth().padding(top = 6.dp).glass(RoundedCornerShape(22.dp), 1.2f)
                    .clickable { nav.navigate(Routes.THEMES) }.padding(16.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(Modifier.weight(1f)) {
                    Text(stringResource(R.string.theme_studio), color = r3.text, fontSize = 17.sp)
                    Text(stringResource(R.string.theme_studio_sub), color = r3.subtleText, fontSize = 12.sp, modifier = Modifier.padding(top = 2.dp))
                }
                if (active != null) listOf(active.primary, active.accent, active.secondary).forEach { c ->
                    Box(Modifier.padding(start = 6.dp).size(22.dp).clip(CircleShape).background(Color(c)).border(1.dp, r3.text.copy(0.3f), CircleShape))
                }
            }

            Spacer(Modifier.height(16.dp))
            // Plain list of options (not cards): one glass panel, thin dividers between the rows.
            Column(Modifier.fillMaxWidth().glass(RoundedCornerShape(22.dp), 1.2f)) {
                entries.forEachIndexed { i, e ->
                    SettingsRow(e) { nav.navigate(Routes.settingsPage(e.page)) }
                    if (i < entries.lastIndex) {
                        Box(Modifier.fillMaxWidth().padding(start = 66.dp).height(1.dp).background(r3.text.copy(alpha = 0.10f)))
                    }
                }
                Box(Modifier.fillMaxWidth().padding(start = 66.dp).height(1.dp).background(r3.text.copy(alpha = 0.10f)))
                UpdateCheckRow()
            }

            // Developer banner
            Row(
                Modifier.fillMaxWidth().padding(top = 18.dp)
                    .clip(RoundedCornerShape(22.dp))
                    .background(Brush.horizontalGradient(listOf(r3.primary.copy(0.30f), r3.accent.copy(0.30f))))
                    .border(1.dp, Brush.linearGradient(listOf(r3.primary, r3.accent)), RoundedCornerShape(22.dp))
                    .clickable { nav.navigate(Routes.DEVELOPER) }.padding(14.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                androidx.compose.foundation.Image(
                    painterResource(R.drawable.dev_photo), stringResource(R.string.dev_photo_desc),
                    contentScale = androidx.compose.ui.layout.ContentScale.Crop,
                    modifier = Modifier.size(52.dp).clip(CircleShape).border(2.dp, r3.primary, CircleShape),
                )
                Column(Modifier.weight(1f).padding(horizontal = 12.dp)) {
                    Text(stringResource(R.string.dev_banner_title), color = r3.text, fontSize = 16.sp)
                    Text(stringResource(R.string.dev_banner_sub), color = r3.subtleText, fontSize = 12.sp)
                }
                Icon(Icons.Rounded.Code, null, tint = r3.primary)
            }

        }
    }
}

@Composable
private fun SettingsRow(e: SettingsEntry, onClick: () -> Unit) {
    val r3 = LocalR3.current
    Row(
        Modifier.fillMaxWidth().clickable(onClick = onClick).padding(horizontal = 16.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            Modifier.size(36.dp).clip(CircleShape).background(r3.primary.copy(alpha = 0.18f)),
            contentAlignment = Alignment.Center,
        ) { Icon(e.icon, null, tint = r3.primary, modifier = Modifier.size(20.dp)) }
        Column(Modifier.weight(1f).padding(horizontal = 14.dp)) {
            Text(stringResource(e.title), color = r3.text, fontSize = 15.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
            Text(stringResource(e.sub), color = r3.subtleText, fontSize = 11.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
        Icon(Icons.AutoMirrored.Rounded.KeyboardArrowRight, null, tint = r3.subtleText)
    }
}

@Composable
private fun ThemeQuickPicker() {
    val r3 = LocalR3.current
    val tvm: ThemeViewModel = hiltViewModel()
    val themes by tvm.themes.collectAsStateWithLifecycle()
    val activeId by tvm.activeId.collectAsStateWithLifecycle()
    LazyRow(horizontalArrangement = Arrangement.spacedBy(12.dp), contentPadding = PaddingValues(vertical = 8.dp)) {
        items(themes, key = { it.id }) { t ->
            val on = t.id == activeId
            Column(Modifier.width(72.dp).clickable { tvm.setActive(t.id) }, horizontalAlignment = Alignment.CenterHorizontally) {
                Box(
                    Modifier.size(56.dp).clip(CircleShape)
                        .background(Brush.linearGradient(listOf(Color(t.background), Color(t.primary), Color(t.accent))))
                        .border(if (on) 3.dp else 1.dp, if (on) r3.primary else r3.text.copy(0.25f), CircleShape),
                )
                Text(com.mohamedgamil.r3player.ui.components.themeLabel(t), color = if (on) r3.primary else r3.subtleText, fontSize = 11.sp, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.padding(top = 4.dp))
            }
        }
    }
}

@Composable
fun SettingsPageScreen(nav: NavHostController, page: String) {
    val vm: SettingsViewModel = hiltViewModel()
    val lib: LibraryViewModel = hiltViewModel()
    val s by vm.settings.collectAsStateWithLifecycle()
    val ctx = LocalContext.current
    val r3 = LocalR3.current
    val title = entries.firstOrNull { it.page == page }?.title ?: R.string.nav_settings

    ScreenScaffold(stringResource(title), { nav.popBackStack() }) {
        Column(Modifier.verticalScroll(rememberScrollState()).padding(horizontal = 16.dp).padding(bottom = 24.dp)) {
            when (page) {
                "appearance" -> {
                    ChoiceRow(
                        stringResource(R.string.language),
                        listOf("system" to stringResource(R.string.lang_system), "en" to "English", "ar" to "العربية"), s.language,
                    ) { vm.setLanguage(it) }
                    Text(stringResource(R.string.font_note), color = r3.subtleText, fontSize = 12.sp, modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp))
                    SliderRow(stringResource(R.string.text_size), "%.0f%%".format(s.fontScale * 100), s.fontScale, 0.8f..1.4f, { v -> vm.update { it.copy(fontScale = (v * 20).roundToInt() / 20f) } })
                    SettingsGroupTitle(stringResource(R.string.quick_themes))
                    ThemeQuickPicker()
                    ActionRow(stringResource(R.string.theme_studio), stringResource(R.string.theme_studio_sub)) { nav.navigate(Routes.THEMES) }
                    SwitchRow(stringResource(R.string.haptics), stringResource(R.string.haptics_sub), s.haptics) { v -> vm.update { it.copy(haptics = v) } }
                }
                "nowplaying" -> {
                    ChoiceRow(
                        stringResource(R.string.ring_style),
                        listOf("bars" to stringResource(R.string.ring_bars), "dots" to stringResource(R.string.ring_dots), "line" to stringResource(R.string.ring_line), "off" to stringResource(R.string.off)),
                        s.ringStyle,
                    ) { v -> vm.update { it.copy(ringStyle = v) } }
                    SliderRow(stringResource(R.string.ring_intensity), "%.0f%%".format(s.ringIntensity * 100), s.ringIntensity, 0.4f..1.6f, { v -> vm.update { it.copy(ringIntensity = (v * 10).roundToInt() / 10f) } })
                    ChoiceRow(
                        stringResource(R.string.art_shape),
                        listOf("theme" to stringResource(R.string.art_theme), "circle" to stringResource(R.string.shape_circle), "square" to stringResource(R.string.shape_square)),
                        s.artShape,
                    ) { v -> vm.update { it.copy(artShape = v) } }
                    SwitchRow(stringResource(R.string.spin_art), stringResource(R.string.spin_art_sub), s.spinArt) { v -> vm.update { it.copy(spinArt = v) } }
                    SwitchRow(stringResource(R.string.keep_screen_on), null, s.keepScreenOnPlayer) { v -> vm.update { it.copy(keepScreenOnPlayer = v) } }
                    ActionRow(stringResource(R.string.theme_studio), stringResource(R.string.np_theme_hint)) { nav.navigate(Routes.THEMES) }
                }
                "defaultapp" -> {
                    var tick by remember { mutableStateOf(0) }
                    val owner = LocalLifecycleOwner.current
                    DisposableEffect(owner) {
                        val o = LifecycleEventObserver { _, e -> if (e == Lifecycle.Event.ON_RESUME) tick++ }
                        owner.lifecycle.addObserver(o); onDispose { owner.lifecycle.removeObserver(o) }
                    }
                    val audioOk = remember(tick) { isDefaultFor(ctx, false) }
                    val videoOk = remember(tick) { isDefaultFor(ctx, true) }
                    Column(Modifier.fillMaxWidth().glass().padding(16.dp)) {
                        InfoRow(stringResource(R.string.default_music), stringResource(if (audioOk) R.string.default_yes else R.string.default_no))
                        InfoRow(stringResource(R.string.default_video), stringResource(if (videoOk) R.string.default_yes else R.string.default_no))
                    }
                    ActionRow(stringResource(R.string.default_open_settings), stringResource(R.string.default_open_settings_sub)) { openDefaultAppsSettings(ctx) }
                    Text(stringResource(R.string.default_howto), color = r3.subtleText, fontSize = 12.sp, modifier = Modifier.padding(6.dp))
                }
                "playback" -> {
                    SwitchRow(stringResource(R.string.resume_on_start), stringResource(R.string.resume_on_start_sub), s.resumeOnStart) { v -> vm.update { it.copy(resumeOnStart = v) } }
                    SliderRow(
                        stringResource(R.string.crossfade), if (s.crossfadeMs == 0) stringResource(R.string.off) else "${s.crossfadeMs / 1000}s",
                        s.crossfadeMs / 1000f, 0f..12f, { v -> vm.update { it.copy(crossfadeMs = v.roundToInt() * 1000) } }, steps = 11,
                        subtitle = stringResource(R.string.crossfade_note),
                    )
                    SwitchRow(stringResource(R.string.skip_silence), null, s.skipSilence) { v -> vm.update { it.copy(skipSilence = v) } }
                    SwitchRow(stringResource(R.string.pause_on_unplug), stringResource(R.string.pause_on_unplug_sub), s.pauseOnUnplug) { v -> vm.update { it.copy(pauseOnUnplug = v) } }
                    ChoiceRow(
                        stringResource(R.string.default_speed),
                        listOf(0.75f, 1f, 1.25f, 1.5f).map { it.toString() to "${it}x" }, s.defaultSpeed.toString(),
                    ) { v -> vm.update { it.copy(defaultSpeed = v.toFloat()) } }
                    Text(stringResource(R.string.gapless_note), color = r3.subtleText, fontSize = 12.sp, modifier = Modifier.padding(6.dp))
                }
                "audio" -> {
                    SettingsGroupTitle(stringResource(R.string.audio_focus))
                    SwitchRow(stringResource(R.string.pause_on_call), null, s.pauseOnCall) { v -> vm.update { it.copy(pauseOnCall = v) } }
                    SwitchRow(stringResource(R.string.resume_after_call), null, s.resumeAfterCall) { v -> vm.update { it.copy(resumeAfterCall = v) } }
                    SwitchRow(stringResource(R.string.duck_on_loss), null, s.duckOnFocusLoss) { v -> vm.update { it.copy(duckOnFocusLoss = v) } }
                    SliderRow(stringResource(R.string.duck_volume), "${s.duckPercent}%", s.duckPercent.toFloat(), 0f..100f, { v -> vm.update { it.copy(duckPercent = v.roundToInt()) } })
                    SwitchRow(stringResource(R.string.restore_volume), stringResource(R.string.restore_volume_sub), s.restorePreviousVolume) { v -> vm.update { it.copy(restorePreviousVolume = v) } }
                    ChoiceRow(
                        stringResource(R.string.focus_mode),
                        listOf("smart" to stringResource(R.string.focus_smart), "pause" to stringResource(R.string.focus_pause), "duck" to stringResource(R.string.focus_duck), "ignore" to stringResource(R.string.focus_ignore)),
                        s.focusMode,
                    ) { v -> vm.update { it.copy(focusMode = v) } }
                    Text(stringResource(R.string.focus_note), color = r3.subtleText, fontSize = 12.sp, modifier = Modifier.padding(6.dp))
                    SettingsGroupTitle(stringResource(R.string.audio_output))
                    SliderRow(
                        stringResource(R.string.balance),
                        if (s.balance == 0f) stringResource(R.string.bal_center)
                        else if (s.balance < 0) stringResource(R.string.bal_left, (-s.balance * 100).roundToInt())
                        else stringResource(R.string.bal_right, (s.balance * 100).roundToInt()),
                        s.balance, -1f..1f, { v -> vm.update { it.copy(balance = if (kotlin.math.abs(v) < 0.05f) 0f else v) } },
                    )
                    ActionRow(stringResource(R.string.equalizer_pro), stringResource(R.string.open_equalizer)) { nav.navigate(Routes.EQUALIZER) }
                }
                "capsule" -> {
                    var canDraw by remember { mutableStateOf(Settings.canDrawOverlays(ctx)) }
                    val owner = LocalLifecycleOwner.current
                    DisposableEffect(owner) {
                        val o = LifecycleEventObserver { _, e -> if (e == Lifecycle.Event.ON_RESUME) canDraw = Settings.canDrawOverlays(ctx) }
                        owner.lifecycle.addObserver(o); onDispose { owner.lifecycle.removeObserver(o) }
                    }
                    SwitchRow(stringResource(R.string.capsule_enable), stringResource(R.string.capsule_enable_sub), s.capsuleEnabled) { v -> vm.update { it.copy(capsuleEnabled = v) } }
                    if (!canDraw) ActionRow(stringResource(R.string.overlay_permission), stringResource(R.string.overlay_permission_sub)) {
                        ctx.startActivity(Intent(Settings.ACTION_MANAGE_OVERLAY_PERMISSION, Uri.parse("package:${ctx.packageName}")))
                    } else Text(stringResource(R.string.overlay_granted), color = r3.primary, fontSize = 13.sp, modifier = Modifier.padding(6.dp))
                    ChoiceRow(
                        stringResource(R.string.capsule_style),
                        listOf("mini" to stringResource(R.string.capsule_mini), "compact" to stringResource(R.string.capsule_compact), "expanded" to stringResource(R.string.capsule_expanded)),
                        s.capsuleStyle,
                    ) { v -> vm.update { it.copy(capsuleStyle = v) } }
                    SliderRow(stringResource(R.string.capsule_size), "%.0f%%".format(s.capsuleScale * 100), s.capsuleScale, 0.7f..1.4f, { v -> vm.update { it.copy(capsuleScale = v) } })
                    SliderRow(stringResource(R.string.capsule_opacity), "%.0f%%".format(s.capsuleAlpha * 100), s.capsuleAlpha, 0.3f..1f, { v -> vm.update { it.copy(capsuleAlpha = v) } })
                    SliderRow(stringResource(R.string.capsule_top), "${s.capsuleYdp} dp", s.capsuleYdp.toFloat(), 0f..200f, { v -> vm.update { it.copy(capsuleYdp = v.roundToInt()) } })
                    SliderRow(stringResource(R.string.capsule_horizontal), "${s.capsuleXdp} dp", s.capsuleXdp.toFloat(), -120f..120f, { v -> vm.update { it.copy(capsuleXdp = v.roundToInt()) } })
                    Text(stringResource(R.string.capsule_color_note), color = r3.subtleText, fontSize = 12.sp, modifier = Modifier.padding(6.dp))
                }
                "lockscreen" -> {
                    SwitchRow(stringResource(R.string.lock_artwork), stringResource(R.string.lock_artwork_sub), s.lockScreenArtwork) { v -> vm.update { it.copy(lockScreenArtwork = v) } }
                    ActionRow(stringResource(R.string.open_system_lock_settings), stringResource(R.string.open_system_lock_settings_sub)) {
                        ctx.startActivity(Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS).putExtra(Settings.EXTRA_APP_PACKAGE, ctx.packageName))
                    }
                    Text(stringResource(R.string.lock_note), color = r3.subtleText, fontSize = 12.sp, modifier = Modifier.padding(6.dp))
                }
                "library" -> {
                    SliderRow(stringResource(R.string.min_duration), "${s.minDurationSec}s", s.minDurationSec.toFloat(), 0f..120f, { v -> vm.update { it.copy(minDurationSec = v.roundToInt()) }; lib.refresh() })
                    SwitchRow(stringResource(R.string.include_videos), null, s.includeVideos) { v -> vm.update { it.copy(includeVideos = v) }; lib.refresh() }
                    SwitchRow(stringResource(R.string.auto_rescan), stringResource(R.string.auto_rescan_sub), s.autoRescan) { v -> vm.update { it.copy(autoRescan = v) } }
                    ActionRow(stringResource(R.string.rescan_now)) { lib.refresh() }
                }
                "gestures" -> {
                    SwitchRow(stringResource(R.string.video_gestures), stringResource(R.string.video_gestures_sub), s.videoGestures) { v -> vm.update { it.copy(videoGestures = v) } }
                    SwitchRow(stringResource(R.string.video_immersive), stringResource(R.string.video_immersive_sub), s.videoImmersive) { v -> vm.update { it.copy(videoImmersive = v) } }
                    ChoiceRow(
                        stringResource(R.string.seek_step),
                        listOf(5, 10, 15, 30).map { it.toString() to stringResource(R.string.n_seconds, it) }, s.seekStepSec.toString(),
                    ) { v -> vm.update { it.copy(seekStepSec = v.toInt()) } }
                    SwitchRow(stringResource(R.string.shake_next), stringResource(R.string.shake_next_sub), s.shakeToChange) { v -> vm.update { it.copy(shakeToChange = v) } }
                    SliderRow(stringResource(R.string.shake_sensitivity), "${s.shakeThreshold.roundToInt()}", s.shakeThreshold, 8f..30f, { v -> vm.update { it.copy(shakeThreshold = v) } }, subtitle = stringResource(R.string.shake_sens_sub))
                }
                "notifications" -> {
                    ActionRow(stringResource(R.string.system_notification_settings), stringResource(R.string.system_notification_settings_sub)) {
                        ctx.startActivity(Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS).putExtra(Settings.EXTRA_APP_PACKAGE, ctx.packageName))
                    }
                    Text(stringResource(R.string.notif_note), color = r3.subtleText, fontSize = 12.sp, modifier = Modifier.padding(6.dp))
                }
                "storage" -> {
                    var bytes by remember { mutableLongStateOf(vm.imageCacheBytes()) }
                    InfoRow(stringResource(R.string.image_cache), LibraryOps.formatSize(bytes))
                    ActionRow(stringResource(R.string.clear_cache)) { vm.clearImageCache(); bytes = vm.imageCacheBytes() }
                }
                "privacy" -> {
                    Column(Modifier.fillMaxWidth().glass().padding(16.dp)) {
                        Text(stringResource(R.string.privacy_text), color = r3.text, fontSize = 14.sp)
                    }
                    ActionRow(stringResource(R.string.clear_history), stringResource(R.string.clear_history_sub)) { vm.clearHistory() }
                    ActionRow(stringResource(R.string.app_permissions)) {
                        ctx.startActivity(Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, Uri.parse("package:${ctx.packageName}")))
                    }
                }
                "performance" -> {
                    SwitchRow(stringResource(R.string.high_refresh), stringResource(R.string.high_refresh_sub), s.highRefresh) { v -> vm.update { it.copy(highRefresh = v) } }
                    SwitchRow(stringResource(R.string.reduce_motion), stringResource(R.string.reduce_motion_sub), s.reduceMotion) { v -> vm.update { it.copy(reduceMotion = v) } }
                    SettingsGroupTitle(stringResource(R.string.background_playback))
                    ActionRow(stringResource(R.string.battery_opt), stringResource(R.string.battery_opt_sub)) {
                        try { ctx.startActivity(Intent(Settings.ACTION_IGNORE_BATTERY_OPTIMIZATION_SETTINGS)) }
                        catch (_: Exception) { ctx.startActivity(Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, Uri.parse("package:${ctx.packageName}"))) }
                    }
                    Text(stringResource(R.string.keep_playing_note), color = r3.subtleText, fontSize = 12.sp, modifier = Modifier.padding(6.dp))
                }
                "advanced" -> {
                    var confirm by remember { mutableStateOf(false) }
                    ActionRow(stringResource(R.string.reset_all), stringResource(R.string.reset_all_sub)) { confirm = true }
                    if (confirm) AlertDialog(
                        onDismissRequest = { confirm = false }, containerColor = r3.background,
                        title = { Text(stringResource(R.string.reset_all), color = r3.text) },
                        confirmButton = { TextButton({ vm.resetAll(); confirm = false }) { Text(stringResource(R.string.ok)) } },
                        dismissButton = { TextButton({ confirm = false }) { Text(stringResource(R.string.cancel)) } },
                    )
                }
                "about" -> AboutContent(nav)
            }
        }
    }
}

@Composable
private fun AboutContent(nav: NavHostController) {
    val r3 = LocalR3.current
    Column(Modifier.fillMaxWidth().glass().padding(20.dp), horizontalAlignment = Alignment.CenterHorizontally) {
        androidx.compose.foundation.Image(
            painterResource(R.drawable.r3_logo), null,
            modifier = Modifier.size(132.dp).clip(androidx.compose.foundation.shape.RoundedCornerShape(28.dp)),
        )
        Text(stringResource(R.string.app_name), color = r3.primary, fontSize = 34.sp, modifier = Modifier.padding(top = 10.dp))
        Text(stringResource(R.string.tagline), color = r3.subtleText, fontSize = 13.sp, modifier = Modifier.padding(bottom = 12.dp))
        InfoRow(stringResource(R.string.version), BuildConfig.VERSION_NAME)
        InfoRow(stringResource(R.string.owner), "Mohamed Gamil")
        InfoRow(stringResource(R.string.about_privacy_label), stringResource(R.string.about_privacy_value))
        Text(stringResource(R.string.copyright), color = r3.subtleText, fontSize = 12.sp, modifier = Modifier.padding(top = 14.dp))
        Text(stringResource(R.string.font_credit), color = r3.subtleText, fontSize = 11.sp, modifier = Modifier.padding(top = 4.dp))
    }
    ActionRow(stringResource(R.string.about_developer), stringResource(R.string.dev_banner_sub)) { nav.navigate(Routes.DEVELOPER) }
}


@Composable
private fun UpdateCheckRow() {
    val r3 = LocalR3.current
    val ctx = LocalContext.current
    var checking by remember { mutableStateOf(false) }
    var downloading by remember { mutableStateOf(false) }
    var info by remember { mutableStateOf<Updater.Info?>(null) }
    var progress by remember { mutableStateOf<Updater.Progress?>(null) }
    var error by remember { mutableStateOf<String?>(null) }
    var task by remember { mutableStateOf<Updater.DownloadTask?>(null) }
    Row(
        Modifier.fillMaxWidth().clickable(enabled = !checking) {
            checking = true
            Updater.checkNow(
                ctx,
                onUpdate = { checking = false; info = it },
                onNone = { checking = false; Toast.makeText(ctx, ctx.getString(R.string.update_none), Toast.LENGTH_SHORT).show() },
                onError = { checking = false; Toast.makeText(ctx, ctx.getString(R.string.update_failed), Toast.LENGTH_SHORT).show() },
            )
        }.padding(horizontal = 16.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            Modifier.size(36.dp).clip(CircleShape).background(r3.primary.copy(alpha = 0.18f)),
            contentAlignment = Alignment.Center,
        ) { Icon(Icons.Rounded.Info, null, tint = r3.primary, modifier = Modifier.size(20.dp)) }
        Column(Modifier.weight(1f).padding(horizontal = 14.dp)) {
            Text(stringResource(R.string.check_updates), color = r3.text, fontSize = 15.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
            Text(
                if (checking) stringResource(R.string.update_checking) else stringResource(R.string.version) + " " + BuildConfig.VERSION_NAME,
                color = r3.subtleText, fontSize = 11.sp, maxLines = 1, overflow = TextOverflow.Ellipsis,
            )
        }
        Icon(Icons.AutoMirrored.Rounded.KeyboardArrowRight, null, tint = r3.subtleText)
    }
    info?.let { upd ->
        UpdateDialog(
            info = upd,
            downloading = downloading,
            progress = progress,
            error = error,
            onUpdate = {
                error = null
                progress = null
                downloading = true
                task = Updater.downloadAndInstall(
                    ctx, upd,
                    onProgress = { progress = it },
                    onError = { downloading = false; error = it },
                )
            },
            onCancel = {
                task?.cancel()
                task = null
                downloading = false
                progress = null
                error = null
                info = null
            },
            onLater = { Updater.snooze(ctx); info = null },
            onDismiss = {
                if (!downloading) {
                    info = null
                    error = null
                    progress = null
                }
            },
        )
    }
}

@Composable
private fun SupportSection() {
    val r3 = LocalR3.current
    val ctx = LocalContext.current
    val clipboard = LocalClipboardManager.current
    var supporters by remember { mutableStateOf<List<Support.Supporter>?>(null) }
    LaunchedEffect(Unit) { supporters = Support.supporters() }
    Column(Modifier.fillMaxWidth().padding(top = 12.dp).glass(RoundedCornerShape(22.dp), 1.2f).padding(16.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(
                Modifier.size(36.dp).clip(CircleShape).background(r3.primary.copy(alpha = 0.18f)),
                contentAlignment = Alignment.Center,
            ) { Icon(Icons.Rounded.Favorite, null, tint = r3.primary, modifier = Modifier.size(20.dp)) }
            Column(Modifier.padding(horizontal = 12.dp)) {
                Text(stringResource(R.string.support_dev), color = r3.text, fontSize = 16.sp)
                Text(stringResource(R.string.support_subtitle), color = r3.subtleText, fontSize = 12.sp, modifier = Modifier.padding(top = 2.dp))
            }
        }
        Spacer(Modifier.height(12.dp))
        SupportChannelRow(label = "InstaPay", value = Support.INSTAPAY) {
            clipboard.setText(AnnotatedString(Support.INSTAPAY))
            Toast.makeText(ctx, ctx.getString(R.string.copied), Toast.LENGTH_SHORT).show()
        }
        Spacer(Modifier.height(8.dp))
        SupportChannelRow(label = "Vodafone Cash", value = Support.VODAFONE_CASH) {
            clipboard.setText(AnnotatedString(Support.VODAFONE_CASH))
            Toast.makeText(ctx, ctx.getString(R.string.copied), Toast.LENGTH_SHORT).show()
        }
        Spacer(Modifier.height(10.dp))
        Text(
            stringResource(R.string.support_note), color = r3.subtleText, fontSize = 11.sp,
        )
        Spacer(Modifier.height(8.dp))
        Text(
            stringResource(R.string.support_whatsapp), color = r3.primary, fontSize = 13.sp,
            modifier = Modifier.clickable { Support.openWhatsApp(ctx) },
        )
    }
    // Top Supporters: only entries approved by the developer appear here.
    Column(Modifier.fillMaxWidth().padding(top = 12.dp).glass(RoundedCornerShape(22.dp), 1.2f).padding(16.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(Icons.Rounded.Star, null, tint = r3.accent, modifier = Modifier.size(20.dp))
            Text(stringResource(R.string.top_supporters), color = r3.text, fontSize = 15.sp, modifier = Modifier.padding(start = 8.dp))
        }
        Spacer(Modifier.height(8.dp))
        val list = supporters
        if (list.isNullOrEmpty()) {
            Text(stringResource(R.string.supporters_empty), color = r3.subtleText, fontSize = 12.sp)
        } else {
            list.forEachIndexed { i, s ->
                Row(Modifier.fillMaxWidth().padding(vertical = 4.dp), verticalAlignment = Alignment.CenterVertically) {
                    Text("${i + 1}.", color = r3.subtleText, fontSize = 12.sp, modifier = Modifier.width(22.dp))
                    Text(s.name, color = r3.text, fontSize = 14.sp, modifier = Modifier.weight(1f), maxLines = 1, overflow = TextOverflow.Ellipsis)
                    if (s.amount.isNotBlank()) Text(s.amount, color = r3.accent, fontSize = 12.sp)
                }
            }
        }
    }
}

@Composable
private fun SupportChannelRow(label: String, value: String, onCopy: () -> Unit) {
    val r3 = LocalR3.current
    Row(
        Modifier.fillMaxWidth().clip(RoundedCornerShape(14.dp)).background(r3.text.copy(alpha = 0.05f)).padding(horizontal = 12.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(Modifier.weight(1f)) {
            Text(label, color = r3.subtleText, fontSize = 11.sp)
            Text(value, color = r3.text, fontSize = 15.sp)
        }
        Text(
            stringResource(R.string.support_copy), color = r3.primary, fontSize = 13.sp,
            modifier = Modifier.clickable(onClick = onCopy),
        )
    }
}
