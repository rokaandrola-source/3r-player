// 3R Player - Copyright (c) 2026 Mohamed Gamil. All Rights Reserved.
package com.mohamedgamil.r3player.ui.screens

import android.net.Uri
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.FavoriteBorder
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Radio
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.mohamedgamil.r3player.R
import com.mohamedgamil.r3player.radio.RadioStation
import com.mohamedgamil.r3player.radio.RadioStations
import com.mohamedgamil.r3player.ui.components.R3Chip
import com.mohamedgamil.r3player.ui.components.glass
import com.mohamedgamil.r3player.ui.theme.LocalR3
import com.mohamedgamil.r3player.ui.viewmodel.PlayerViewModel

@Composable
fun RadioScreen(vm: PlayerViewModel = hiltViewModel()) {
    val r3 = LocalR3.current
    val ctx = LocalContext.current
    val state by vm.state.collectAsStateWithLifecycle()
    var tick by remember { mutableIntStateOf(0) }   // recompose after fav/custom edits
    var cat by remember { mutableStateOf("all") }
    var showAdd by remember { mutableStateOf(false) }
    val stations = remember(tick) { RadioStations.all(ctx) }
    val favs = remember(tick) { RadioStations.favorites(ctx) }
    val current = remember(tick, state.mediaId) {
        stations.firstOrNull { it.url == state.mediaId }
            ?: stations.firstOrNull { it.id == RadioStations.currentId(ctx) }
    }

    if (showAdd) {
        var name by remember { mutableStateOf("") }
        var url by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { showAdd = false },
            title = { Text(stringResource(R.string.radio_add)) },
            text = {
                Column {
                    OutlinedTextField(name, { name = it }, label = { Text(stringResource(R.string.radio_name)) }, singleLine = true)
                    OutlinedTextField(url, { url = it }, label = { Text(stringResource(R.string.radio_url)) }, singleLine = true)
                }
            },
            confirmButton = {
                TextButton(
                    enabled = name.isNotBlank() && url.startsWith("http"),
                    onClick = { RadioStations.addCustom(ctx, name.trim(), url.trim()); tick++; showAdd = false },
                ) { Text(stringResource(R.string.save)) }
            },
            dismissButton = { TextButton({ showAdd = false }) { Text(stringResource(R.string.cancel)) } },
        )
    }

    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(horizontal = 16.dp)) {
        Row(Modifier.fillMaxWidth().padding(top = 18.dp), verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text(stringResource(R.string.radio_title), color = r3.text, fontSize = 26.sp)
                Text(stringResource(R.string.radio_subtitle), color = r3.subtleText, fontSize = 13.sp, modifier = Modifier.padding(top = 4.dp))
            }
            // The radio graphic vibrates as if sound is coming out while a station plays.
            val shake = rememberInfiniteTransition(label = "radioShake")
            val shakeX by shake.animateFloat(-2.5f, 2.5f, infiniteRepeatable(tween(70, easing = LinearEasing), RepeatMode.Reverse), label = "x")
            val shakeRot by shake.animateFloat(-5f, 5f, infiniteRepeatable(tween(90, easing = LinearEasing), RepeatMode.Reverse), label = "rot")
            Icon(
                Icons.Rounded.Radio, null, tint = r3.primary,
                modifier = Modifier.size(34.dp).graphicsLayer {
                    if (state.isPlaying) {
                        translationX = shakeX.dp.toPx()
                        rotationZ = shakeRot
                    }
                },
            )
        }

        // ---- now playing card ----
        if (current != null) {
            val playingThis = state.mediaId == current.url && state.isPlaying
            Column(Modifier.fillMaxWidth().padding(top = 16.dp).glass().padding(20.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    val dotPulse = rememberInfiniteTransition(label = "liveDot")
                    val dotScale by dotPulse.animateFloat(0.7f, 1.5f, infiniteRepeatable(tween(450), RepeatMode.Reverse), label = "s")
                    Box(
                        Modifier.size(10.dp).graphicsLayer {
                            if (playingThis) { scaleX = dotScale; scaleY = dotScale }
                        }.clip(CircleShape).glass(CircleShape, 1f),
                    )
                    Text(
                        stringResource(R.string.radio_live),
                        color = r3.primary, fontSize = 13.sp, modifier = Modifier.padding(start = 8.dp).weight(1f),
                    )
                }
                Text(current.name, color = r3.text, fontSize = 22.sp, modifier = Modifier.padding(top = 10.dp))
                Text(current.desc, color = r3.subtleText, fontSize = 13.sp, modifier = Modifier.padding(top = 4.dp))
                Row(Modifier.fillMaxWidth().padding(top = 14.dp), horizontalArrangement = Arrangement.Center, verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        if (favs.contains(current.id)) Icons.Rounded.Favorite else Icons.Rounded.FavoriteBorder, null,
                        tint = r3.primary,
                        modifier = Modifier.size(40.dp).padding(6.dp).clickable { RadioStations.toggleFavorite(ctx, current.id); tick++ },
                    )
                    Box(
                        Modifier.padding(horizontal = 22.dp).size(58.dp).clip(CircleShape).glass(CircleShape, 1.8f)
                            .clickable { play(vm, ctx, current, playingThis) },
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(if (playingThis) Icons.Rounded.Pause else Icons.Rounded.PlayArrow, null, tint = r3.text, modifier = Modifier.size(30.dp))
                    }
                    Box(Modifier.size(40.dp))
                }
            }
        }

        // ---- categories ----
        val cats = listOf("all" to R.string.cat_all, "quran" to R.string.cat_quran, "tarab" to R.string.cat_tarab, "news" to R.string.cat_news, "custom" to R.string.radio_my, "fav" to R.string.radio_fav)
        LazyRow(Modifier.padding(top = 16.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            items(cats) { (key, label) -> R3Chip(stringResource(label), cat == key) { cat = key } }
        }

        Row(Modifier.fillMaxWidth().padding(top = 18.dp, bottom = 8.dp), verticalAlignment = Alignment.CenterVertically) {
            Text(
                stringResource(R.string.radio_add_link), color = r3.primary, fontSize = 13.sp,
                modifier = Modifier.clickable { showAdd = true },
            )
            Text(
                stringResource(R.string.radio_suggested), color = r3.text, fontSize = 17.sp,
                modifier = Modifier.weight(1f), textAlign = androidx.compose.ui.text.style.TextAlign.End,
            )
        }

        val shown = stations.filter {
            when (cat) {
                "all" -> true
                "fav" -> favs.contains(it.id)
                else -> it.category == cat
            }
        }
        Column(Modifier.fillMaxWidth().glass().padding(vertical = 4.dp)) {
            shown.forEachIndexed { i, st ->
                StationRow(
                    st = st,
                    playing = state.mediaId == st.url && state.isPlaying,
                    fav = favs.contains(st.id),
                    onPlay = { play(vm, ctx, st, state.mediaId == st.url && state.isPlaying) },
                    onFav = { RadioStations.toggleFavorite(ctx, st.id); tick++ },
                    onDelete = if (st.custom) ({ RadioStations.removeCustom(ctx, st.id); tick++ }) else null,
                )
                if (i < shown.lastIndex) Box(Modifier.fillMaxWidth().padding(horizontal = 16.dp).size(1.dp, 0.5.dp).glass())
            }
        }
        Text(
            stringResource(R.string.radio_fav_hint), color = r3.subtleText, fontSize = 12.sp,
            modifier = Modifier.fillMaxWidth().padding(vertical = 16.dp), textAlign = androidx.compose.ui.text.style.TextAlign.Center,
        )
    }
}

