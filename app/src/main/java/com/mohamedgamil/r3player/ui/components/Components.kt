package com.mohamedgamil.r3player.ui.components

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material3.Icon
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.withFrameNanos
import com.mohamedgamil.r3player.audio.AudioLevels
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.material.icons.rounded.Movie
import coil.request.videoFrameMillis
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.foundation.Canvas
import coil.compose.AsyncImage
import com.mohamedgamil.r3player.domain.LibraryOps
import com.mohamedgamil.r3player.domain.model.Song
import com.mohamedgamil.r3player.ui.theme.LocalR3
import kotlin.math.PI
import kotlin.math.sin

// 3R Player - Copyright (c) 2026 Mohamed Gamil. All Rights Reserved.

/**
 * The one place every card / panel in the app is drawn. The look follows the theme's surface style:
 * glass (translucent + hairline), flat (plain tinted fill), outline (line only), paper (soft raised card)
 * and bold (thick outline + hard offset shadow).
 */
@Composable
fun Modifier.glass(shape: Shape? = null, strength: Float = 1f): Modifier {
    val r3 = LocalR3.current
    val s = shape ?: r3.cardShape
    val cfg = r3.config
    val a = cfg.glassAlpha * strength
    val bw = cfg.borderWidthDp
    return when (cfg.surfaceStyle) {
        "flat" -> this.clip(s).background(r3.text.copy(alpha = 0.07f), s)
        "outline" -> this.clip(s).border(maxOf(bw, 1f).dp, r3.text.copy(alpha = 0.35f), s)
        "paper" -> this
            .shadow(if (cfg.isLight) 3.dp else 0.dp, s, ambientColor = Color(0x33000000), spotColor = Color(0x33000000))
            .clip(s)
            .background(if (cfg.isLight) Color.White.copy(alpha = 0.62f) else Color.White.copy(alpha = 0.07f), s)
            .border(1.dp, r3.text.copy(alpha = 0.10f), s)
        "frost" -> this
            .shadow(6.dp, s, ambientColor = Color(0x22000000), spotColor = Color(0x22000000))
            .clip(s)
            .background(Brush.verticalGradient(listOf(Color.White.copy(alpha = 0.62f), Color.White.copy(alpha = 0.36f))), s)
            .border(1.2.dp, Color.White.copy(alpha = 0.85f), s)
        "tinted" -> this
            .clip(s)
            .background(Brush.linearGradient(listOf(r3.primary.copy(alpha = 0.30f), r3.accent.copy(alpha = 0.06f))), s)
            .border(maxOf(bw, 1.2f).dp, r3.primary.copy(alpha = 0.85f), s)
        "bold" -> {
            val edge = if (cfg.isLight) r3.text else r3.primary
            this
                .drawBehind {
                    val o = 4.dp.toPx()
                    drawRoundRect(edge, Offset(o, o), size, androidx.compose.ui.geometry.CornerRadius(8.dp.toPx()))
                }
                .clip(s)
                .background(r3.background, s)
                .border(maxOf(bw, 1.5f).dp, edge, s)
        }
        else -> this
            .clip(s)
            .background(Brush.verticalGradient(listOf(r3.glassBase.copy(alpha = a * 1.5f), r3.glassBase.copy(alpha = a * 0.6f))), s)
            .then(
                if (bw > 0.05f)
                    Modifier.border(bw.dp, Brush.linearGradient(listOf(r3.text.copy(0.62f), r3.primary.copy(0.60f), r3.text.copy(0.28f))), s)
                else Modifier
            )
    }
}

@Composable
fun GoldButton(text: String, onClick: () -> Unit, modifier: Modifier = Modifier, enabled: Boolean = true) {
    val r3 = LocalR3.current
    val glassy = r3.config.surfaceStyle == "glass"
    val shape = if (glassy) RoundedCornerShape(50) else RoundedCornerShape(minOf(r3.config.cardRadiusDp, 14f).dp)
    Box(
        modifier
            .clip(shape)
            .background(
                when {
                    !enabled -> Brush.horizontalGradient(listOf(Color.Gray, Color.DarkGray))
                    glassy -> Brush.horizontalGradient(listOf(r3.primary, r3.secondary.copy(alpha = 0.9f), r3.primary))
                    else -> Brush.horizontalGradient(listOf(r3.primary, r3.primary))
                }, shape,
            )
            .then(if (r3.config.surfaceStyle == "bold") Modifier.border(2.dp, r3.text, shape) else Modifier)
            .clickable(enabled = enabled, onClick = onClick)
            .padding(horizontal = 22.dp, vertical = 12.dp),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text, color = if (r3.config.isLight) Color.White else Color.Black,
            fontSize = 15.sp, maxLines = 1, overflow = TextOverflow.Ellipsis,
        )
    }
}

