package com.mohamedgamil.r3player.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.graphics.toArgb
import com.mohamedgamil.r3player.ui.theme.LocalR3

// 3R Player - Copyright (c) 2026 Mohamed Gamil. All Rights Reserved.

/** Vertical slider used by the 10-band equalizer. Value range = [min, max] dB. */
@Composable
fun VerticalGainSlider(
    value: Float, min: Float, max: Float, onChange: (Float) -> Unit,
    modifier: Modifier = Modifier, enabled: Boolean = true,
) {
    val r3 = LocalR3.current
    var heightPx by remember { mutableFloatStateOf(1f) }
    fun toValue(y: Float): Float {
        val f = 1f - (y / heightPx).coerceIn(0f, 1f)
        return min + (max - min) * f
    }
    Canvas(
        modifier
            .onSizeChanged { heightPx = it.height.toFloat().coerceAtLeast(1f) }
            .pointerInput(enabled) {
                if (enabled) detectTapGestures { onChange(toValue(it.y)) }
            }
            .pointerInput(enabled) {
                if (enabled) detectDragGestures { change, _ -> onChange(toValue(change.position.y)) }
            }
    ) {
        val cx = size.width / 2
        drawLine(r3.primary.copy(0.2f), Offset(cx, 0f), Offset(cx, size.height), 6f)
        val f = ((value - min) / (max - min)).coerceIn(0f, 1f)
        val y = size.height * (1f - f)
        val zeroY = size.height * (1f - (0f - min) / (max - min))
        drawLine(r3.primary, Offset(cx, zeroY), Offset(cx, y), 6f)
        drawCircle(if (enabled) r3.primary else Color.Gray, 13f, Offset(cx, y))
        drawCircle(Color.Black.copy(0.35f), 6f, Offset(cx, y))
    }
}

private fun hsvToColor(h: Float, s: Float, v: Float): Color = Color(android.graphics.Color.HSVToColor(floatArrayOf(h, s, v)))

private fun colorToHsv(c: Color): FloatArray {
    val hsv = FloatArray(3)
    android.graphics.Color.colorToHSV(c.toArgb(), hsv)
    return hsv
}

/** Simple HSV + hex color picker with quick swatches. */
@Composable
fun ColorPickerRow(label: String, color: Long, onChange: (Long) -> Unit) {
    val r3 = LocalR3.current
    var open by remember { mutableStateOf(false) }
    Column(Modifier.fillMaxWidth().padding(vertical = 4.dp).glass().padding(12.dp)) {
        Row(Modifier.fillMaxWidth().clickable { open = !open }, verticalAlignment = Alignment.CenterVertically) {
            Box(Modifier.size(30.dp).clip(CircleShape).background(Color(color)).border(1.dp, r3.text.copy(0.5f), CircleShape))
            Text(label, color = r3.text, fontSize = 15.sp, modifier = Modifier.padding(start = 12.dp).weight(1f))
            Text("#" + (color and 0xFFFFFF).toString(16).padStart(6, '0').uppercase(), color = r3.subtleText, fontSize = 12.sp)
        }
        if (open) {
            val hsv = remember(color) { colorToHsv(Color(color)) }
            var hex by remember(color) { mutableStateOf((color and 0xFFFFFF).toString(16).padStart(6, '0').uppercase()) }
            fun push(h: Float, s: Float, v: Float) = onChange(hsvToColor(h, s, v).toArgb().toLong() and 0xFFFFFFFFL)
            Slider(hsv[0], { push(it, hsv[1], hsv[2]) }, valueRange = 0f..360f,
                colors = SliderDefaults.colors(thumbColor = r3.primary, activeTrackColor = r3.primary))
            Slider(hsv[1], { push(hsv[0], it, hsv[2]) }, valueRange = 0f..1f,
                colors = SliderDefaults.colors(thumbColor = r3.primary, activeTrackColor = r3.primary))
            Slider(hsv[2], { push(hsv[0], hsv[1], it) }, valueRange = 0f..1f,
                colors = SliderDefaults.colors(thumbColor = r3.primary, activeTrackColor = r3.primary))
            OutlinedTextField(
                value = hex,
                onValueChange = { t ->
                    val clean = t.uppercase().filter { it in "0123456789ABCDEF" }.take(6)
                    hex = clean
                    if (clean.length == 6) onChange(0xFF000000L or clean.toLong(16))
                },
                label = { Text("HEX") }, singleLine = true, modifier = Modifier.fillMaxWidth(),
            )
            Row(Modifier.padding(top = 8.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                listOf(0xFFFFC83D, 0xFF9C7BFF, 0xFF29B6F6, 0xFFFF6FA5, 0xFF00E5FF, 0xFFFFFFFF, 0xFF000000, 0xFF0B0221).forEach { c ->
                    Box(Modifier.size(28.dp).clip(CircleShape).background(Color(c)).border(1.dp, r3.text.copy(0.4f), CircleShape).clickable { onChange(c) })
                }
            }
        }
    }
}
