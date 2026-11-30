package com.mohamedgamil.r3player.ui.theme

import android.os.Build
import androidx.compose.animation.core.FiniteAnimationSpec
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.remember
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import com.mohamedgamil.r3player.R
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import kotlin.math.PI
import com.mohamedgamil.r3player.domain.model.ThemeConfig

// 3R Player - Copyright (c) 2026 Mohamed Gamil. All Rights Reserved.

/** Resolved, ready-to-use style derived from a [ThemeConfig]. */
data class R3Style(
    val config: ThemeConfig,
    val primary: Color,
    val secondary: Color,
    val background: Color,
    val text: Color,
    val accent: Color,
    val subtleText: Color,
    val glassBase: Color,
    val cardShape: Shape,
    val buttonShape: Shape,
    val iconSize: Dp,
    val animScale: Float,
)

val LocalR3 = staticCompositionLocalOf<R3Style> { error("R3Theme is missing") }

/** User photo shown behind the whole app (path inside app storage), with blur (dp) and dim (0..1). */
data class BgImage(val path: String = "", val blur: Int = 0, val dim: Float = 0.35f)

val LocalBgImage = staticCompositionLocalOf { BgImage() }

/** Whether taps give haptic feedback (driven by the "haptics" setting). */
val LocalHaptics = staticCompositionLocalOf { true }

/** Cairo is bundled in res/font and used for all Arabic text (and selectable for Latin text too). */
val CairoFamily = FontFamily(
    Font(R.font.cairo_regular, FontWeight.Normal),
    Font(R.font.cairo_medium, FontWeight.Medium),
    Font(R.font.cairo_semibold, FontWeight.SemiBold),
    Font(R.font.cairo_bold, FontWeight.Bold),
)

fun styleOf(cfg: ThemeConfig, dyn: ColorScheme?, reduceMotion: Boolean): R3Style {
    val primary = dyn?.primary ?: Color(cfg.primary)
    val secondary = dyn?.secondary ?: Color(cfg.secondary)
    val background = dyn?.background ?: Color(cfg.background)
    val text = dyn?.onBackground ?: Color(cfg.text)
    val accent = dyn?.tertiary ?: Color(cfg.accent)
    return R3Style(
        config = cfg,
        primary = primary, secondary = secondary, background = background, text = text, accent = accent,
        subtleText = text.copy(alpha = 0.65f),
        glassBase = if (cfg.isLight) Color.Black else Color.White,
        cardShape = RoundedCornerShape(cfg.cardRadiusDp.dp),
        buttonShape = when (cfg.buttonShape) {
            "square" -> RoundedCornerShape(6.dp)
            "rounded" -> RoundedCornerShape(16.dp)
            else -> CircleShape
        },
        iconSize = cfg.iconSizeDp.dp,
        animScale = if (reduceMotion) 8f else cfg.animSpeed.coerceIn(0.25f, 4f),
    )
}

fun fontFamilyOf(name: String): FontFamily = when (name) {
    "cairo" -> CairoFamily
    "sans" -> FontFamily.SansSerif
    "serif" -> FontFamily.Serif
    "mono" -> FontFamily.Monospace
    "cursive" -> FontFamily.Cursive
    else -> FontFamily.Default
}

private fun typographyFor(f: FontFamily): Typography {
    val t = Typography()
    return Typography(
        displayLarge = t.displayLarge.copy(fontFamily = f), displayMedium = t.displayMedium.copy(fontFamily = f),
        displaySmall = t.displaySmall.copy(fontFamily = f), headlineLarge = t.headlineLarge.copy(fontFamily = f),
        headlineMedium = t.headlineMedium.copy(fontFamily = f), headlineSmall = t.headlineSmall.copy(fontFamily = f),
        titleLarge = t.titleLarge.copy(fontFamily = f), titleMedium = t.titleMedium.copy(fontFamily = f),
        titleSmall = t.titleSmall.copy(fontFamily = f), bodyLarge = t.bodyLarge.copy(fontFamily = f),
        bodyMedium = t.bodyMedium.copy(fontFamily = f), bodySmall = t.bodySmall.copy(fontFamily = f),
        labelLarge = t.labelLarge.copy(fontFamily = f), labelMedium = t.labelMedium.copy(fontFamily = f),
        labelSmall = t.labelSmall.copy(fontFamily = f),
    )
}

