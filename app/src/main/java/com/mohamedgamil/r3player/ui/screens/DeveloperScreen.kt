package com.mohamedgamil.r3player.ui.screens

import android.content.Intent
import android.net.Uri
import android.widget.Toast
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Block
import androidx.compose.material.icons.rounded.Equalizer
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.Headphones
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Movie
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.PhoneInTalk
import androidx.compose.material.icons.rounded.PictureInPictureAlt
import androidx.compose.material.icons.rounded.Public
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.Timer
import androidx.compose.material.icons.rounded.Translate
import androidx.compose.material.icons.rounded.WifiOff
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
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.navigation.NavHostController
import com.mohamedgamil.r3player.R
import com.mohamedgamil.r3player.domain.model.ThemePresets
import com.mohamedgamil.r3player.ui.components.glass
import com.mohamedgamil.r3player.ui.theme.LocalR3
import kotlinx.coroutines.delay
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.sin

// 3R Player - Copyright (c) 2026 Mohamed Gamil. All Rights Reserved.

private const val FACEBOOK_URL = "https://www.facebook.com/abu.rakan.official.page/"

private data class Feature(val icon: ImageVector, val title: Int, val desc: Int)

private val features = listOf(
    Feature(Icons.Rounded.Headphones, R.string.f_offline_t, R.string.f_offline_d),
    Feature(Icons.Rounded.GraphicEq, R.string.f_ring_t, R.string.f_ring_d),
    Feature(Icons.Rounded.Equalizer, R.string.f_eq_t, R.string.f_eq_d),
    Feature(Icons.Rounded.Palette, R.string.f_themes_t, R.string.f_themes_d),
    Feature(Icons.Rounded.PictureInPictureAlt, R.string.f_capsule_t, R.string.f_capsule_d),
    Feature(Icons.Rounded.Lock, R.string.f_bg_t, R.string.f_bg_d),
    Feature(Icons.Rounded.PhoneInTalk, R.string.f_focus_t, R.string.f_focus_d),
    Feature(Icons.Rounded.Movie, R.string.f_video_t, R.string.f_video_d),
    Feature(Icons.Rounded.Timer, R.string.f_tools_t, R.string.f_tools_d),
    Feature(Icons.Rounded.Translate, R.string.f_lang_t, R.string.f_lang_d),
    Feature(Icons.Rounded.Star, R.string.f_default_t, R.string.f_default_d),
)

