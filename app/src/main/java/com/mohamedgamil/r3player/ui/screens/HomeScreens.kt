package com.mohamedgamil.r3player.ui.screens

import android.content.Context
import android.net.Uri
import android.os.Build
import android.provider.MediaStore
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.IntentSenderRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.clickable
import androidx.compose.foundation.background
import androidx.compose.foundation.combinedClickable
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.DriveFileMove
import androidx.compose.material.icons.rounded.SelectAll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.PlaylistAdd
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Shuffle
import androidx.compose.material.icons.rounded.Sort
import androidx.compose.material.icons.rounded.VideoLibrary
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavHostController
import com.mohamedgamil.r3player.R
import com.mohamedgamil.r3player.data.media.Permissions
import com.mohamedgamil.r3player.domain.LibraryOps
import com.mohamedgamil.r3player.domain.model.Group
import com.mohamedgamil.r3player.domain.model.SortBy
import com.mohamedgamil.r3player.domain.model.Song
import com.mohamedgamil.r3player.domain.model.VideoItem
import com.mohamedgamil.r3player.ui.components.ActionRow
import com.mohamedgamil.r3player.ui.components.ArtImage
import com.mohamedgamil.r3player.ui.components.VideoThumb
import com.mohamedgamil.r3player.ui.components.EmptyState
import com.mohamedgamil.r3player.ui.components.GoldButton
import com.mohamedgamil.r3player.ui.components.InfoRow
import com.mohamedgamil.r3player.ui.components.R3Chip
import com.mohamedgamil.r3player.ui.components.R3IconButton
import com.mohamedgamil.r3player.ui.components.SongRow
import com.mohamedgamil.r3player.ui.components.glass
import com.mohamedgamil.r3player.ui.theme.LocalR3
import com.mohamedgamil.r3player.ui.viewmodel.LibraryViewModel
import com.mohamedgamil.r3player.ui.viewmodel.PlayerViewModel
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.ui.text.input.ImeAction

// 3R Player - Copyright (c) 2026 Mohamed Gamil. All Rights Reserved.

