package com.mohamedgamil.r3player.ui.screens

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.Upload
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.foundation.layout.PaddingValues
import android.widget.Toast
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavHostController
import com.mohamedgamil.r3player.R
import com.mohamedgamil.r3player.domain.LibraryOps
import com.mohamedgamil.r3player.domain.model.Song
import com.mohamedgamil.r3player.ui.components.EmptyState
import com.mohamedgamil.r3player.ui.components.GoldButton
import com.mohamedgamil.r3player.ui.components.R3IconButton
import com.mohamedgamil.r3player.ui.components.SongRow
import com.mohamedgamil.r3player.ui.components.glass
import com.mohamedgamil.r3player.ui.theme.LocalR3
import com.mohamedgamil.r3player.ui.viewmodel.LibraryViewModel
import com.mohamedgamil.r3player.ui.viewmodel.PlayerViewModel
import kotlinx.coroutines.launch

// 3R Player - Copyright (c) 2026 Mohamed Gamil. All Rights Reserved.

@Composable
fun PlaylistsScreen(nav: NavHostController) {
    val vm: LibraryViewModel = hiltViewModel()
    val r3 = LocalR3.current
    val ctx = LocalContext.current
    val scope = rememberCoroutineScope()
    val playlists by vm.playlists.collectAsStateWithLifecycle()
    var creating by remember { mutableStateOf(false) }
    var name by remember { mutableStateOf("") }
    val export = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("application/json")) { uri ->
        if (uri != null) scope.launch {
            val ok = vm.exportPlaylists(uri)
            Toast.makeText(ctx, if (ok) R.string.done else R.string.failed, Toast.LENGTH_SHORT).show()
        }
    }
    val import = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) scope.launch {
            val n = vm.importPlaylists(uri)
            Toast.makeText(ctx, if (n >= 0) ctx.getString(R.string.imported_n, n) else ctx.getString(R.string.failed), Toast.LENGTH_SHORT).show()
        }
    }
    ScreenScaffold(
        stringResource(R.string.nav_playlists), null,
        actions = {
            R3IconButton(Icons.Rounded.Upload, { export.launch("3r_playlists.json") }, description = stringResource(R.string.backup))
            R3IconButton(Icons.Rounded.Download, { import.launch(arrayOf("application/json", "text/plain", "*/*")) }, description = stringResource(R.string.restore))
            R3IconButton(Icons.Rounded.Add, { creating = true }, description = stringResource(R.string.new_playlist), filled = true)
        },
    ) {
        if (playlists.isEmpty()) EmptyState(stringResource(R.string.no_playlists))
        else LazyColumn(Modifier.fillMaxSize(), contentPadding = PaddingValues(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            items(playlists, key = { it.playlist.id }) { p ->
                Column(Modifier.fillMaxWidth().glass().clickable { nav.navigate(Routes.playlist(p.playlist.id)) }.padding(16.dp)) {
                    Text(p.playlist.name, color = r3.text, fontSize = 17.sp)
                    Text(stringResource(R.string.n_songs, p.items.size), color = r3.subtleText, fontSize = 12.sp)
                }
            }
        }
    }
    if (creating) AlertDialog(
        onDismissRequest = { creating = false }, containerColor = r3.background,
        title = { Text(stringResource(R.string.new_playlist), color = r3.text) },
        text = { OutlinedTextField(name, { name = it }, singleLine = true, label = { Text(stringResource(R.string.playlist_name)) }) },
        confirmButton = { TextButton({ if (name.isNotBlank()) { vm.createPlaylist(name); name = ""; creating = false } }) { Text(stringResource(R.string.create)) } },
        dismissButton = { TextButton({ creating = false }) { Text(stringResource(R.string.cancel)) } },
    )
}

