package com.mohamedgamil.r3player.data.media

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.database.ContentObserver
import android.net.Uri
import android.os.Build
import android.os.Handler
import android.os.Looper
import android.provider.MediaStore
import androidx.core.content.ContextCompat
import com.mohamedgamil.r3player.data.settings.SettingsRepository
import com.mohamedgamil.r3player.domain.model.Song
import com.mohamedgamil.r3player.domain.model.VideoItem
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import javax.inject.Inject
import javax.inject.Singleton

// 3R Player - Copyright (c) 2026 Mohamed Gamil. All Rights Reserved.

object Permissions {
    fun mediaPermissions(): Array<String> =
        if (Build.VERSION.SDK_INT >= 33)
            arrayOf(Manifest.permission.READ_MEDIA_AUDIO, Manifest.permission.READ_MEDIA_VIDEO)
        else arrayOf(Manifest.permission.READ_EXTERNAL_STORAGE)

    fun hasAudioAccess(ctx: Context): Boolean {
        val p = if (Build.VERSION.SDK_INT >= 33) Manifest.permission.READ_MEDIA_AUDIO
        else Manifest.permission.READ_EXTERNAL_STORAGE
        return ContextCompat.checkSelfPermission(ctx, p) == PackageManager.PERMISSION_GRANTED
    }

    fun hasVideoAccess(ctx: Context): Boolean {
        val p = if (Build.VERSION.SDK_INT >= 33) Manifest.permission.READ_MEDIA_VIDEO
        else Manifest.permission.READ_EXTERNAL_STORAGE
        return ContextCompat.checkSelfPermission(ctx, p) == PackageManager.PERMISSION_GRANTED
    }

    fun notificationPermission(): String? =
        if (Build.VERSION.SDK_INT >= 33) Manifest.permission.POST_NOTIFICATIONS else null

    fun hasNotificationAccess(ctx: Context): Boolean {
        val p = notificationPermission() ?: return true
        return ContextCompat.checkSelfPermission(ctx, p) == PackageManager.PERMISSION_GRANTED
    }
}

@Singleton
class MediaStoreScanner @Inject constructor(@ApplicationContext private val ctx: Context) {

    @Suppress("DEPRECATION")
    suspend fun scanAudio(minDurationMs: Long): List<Song> = withContext(Dispatchers.IO) {
        if (!Permissions.hasAudioAccess(ctx)) return@withContext emptyList()
        val out = ArrayList<Song>()
        val uri = MediaStore.Audio.Media.EXTERNAL_CONTENT_URI
        val projection = arrayOf(
            MediaStore.Audio.Media._ID, MediaStore.Audio.Media.TITLE, MediaStore.Audio.Media.ARTIST,
            MediaStore.Audio.Media.ALBUM, MediaStore.Audio.Media.ALBUM_ID, MediaStore.Audio.Media.DURATION,
            MediaStore.Audio.Media.DATA, MediaStore.Audio.Media.DATE_ADDED, MediaStore.Audio.Media.SIZE,
            MediaStore.Audio.Media.MIME_TYPE,
        )
        try {
            ctx.contentResolver.query(
                uri, projection,
                "${MediaStore.Audio.Media.IS_MUSIC} != 0 AND ${MediaStore.Audio.Media.DURATION} >= ?",
                arrayOf(minDurationMs.toString()),
                "${MediaStore.Audio.Media.TITLE} COLLATE NOCASE ASC",
            )?.use { c ->
                val iId = c.getColumnIndexOrThrow(MediaStore.Audio.Media._ID)
                val iTitle = c.getColumnIndexOrThrow(MediaStore.Audio.Media.TITLE)
                val iArtist = c.getColumnIndexOrThrow(MediaStore.Audio.Media.ARTIST)
                val iAlbum = c.getColumnIndexOrThrow(MediaStore.Audio.Media.ALBUM)
                val iAlbumId = c.getColumnIndexOrThrow(MediaStore.Audio.Media.ALBUM_ID)
                val iDur = c.getColumnIndexOrThrow(MediaStore.Audio.Media.DURATION)
                val iData = c.getColumnIndexOrThrow(MediaStore.Audio.Media.DATA)
                val iDate = c.getColumnIndexOrThrow(MediaStore.Audio.Media.DATE_ADDED)
                val iSize = c.getColumnIndexOrThrow(MediaStore.Audio.Media.SIZE)
                val iMime = c.getColumnIndexOrThrow(MediaStore.Audio.Media.MIME_TYPE)
                while (c.moveToNext()) {
                    try {
                        val id = c.getLong(iId)
                        val path = c.getString(iData) ?: ""
                        val artist = c.getString(iArtist)?.takeUnless { it == "<unknown>" } ?: "Unknown"
                        out += Song(
                            id = id,
                            title = c.getString(iTitle) ?: path.substringAfterLast('/'),
                            artist = artist,
                            album = c.getString(iAlbum) ?: "Unknown",
                            albumId = c.getLong(iAlbumId),
                            durationMs = c.getLong(iDur),
                            uri = Uri.withAppendedPath(uri, id.toString()).toString(),
                            path = path,
                            folderPath = path.substringBeforeLast('/', ""),
                            dateAddedSec = c.getLong(iDate),
                            sizeBytes = c.getLong(iSize),
                            mime = c.getString(iMime) ?: "audio/*",
                        )
                    } catch (_: Exception) {
                        // skip corrupt row, keep scanning
                    }
                }
            }
        } catch (_: SecurityException) {
        }
        out
    }

