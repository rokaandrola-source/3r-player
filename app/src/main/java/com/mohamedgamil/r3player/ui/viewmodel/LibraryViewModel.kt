package com.mohamedgamil.r3player.ui.viewmodel

import android.content.Context
import android.net.Uri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.mohamedgamil.r3player.audio.PlayerConnection
import com.mohamedgamil.r3player.data.db.FavoriteDao
import com.mohamedgamil.r3player.data.db.FavoriteEntity
import com.mohamedgamil.r3player.data.db.PlayStatEntity
import com.mohamedgamil.r3player.data.db.PlaylistDao
import com.mohamedgamil.r3player.data.db.PlaylistEntity
import com.mohamedgamil.r3player.data.db.PlaylistItemEntity
import com.mohamedgamil.r3player.data.db.StatsDao
import com.mohamedgamil.r3player.data.media.LibraryRepository
import com.mohamedgamil.r3player.domain.LibraryOps
import com.mohamedgamil.r3player.domain.model.Group
import com.mohamedgamil.r3player.domain.model.SortBy
import com.mohamedgamil.r3player.domain.model.Song
import com.mohamedgamil.r3player.domain.model.VideoGroup
import com.mohamedgamil.r3player.domain.model.VideoItem
import dagger.hilt.android.lifecycle.HiltViewModel
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import javax.inject.Inject

// 3R Player - Copyright (c) 2026 Mohamed Gamil. All Rights Reserved.

data class PlaylistUi(val playlist: PlaylistEntity, val items: List<PlaylistItemEntity>)

