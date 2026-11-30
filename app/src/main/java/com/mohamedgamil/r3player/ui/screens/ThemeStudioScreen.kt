package com.mohamedgamil.r3player.ui.screens

import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.Upload
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavHostController
import com.mohamedgamil.r3player.R
import com.mohamedgamil.r3player.domain.model.ThemeConfig
import com.mohamedgamil.r3player.ui.components.ActionRow
import com.mohamedgamil.r3player.ui.components.ChoiceRow
import com.mohamedgamil.r3player.ui.components.ColorPickerRow
import com.mohamedgamil.r3player.ui.components.GoldButton
import com.mohamedgamil.r3player.ui.components.R3IconButton
import com.mohamedgamil.r3player.ui.components.SettingsGroupTitle
import com.mohamedgamil.r3player.ui.components.SliderRow
import com.mohamedgamil.r3player.ui.components.SwitchRow
import com.mohamedgamil.r3player.ui.components.glass
import com.mohamedgamil.r3player.ui.theme.LocalR3
import com.mohamedgamil.r3player.ui.viewmodel.SettingsViewModel
import com.mohamedgamil.r3player.ui.viewmodel.ThemeViewModel
import kotlinx.coroutines.launch

// 3R Player - Copyright (c) 2026 Mohamed Gamil. All Rights Reserved.

@Composable
fun ThemeStudioScreen(nav: NavHostController) {
    val vm: ThemeViewModel = hiltViewModel()
    val ctx = LocalContext.current
    val scope = rememberCoroutineScope()
    val r3 = LocalR3.current
    val themes by vm.themes.collectAsStateWithLifecycle()
    val activeId by vm.activeId.collectAsStateWithLifecycle()
    var editing by remember { mutableStateOf<ThemeConfig?>(null) }

    val export = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("application/json")) { uri ->
        if (uri != null) scope.launch { Toast.makeText(ctx, if (vm.export(uri)) R.string.done else R.string.failed, Toast.LENGTH_SHORT).show() }
    }
    val import = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) scope.launch {
            val n = vm.import(uri)
            Toast.makeText(ctx, if (n > 0) ctx.getString(R.string.imported_n, n) else ctx.getString(R.string.failed), Toast.LENGTH_SHORT).show()
        }
    }

    // Live preview must never outlive the editor.
    DisposableEffect(Unit) { onDispose { vm.preview.value = null } }

    val e = editing
    if (e != null) {
        ThemeEditor(
            initial = e, vm = vm,
            onClose = { vm.preview.value = null; editing = null },
        )
        return
    }

    ScreenScaffold(
        stringResource(R.string.theme_studio), { nav.popBackStack() },
        actions = {
            R3IconButton(Icons.Rounded.Upload, { export.launch("3r_themes.json") }, description = stringResource(R.string.export_themes))
            R3IconButton(Icons.Rounded.Download, { import.launch(arrayOf("application/json", "text/plain", "*/*")) }, description = stringResource(R.string.import_themes))
        },
    ) {
        Column(Modifier.verticalScroll(rememberScrollState()).padding(16.dp)) {
            AppLookCard()
            SettingsGroupTitle(stringResource(R.string.themes_title))
            val rows = (themes + null).chunked(3)
            rows.forEach { row ->
                Row(Modifier.fillMaxWidth().padding(bottom = 12.dp), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    row.forEach { t ->
                        Box(Modifier.weight(1f)) {
                            if (t == null) NewThemeTile { editing = vm.newDraftFrom(vm.themes.value.first { it.id == activeId }) .let { d -> d.copy(id = "custom_" + java.util.UUID.randomUUID().toString().take(8), name = ctx.getString(R.string.new_theme), builtIn = false) } }
                            else ThemeTile(t, t.id == activeId, onApply = { vm.setActive(t.id) }, onEdit = { editing = vm.newDraftFrom(t) })
                        }
                    }
                    repeat(3 - row.size) { Box(Modifier.weight(1f)) }
                }
            }
            Text(stringResource(R.string.theme_hint), color = r3.subtleText, fontSize = 12.sp)
        }
    }
}

private val ACCENT_CHOICES = listOf(
    0xFF3B82F6L, 0xFF22C55EL, 0xFFEF4444L, 0xFFF59E0BL, 0xFFA855F7L, 0xFF38BDF8L, 0xFFEC4899L, 0xFFFFC83DL,
)