@Composable
fun R3Theme(config: ThemeConfig, reduceMotion: Boolean = false, content: @Composable () -> Unit) {
    val ctx = LocalContext.current
    val dyn: ColorScheme? = if (config.dynamic && Build.VERSION.SDK_INT >= 31) {
        if (config.isLight) dynamicLightColorScheme(ctx) else dynamicDarkColorScheme(ctx)
    } else null
    val style = remember(config, dyn, reduceMotion) { styleOf(config, dyn, reduceMotion) }
    // Arabic UI always uses Cairo; other languages use the font chosen in the theme.
    val isArabic = LocalConfiguration.current.locales.let { it.size() > 0 && it[0].language == "ar" }
    val family = if (isArabic) CairoFamily else fontFamilyOf(config.font)
    val scheme = remember(style) {
        val base = if (config.isLight) lightColorScheme() else darkColorScheme()
        base.copy(
            primary = style.primary, onPrimary = if (config.isLight) Color.White else Color.Black,
            secondary = style.secondary, tertiary = style.accent,
            background = style.background, onBackground = style.text,
            surface = style.background, onSurface = style.text,
            surfaceVariant = style.glassBase.copy(alpha = 0.10f).compositeOver(style.background),
            onSurfaceVariant = style.subtleText,
            outline = style.primary.copy(alpha = 0.5f),
        )
    }
    MaterialTheme(colorScheme = scheme, typography = typographyFor(family)) {
        CompositionLocalProvider(LocalR3 provides style, LocalContentColor provides style.text) {
            content()
        }
    }
}

private fun Color.compositeOver(bg: Color): Color {
    val a = alpha
    return Color(red * a + bg.red * (1 - a), green * a + bg.green * (1 - a), blue * a + bg.blue * (1 - a), 1f)
}

@Composable
fun <T> r3Tween(ms: Int): FiniteAnimationSpec<T> = tween((ms / LocalR3.current.animScale).toInt().coerceAtLeast(1))

/**
 * Full-screen themed background. Styles: glow (two soft lights), aurora (slowly drifting lights),
 * gradient (vertical wash) and solid. [ThemeConfig.glowStrength] scales the lighting.
 */
