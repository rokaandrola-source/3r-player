// 3R Player - Copyright (c) 2026 Mohamed Gamil. All Rights Reserved.
package com.mohamedgamil.r3player.ui.screens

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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.LibraryMusic
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Radio
import androidx.compose.material.icons.rounded.VideoLibrary
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavHostController
import com.mohamedgamil.r3player.R
import com.mohamedgamil.r3player.domain.model.Song
import com.mohamedgamil.r3player.ui.components.ArtImage
import com.mohamedgamil.r3player.ui.components.R3Chip
import com.mohamedgamil.r3player.ui.components.glass
import com.mohamedgamil.r3player.ui.theme.LocalR3
import com.mohamedgamil.r3player.ui.viewmodel.LibraryViewModel
import com.mohamedgamil.r3player.ui.viewmodel.PlayerViewModel
import java.util.Calendar

/** Landing page: greeting, shortcuts, recently played and most played. */
@Composable
fun HomeLandingScreen(nav: NavHostController, vm: LibraryViewModel = hiltViewModel(), player: PlayerViewModel = hiltViewModel()) {
    val r3 = LocalR3.current
    val recent by vm.recentSongs.collectAsStateWithLifecycle()
    val most by vm.mostPlayedSongs.collectAsStateWithLifecycle()
    val favorites by vm.favoriteSongs.collectAsStateWithLifecycle()
    val videos by vm.videos.collectAsStateWithLifecycle()
    val np by player.state.collectAsStateWithLifecycle()

    val hour = Calendar.getInstance().get(Calendar.HOUR_OF_DAY)
    val greeting = stringResource(if (hour in 5..11) R.string.good_morning else if (hour in 12..17) R.string.good_afternoon else R.string.good_evening)

    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(horizontal = 16.dp)) {
        Text(greeting, color = r3.subtleText, fontSize = 14.sp, modifier = Modifier.padding(top = 18.dp))
        Text(stringResource(R.string.landing_ready), color = r3.text, fontSize = 26.sp, modifier = Modifier.padding(top = 4.dp))

        LazyRow(Modifier.padding(top = 16.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            item { R3Chip(stringResource(R.string.tab_songs), false) { nav.navigate(Routes.HOME) } }
            item { R3Chip(stringResource(R.string.tab_albums), false) { nav.navigate(Routes.HOME) } }
            item { R3Chip(stringResource(R.string.tab_videos), false) { nav.navigate(Routes.VIDEOS) } }
            item { R3Chip(stringResource(R.string.nav_radio), false) { nav.navigate(Routes.RADIO) } }
        }

        if (recent.isNotEmpty()) {
            Text(stringResource(R.string.recently_played), color = r3.text, fontSize = 18.sp, modifier = Modifier.padding(top = 22.dp))
            LazyRow(Modifier.padding(top = 10.dp), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                items(recent.take(10)) { s -> RecentTile(s, np.mediaId == s.id.toString()) { vm.playSongs(recent, recent.indexOf(s)) } }
            }
        }

        Row(Modifier.padding(top = 18.dp), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            QuickCard(Modifier.weight(1f), stringResource(R.string.favorites), stringResource(R.string.x_songs, favorites.size), Icons.Rounded.Favorite) {
                nav.navigate(Routes.group("favorites", "all"))
            }
            QuickCard(Modifier.weight(1f), stringResource(R.string.nav_radio), stringResource(R.string.radio_live_now), Icons.Rounded.Radio) {
                nav.navigate(Routes.RADIO)
            }
            QuickCard(Modifier.weight(1f), stringResource(R.string.tab_videos), stringResource(R.string.x_videos, videos.size), Icons.Rounded.VideoLibrary) {
                nav.navigate(Routes.VIDEOS)
            }
        }

        if (most.isNotEmpty()) {
            Row(Modifier.fillMaxWidth().padding(top = 22.dp, bottom = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                Text(
                    stringResource(R.string.play_all), color = r3.primary, fontSize = 13.sp,
                    modifier = Modifier.clickable { vm.playSongs(most, 0, shuffle = true) },
                )
                Text(
                    stringResource(R.string.most_played), color = r3.text, fontSize = 18.sp,
                    modifier = Modifier.weight(1f), textAlign = androidx.compose.ui.text.style.TextAlign.End,
                )
            }
            Column(Modifier.fillMaxWidth().glass().padding(vertical = 4.dp)) {
                most.take(5).forEachIndexed { i, s ->
                    Row(
                        Modifier.fillMaxWidth().clickable { vm.playSongs(most, most.indexOf(s)) }.padding(horizontal = 14.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Icon(
                            if (np.mediaId == s.id.toString()) Icons.Rounded.PlayArrow else Icons.Rounded.MusicNote, null,
                            tint = if (np.mediaId == s.id.toString()) r3.primary else r3.subtleText, modifier = Modifier.size(20.dp),
                        )
                        Column(Modifier.weight(1f).padding(horizontal = 10.dp)) {
                            Text(s.title, color = r3.text, fontSize = 15.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            Text(s.artist, color = r3.subtleText, fontSize = 12.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        }
                    }
                }
            }
        }
        Box(Modifier.padding(bottom = 14.dp))
    }
}

@Composable
private fun RecentTile(s: Song, current: Boolean, onClick: () -> Unit) {
    val r3 = LocalR3.current
    Column(Modifier.size(130.dp).clip(RoundedCornerShape(20.dp)).glass().clickable(onClick = onClick).padding(10.dp)) {
        Box(Modifier.fillMaxWidth().size(110.dp, 68.dp).clip(RoundedCornerShape(14.dp)).glass(RoundedCornerShape(14.dp), if (current) 2f else 1f), contentAlignment = Alignment.Center) {
            ArtImage(s.artUri, Modifier.size(40.dp))
        }
        Text(s.title, color = r3.text, fontSize = 13.sp, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.padding(top = 8.dp))
        Text(s.artist, color = r3.subtleText, fontSize = 11.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
    }
}

@Composable
private fun QuickCard(modifier: Modifier, title: String, subtitle: String, icon: androidx.compose.ui.graphics.vector.ImageVector, onClick: () -> Unit) {
    val r3 = LocalR3.current
    Column(modifier.clip(RoundedCornerShape(20.dp)).glass().clickable(onClick = onClick).padding(12.dp)) {
        Icon(icon, null, tint = r3.primary, modifier = Modifier.size(26.dp))
        Text(title, color = r3.text, fontSize = 14.sp, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.padding(top = 10.dp))
        Text(subtitle, color = r3.subtleText, fontSize = 11.sp, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.padding(top = 2.dp))
    }
}