/** Quick personalisation that sits on top of any theme: accent colour and a photo behind the whole app. */
@Composable
private fun AppLookCard() {
    val svm: SettingsViewModel = hiltViewModel()
    val st by svm.settings.collectAsStateWithLifecycle()
    val r3 = LocalR3.current
    val ctx = LocalContext.current
    val picker = rememberLauncherForActivityResult(ActivityResultContracts.GetContent()) { uri ->
        if (uri != null) svm.setBackgroundImage(uri) { ok ->
            if (!ok) Toast.makeText(ctx, R.string.failed, Toast.LENGTH_SHORT).show()
        }
    }
    SettingsGroupTitle(stringResource(R.string.app_look))
    Column(Modifier.fillMaxWidth().padding(bottom = 12.dp).glass().padding(14.dp)) {
        Text(stringResource(R.string.accent_override), color = r3.text, fontSize = 15.sp)
        LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.padding(vertical = 10.dp)) {
            item {
                Box(
                    Modifier.size(38.dp).clip(CircleShape)
                        .background(Brush.linearGradient(listOf(r3.primary, r3.accent)))
                        .border(if (st.accentOverride == 0L) 3.dp else 1.dp, r3.text.copy(if (st.accentOverride == 0L) 0.9f else 0.3f), CircleShape)
                        .clickable { svm.update { it.copy(accentOverride = 0L) } },
                    contentAlignment = Alignment.Center,
                ) { if (st.accentOverride == 0L) androidx.compose.material3.Icon(Icons.Rounded.Check, stringResource(R.string.accent_default), tint = Color.White, modifier = Modifier.size(20.dp)) }
            }
            items(ACCENT_CHOICES) { c ->
                val sel = st.accentOverride == c
                Box(
                    Modifier.size(38.dp).clip(CircleShape).background(Color(c))
                        .border(if (sel) 3.dp else 1.dp, r3.text.copy(if (sel) 0.9f else 0.3f), CircleShape)
                        .clickable { svm.update { it.copy(accentOverride = c) } },
                    contentAlignment = Alignment.Center,
                ) { if (sel) androidx.compose.material3.Icon(Icons.Rounded.Check, null, tint = Color.White, modifier = Modifier.size(20.dp)) }
            }
        }
        ActionRow(stringResource(R.string.choose_bg_photo), stringResource(R.string.bg_photo_sub)) { picker.launch("image/*") }
        if (st.bgImagePath.isNotBlank()) {
            ActionRow(stringResource(R.string.remove_bg_photo)) { svm.clearBackgroundImage() }
            SliderRow(stringResource(R.string.bg_photo_blur), "${st.bgBlur} dp", st.bgBlur.toFloat(), 0f..25f, { svm.update { s -> s.copy(bgBlur = it.toInt()) } })
            if (android.os.Build.VERSION.SDK_INT < 31) {
                Text(stringResource(R.string.bg_blur_note), color = r3.subtleText, fontSize = 11.sp, modifier = Modifier.padding(horizontal = 4.dp))
            }
            SliderRow(stringResource(R.string.bg_photo_dim), "%.0f%%".format(st.bgDim * 100), st.bgDim, 0f..0.85f, { svm.update { s -> s.copy(bgDim = (it * 20).toInt() / 20f) } })
        }
    }
}

@Composable
private fun ThemeTile(t: ThemeConfig, active: Boolean, onApply: () -> Unit, onEdit: () -> Unit) {
    val r3 = LocalR3.current
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Box(
            Modifier.fillMaxWidth().height(110.dp).clip(RoundedCornerShape(16.dp))
                .background(Brush.linearGradient(listOf(Color(t.background), Color(t.primary).copy(0.55f), Color(t.accent).copy(0.6f))))
                .border(if (active) 2.dp else 1.dp, if (active) r3.primary else r3.text.copy(0.2f), RoundedCornerShape(16.dp))
                .clickable(onClick = onApply),
            contentAlignment = Alignment.BottomEnd,
        ) {
            if (active) Box(Modifier.padding(6.dp).size(22.dp).clip(RoundedCornerShape(11.dp)).background(r3.primary), contentAlignment = Alignment.Center) {
                androidx.compose.material3.Icon(Icons.Rounded.Check, null, tint = Color.Black, modifier = Modifier.size(16.dp))
            }
        }
        Text(com.mohamedgamil.r3player.ui.components.themeLabel(t), color = r3.text, fontSize = 12.sp, maxLines = 1, modifier = Modifier.padding(top = 4.dp))
        Text(stringResource(R.string.edit), color = r3.primary, fontSize = 11.sp, modifier = Modifier.clickable(onClick = onEdit).padding(2.dp))
    }
}