@Composable
fun R3Background(modifier: Modifier = Modifier, content: @Composable () -> Unit) {
    val r3 = LocalR3.current
    val style = r3.config.backgroundStyle
    val k = r3.config.glowStrength.coerceIn(0f, 2f)
    val animate = style == "aurora" && r3.animScale < 8f   // reduce-motion makes animScale 8
    val t = rememberInfiniteTransition(label = "aurora")
    val phase by t.animateFloat(
        0f, 1f, infiniteRepeatable(tween((26000 / r3.animScale.coerceIn(0.25f, 4f)).toInt(), easing = LinearEasing), RepeatMode.Restart),
        label = "phase",
    )
    val ph = if (animate) phase else 0.15f
    val bgImg = LocalBgImage.current
    val hasImage = remember(bgImg.path) { bgImg.path.isNotBlank() && java.io.File(bgImg.path).exists() }
    Box(
        modifier
            .fillMaxSize()
            .background(r3.background)
            .then(if (hasImage) Modifier else Modifier.drawBehind {
                val w = size.width; val h = size.height
                fun glow(c: Color, cx: Float, cy: Float, r: Float, a: Float) = drawRect(
                    Brush.radialGradient(listOf(c.copy(alpha = (a * k).coerceIn(0f, 1f)), Color.Transparent), Offset(cx, cy), r),
                )
                // Subtle texture patterns for the playful styles; k scales their visibility.
                fun pattern(kind: String) {
                    val c = r3.text.copy(alpha = (0.10f * k).coerceIn(0f, 0.4f))
                    val step = 24.dp.toPx()
                    when (kind) {
                        "dots" -> {
                            val pts = ArrayList<Offset>()
                            var y = step / 2
                            while (y < h) { var x = step / 2; while (x < w) { pts.add(Offset(x, y)); x += step }; y += step }
                            drawPoints(pts, androidx.compose.ui.graphics.PointMode.Points, c, 2.2.dp.toPx(), androidx.compose.ui.graphics.StrokeCap.Round)
                        }
                        "grid" -> {
                            var x = 0f; while (x <= w) { drawLine(c, Offset(x, 0f), Offset(x, h), 1.dp.toPx()); x += step }
                            var y = 0f; while (y <= h) { drawLine(c, Offset(0f, y), Offset(w, y), 1.dp.toPx()); y += step }
                        }
                        else -> {   // stripes: diagonal lines
                            var d = -h
                            while (d < w) { drawLine(c, Offset(d, h), Offset(d + h, 0f), 1.dp.toPx()); d += step * 1.2f }
                        }
                    }
                }
                when (style) {
                    "dots", "grid", "stripes" -> {
                        glow(r3.primary, w * 0.85f, 0f, 900f, 0.08f)
                        pattern(style)
                    }
                    "bubbles" -> {
                        // Soft glass bubbles over a bright wash, like frosted glass panes.
                        drawRect(Brush.verticalGradient(listOf(Color.White.copy((0.22f * k).coerceIn(0f, 0.5f)), Color.Transparent, Color.Black.copy(0.14f))))
                        fun bubble(cx: Float, cy: Float, r: Float) {
                            drawCircle(Brush.radialGradient(listOf(Color.White.copy(0.20f), Color.White.copy(0.03f)), Offset(cx, cy), r), r, Offset(cx, cy))
                            drawCircle(Color.White.copy(0.28f), r, Offset(cx, cy), style = androidx.compose.ui.graphics.drawscope.Stroke(2.dp.toPx()))
                        }
                        bubble(w * 0.55f, h * 0.30f, w * 0.62f)
                        bubble(w * 0.02f, h * 0.52f, w * 0.55f)
                        bubble(w * 0.98f, h * 0.84f, w * 0.72f)
                    }
                    "solid" -> Unit
                    "gradient" -> drawRect(
                        Brush.verticalGradient(
                            listOf(r3.primary.copy((0.20f * k).coerceIn(0f, 1f)), Color.Transparent, r3.accent.copy((0.16f * k).coerceIn(0f, 1f))),
                        ),
                    )
                    "aurora" -> {
                        val a = (ph * 2 * PI).toFloat()
                        glow(r3.primary, w * (0.80f + 0.18f * kotlin.math.cos(a)), h * (0.08f + 0.06f * kotlin.math.sin(a)), w * 1.25f, 0.22f)
                        glow(r3.accent, w * (0.15f + 0.15f * kotlin.math.sin(a + 1.7f)), h * (0.80f + 0.07f * kotlin.math.cos(a + 0.6f)), w * 1.35f, 0.18f)
                        glow(r3.secondary, w * (0.5f + 0.3f * kotlin.math.cos(a + 3.1f)), h * (0.45f + 0.12f * kotlin.math.sin(a + 2.2f)), w * 0.9f, 0.10f)
                    }
                    else -> {
                        glow(r3.primary, w * 0.83f, 0f, 1100f, 0.14f)
                        glow(r3.accent, 0f, h * 0.9f, 1300f, 0.10f)
                    }
                }
            })
    ) {
        if (hasImage) {
            Box(Modifier.matchParentSize().clipToBounds()) {
                coil.compose.AsyncImage(
                    model = java.io.File(bgImg.path), contentDescription = null,
                    contentScale = androidx.compose.ui.layout.ContentScale.Crop,
                    modifier = Modifier.fillMaxSize().blur(bgImg.blur.dp, androidx.compose.ui.draw.BlurredEdgeTreatment.Unbounded),
                )
                Box(Modifier.fillMaxSize().background(r3.background.copy(alpha = bgImg.dim.coerceIn(0f, 0.9f))))
            }
        }
        content()
    }
}