private fun play(vm: PlayerViewModel, ctx: android.content.Context, st: RadioStation, playingThis: Boolean) {
    if (playingThis) vm.togglePlay() else {
        RadioStations.setCurrent(ctx, st.id)
        vm.playExternal(Uri.parse(st.url), st.name)
    }
}

@Composable
private fun StationRow(
    st: RadioStation, playing: Boolean, fav: Boolean,
    onPlay: () -> Unit, onFav: () -> Unit, onDelete: (() -> Unit)?,
) {
    val r3 = LocalR3.current
    Row(Modifier.fillMaxWidth().clickable(onClick = onPlay).padding(horizontal = 14.dp, vertical = 12.dp), verticalAlignment = Alignment.CenterVertically) {
        Icon(
            if (playing) Icons.Rounded.Pause else Icons.Rounded.PlayArrow, null,
            tint = if (playing) r3.primary else r3.subtleText, modifier = Modifier.size(26.dp),
        )
        Column(Modifier.weight(1f).padding(horizontal = 12.dp)) {
            Text(st.name, color = r3.text, fontSize = 15.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
            Text(st.desc, color = r3.subtleText, fontSize = 12.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
        if (onDelete != null) {
            Icon(Icons.Rounded.Delete, null, tint = r3.subtleText, modifier = Modifier.size(20.dp).clickable(onClick = onDelete))
        }
        Icon(
            if (fav) Icons.Rounded.Favorite else Icons.Rounded.FavoriteBorder, null,
            tint = if (fav) r3.primary else r3.subtleText,
            modifier = Modifier.padding(start = 10.dp).size(20.dp).clickable(onClick = onFav),
        )
    }
}