@Composable
private fun NewThemeTile(onClick: () -> Unit) {
    val r3 = LocalR3.current
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Box(Modifier.fillMaxWidth().height(110.dp).glass(RoundedCornerShape(16.dp)).clickable(onClick = onClick), contentAlignment = Alignment.Center) {
            androidx.compose.material3.Icon(Icons.Rounded.Add, null, tint = r3.primary, modifier = Modifier.size(36.dp))
        }
        Text(stringResource(R.string.create_theme), color = r3.text, fontSize = 12.sp, modifier = Modifier.padding(top = 4.dp))
    }
}

@Composable
private fun ThemeEditor(initial: ThemeConfig, vm: ThemeViewModel, onClose: () -> Unit) {
    val r3 = LocalR3.current
    var t by remember { mutableStateOf(initial) }
    val isNew = remember { vm.themes.value.none { it.id == initial.id } }

    fun change(n: ThemeConfig) { t = n; vm.preview.value = n }   // live preview applies to the whole app instantly
    androidx.compose.runtime.LaunchedEffect(Unit) { vm.preview.value = initial }

    ScreenScaffold(stringResource(R.string.theme_editor), onClose) {
        Column(Modifier.verticalScroll(rememberScrollState()).padding(horizontal = 16.dp)) {
            OutlinedTextField(t.name, { change(t.copy(name = it)) }, singleLine = true, label = { Text(stringResource(R.string.theme_name)) }, modifier = Modifier.fillMaxWidth())

            // Mini live preview card (the rest of the app is also previewing live behind it)
            Row(Modifier.fillMaxWidth().padding(vertical = 10.dp).glass().padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
                Box(Modifier.size(48.dp).clip(r3.buttonShape).background(r3.primary), contentAlignment = Alignment.Center) {
                    androidx.compose.material3.Icon(Icons.Rounded.Check, null, tint = Color.Black, modifier = Modifier.size(r3.iconSize))
                }
                Column(Modifier.padding(start = 12.dp)) {
                    Text(stringResource(R.string.preview_title), color = r3.text, fontSize = 16.sp)
                    Text(stringResource(R.string.preview_sub), color = r3.accent, fontSize = 12.sp)
                }
            }

            SettingsGroupTitle(stringResource(R.string.colors))
            ColorPickerRow(stringResource(R.string.primary_color), t.primary) { change(t.copy(primary = it)) }
            ColorPickerRow(stringResource(R.string.secondary_color), t.secondary) { change(t.copy(secondary = it)) }
            ColorPickerRow(stringResource(R.string.background_color), t.background) { change(t.copy(background = it)) }
            ColorPickerRow(stringResource(R.string.text_color), t.text) { change(t.copy(text = it)) }
            ColorPickerRow(stringResource(R.string.accent_color), t.accent) { change(t.copy(accent = it)) }
            ColorPickerRow(stringResource(R.string.capsule_color), t.capsuleColor) { change(t.copy(capsuleColor = it)) }
            SwitchRow(stringResource(R.string.light_theme), null, t.isLight) { change(t.copy(isLight = it)) }
            SwitchRow(stringResource(R.string.dynamic_color), stringResource(R.string.dynamic_color_sub), t.dynamic) { change(t.copy(dynamic = it)) }

            SettingsGroupTitle(stringResource(R.string.shape_and_glass))
            SliderRow(stringResource(R.string.glass_transparency), "%.0f%%".format(t.glassAlpha * 100), t.glassAlpha, 0.02f..0.5f, { change(t.copy(glassAlpha = it)) })
            SliderRow(stringResource(R.string.blur_intensity), "${t.blurDp.toInt()} dp", t.blurDp, 0f..60f, { change(t.copy(blurDp = it)) })
            SliderRow(stringResource(R.string.card_radius), "${t.cardRadiusDp.toInt()} dp", t.cardRadiusDp, 0f..40f, { change(t.copy(cardRadiusDp = it)) })
            SliderRow(stringResource(R.string.icon_size), "${t.iconSizeDp.toInt()} dp", t.iconSizeDp, 16f..36f, { change(t.copy(iconSizeDp = it)) })
            SliderRow(stringResource(R.string.animation_speed), "%.1fx".format(t.animSpeed), t.animSpeed, 0.25f..3f, { change(t.copy(animSpeed = it)) })
            SliderRow(stringResource(R.string.border_width), "%.1f dp".format(t.borderWidthDp), t.borderWidthDp, 0f..3f, { change(t.copy(borderWidthDp = (it * 10).toInt() / 10f)) })
            ChoiceRow(
                stringResource(R.string.surface_style),
                listOf(
                    "glass" to stringResource(R.string.surf_glass), "flat" to stringResource(R.string.surf_flat),
                    "outline" to stringResource(R.string.surf_outline), "paper" to stringResource(R.string.surf_paper),
                    "bold" to stringResource(R.string.surf_bold), "frost" to stringResource(R.string.surf_frost),
                    "tinted" to stringResource(R.string.surf_tinted),
                ),
                t.surfaceStyle,
            ) { change(t.copy(surfaceStyle = it)) }
            SettingsGroupTitle(stringResource(R.string.background_style))
            ChoiceRow(
                stringResource(R.string.background_style),
                listOf(
                    "glow" to stringResource(R.string.bg_glow), "aurora" to stringResource(R.string.bg_aurora),
                    "gradient" to stringResource(R.string.bg_gradient), "solid" to stringResource(R.string.bg_solid),
                    "bubbles" to stringResource(R.string.bg_bubbles), "dots" to stringResource(R.string.bg_dots), "grid" to stringResource(R.string.bg_grid), "stripes" to stringResource(R.string.bg_stripes),
                ),
                t.backgroundStyle,
            ) { change(t.copy(backgroundStyle = it)) }
            SliderRow(stringResource(R.string.glow_strength), "%.0f%%".format(t.glowStrength * 100), t.glowStrength, 0f..2f, { change(t.copy(glowStrength = (it * 10).toInt() / 10f)) })
            SettingsGroupTitle(stringResource(R.string.buttons_and_font))
            ChoiceRow(
                stringResource(R.string.button_shape),
                listOf("circle" to stringResource(R.string.shape_circle), "rounded" to stringResource(R.string.shape_rounded), "square" to stringResource(R.string.shape_square)),
                t.buttonShape,
            ) { change(t.copy(buttonShape = it)) }
            ChoiceRow(
                stringResource(R.string.font),
                listOf(
                    "default" to stringResource(R.string.font_default), "cairo" to "Cairo", "sans" to stringResource(R.string.font_sans),
                    "serif" to stringResource(R.string.font_serif), "mono" to stringResource(R.string.font_mono), "cursive" to stringResource(R.string.font_cursive),
                ),
                t.font,
            ) { change(t.copy(font = it)) }

            SettingsGroupTitle(stringResource(R.string.player_section))
            ChoiceRow(
                stringResource(R.string.player_layout),
                listOf("classic" to stringResource(R.string.layout_classic), "compact" to stringResource(R.string.layout_compact)), t.playerLayout,
            ) { change(t.copy(playerLayout = it)) }
            ChoiceRow(
                stringResource(R.string.progress_bar),
                listOf("line" to stringResource(R.string.progress_line), "thick" to stringResource(R.string.progress_thick), "wave" to stringResource(R.string.progress_wave)),
                t.progressStyle,
            ) { change(t.copy(progressStyle = it)) }
            SwitchRow(stringResource(R.string.album_art_background), null, t.albumArtBackground) { change(t.copy(albumArtBackground = it)) }

            Row(Modifier.fillMaxWidth().padding(vertical = 16.dp), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                GoldButton(stringResource(R.string.reset), { change(initial) }, Modifier.weight(1f))
                GoldButton(stringResource(R.string.save_apply), { vm.save(t, activate = true); onClose() }, Modifier.weight(1f))
            }
            if (!isNew) GoldButton(stringResource(R.string.delete), { vm.delete(t.id); onClose() }, Modifier.fillMaxWidth().padding(bottom = 24.dp))
        }
    }
}