@Composable
fun OnboardingScreen(onDone: () -> Unit) {
    val r3 = LocalR3.current
    var page by remember { mutableIntStateOf(0) }
    val ctx = LocalContext.current
    val perms = rememberLauncherForActivityResult(ActivityResultContracts.RequestMultiplePermissions()) { onDone() }
    val pages = listOf(
        R.string.onb_title_1 to R.string.onb_body_1,
        R.string.onb_title_2 to R.string.onb_body_2,
        R.string.onb_title_3 to R.string.onb_body_3,
    )
    Column(
        Modifier.fillMaxSize().padding(28.dp),
        horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center,
    ) {
        androidx.compose.foundation.Image(
            androidx.compose.ui.res.painterResource(R.drawable.r3_logo), null,
            modifier = Modifier.size(120.dp).clip(androidx.compose.foundation.shape.RoundedCornerShape(26.dp)),
        )
        Text(stringResource(R.string.app_name), color = r3.primary, fontSize = 36.sp, modifier = Modifier.padding(top = 8.dp))
        Text(stringResource(R.string.tagline), color = r3.subtleText, fontSize = 14.sp, modifier = Modifier.padding(bottom = 36.dp))
        Column(Modifier.glass().padding(24.dp).fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
            Text(stringResource(pages[page].first), color = r3.text, fontSize = 22.sp)
            Text(stringResource(pages[page].second), color = r3.subtleText, fontSize = 15.sp, modifier = Modifier.padding(top = 10.dp))
        }
        Row(Modifier.padding(vertical = 18.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            pages.indices.forEach { i ->
                Box(Modifier.size(if (i == page) 22.dp else 8.dp, 8.dp).glass(androidx.compose.foundation.shape.RoundedCornerShape(4.dp), if (i == page) 4f else 1f))
            }
        }
        if (page < pages.lastIndex) {
            GoldButton(stringResource(R.string.next), { page++ })
        } else {
            GoldButton(stringResource(R.string.grant_access), {
                val list = ArrayList(Permissions.mediaPermissions().toList())
                Permissions.notificationPermission()?.let { list += it }
                perms.launch(list.toTypedArray())
            })
        }
        TextButton(onClick = onDone) { Text(stringResource(R.string.skip), color = r3.subtleText) }
    }
}

private enum class Tab(val label: Int) {
    SONGS(R.string.tab_songs), ALBUMS(R.string.tab_albums), ARTISTS(R.string.tab_artists), FOLDERS(R.string.tab_folders),
    FAVORITES(R.string.tab_favorites), RECENT(R.string.tab_recent), ADDED(R.string.tab_added),
    MOST(R.string.tab_most), VIDEOS(R.string.tab_videos),
}

@Composable
fun HomeScreen(nav: NavHostController) {
    val vm: LibraryViewModel = hiltViewModel()
    val player: PlayerViewModel = hiltViewModel()
    val ctx = LocalContext.current
    val r3 = LocalR3.current
    var tab by remember { mutableStateOf(Tab.SONGS) }
    var searching by remember { mutableStateOf(false) }
    var hasAccess by remember { mutableStateOf(Permissions.hasAudioAccess(ctx)) }
    val loaded by vm.loaded.collectAsStateWithLifecycle()
    val scanning by vm.scanning.collectAsStateWithLifecycle()
    val query by vm.query.collectAsStateWithLifecycle()
    val selected by vm.selected.collectAsStateWithLifecycle()
    val songs by vm.songs.collectAsStateWithLifecycle()
    val albums by vm.albums.collectAsStateWithLifecycle()
    val artists by vm.artists.collectAsStateWithLifecycle()
    val folders by vm.folders.collectAsStateWithLifecycle()
    val favs by vm.favoriteSongs.collectAsStateWithLifecycle()
    val favVideos by vm.favoriteVideos.collectAsStateWithLifecycle()
    val recent by vm.recentSongs.collectAsStateWithLifecycle()
    val added by vm.addedSongs.collectAsStateWithLifecycle()
    val most by vm.mostPlayedSongs.collectAsStateWithLifecycle()
    val videos by vm.videos.collectAsStateWithLifecycle()
    val recentVideos by vm.recentVideos.collectAsStateWithLifecycle()
    val np by player.state.collectAsStateWithLifecycle()
    var sortMenu by remember { mutableStateOf(false) }
    var playlistPicker by remember { mutableStateOf<List<Song>?>(null) }
    val favKeys by vm.favoriteKeys.collectAsStateWithLifecycle()
    val actions = rememberMediaActions(onChanged = { vm.clearSelection(); vm.refresh() })
    fun openSongSheet(s: Song) {
        val fav = "a:${s.id}" in favKeys
        actions.sheet = SheetRequest(
            listOf(s.toRef()),
            listOf(
                SheetAction(R.string.play_next) { vm.playNext(listOf(s)) },
                SheetAction(R.string.add_to_queue) { vm.addToQueue(listOf(s)) },
                SheetAction(R.string.add_to_playlist) { playlistPicker = listOf(s) },
                SheetAction(if (fav) R.string.remove_favorite else R.string.add_favorite) { vm.toggleFavoriteSong(s) },
                SheetAction(R.string.set_ringtone) { nav.navigate(Routes.ringtone(s.id)) },
                SheetAction(R.string.select_item) { vm.toggleSelect(s.id) },
            ),
        )
    }

    val permLauncher = rememberLauncherForActivityResult(ActivityResultContracts.RequestMultiplePermissions()) {
        hasAccess = Permissions.hasAudioAccess(ctx)
        vm.refresh()
    }

    LaunchedEffect(hasAccess) {
        vm.startObserving()
        if (hasAccess && !loaded) vm.refresh()
    }

    ScreenScaffold(
        title = if (selected.isNotEmpty()) stringResource(R.string.selected_count, selected.size) else stringResource(R.string.app_name),
        onBack = null,
        actions = {
            if (selected.isNotEmpty()) {
                val chosen = songs.filter { it.id in selected }
                R3IconButton(Icons.Rounded.SelectAll, { vm.selectAll(songs.map { it.id }) }, description = stringResource(R.string.select_all))
                R3IconButton(Icons.Rounded.PlaylistAdd, { playlistPicker = chosen }, description = stringResource(R.string.add_to_playlist))
                R3IconButton(Icons.Rounded.ContentCopy, { actions.startTransfer(chosen.map { it.toRef() }, move = false) }, description = stringResource(R.string.copy_to))
                R3IconButton(Icons.Rounded.DriveFileMove, { actions.startTransfer(chosen.map { it.toRef() }, move = true) }, description = stringResource(R.string.move_to))
                R3IconButton(Icons.Rounded.Delete, { actions.confirmDelete = chosen.map { it.toRef() } }, description = stringResource(R.string.delete))
                R3IconButton(Icons.Rounded.Close, { vm.clearSelection() }, description = stringResource(R.string.cancel))
            } else {
                R3IconButton(Icons.Rounded.Search, { searching = !searching; if (!searching) vm.query.value = "" }, description = stringResource(R.string.search))
                Box {
                    R3IconButton(Icons.Rounded.Sort, { sortMenu = true }, description = stringResource(R.string.sort))
                    DropdownMenu(sortMenu, { sortMenu = false }) {
                        listOf(SortBy.NAME to R.string.sort_name, SortBy.DATE to R.string.sort_date, SortBy.DURATION to R.string.sort_duration, SortBy.ARTIST to R.string.sort_artist)
                            .forEach { (by, label) ->
                                DropdownMenuItem(text = { Text(stringResource(label)) }, onClick = { vm.setSort(by); sortMenu = false })
                            }
                    }
                }
                R3IconButton(Icons.Rounded.Refresh, { vm.refresh() }, description = stringResource(R.string.rescan))
            }
        },
    ) {
        Column(Modifier.fillMaxSize()) {
            if (searching) {
                OutlinedTextField(
                    value = query, onValueChange = { vm.query.value = it }, singleLine = true,
                    placeholder = { Text(stringResource(R.string.search_hint)) },
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp),
                )
            }
            LazyRow(contentPadding = androidx.compose.foundation.layout.PaddingValues(horizontal = 16.dp, vertical = 8.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(Tab.entries.filter { it != Tab.VIDEOS }) { t -> R3Chip(stringResource(t.label), tab == t) { tab = t } }
            }
            Box(Modifier.weight(1f)) {
                when {
                    !hasAccess -> EmptyState(stringResource(R.string.no_permission)) {
                        GoldButton(stringResource(R.string.grant_access), { permLauncher.launch(Permissions.mediaPermissions()) })
                    }
                    !loaded || (scanning && songs.isEmpty()) -> EmptyState(stringResource(R.string.scanning))
                    else -> when (tab) {
                        Tab.SONGS -> SongList(songs, np.mediaId, selected, vm, nav, playlistPicker = { playlistPicker = it }, onMore = { openSongSheet(it) }, header = true)
                        Tab.ALBUMS -> GroupList(albums, "album", nav)
                        Tab.ARTISTS -> GroupList(artists, "artist", nav)
                        Tab.FOLDERS -> GroupList(folders, "folder", nav)
                        Tab.FAVORITES -> Column {
                            SongList(favs, np.mediaId, selected, vm, nav, { playlistPicker = it }, { openSongSheet(it) }, modifier = Modifier.weight(1f))
                            if (favVideos.isNotEmpty()) VideoList(favVideos, nav, Modifier.weight(1f))
                        }
                        Tab.RECENT -> Column {
                            SongList(recent, np.mediaId, selected, vm, nav, { playlistPicker = it }, { openSongSheet(it) }, modifier = Modifier.weight(1f))
                            if (recentVideos.isNotEmpty()) VideoList(recentVideos, nav, Modifier.weight(1f))
                        }
                        Tab.ADDED -> SongList(added, np.mediaId, selected, vm, nav, { playlistPicker = it }, { openSongSheet(it) })
                        Tab.MOST -> SongList(most, np.mediaId, selected, vm, nav, { playlistPicker = it }, { openSongSheet(it) })
                        Tab.VIDEOS -> VideosTab(nav)
                    }
                }
            }
        }
    }

    playlistPicker?.let { chosen ->
        PlaylistPickerDialog(vm, chosen, onDismiss = { playlistPicker = null; vm.clearSelection() })
    }

    MediaActionsHost(actions)
}

@Composable
private fun PlaylistPickerDialog(vm: LibraryViewModel, songs: List<Song>, onDismiss: () -> Unit) {
    val r3 = LocalR3.current
    val playlists by vm.playlists.collectAsStateWithLifecycle()
    var creating by remember { mutableStateOf(false) }
    var name by remember { mutableStateOf("") }
    AlertDialog(
        onDismissRequest = onDismiss, containerColor = r3.background,
        title = { Text(stringResource(R.string.add_to_playlist), color = r3.text) },
        confirmButton = { TextButton(onDismiss) { Text(stringResource(R.string.close)) } },
        text = {
            Column {
                if (creating) {
                    OutlinedTextField(name, { name = it }, singleLine = true, label = { Text(stringResource(R.string.playlist_name)) })
                    TextButton({ if (name.isNotBlank()) { vm.createPlaylist(name, songs); onDismiss() } }) { Text(stringResource(R.string.create)) }
                } else {
                    ActionRow(stringResource(R.string.new_playlist)) { creating = true }
                    playlists.forEach { p -> ActionRow(p.playlist.name, "${p.items.size}") { vm.addToPlaylist(p.playlist.id, songs); onDismiss() } }
                }
            }
        },
    )
}

@Composable
fun SongList(
    list: List<Song>, currentId: String?, selected: Set<Long>, vm: LibraryViewModel, nav: NavHostController,
    playlistPicker: (List<Song>) -> Unit, onMore: (Song) -> Unit, modifier: Modifier = Modifier, header: Boolean = false,
) {
    val r3 = LocalR3.current
    if (list.isEmpty()) { EmptyState(stringResource(R.string.empty_list)); return }
    LazyColumn(modifier.fillMaxSize(), contentPadding = androidx.compose.foundation.layout.PaddingValues(horizontal = 12.dp, vertical = 4.dp)) {
        if (header) item {
            Row(Modifier.fillMaxWidth().padding(bottom = 6.dp), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                GoldButton(stringResource(R.string.play_all), { vm.playSongs(list, 0) }, Modifier.weight(1f))
                GoldButton(stringResource(R.string.shuffle), { vm.playSongs(list, (list.indices).random(), shuffle = true) }, Modifier.weight(1f))
            }
        }
        itemsIndexed(list, key = { _, s -> s.id }) { i, s ->
            SongRow(
                s, isCurrent = s.id.toString() == currentId, selected = s.id in selected,
                onClick = { if (selected.isNotEmpty()) vm.toggleSelect(s.id) else { vm.playSongs(list, i) } },
                onLongClick = { if (selected.isNotEmpty()) vm.toggleSelect(s.id) else onMore(s) },
                onMore = { onMore(s) },
            )
        }
    }
}

@Composable
fun GroupList(groups: List<Group>, kind: String, nav: NavHostController) {
    val r3 = LocalR3.current
    if (groups.isEmpty()) { EmptyState(stringResource(R.string.empty_list)); return }
    LazyColumn(Modifier.fillMaxSize(), contentPadding = androidx.compose.foundation.layout.PaddingValues(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        items(groups, key = { it.key }) { g ->
            Row(
                Modifier.fillMaxWidth().glass().clickable { nav.navigate(Routes.group(kind, g.key)) }.padding(10.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                ArtImage(g.artUri, Modifier.size(56.dp))
                Column(Modifier.weight(1f).padding(horizontal = 12.dp)) {
                    Text(g.title, color = r3.text, fontSize = 16.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    Text("${g.songs.size} • ${g.subtitle}", color = r3.subtleText, fontSize = 12.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
            }
        }
    }
}

@OptIn(androidx.compose.foundation.ExperimentalFoundationApi::class)
@Composable
fun VideoList(
    list: List<VideoItem>, nav: NavHostController, modifier: Modifier = Modifier,
    selected: Set<Long> = emptySet(), onLongClick: ((VideoItem) -> Unit)? = null, onToggle: ((VideoItem) -> Unit)? = null,
) {
    val r3 = LocalR3.current
    LazyColumn(modifier.fillMaxWidth(), contentPadding = androidx.compose.foundation.layout.PaddingValues(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
        items(list, key = { "v" + it.id }) { v ->
            val isSel = v.id in selected
            Row(
                Modifier.fillMaxWidth().glass()
                    .then(if (isSel) Modifier.background(r3.primary.copy(alpha = 0.20f)) else Modifier)
                    .combinedClickable(
                        onClick = { if (selected.isNotEmpty() && onToggle != null) onToggle(v) else nav.navigate(Routes.video(v.id)) },
                        onLongClick = { if (onLongClick != null) { if (selected.isNotEmpty() && onToggle != null) onToggle(v) else onLongClick(v) } },
                    ).padding(10.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                VideoThumb(v.uri, Modifier.size(96.dp, 60.dp))
                Column(Modifier.weight(1f).padding(horizontal = 12.dp)) {
                    Text(v.title, color = r3.text, fontSize = 14.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    Text("${LibraryOps.formatDuration(v.durationMs)} • ${v.width}x${v.height}", color = r3.subtleText, fontSize = 12.sp)
                }
                if (isSel) Icon(Icons.Rounded.CheckCircle, null, tint = r3.primary)
            }
        }
    }
}

@Composable
private fun VideosTab(nav: NavHostController) {
    val vm: LibraryViewModel = hiltViewModel()
    val folders by vm.videoFolders.collectAsStateWithLifecycle()
    val videos by vm.videos.collectAsStateWithLifecycle()
    var folder by remember { mutableStateOf<String?>(null) }
    if (videos.isEmpty()) { EmptyState(stringResource(R.string.empty_list)); return }
    Column {
        LazyRow(contentPadding = androidx.compose.foundation.layout.PaddingValues(horizontal = 16.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            item { R3Chip(stringResource(R.string.all_videos), folder == null) { folder = null } }
            items(folders) { g -> R3Chip(g.title, folder == g.key) { folder = g.key } }
        }
        val shown = folder?.let { k -> folders.firstOrNull { it.key == k }?.videos } ?: videos
        VideoList(shown, nav, Modifier.weight(1f))
    }
}
