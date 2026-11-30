package com.mohamedgamil.r3player.domain.model

// 3R Player - Copyright (c) 2026 Mohamed Gamil. All Rights Reserved.

data class Song(
    val id: Long,
    val title: String,
    val artist: String,
    val album: String,
    val albumId: Long,
    val durationMs: Long,
    val uri: String,
    val path: String,
    val folderPath: String,
    val dateAddedSec: Long,
    val sizeBytes: Long,
    val mime: String,
) {
    val folderName: String get() = folderPath.substringAfterLast('/').ifBlank { "/" }
    val artUri: String get() = "content://media/external/audio/albumart/$albumId"
}

data class VideoItem(
    val id: Long,
    val title: String,
    val durationMs: Long,
    val uri: String,
    val path: String,
    val folderPath: String,
    val dateAddedSec: Long,
    val sizeBytes: Long,
    val mime: String,
    val width: Int,
    val height: Int,
) {
    val folderName: String get() = folderPath.substringAfterLast('/').ifBlank { "/" }
}

enum class SortBy { NAME, DATE, DURATION, ARTIST }

data class Group(
    val key: String,
    val title: String,
    val subtitle: String,
    val songs: List<Song>,
    val artUri: String?,
)

data class VideoGroup(val key: String, val title: String, val videos: List<VideoItem>)

data class QueueEntry(
    val mediaId: String,
    val title: String,
    val artist: String,
    val artUri: String?,
)

data class NowPlayingState(
    val connected: Boolean = false,
    val hasMedia: Boolean = false,
    val mediaId: String? = null,
    val title: String = "",
    val artist: String = "",
    val artUri: String? = null,
    val path: String? = null,
    val isPlaying: Boolean = false,
    val positionMs: Long = 0,
    val durationMs: Long = 0,
    val shuffle: Boolean = false,
    val repeatMode: Int = 0,
    val speed: Float = 1f,
    val queue: List<QueueEntry> = emptyList(),
    val queueIndex: Int = 0,
)

data class LrcLine(val timeMs: Long, val text: String)