@Composable
fun R3IconButton(
    icon: ImageVector, onClick: () -> Unit, modifier: Modifier = Modifier,
    tint: Color = LocalR3.current.text, size: Int = 44, filled: Boolean = false, description: String? = null,
) {
    val r3 = LocalR3.current
    val haptic = androidx.compose.ui.platform.LocalHapticFeedback.current
    val hapticsOn = com.mohamedgamil.r3player.ui.theme.LocalHaptics.current
    Box(
        modifier
            .size(size.dp)
            .clip(r3.buttonShape)
            .then(if (filled) Modifier.background(r3.primary.copy(alpha = 0.18f), r3.buttonShape)
                .border(1.5.dp, r3.primary, r3.buttonShape) else Modifier)
            .clickable {
                if (hapticsOn) haptic.performHapticFeedback(androidx.compose.ui.hapticfeedback.HapticFeedbackType.TextHandleMove)
                onClick()
            },
        contentAlignment = Alignment.Center,
    ) {
        Icon(icon, description, tint = if (filled) r3.primary else tint, modifier = Modifier.size(r3.iconSize))
    }
}

@Composable
fun ArtImage(uri: String?, modifier: Modifier = Modifier, shape: Shape = RoundedCornerShape(12.dp)) {
    val r3 = LocalR3.current
    Box(
        modifier
            .clip(shape)
            .background(Brush.linearGradient(listOf(r3.accent.copy(0.5f), r3.primary.copy(0.4f)))),
        contentAlignment = Alignment.Center,
    ) {
        Icon(Icons.Rounded.MusicNote, null, tint = r3.text.copy(alpha = 0.6f))
        if (uri != null) {
            AsyncImage(model = uri, contentDescription = null, contentScale = ContentScale.Crop, modifier = Modifier.fillMaxSize())
        }
    }
}

/** Video thumbnail (a real frame of the file) with a placeholder behind it while it loads. */
@Composable
fun VideoThumb(uri: String, modifier: Modifier = Modifier, shape: Shape = RoundedCornerShape(12.dp)) {
    val r3 = LocalR3.current
    val ctx = androidx.compose.ui.platform.LocalContext.current
    Box(
        modifier
            .clip(shape)
            .background(Brush.linearGradient(listOf(r3.accent.copy(0.45f), r3.primary.copy(0.35f)))),
        contentAlignment = Alignment.Center,
    ) {
        Icon(Icons.Rounded.Movie, null, tint = r3.text.copy(alpha = 0.5f))
        AsyncImage(
            model = coil.request.ImageRequest.Builder(ctx).data(uri).videoFrameMillis(1500L).crossfade(true).build(),
            contentDescription = null, contentScale = ContentScale.Crop, modifier = Modifier.fillMaxSize(),
        )
    }
}

/** Decorative animated bars. (A real spectrum would need RECORD_AUDIO, which this app never requests.) */
@Composable
fun AudioWave(playing: Boolean, color: Color, modifier: Modifier = Modifier, bars: Int = 5) {
    val t = rememberInfiniteTransition(label = "wave")
    val phase by t.animateFloat(
        0f, 1f, infiniteRepeatable(tween(900, easing = LinearEasing), RepeatMode.Restart), label = "p",
    )
    Canvas(modifier) {
        val w = size.width / (bars * 2 - 1)
        for (i in 0 until bars) {
            val f = if (playing) 0.25f + 0.75f * (0.5f + 0.5f * sin((phase + i * 0.23f) * 2 * PI).toFloat()) else 0.2f
            val h = size.height * f
            drawRect(color, Offset(i * 2 * w, (size.height - h) / 2f), Size(w, h))
        }
    }
}

/**
 * Bars drawn around the artwork (rounded square or circle, following [cornerDp]) that move with the real
 * loudness of the track. The art itself must be inset by [padDp] inside the same box.
 */