@Composable
fun DeveloperScreen(nav: NavHostController) {
    val r3 = LocalR3.current
    val ctx = LocalContext.current
    ScreenScaffold(stringResource(R.string.dev_title), { nav.popBackStack() }) {
        Column(
            Modifier.verticalScroll(rememberScrollState()).padding(horizontal = 16.dp).padding(bottom = 28.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            HeroPhoto()
            // BasicText keeps the gradient brush (Material's Text would override it with the content color).
            androidx.compose.foundation.text.BasicText(
                stringResource(R.string.dev_name),
                style = androidx.compose.material3.LocalTextStyle.current.merge(
                    TextStyle(
                        brush = Brush.horizontalGradient(listOf(r3.primary, r3.accent, r3.primary)),
                        fontSize = 30.sp, fontWeight = FontWeight.Bold,
                    ),
                ),
            )
            Text(stringResource(R.string.dev_role), color = r3.subtleText, fontSize = 14.sp, modifier = Modifier.padding(top = 2.dp))
            Box(
                Modifier.padding(top = 10.dp).clip(RoundedCornerShape(50))
                    .background(r3.primary.copy(alpha = 0.16f)).border(1.dp, r3.primary.copy(0.6f), RoundedCornerShape(50))
                    .padding(horizontal = 16.dp, vertical = 6.dp),
            ) { Text(stringResource(R.string.dev_brand), color = r3.primary, fontSize = 13.sp) }

            Spacer(Modifier.height(18.dp))
            val stats = listOf(
                Icons.Rounded.WifiOff to stringResource(R.string.dev_stat_offline),
                Icons.Rounded.Block to stringResource(R.string.dev_stat_ads),
                Icons.Rounded.Palette to stringResource(R.string.dev_stat_themes, ThemePresets.all.size),
                Icons.Rounded.Equalizer to stringResource(R.string.dev_stat_eq),
            )
            stats.chunked(2).forEach { row ->
                Row(Modifier.fillMaxWidth().padding(bottom = 10.dp), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    row.forEach { (ic, txt) ->
                        Row(
                            Modifier.weight(1f).glass(RoundedCornerShape(16.dp)).padding(horizontal = 12.dp, vertical = 12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Icon(ic, null, tint = r3.primary, modifier = Modifier.size(20.dp))
                            Text(txt, color = r3.text, fontSize = 13.sp, maxLines = 2, modifier = Modifier.padding(start = 8.dp))
                        }
                    }
                }
            }

            // Facebook
            Row(
                Modifier.fillMaxWidth().padding(top = 4.dp)
                    .clip(RoundedCornerShape(20.dp))
                    .background(Brush.horizontalGradient(listOf(r3.primary, r3.secondary.copy(alpha = 0.9f), r3.primary)))
                    .clickable { openLink(ctx, FACEBOOK_URL) }.padding(16.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                val onBtn = if (r3.config.isLight) Color.White else Color.Black
                Icon(Icons.Rounded.Public, null, tint = onBtn, modifier = Modifier.size(28.dp))
                Column(Modifier.weight(1f).padding(horizontal = 12.dp)) {
                    Text(stringResource(R.string.dev_facebook), color = onBtn, fontSize = 16.sp, fontWeight = FontWeight.Bold)
                    Text(stringResource(R.string.dev_facebook_sub), color = onBtn.copy(alpha = 0.8f), fontSize = 12.sp)
                }
            }

            Text(
                stringResource(R.string.dev_features_title), color = r3.text, fontSize = 20.sp, fontWeight = FontWeight.SemiBold,
                textAlign = TextAlign.Center, modifier = Modifier.padding(top = 28.dp, bottom = 12.dp),
            )
            FeatureShowcase()

            Text(
                stringResource(R.string.dev_footer), color = r3.subtleText, fontSize = 12.sp,
                textAlign = TextAlign.Center, modifier = Modifier.padding(top = 24.dp),
            )
            Text(stringResource(R.string.copyright), color = r3.subtleText, fontSize = 11.sp, modifier = Modifier.padding(top = 4.dp))
        }
    }
}

private fun openLink(ctx: android.content.Context, url: String) {
    try {
        ctx.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(url)))
    } catch (_: Exception) {
        Toast.makeText(ctx, R.string.link_failed, Toast.LENGTH_SHORT).show()
    }
}

/** Round photo inside a slowly rotating gradient ring with a breathing glow. */
@Composable
private fun HeroPhoto() {
    val r3 = LocalR3.current
    val animate = r3.animScale < 8f   // reduce-motion turns this off
    val t = rememberInfiniteTransition(label = "hero")
    val spin by t.animateFloat(0f, 360f, infiniteRepeatable(tween(7000, easing = LinearEasing)), label = "spin")
    val pulse by t.animateFloat(
        0.9f, 1.08f, infiniteRepeatable(tween(2400, easing = FastOutSlowInEasing), RepeatMode.Reverse), label = "pulse",
    )
    Box(Modifier.size(216.dp), contentAlignment = Alignment.Center) {
        Canvas(Modifier.fillMaxSize()) {
            val c = center
            val half = size.minDimension / 2f
            val glowR = half * (if (animate) pulse else 1f)
            drawCircle(Brush.radialGradient(listOf(r3.primary.copy(0.38f), Color.Transparent), c, glowR), radius = glowR, center = c)
            val ringR = half - 24.dp.toPx()
            rotate(if (animate) spin else 0f, pivot = c) {
                drawCircle(
                    Brush.sweepGradient(listOf(r3.primary, r3.accent, r3.secondary, r3.primary), c),
                    radius = ringR, center = c, style = Stroke(6.dp.toPx()),
                )
                for (k in 0 until 3) {
                    val a = Math.toRadians(k * 120.0).toFloat()
                    drawCircle(Color.White.copy(alpha = 0.95f), 4.5.dp.toPx(), Offset(c.x + cos(a) * ringR, c.y + sin(a) * ringR))
                }
            }
        }
        Image(
            painterResource(R.drawable.dev_photo), stringResource(R.string.dev_photo_desc),
            contentScale = ContentScale.Crop, modifier = Modifier.size(146.dp).clip(CircleShape),
        )
    }
}

@Composable
private fun FeatureShowcase() {
    val r3 = LocalR3.current
    val pager = rememberPagerState { features.size }
    // Gentle auto-advance (restarts after every swipe). Off with "reduce motion".
    LaunchedEffect(pager.settledPage, r3.animScale) {
        if (r3.animScale >= 8f) return@LaunchedEffect
        delay(4200)
        pager.animateScrollToPage((pager.settledPage + 1) % features.size)
    }
    HorizontalPager(
        pager, contentPadding = PaddingValues(horizontal = 40.dp), pageSpacing = 12.dp, modifier = Modifier.fillMaxWidth(),
    ) { page ->
        val dist = abs((pager.currentPage - page) + pager.currentPageOffsetFraction).coerceIn(0f, 1f)
        FeatureCard(
            features[page], page,
            Modifier.graphicsLayer {
                val sc = 1f - 0.08f * dist
                scaleX = sc; scaleY = sc; alpha = 1f - 0.45f * dist
            },
        )
    }
    Row(Modifier.padding(top = 14.dp), horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
        features.indices.forEach { i ->
            val on = i == pager.currentPage
            val w by animateFloatAsState(if (on) 22f else 7f, tween(250), label = "dot")
            Box(Modifier.height(7.dp).size(width = w.dp, height = 7.dp).clip(CircleShape).background(if (on) r3.primary else r3.text.copy(0.25f)))
        }
    }
}

@Composable
private fun FeatureCard(f: Feature, index: Int, modifier: Modifier) {
    val r3 = LocalR3.current
    val tint = listOf(r3.primary, r3.accent, r3.secondary)[index % 3]
    val shape = RoundedCornerShape(24.dp)
    Column(
        modifier.fillMaxWidth().height(206.dp).clip(shape)
            .background(Brush.linearGradient(listOf(tint.copy(alpha = 0.32f), tint.copy(alpha = 0.06f), r3.background.copy(alpha = 0.4f))))
            .border(1.dp, Brush.linearGradient(listOf(tint, tint.copy(alpha = 0.15f))), shape)
            .padding(18.dp),
    ) {
        Box(
            Modifier.size(48.dp).clip(CircleShape).background(Brush.linearGradient(listOf(tint, tint.copy(alpha = 0.5f)))),
            contentAlignment = Alignment.Center,
        ) {
            Icon(f.icon, null, tint = if (r3.config.isLight) Color.White else Color.Black, modifier = Modifier.size(26.dp))
        }
        Text(stringResource(f.title), color = r3.text, fontSize = 18.sp, fontWeight = FontWeight.Bold, modifier = Modifier.padding(top = 14.dp))
        Text(stringResource(f.desc), color = r3.subtleText, fontSize = 13.sp, maxLines = 4, modifier = Modifier.padding(top = 6.dp))
    }
}
