package com.mohamedgamil.r3player.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavHostController
import com.mohamedgamil.r3player.R
import com.mohamedgamil.r3player.audio.EqMath
import com.mohamedgamil.r3player.audio.EqPresets
import com.mohamedgamil.r3player.ui.components.GoldButton
import com.mohamedgamil.r3player.ui.components.R3Chip
import com.mohamedgamil.r3player.ui.components.SettingsGroupTitle
import com.mohamedgamil.r3player.ui.components.SliderRow
import com.mohamedgamil.r3player.ui.components.SwitchRow
import com.mohamedgamil.r3player.ui.components.VerticalGainSlider
import com.mohamedgamil.r3player.ui.components.glass
import com.mohamedgamil.r3player.ui.theme.LocalR3
import com.mohamedgamil.r3player.ui.viewmodel.EqualizerViewModel
import kotlin.math.roundToInt

// 3R Player - Copyright (c) 2026 Mohamed Gamil. All Rights Reserved.

@Composable
fun EqualizerScreen(nav: NavHostController) {
    val vm: EqualizerViewModel = hiltViewModel()
    val r3 = LocalR3.current
    val s by vm.settings.collectAsStateWithLifecycle()
    val caps by vm.caps.collectAsStateWithLifecycle()
    val custom by vm.customPresets.collectAsStateWithLifecycle()
    var saving by remember { mutableStateOf(false) }
    var name by remember { mutableStateOf("") }
    val gains = s.eqGains

    ScreenScaffold(
        stringResource(R.string.equalizer_pro), null,
        actions = {
            Switch(
                s.eqEnabled, { vm.setEnabled(it) },
                colors = SwitchDefaults.colors(checkedTrackColor = r3.primary, checkedThumbColor = Color.Black),
                modifier = Modifier.padding(end = 8.dp),
            )
        },
    ) {
        Column(Modifier.verticalScroll(rememberScrollState()).padding(horizontal = 16.dp)) {
            if (!caps.available) {
                Text(stringResource(R.string.eq_unavailable), color = r3.subtleText, fontSize = 13.sp, modifier = Modifier.padding(bottom = 8.dp))
            } else {
                Text(stringResource(R.string.eq_device_bands, caps.deviceBands), color = r3.subtleText, fontSize = 12.sp, modifier = Modifier.padding(bottom = 8.dp))
            }
            // 10-band faders
            Row(Modifier.fillMaxWidth().height(220.dp).glass().padding(horizontal = 6.dp, vertical = 12.dp), horizontalArrangement = Arrangement.SpaceEvenly) {
                EqMath.UI_FREQS.forEachIndexed { i, f ->
                    Column(Modifier.weight(1f), horizontalAlignment = Alignment.CenterHorizontally) {
                        Text("%+.0f".format(gains[i]), color = r3.primary, fontSize = 10.sp)
                        VerticalGainSlider(
                            gains[i], EqMath.MIN_DB, EqMath.MAX_DB, { vm.setBand(i, (it * 2).roundToInt() / 2f) },
                            Modifier.weight(1f).fillMaxWidth(), enabled = s.eqEnabled,
                        )
                        Text(if (f >= 1000) "${(f / 1000).let { if (it % 1f == 0f) it.toInt().toString() else it.toString() }}k" else f.toInt().toString(), color = r3.subtleText, fontSize = 10.sp)
                    }
                }
            }

            SettingsGroupTitle(stringResource(R.string.presets))
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(EqPresets.builtIn.keys.toList()) { n -> R3Chip(com.mohamedgamil.r3player.ui.components.eqPresetLabel(n), s.eqPreset == n) { vm.applyPreset(n, EqPresets.builtIn.getValue(n)) } }
                items(custom) { p ->
                    R3Chip("★ " + p.name, s.eqPreset == p.name) {
                        vm.applyPreset(p.name, p.gainsCsv.split(',').mapNotNull { it.toFloatOrNull() })
                    }
                }
            }
            Row(Modifier.padding(top = 8.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                GoldButton(stringResource(R.string.save_preset), { saving = true }, Modifier.weight(1f))
                if (custom.any { it.name == s.eqPreset }) GoldButton(stringResource(R.string.delete), { vm.deletePreset(s.eqPreset) }, Modifier.weight(1f))
            }

            SettingsGroupTitle(stringResource(R.string.effects))
            SliderRow(
                stringResource(R.string.bass_boost), "${s.bassStrength / 10}%", s.bassStrength.toFloat(), 0f..1000f, { vm.setBass(it.roundToInt()) },
                subtitle = if (caps.available && !caps.bassSupported) stringResource(R.string.not_supported) else null,
            )
            SliderRow(
                stringResource(R.string.virtualizer), "${s.virtStrength / 10}%", s.virtStrength.toFloat(), 0f..1000f, { vm.setVirtualizer(it.roundToInt()) },
                subtitle = if (caps.available && !caps.virtSupported) stringResource(R.string.not_supported) else null,
            )
            SliderRow(
                stringResource(R.string.loudness), "+${s.loudnessMb / 100f} dB", s.loudnessMb.toFloat(), 0f..1500f, { vm.setLoudness(it.roundToInt()) },
                subtitle = if (caps.available && !caps.loudSupported) stringResource(R.string.not_supported) else null,
            )
            val reverbNames = listOf(
                R.string.rv_off, R.string.rv_small_room, R.string.rv_medium_room, R.string.rv_large_room,
                R.string.rv_medium_hall, R.string.rv_large_hall, R.string.rv_plate,
            ).map { stringResource(it) }
            com.mohamedgamil.r3player.ui.components.ChoiceRow(
                stringResource(R.string.reverb),
                reverbNames.mapIndexed { i, n -> i.toString() to n }, s.reverbPreset.toString(),
            ) { vm.setReverb(it.toInt()) }

            GoldButton(stringResource(R.string.reset), { vm.reset() }, Modifier.fillMaxWidth().padding(vertical = 16.dp))
        }
    }

    if (saving) AlertDialog(
        onDismissRequest = { saving = false }, containerColor = r3.background,
        title = { Text(stringResource(R.string.save_preset), color = r3.text) },
        text = { OutlinedTextField(name, { name = it }, singleLine = true, label = { Text(stringResource(R.string.preset_name)) }) },
        confirmButton = { TextButton({ if (name.isNotBlank()) { vm.savePreset(name); name = ""; saving = false } }) { Text(stringResource(R.string.save)) } },
        dismissButton = { TextButton({ saving = false }) { Text(stringResource(R.string.cancel)) } },
    )
}