@Composable
fun AudioRing(
    playing: Boolean, color: Color, color2: Color, cornerDp: Float, padDp: Float,
    modifier: Modifier = Modifier, bars: Int = 72, style: String = "bars", intensity: Float = 1f,
) {
    if (style == "off") return
    val shown = remember { FloatArray(bars) }
    var tick by remember { mutableIntStateOf(0) }
    val isPlaying by rememberUpdatedState(playing)
    val intensityState by rememberUpdatedState(intensity)
    LaunchedEffect(Unit) {
        while (true) {
            withFrameNanos { }
            val live = AudioLevels.isLive()
            val t = System.nanoTime() / 1e9
            for (i in 0 until bars) {
                val j = if (i < bars / 2) i else bars - 1 - i      // mirror so both sides move together
                val raw = when {
                    !isPlaying -> 0f
                    live -> AudioLevels.sample(j * AudioLevels.HISTORY / (bars / 2))
                    else -> 0.25f + 0.2f * sin(t * 3 + j * 0.4).toFloat()   // formats we can't meter
                }
                val target = if (isPlaying) (raw * intensityState).coerceIn(0f, 1f) else 0f
                val cur = shown[i]
                shown[i] = cur + (target - cur) * (if (target > cur) 0.55f else 0.12f)
            }
            tick++
        }
    }
    Canvas(modifier) {
        tick.let { }   // re-draw every frame
        val pad = padDp.dp.toPx()
        val w = size.width - 2 * pad
        val h = size.height - 2 * pad
        if (w <= 0f || h <= 0f) return@Canvas
        val r = cornerDp.dp.toPx().coerceAtMost(minOf(w, h) / 2f)
        val gap = 4.dp.toPx()
        val maxLen = (pad - gap - 1.dp.toPx()).coerceAtLeast(2.dp.toPx())
        val minLen = 2.dp.toPx()
        val path = androidx.compose.ui.graphics.Path().apply {
            addRoundRect(androidx.compose.ui.geometry.RoundRect(pad, pad, pad + w, pad + h, r, r))
        }
        val pm = androidx.compose.ui.graphics.PathMeasure().apply { setPath(path, true) }
        val total = pm.length
        val stroke = (total / bars * 0.55f).coerceIn(2.dp.toPx(), 6.dp.toPx())
        val outline = androidx.compose.ui.graphics.Path()
        for (i in 0 until bars) {
            val d = total * i / bars
            val p = pm.getPosition(d)
            val tg = pm.getTangent(d)
            val nx = tg.y
            val ny = -tg.x                                   // outward normal (path is clockwise)
            val lv = shown[i].coerceIn(0f, 1f)
            val len = minLen + (maxLen - minLen) * lv
            val a = Offset(p.x + nx * gap, p.y + ny * gap)
            val b = Offset(p.x + nx * (gap + len), p.y + ny * (gap + len))
            when (style) {
                "dots" -> drawCircle(
                    Brush.linearGradient(listOf(color, color2), a, b), radius = stroke * (0.55f + 0.7f * lv), center = b,
                    alpha = 0.5f + 0.5f * lv,
                )
                "line" -> if (i == 0) outline.moveTo(b.x, b.y) else outline.lineTo(b.x, b.y)
                else -> drawLine(
                    Brush.linearGradient(listOf(color, color2), a, b), a, b, stroke, StrokeCap.Round,
                    alpha = 0.45f + 0.55f * lv,
                )
            }
        }
        if (style == "line") {
            outline.close()
            drawPath(outline, color.copy(alpha = 0.25f), style = Stroke(stroke * 3.2f))   // soft glow
            drawPath(outline, Brush.sweepGradient(listOf(color, color2, color)), style = Stroke(stroke * 0.7f, cap = StrokeCap.Round))
        }
    }
}

