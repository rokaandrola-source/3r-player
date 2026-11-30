package com.mohamedgamil.r3player.ui.screens

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.combinedClickable
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.DriveFileMove
import androidx.compose.material.icons.rounded.SelectAll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.GridView
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.ViewList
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
import androidx.compose.ui.graphics.Color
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
import com.mohamedgamil.r3player.domain.model.VideoItem
import com.mohamedgamil.r3player.ui.components.EmptyState
import com.mohamedgamil.r3player.ui.components.GoldButton
import com.mohamedgamil.r3player.ui.components.R3Chip
import com.mohamedgamil.r3player.ui.components.R3IconButton
import com.mohamedgamil.r3player.ui.components.VideoThumb
import com.mohamedgamil.r3player.ui.components.glass
import com.mohamedgamil.r3player.ui.theme.LocalR3
import com.mohamedgamil.r3player.ui.viewmodel.LibraryViewModel

// 3R Player - Copyright (c) 2026 Mohamed Gamil. All Rights Reserved.

/** Videos tab: every video shows a real frame as its thumbnail, in a grid or a list. */
@Composable
fun VideosScreen(nav: NavHostController) {
    val vm: LibraryViewModel = hiltViewModel()
    val ctx = LocalContext.current
    val videos by vm.videos.collectAsStateWithLifecycle()
    val folders by vm.videoFolders.collectAsStateWithLifecycle()
    val loaded by vm.loaded.collectAsStateWithLifecycle()
    val selected by vm.selectedVideos.collectAsStateWithLifecycle()
    val actions = rememberMediaActions(onChanged = { vm.clearVideoSelection(); vm.refresh() })
    fun openSheet(v: VideoItem) {
        actions.sheet = SheetRequest(listOf(v.toRef()), listOf(SheetAction(R.string.select_item) { vm.toggleSelectVideo(v.id) }))
    }
    var folder by remember { mutableStateOf<String?>(null) }
    var grid by remember { mutableStateOf(true) }
    var hasAccess by remember { mutableStateOf(Permissions.hasVideoAccess(ctx)) }

    val permLauncher = rememberLauncherForActivityResult(ActivityResultContracts.RequestMultiplePermissions()) {
        hasAccess = Permissions.hasVideoAccess(ctx)
        vm.refresh()
    }
    LaunchedEffect(hasAccess) {
        vm.startObserving()
        if (hasAccess && !loaded) vm.refresh()
    }

    ScreenScaffold(
        if (selected.isNotEmpty()) stringResource(R.string.selected_count, selected.size) else stringResource(R.string.tab_videos), null,
        actions = {
            if (selected.isNotEmpty()) {
                val chosen = videos.filter { it.id in selected }.map { it.toRef() }
                R3IconButton(Icons.Rounded.SelectAll, { vm.selectAllVideos(videos.map { it.id }) }, description = stringResource(R.string.select_all))
                R3IconButton(Icons.Rounded.ContentCopy, { actions.startTransfer(chosen, move = false) }, description = stringResource(R.string.copy_to))
                R3IconButton(Icons.Rounded.DriveFileMove, { actions.startTransfer(chosen, move = true) }, description = stringResource(R.string.move_to))
                R3IconButton(Icons.Rounded.Delete, { actions.confirmDelete = chosen }, description = stringResource(R.string.delete))
                R3IconButton(Icons.Rounded.Close, { vm.clearVideoSelection() }, description = stringResource(R.string.cancel))
            } else {
            R3IconButton(
                if (grid) Icons.Rounded.ViewList else Icons.Rounded.GridView, { grid = !grid },
                description = stringResource(if (grid) R.string.view_list else R.string.view_grid),
            )
            R3IconButton(Icons.Rounded.Refresh, { vm.refresh() }, description = stringResource(R.string.rescan))
            }
        },
    ) {
        when {
            !hasAccess -> EmptyState(stringResource(R.string.no_permission)) {
                GoldButton(stringResource(R.string.grant_access), { permLauncher.launch(Permissions.mediaPermissions()) })
            }
            videos.isEmpty() -> EmptyState(stringResource(if (loaded) R.string.empty_list else R.string.scanning))
            else -> Column(Modifier.fillMaxSize()) {
                LazyRow(
                    contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    item { R3Chip(stringResource(R.string.all_videos), folder == null) { folder = null } }
                    items(folders) { g -> R3Chip(g.title, folder == g.key) { folder = g.key } }
                }
                val shown = folder?.let { k -> folders.firstOrNull { it.key == k }?.videos } ?: videos
                if (grid) VideoGrid(shown, nav, selected, { openSheet(it) }, { vm.toggleSelectVideo(it.id) }, Modifier.weight(1f))
                else VideoList(shown, nav, Modifier.weight(1f), selected, { openSheet(it) }, { vm.toggleSelectVideo(it.id) })
            }
        }
    }
    MediaActionsHost(actions)
}

@OptIn(androidx.compose.foundation.ExperimentalFoundationApi::class)
@Composable
private fun VideoGrid(
    list: List<VideoItem>, nav: NavHostController, selected: Set<Long>,
    onLongClick: (VideoItem) -> Unit, onToggle: (VideoItem) -> Unit, modifier: Modifier = Modifier,
) {
    val r3 = LocalR3.current
    LazyVerticalGrid(
        columns = GridCells.Fixed(2), modifier = modifier.fillMaxWidth(),
        contentPadding = PaddingValues(12.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp), verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        items(list, key = { "g" + it.id }) { v ->
            val shape = RoundedCornerShape(18.dp)
            val isSel = v.id in selected
            Column(
                Modifier.fillMaxWidth().glass(shape)
                    .then(if (isSel) Modifier.background(r3.primary.copy(alpha = 0.22f)) else Modifier)
                    .combinedClickable(
                        onClick = { if (selected.isNotEmpty()) onToggle(v) else nav.navigate(Routes.video(v.id)) },
                        onLongClick = { if (selected.isNotEmpty()) onToggle(v) else onLongClick(v) },
                    ),
            ) {
                Box(Modifier.fillMaxWidth().aspectRatio(16f / 10f)) {
                    VideoThumb(v.uri, Modifier.fillMaxSize(), RoundedCornerShape(0.dp))
                    if (isSel) Icon(Icons.Rounded.CheckCircle, null, tint = r3.primary, modifier = Modifier.align(Alignment.TopEnd).padding(6.dp).size(24.dp))
                    Box(
                        Modifier.align(Alignment.Center).size(40.dp).clip(CircleShape).background(Color.Black.copy(alpha = 0.45f)),
                        contentAlignment = Alignment.Center,
                    ) { Icon(Icons.Rounded.PlayArrow, null, tint = Color.White, modifier = Modifier.size(26.dp)) }
                    Text(
                        LibraryOps.formatDuration(v.durationMs), color = Color.White, fontSize = 11.sp,
                        modifier = Modifier.align(Alignment.BottomEnd).padding(6.dp)
                            .clip(RoundedCornerShape(6.dp)).background(Color.Black.copy(alpha = 0.6f))
                            .padding(horizontal = 6.dp, vertical = 2.dp),
                    )
                }
                Column(Modifier.padding(horizontal = 10.dp, vertical = 8.dp)) {
                    Text(v.title, color = r3.text, fontSize = 13.sp, maxLines = 2, overflow = TextOverflow.Ellipsis)
                    Text(
                        "${v.width}x${v.height} • ${LibraryOps.formatSize(v.sizeBytes)}", color = r3.subtleText,
                        fontSize = 11.sp, maxLines = 1, overflow = TextOverflow.Ellipsis,
                    )
                }
            }
        }
    }
}