    @Suppress("DEPRECATION")
    suspend fun scanVideo(): List<VideoItem> = withContext(Dispatchers.IO) {
        if (!Permissions.hasVideoAccess(ctx)) return@withContext emptyList()
        val out = ArrayList<VideoItem>()
        val uri = MediaStore.Video.Media.EXTERNAL_CONTENT_URI
        val projection = arrayOf(
            MediaStore.Video.Media._ID, MediaStore.Video.Media.TITLE, MediaStore.Video.Media.DURATION,
            MediaStore.Video.Media.DATA, MediaStore.Video.Media.DATE_ADDED, MediaStore.Video.Media.SIZE,
            MediaStore.Video.Media.MIME_TYPE, MediaStore.Video.Media.WIDTH, MediaStore.Video.Media.HEIGHT,
        )
        try {
            ctx.contentResolver.query(
                uri, projection, null, null, "${MediaStore.Video.Media.TITLE} COLLATE NOCASE ASC",
            )?.use { c ->
                val iId = c.getColumnIndexOrThrow(MediaStore.Video.Media._ID)
                val iTitle = c.getColumnIndexOrThrow(MediaStore.Video.Media.TITLE)
                val iDur = c.getColumnIndexOrThrow(MediaStore.Video.Media.DURATION)
                val iData = c.getColumnIndexOrThrow(MediaStore.Video.Media.DATA)
                val iDate = c.getColumnIndexOrThrow(MediaStore.Video.Media.DATE_ADDED)
                val iSize = c.getColumnIndexOrThrow(MediaStore.Video.Media.SIZE)
                val iMime = c.getColumnIndexOrThrow(MediaStore.Video.Media.MIME_TYPE)
                val iW = c.getColumnIndexOrThrow(MediaStore.Video.Media.WIDTH)
                val iH = c.getColumnIndexOrThrow(MediaStore.Video.Media.HEIGHT)
                while (c.moveToNext()) {
                    try {
                        val id = c.getLong(iId)
                        val path = c.getString(iData) ?: ""
                        out += VideoItem(
                            id = id,
                            title = c.getString(iTitle) ?: path.substringAfterLast('/'),
                            durationMs = c.getLong(iDur),
                            uri = Uri.withAppendedPath(uri, id.toString()).toString(),
                            path = path,
                            folderPath = path.substringBeforeLast('/', ""),
                            dateAddedSec = c.getLong(iDate),
                            sizeBytes = c.getLong(iSize),
                            mime = c.getString(iMime) ?: "video/*",
                            width = c.getInt(iW),
                            height = c.getInt(iH),
                        )
                    } catch (_: Exception) {
                    }
                }
            }
        } catch (_: SecurityException) {
        }
        out
    }
}

/**
 * In-memory cache of the scanned library. It is a singleton, so navigating between screens never re-scans;
 * a re-scan happens only on explicit refresh or when MediaStore reports a change (debounced).
 */
@Singleton
class LibraryRepository @Inject constructor(
    @ApplicationContext private val ctx: Context,
    private val scanner: MediaStoreScanner,
    private val settings: SettingsRepository,
) {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)
    private val mutex = Mutex()

    private val _songs = MutableStateFlow<List<Song>>(emptyList())
    val songs: StateFlow<List<Song>> = _songs.asStateFlow()
    private val _videos = MutableStateFlow<List<VideoItem>>(emptyList())
    val videos: StateFlow<List<VideoItem>> = _videos.asStateFlow()
    private val _loaded = MutableStateFlow(false)
    val loaded: StateFlow<Boolean> = _loaded.asStateFlow()
    private val _scanning = MutableStateFlow(false)
    val scanning: StateFlow<Boolean> = _scanning.asStateFlow()

    private var observing = false
    private var debounce: Job? = null

    fun refresh() {
        scope.launch {
            mutex.withLock {
                _scanning.value = true
                try {
                    val s = settings.current()
                    val audio = scanner.scanAudio(s.minDurationSec * 1000L)
                    val video = if (s.includeVideos) scanner.scanVideo() else emptyList()
                    _songs.value = audio
                    _videos.value = video
                } finally {
                    _loaded.value = true
                    _scanning.value = false
                }
            }
        }
    }

    fun startObserving() {
        if (observing) return
        observing = true
        val observer = object : ContentObserver(Handler(Looper.getMainLooper())) {
            override fun onChange(selfChange: Boolean) {
                debounce?.cancel()
                debounce = scope.launch {
                    delay(1500)
                    if (settings.current().autoRescan) refresh()
                }
            }
        }
        ctx.contentResolver.registerContentObserver(MediaStore.Audio.Media.EXTERNAL_CONTENT_URI, true, observer)
        ctx.contentResolver.registerContentObserver(MediaStore.Video.Media.EXTERNAL_CONTENT_URI, true, observer)
    }
}