/** Seek bar with 3 looks: line, thick, wave. Reports the final value on release. */
@Composable
fun R3Progress(
    fraction: Float, onSeek: (Float) -> Unit, modifier: Modifier = Modifier, style: String = "line",
) {
    val r3 = LocalR3.current
    var dragging by remember { mutableStateOf(false) }
    var dragFraction by remember { mutableFloatStateOf(0f) }
    var widthPx by remember { mutableFloatStateOf(1f) }
    val shown = if (dragging) dragFraction else fraction.coerceIn(0f, 1f)
    val heightDp = if (style == "thick") 28.dp else 24.dp
    Canvas(
        modifier
            .fillMaxWidth()
            .height(heightDp)
            .onSizeChanged { widthPx = it.width.toFloat().coerceAtLeast(1f) }
            .pointerInput(Unit) {
                detectTapGestures { o -> onSeek((o.x / widthPx).coerceIn(0f, 1f)) }
            }
            .pointerInput(Unit) {
                detectDragGestures(
                    onDragStart = { o -> dragging = true; dragFraction = (o.x / widthPx).coerceIn(0f, 1f) },
                    onDragEnd = { dragging = false; onSeek(dragFraction) },
                    onDragCancel = { dragging = false },
                ) { change, _ -> dragFraction = (change.position.x / widthPx).coerceIn(0f, 1f) }
            }
    ) {
        val cy = size.height / 2
        val x = size.width * shown
        when (style) {
            "wave" -> {
                val path = Path()
                var px = 0f
                path.moveTo(0f, cy)
                while (px <= x) {
                    path.lineTo(px, cy + 5f * sin(px / 14f))
                    px += 3f
                }
                drawPath(path, r3.primary, style = Stroke(5f, cap = StrokeCap.Round))
                drawLine(r3.primary.copy(0.25f), Offset(x, cy), Offset(size.width, cy), 4f, StrokeCap.Round)
                drawCircle(r3.primary, 9f, Offset(x, cy))
            }
            "thick" -> {
                val h = 14f
                drawRoundRect(r3.primary.copy(0.2f), Offset(0f, cy - h / 2), Size(size.width, h), androidx.compose.ui.geometry.CornerRadius(h / 2))
                drawRoundRect(
                    Brush.horizontalGradient(listOf(r3.secondary, r3.primary)), Offset(0f, cy - h / 2), Size(x, h),
                    androidx.compose.ui.geometry.CornerRadius(h / 2),
                )
            }
            else -> {
                drawLine(r3.primary.copy(0.25f), Offset(0f, cy), Offset(size.width, cy), 5f, StrokeCap.Round)
                drawLine(r3.primary, Offset(0f, cy), Offset(x, cy), 5f, StrokeCap.Round)
                drawCircle(r3.primary, 10f, Offset(x, cy))
            }
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun SongRow(
    song: Song,
    isCurrent: Boolean,
    selected: Boolean,
    onClick: () -> Unit,
    onLongClick: () -> Unit,
    onMore: () -> Unit,
) {
    val r3 = LocalR3.current
    Row(
        Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .background(if (selected) r3.primary.copy(alpha = 0.18f) else Color.Transparent)
            .combinedClickable(onClick = onClick, onLongClick = onLongClick)
            .padding(horizontal = 8.dp, vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box {
            ArtImage(song.artUri, Modifier.size(52.dp))
            if (selected) {
                Box(Modifier.size(52.dp).clip(RoundedCornerShape(12.dp)).background(Color.Black.copy(0.5f)), contentAlignment = Alignment.Center) {
                    Icon(Icons.Rounded.Check, null, tint = r3.primary)
                }
            }
        }
        Column(Modifier.weight(1f).padding(horizontal = 12.dp)) {
            Text(song.title, color = if (isCurrent) r3.primary else r3.text, fontSize = 15.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
            Text(song.artist, color = r3.subtleText, fontSize = 12.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
        Text(LibraryOps.formatDuration(song.durationMs), color = r3.subtleText, fontSize = 12.sp)
        R3IconButton(Icons.Rounded.MoreVert, onMore, size = 36, tint = r3.subtleText)
    }
}

@Composable
fun R3Chip(text: String, selected: Boolean, onClick: () -> Unit) {
    val r3 = LocalR3.current
    val shape = RoundedCornerShape(50)
    Box(
        Modifier
            .clip(shape)
            .then(
                if (selected) Modifier.background(Brush.horizontalGradient(listOf(r3.primary, r3.secondary)), shape)
                else Modifier.glass(shape, 0.8f)
            )
            .clickable(onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 8.dp),
    ) {
        Text(
            text, fontSize = 14.sp,
            color = if (selected) (if (r3.config.isLight) Color.White else Color.Black) else r3.text,
        )
    }
}

@Composable
fun EmptyState(text: String, action: (@Composable () -> Unit)? = null) {
    val r3 = LocalR3.current
    Column(
        Modifier.fillMaxSize().padding(32.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        Icon(Icons.Rounded.MusicNote, null, tint = r3.primary.copy(0.6f), modifier = Modifier.size(56.dp))
        Spacer(Modifier.height(12.dp))
        Text(text, color = r3.subtleText, fontSize = 15.sp)
        if (action != null) { Spacer(Modifier.height(16.dp)); action() }
    }
}

// ---------- Settings rows ----------

@Composable
fun SettingsGroupTitle(text: String) {
    Text(
        text, color = LocalR3.current.primary, fontSize = 13.sp,
        modifier = Modifier.padding(start = 6.dp, top = 14.dp, bottom = 6.dp),
    )
}

@Composable
fun SwitchRow(title: String, subtitle: String? = null, checked: Boolean, onChange: (Boolean) -> Unit) {
    val r3 = LocalR3.current
    Row(
        Modifier.fillMaxWidth().padding(vertical = 4.dp).glass().clickable { onChange(!checked) }.padding(horizontal = 16.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(Modifier.weight(1f)) {
            Text(title, color = r3.text, fontSize = 15.sp)
            if (subtitle != null) Text(subtitle, color = r3.subtleText, fontSize = 12.sp)
        }
        Switch(
            checked, onChange,
            colors = SwitchDefaults.colors(checkedTrackColor = r3.primary, checkedThumbColor = Color.Black),
        )
    }
}

@Composable
fun SliderRow(
    title: String, valueText: String, value: Float, range: ClosedFloatingPointRange<Float>,
    onChange: (Float) -> Unit, steps: Int = 0, subtitle: String? = null,
) {
    val r3 = LocalR3.current
    var local by remember(value) { mutableFloatStateOf(value) }
    Column(Modifier.fillMaxWidth().padding(vertical = 4.dp).glass().padding(horizontal = 16.dp, vertical = 10.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(title, color = r3.text, fontSize = 15.sp, modifier = Modifier.weight(1f))
            Text(valueText, color = r3.primary, fontSize = 13.sp)
        }
        if (subtitle != null) Text(subtitle, color = r3.subtleText, fontSize = 12.sp)
        Slider(
            value = local, onValueChange = { local = it }, onValueChangeFinished = { onChange(local) },
            valueRange = range, steps = steps,
            colors = SliderDefaults.colors(thumbColor = r3.primary, activeTrackColor = r3.primary, inactiveTrackColor = r3.primary.copy(0.25f)),
        )
    }
}

@OptIn(androidx.compose.foundation.layout.ExperimentalLayoutApi::class)
@Composable
fun ChoiceRow(title: String, options: List<Pair<String, String>>, selected: String, onSelect: (String) -> Unit) {
    val r3 = LocalR3.current
    Column(Modifier.fillMaxWidth().padding(vertical = 4.dp).glass().padding(horizontal = 16.dp, vertical = 10.dp)) {
        Text(title, color = r3.text, fontSize = 15.sp)
        Spacer(Modifier.height(8.dp))
        androidx.compose.foundation.layout.FlowRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            options.forEach { (value, label) -> R3Chip(label, value == selected) { onSelect(value) } }
        }
    }
}

@Composable
fun ActionRow(title: String, subtitle: String? = null, onClick: () -> Unit) {
    val r3 = LocalR3.current
    Row(
        Modifier.fillMaxWidth().padding(vertical = 4.dp).glass().clickable(onClick = onClick).padding(horizontal = 16.dp, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(Modifier.weight(1f)) {
            Text(title, color = r3.text, fontSize = 15.sp)
            if (subtitle != null) Text(subtitle, color = r3.subtleText, fontSize = 12.sp)
        }
    }
}

@Composable
fun InfoRow(label: String, value: String) {
    val r3 = LocalR3.current
    Row(Modifier.fillMaxWidth().padding(vertical = 4.dp)) {
        Text(label, color = r3.subtleText, fontSize = 13.sp, modifier = Modifier.width(96.dp))
        Text(value, color = r3.text, fontSize = 13.sp, modifier = Modifier.weight(1f))
    }
}