@Composable
fun PlaylistDetailScreen(nav: NavHostController, id: Long) {
    val vm: LibraryViewModel = hiltViewModel()
    val player: PlayerViewModel = hiltViewModel()
    val r3 = LocalR3.current
    val playlists by vm.playlists.collectAsStateWithLifecycle()
    val all by vm.allSongs.collectAsStateWithLifecycle()
    val np by player.state.collectAsStateWithLifecycle()
    val favs by vm.favoriteKeys.collectAsStateWithLifecycle()
    val p = playlists.firstOrNull { it.playlist.id == id }
    var rename by remember { mutableStateOf(false) }
    var newName by remember(p?.playlist?.name) { mutableStateOf(p?.playlist?.name ?: "") }
    var confirmDelete by remember { mutableStateOf(false) }
    val byId = remember(all) { all.associateBy { it.id } }
    // Items whose file no longer exists are skipped on playback but kept in the list so the user can remove them.
    val resolved: List<Pair<Long, Song?>> = p?.items?.map { it.id to byId[it.mediaId] }.orEmpty()
    val playable = resolved.mapNotNull { it.second }

    ScreenScaffold(
        p?.playlist?.name ?: "", { nav.popBackStack() },
        actions = { R3IconButton(Icons.Rounded.Delete, { confirmDelete = true }, description = stringResource(R.string.delete)) },
    ) {
        if (p == null || resolved.isEmpty()) { EmptyState(stringResource(R.string.empty_list)); return@ScreenScaffold }
        LazyColumn(Modifier.fillMaxSize(), contentPadding = PaddingValues(12.dp)) {
            item {
                Row(Modifier.fillMaxWidth().padding(bottom = 6.dp), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    GoldButton(stringResource(R.string.play_all), { vm.playSongs(playable, 0) }, Modifier.weight(1f), enabled = playable.isNotEmpty())
                    GoldButton(stringResource(R.string.rename), { rename = true }, Modifier.weight(1f))
                }
            }
            items(resolved, key = { it.first }) { (itemId, song) ->
                if (song != null) {
                    SongRow(
                        song, song.id.toString() == np.mediaId, false,
                        onClick = { vm.playSongs(playable, playable.indexOf(song)) },
                        onLongClick = { vm.removeFromPlaylist(itemId) },
                        onMore = { vm.removeFromPlaylist(itemId) },
                    )
                } else {
                    Row(Modifier.fillMaxWidth().padding(8.dp), verticalAlignment = Alignment.CenterVertically) {
                        Text(stringResource(R.string.missing_file), color = r3.subtleText, modifier = Modifier.weight(1f))
                        R3IconButton(Icons.Rounded.Delete, { vm.removeFromPlaylist(itemId) })
                    }
                }
            }
            item { Text(stringResource(R.string.playlist_hint), color = r3.subtleText, fontSize = 12.sp, modifier = Modifier.padding(8.dp)) }
        }
    }
    if (rename) AlertDialog(
        onDismissRequest = { rename = false }, containerColor = r3.background,
        title = { Text(stringResource(R.string.rename), color = r3.text) },
        text = { OutlinedTextField(newName, { newName = it }, singleLine = true) },
        confirmButton = { TextButton({ if (newName.isNotBlank()) { vm.renamePlaylist(id, newName); rename = false } }) { Text(stringResource(R.string.ok)) } },
        dismissButton = { TextButton({ rename = false }) { Text(stringResource(R.string.cancel)) } },
    )
    if (confirmDelete) AlertDialog(
        onDismissRequest = { confirmDelete = false }, containerColor = r3.background,
        title = { Text(stringResource(R.string.delete_playlist), color = r3.text) },
        confirmButton = { TextButton({ vm.deletePlaylist(id); confirmDelete = false; nav.popBackStack() }) { Text(stringResource(R.string.delete)) } },
        dismissButton = { TextButton({ confirmDelete = false }) { Text(stringResource(R.string.cancel)) } },
    )
}

@Composable
fun GroupDetailScreen(nav: NavHostController, kind: String, key: String) {
    val vm: LibraryViewModel = hiltViewModel()
    val player: PlayerViewModel = hiltViewModel()
    val favSongs by vm.favoriteSongs.collectAsStateWithLifecycle()
    val groups by when (kind) {
        "album" -> vm.albums
        "artist" -> vm.artists
        else -> vm.folders
    }.collectAsStateWithLifecycle()
    val np by player.state.collectAsStateWithLifecycle()
    val selected by vm.selected.collectAsStateWithLifecycle()
    val g = groups.firstOrNull { it.key == key }
    var picker by remember { mutableStateOf<Song?>(null) }
    ScreenScaffold(if (kind == "favorites") stringResource(R.string.favorites) else g?.title ?: "", { nav.popBackStack() }) {
        val songs = if (kind == "favorites") favSongs else g?.songs.orEmpty()
        if (songs.isEmpty()) { EmptyState(stringResource(R.string.empty_list)); return@ScreenScaffold }
        SongList(songs, np.mediaId, selected, vm, nav, playlistPicker = {}, onMore = { picker = it }, header = true)
    }
    picker?.let { s ->
        val playlists by vm.playlists.collectAsStateWithLifecycle()
        val r3 = LocalR3.current
        AlertDialog(
            onDismissRequest = { picker = null }, containerColor = r3.background,
            title = { Text(s.title, color = r3.text, maxLines = 1) },
            confirmButton = { TextButton({ picker = null }) { Text(stringResource(R.string.close)) } },
            text = {
                Column {
                    com.mohamedgamil.r3player.ui.components.ActionRow(stringResource(R.string.play_next)) { vm.playNext(listOf(s)); picker = null }
                    com.mohamedgamil.r3player.ui.components.ActionRow(stringResource(R.string.add_to_queue)) { vm.addToQueue(listOf(s)); picker = null }
                    com.mohamedgamil.r3player.ui.components.ActionRow(stringResource(R.string.add_favorite)) { vm.toggleFavoriteSong(s); picker = null }
                    playlists.forEach { p ->
                        com.mohamedgamil.r3player.ui.components.ActionRow(stringResource(R.string.add_to_x, p.playlist.name)) { vm.addToPlaylist(p.playlist.id, listOf(s)); picker = null }
                    }
                }
            },
        )
    }
}
