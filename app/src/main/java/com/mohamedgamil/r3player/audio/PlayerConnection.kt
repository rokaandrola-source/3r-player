package com.mohamedgamil.r3player.audio

import android.content.ComponentName
import android.content.Context
import android.net.Uri
import android.os.Bundle
import androidx.media3.common.MediaItem
import androidx.media3.common.MediaMetadata
import androidx.media3.common.Player
import androidx.media3.session.MediaController
import androidx.media3.session.SessionToken
import com.google.common.util.concurrent.ListenableFuture
import com.google.common.util.concurrent.MoreExecutors
import com.mohamedgamil.r3player.data.media.LibraryRepository
import com.mohamedgamil.r3player.data.settings.SessionStore
import com.mohamedgamil.r3player.data.settings.SettingsRepository
import com.mohamedgamil.r3player.domain.model.NowPlayingState
import com.mohamedgamil.r3player.domain.model.QueueEntry
import com.mohamedgamil.r3player.domain.model.Song
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import javax.inject.Inject
import javax.inject.Singleton

// 3R Player - Copyright (c) 2026 Mohamed Gamil. All Rights Reserved.

/** UI-side handle to the playback service (via a Media3 MediaController). */
@Singleton
class PlayerConnection @Inject constructor(
    @ApplicationContext private val ctx: Context,
    private val settingsRepo: SettingsRepository,
    private val library: LibraryRepository,
    private val sessionStore: SessionStore,
) {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private var controller: MediaController? = null
    private var future: ListenableFuture<MediaController>? = null
    private var queueCache: List<QueueEntry> = emptyList()
    private var ticker: Job? = null
    private var restored = false
    @Volatile private var externalRequested = false

    private val _state = MutableStateFlow(NowPlayingState())
    val state: StateFlow<NowPlayingState> = _state.asStateFlow()

    private val listener = object : Player.Listener {
        override fun onEvents(player: Player, events: Player.Events) {
            if (events.contains(Player.EVENT_TIMELINE_CHANGED)) queueCache = buildQueue(player)
            publish()
            if (events.contains(Player.EVENT_IS_PLAYING_CHANGED)) restartTicker()
        }
    }

    fun connect() {
        if (future != null) return
        val token = SessionToken(ctx, ComponentName(ctx, PlaybackService::class.java))
        val f = MediaController.Builder(ctx, token).buildAsync()
        future = f
        f.addListener({
            val c = try { f.get() } catch (_: Exception) { future = null; return@addListener }
            controller = c
            c.addListener(listener)
            queueCache = buildQueue(c)
            publish()
            restartTicker()
            scope.launch { restoreLastSession() }
        }, MoreExecutors.directExecutor())
    }

    private fun buildQueue(p: Player): List<QueueEntry> =
        (0 until p.mediaItemCount).map {
            val item = p.getMediaItemAt(it)
            QueueEntry(
                item.mediaId,
                item.mediaMetadata.title?.toString() ?: "",
                item.mediaMetadata.artist?.toString() ?: "",
                item.mediaMetadata.artworkUri?.toString(),
            )
        }

    private fun publish() {
        val c = controller ?: return
        val md = c.mediaMetadata
        _state.value = NowPlayingState(
            connected = true,
            hasMedia = c.mediaItemCount > 0,
            mediaId = c.currentMediaItem?.mediaId,
            title = md.title?.toString() ?: "",
            artist = md.artist?.toString() ?: "",
            artUri = md.artworkUri?.toString(),
            path = c.currentMediaItem?.mediaMetadata?.extras?.getString("path"),
            isPlaying = c.isPlaying,
            positionMs = c.currentPosition.coerceAtLeast(0),
            durationMs = c.duration.takeIf { it > 0 } ?: 0,
            shuffle = c.shuffleModeEnabled,
            repeatMode = c.repeatMode,
            speed = c.playbackParameters.speed,
            queue = queueCache,
            queueIndex = c.currentMediaItemIndex,
        )
    }

    private fun restartTicker() {
        ticker?.cancel()
        ticker = scope.launch {
            while (true) {
                val c = controller ?: break
                _state.value = _state.value.copy(
                    positionMs = c.currentPosition.coerceAtLeast(0),
                    durationMs = c.duration.takeIf { it > 0 } ?: _state.value.durationMs,
                )
                if (!c.isPlaying) break
                delay(500)
            }
        }
    }

    private suspend fun restoreLastSession() {
        val c = controller ?: return
        if (restored || c.mediaItemCount > 0) return
        restored = true
        val s = settingsRepo.current()
        if (!s.resumeOnStart) return
        val saved = sessionStore.load() ?: return
        library.loaded.first { it }
        val byId = library.songs.value.associateBy { it.id.toString() }
        val currentId = saved.ids.getOrNull(saved.index)
        val songs = saved.ids.mapNotNull { byId[it] }
        if (songs.isEmpty()) return
        val idx = songs.indexOfFirst { it.id.toString() == currentId }.coerceAtLeast(0)
        val items = withContext(Dispatchers.Default) { songs.map { toItem(it, s.lockScreenArtwork) } }
        if (externalRequested || c.mediaItemCount > 0) return   // a file opened from outside wins over the old session
        c.setMediaItems(items, idx, saved.positionMs)
        c.prepare()   // does NOT start playback
    }

    fun toItem(song: Song, withArt: Boolean): MediaItem =
        MediaItem.Builder()
            .setMediaId(song.id.toString())
            .setUri(song.uri)
            .setMediaMetadata(
                MediaMetadata.Builder()
                    .setTitle(song.title)
                    .setArtist(song.artist)
                    .setAlbumTitle(song.album)
                    .setArtworkUri(if (withArt) Uri.parse(song.artUri) else null)
                    .setExtras(Bundle().apply { putString("path", song.path) })
                    .build()
            )
            .build()

    fun playSongs(list: List<Song>, startIndex: Int, shuffle: Boolean = false) {
        scope.launch {
            val c = controller ?: return@launch
            val s = settingsRepo.current()
            val items = withContext(Dispatchers.Default) { list.map { toItem(it, s.lockScreenArtwork) } }
            c.setMediaItems(items, startIndex.coerceIn(0, (items.size - 1).coerceAtLeast(0)), 0)
            c.shuffleModeEnabled = shuffle
            c.prepare()
            c.play()
        }
    }

    /** Plays a file opened from another app / the file manager ("Open with"), outside the library. */
    fun playExternal(uri: Uri, title: String?) {
        externalRequested = true
        scope.launch {
            var tries = 0
            while (controller == null && tries < 60) { delay(100); tries++ }   // service may still be starting
            val c = controller ?: return@launch
            val item = MediaItem.Builder()
                .setMediaId(uri.toString())
                .setUri(uri)
                .setMediaMetadata(MediaMetadata.Builder().setTitle(title ?: uri.lastPathSegment ?: "").build())
                .build()
            c.setMediaItems(listOf(item), 0, 0)
            c.prepare()
            c.play()
        }
    }

    fun addNext(songs: List<Song>) = insert(songs, next = true)
    fun addToQueue(songs: List<Song>) = insert(songs, next = false)

    private fun insert(songs: List<Song>, next: Boolean) {
        scope.launch {
            val c = controller ?: return@launch
            val s = settingsRepo.current()
            val items = songs.map { toItem(it, s.lockScreenArtwork) }
            if (c.mediaItemCount == 0) {
                c.setMediaItems(items); c.prepare(); c.play()
            } else if (next) c.addMediaItems(c.currentMediaItemIndex + 1, items)
            else c.addMediaItems(items)
        }
    }

    /**
     * Closes the player completely: stops playback, empties the queue and forgets the saved session, so the
     * mini player disappears, the notification goes away and nothing resumes when the app is opened again.
     */
    fun closePlayer() {
        scope.launch {
            restored = true   // never auto-restore the old session in this process
            val c = controller
            if (c != null) {
                c.clearMediaItems()
                c.stop()
                queueCache = emptyList()
                publish()
            }
            sessionStore.clear()
            delay(700)        // a save triggered by the stop event may still be in flight
            sessionStore.clear()
        }
    }

    fun pause() { controller?.pause() }
    fun togglePlay() { controller?.let { if (it.isPlaying) it.pause() else it.play() } }
    fun next() { controller?.seekToNextMediaItem() }
    fun previous() { controller?.seekToPrevious() }
    fun seekTo(ms: Long) { controller?.seekTo(ms); publish() }
    fun setShuffle(on: Boolean) { controller?.shuffleModeEnabled = on }
    fun cycleRepeat() {
        controller?.let {
            it.repeatMode = when (it.repeatMode) {
                Player.REPEAT_MODE_OFF -> Player.REPEAT_MODE_ALL
                Player.REPEAT_MODE_ALL -> Player.REPEAT_MODE_ONE
                else -> Player.REPEAT_MODE_OFF
            }
        }
    }
    fun setSpeed(speed: Float) { controller?.setPlaybackSpeed(speed) }
    fun skipTo(index: Int) { controller?.let { it.seekToDefaultPosition(index); it.play() } }
    fun removeFromQueue(index: Int) { controller?.removeMediaItem(index) }
    fun moveInQueue(from: Int, to: Int) {
        controller?.let { if (to in 0 until it.mediaItemCount) it.moveMediaItem(from, to) }
    }
}