@HiltViewModel
class LibraryViewModel @Inject constructor(
    @ApplicationContext private val ctx: Context,
    private val library: LibraryRepository,
    private val favoriteDao: FavoriteDao,
    private val playlistDao: PlaylistDao,
    private val statsDao: StatsDao,
    private val player: PlayerConnection,
) : ViewModel() {

    val sortBy = MutableStateFlow(SortBy.NAME)
    val ascending = MutableStateFlow(true)
    val query = MutableStateFlow("")
    val selected = MutableStateFlow<Set<Long>>(emptySet())
    val selectedVideos = MutableStateFlow<Set<Long>>(emptySet())

    val loaded = library.loaded
    val scanning = library.scanning
    val allSongs = library.songs

    private fun <T> Flow2<T>.eager(init: T): StateFlow<T> =
        this.flowOn(Dispatchers.Default).stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), init)

    val songs: StateFlow<List<Song>> =
        combine(library.songs, sortBy, ascending, query) { s, by, asc, q ->
            LibraryOps.searchSongs(LibraryOps.sortSongs(s, by, asc), q)
        }.eager(emptyList())

    val albums: StateFlow<List<Group>> = songs.map { LibraryOps.groupByAlbum(it) }.eager(emptyList())
    val artists: StateFlow<List<Group>> = songs.map { LibraryOps.groupByArtist(it) }.eager(emptyList())
    val folders: StateFlow<List<Group>> = songs.map { LibraryOps.groupByFolder(it) }.eager(emptyList())

    val videos: StateFlow<List<VideoItem>> =
        combine(library.videos, sortBy, ascending, query) { v, by, asc, q ->
            LibraryOps.searchVideos(LibraryOps.sortVideos(v, by, asc), q)
        }.eager(emptyList())
    val videoFolders: StateFlow<List<VideoGroup>> = videos.map { LibraryOps.groupVideosByFolder(it) }.eager(emptyList())

    val favoriteKeys: StateFlow<Set<String>> =
        favoriteDao.observe().map { l -> l.map { it.itemKey }.toSet() }
            .stateIn(viewModelScope, SharingStarted.Eagerly, emptySet())

    private val stats: StateFlow<List<PlayStatEntity>> =
        statsDao.observe().stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())

    val favoriteSongs: StateFlow<List<Song>> =
        combine(songs, favoriteKeys) { s, f -> s.filter { "a:${it.id}" in f } }.eager(emptyList())
    val favoriteVideos: StateFlow<List<VideoItem>> =
        combine(videos, favoriteKeys) { v, f -> v.filter { "v:${it.id}" in f } }.eager(emptyList())

    val recentSongs: StateFlow<List<Song>> = combine(songs, stats) { s, st ->
        val order = st.filter { !it.isVideo }.sortedByDescending { it.lastPlayedAt }.map { it.mediaId }
        val map = s.associateBy { it.id }
        order.mapNotNull { map[it] }
    }.eager(emptyList())

    val mostPlayedSongs: StateFlow<List<Song>> = combine(songs, stats) { s, st ->
        val order = st.filter { !it.isVideo && it.playCount > 0 }.sortedByDescending { it.playCount }.map { it.mediaId }
        val map = s.associateBy { it.id }
        order.mapNotNull { map[it] }
    }.eager(emptyList())

    val addedSongs: StateFlow<List<Song>> =
        library.songs.map { l -> l.sortedByDescending { it.dateAddedSec }.take(100) }.eager(emptyList())

    val recentVideos: StateFlow<List<VideoItem>> = combine(videos, stats) { v, st ->
        val order = st.filter { it.isVideo }.sortedByDescending { it.lastPlayedAt }.map { it.mediaId }
        val map = v.associateBy { it.id }
        order.mapNotNull { map[it] }
    }.eager(emptyList())

    val playlists: StateFlow<List<PlaylistUi>> =
        combine(playlistDao.observePlaylists(), playlistDao.observeItems()) { p, items ->
            val by = items.groupBy { it.playlistId }
            p.map { PlaylistUi(it, by[it.id].orEmpty()) }
        }.stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())

    // ---- actions ----
    fun refresh() = library.refresh()
    fun startObserving() = library.startObserving()

    fun setSort(by: SortBy) {
        if (sortBy.value == by) ascending.value = !ascending.value else { sortBy.value = by; ascending.value = true }
    }

    fun toggleSelect(id: Long) {
        selected.value = if (id in selected.value) selected.value - id else selected.value + id
    }
    fun clearSelection() { selected.value = emptySet() }
    fun selectAll(ids: Collection<Long>) { selected.value = ids.toSet() }

    fun toggleSelectVideo(id: Long) {
        selectedVideos.value = if (id in selectedVideos.value) selectedVideos.value - id else selectedVideos.value + id
    }
    fun clearVideoSelection() { selectedVideos.value = emptySet() }
    fun selectAllVideos(ids: Collection<Long>) { selectedVideos.value = ids.toSet() }

    fun playSongs(list: List<Song>, index: Int, shuffle: Boolean = false) {
        // Record the play right away so "recently played" is correct even if the
        // service-side transition callback is missed on some devices.
        list.getOrNull(index)?.let { s ->
            viewModelScope.launch { statsDao.increment(s.id, false, System.currentTimeMillis()) }
        }
        player.playSongs(list, index, shuffle)
    }
    fun playNext(list: List<Song>) = player.addNext(list)
    fun addToQueue(list: List<Song>) = player.addToQueue(list)

    fun toggleFavoriteSong(song: Song) = toggleFavorite("a:${song.id}", song.id, false)
    fun toggleFavoriteVideo(v: VideoItem) = toggleFavorite("v:${v.id}", v.id, true)

    private fun toggleFavorite(key: String, id: Long, video: Boolean) {
        viewModelScope.launch {
            if (key in favoriteKeys.value) favoriteDao.remove(key)
            else favoriteDao.add(FavoriteEntity(key, id, video, System.currentTimeMillis()))
        }
    }

    fun markVideoPlayed(id: Long) {
        viewModelScope.launch { statsDao.increment(id, true, System.currentTimeMillis()) }
    }

    fun createPlaylist(name: String, songs: List<Song> = emptyList(), onDone: (Long) -> Unit = {}) {
        viewModelScope.launch {
            val id = playlistDao.insertPlaylist(PlaylistEntity(name = name.trim(), createdAt = System.currentTimeMillis()))
            if (songs.isNotEmpty()) addSongsInternal(id, songs)
            onDone(id)
        }
    }

    fun addToPlaylist(playlistId: Long, songs: List<Song>) {
        viewModelScope.launch { addSongsInternal(playlistId, songs) }
    }

    private suspend fun addSongsInternal(playlistId: Long, songs: List<Song>) {
        var pos = playlistDao.maxPosition(playlistId)
        playlistDao.insertItems(songs.map {
            pos += 1
            PlaylistItemEntity(playlistId = playlistId, mediaId = it.id, title = it.title, artist = it.artist, durationMs = it.durationMs, position = pos)
        })
    }

    fun renamePlaylist(id: Long, name: String) { viewModelScope.launch { playlistDao.rename(id, name.trim()) } }
    fun deletePlaylist(id: Long) { viewModelScope.launch { playlistDao.deletePlaylist(id) } }
    fun removeFromPlaylist(itemId: Long) { viewModelScope.launch { playlistDao.deleteItem(itemId) } }

    /** Playlist backup as JSON (title/artist/duration, so it restores on another device too). */
    suspend fun exportPlaylists(uri: Uri): Boolean = withContext(Dispatchers.IO) {
        try {
            val arr = JSONArray()
            playlists.value.forEach { p ->
                arr.put(JSONObject().put("name", p.playlist.name).put("items", JSONArray().apply {
                    p.items.forEach { i ->
                        put(JSONObject().put("title", i.title).put("artist", i.artist).put("durationMs", i.durationMs))
                    }
                }))
            }
            ctx.contentResolver.openOutputStream(uri, "wt")?.use { it.write(arr.toString(2).toByteArray()) } != null
        } catch (_: Exception) { false }
    }

    /** Returns the number of playlists imported, or -1 on error. */
    suspend fun importPlaylists(uri: Uri): Int = withContext(Dispatchers.IO) {
        try {
            val text = ctx.contentResolver.openInputStream(uri)?.use { String(it.readBytes()) } ?: return@withContext -1
            val arr = JSONArray(text)
            val songs = library.songs.value
            val index = songs.groupBy { (it.title + "|" + it.artist).lowercase() }
            var count = 0
            for (i in 0 until arr.length()) {
                val o = arr.getJSONObject(i)
                val id = playlistDao.insertPlaylist(PlaylistEntity(name = o.optString("name", "Playlist"), createdAt = System.currentTimeMillis()))
                val items = o.optJSONArray("items") ?: JSONArray()
                val found = ArrayList<Song>()
                for (j in 0 until items.length()) {
                    val it = items.getJSONObject(j)
                    val key = (it.optString("title") + "|" + it.optString("artist")).lowercase()
                    index[key]?.firstOrNull()?.let { s -> found += s }
                }
                addSongsInternal(id, found)
                count++
            }
            count
        } catch (_: Exception) { -1 }
    }
}

private typealias Flow2<T> = kotlinx.coroutines.flow.Flow<T>
