package com.mohamedgamil.r3player.domain

import com.mohamedgamil.r3player.domain.model.Group
import com.mohamedgamil.r3player.domain.model.LrcLine
import com.mohamedgamil.r3player.domain.model.SortBy
import com.mohamedgamil.r3player.domain.model.Song
import com.mohamedgamil.r3player.domain.model.VideoGroup
import com.mohamedgamil.r3player.domain.model.VideoItem
import java.util.Locale

// 3R Player - Copyright (c) 2026 Mohamed Gamil. All Rights Reserved.

/** Pure functions for sorting / searching / grouping the library (unit-tested). */
object LibraryOps {
    fun sortSongs(list: List<Song>, by: SortBy, ascending: Boolean = true): List<Song> {
        val cmp: Comparator<Song> = when (by) {
            SortBy.NAME -> compareBy<Song, String>(String.CASE_INSENSITIVE_ORDER) { it.title }
            SortBy.DATE -> compareBy<Song> { it.dateAddedSec }
            SortBy.DURATION -> compareBy<Song> { it.durationMs }
            SortBy.ARTIST -> compareBy<Song, String>(String.CASE_INSENSITIVE_ORDER) { it.artist }
        }
        val sorted = list.sortedWith(cmp)
        return if (ascending) sorted else sorted.reversed()
    }

    fun sortVideos(list: List<VideoItem>, by: SortBy, ascending: Boolean = true): List<VideoItem> {
        val cmp: Comparator<VideoItem> = when (by) {
            SortBy.NAME, SortBy.ARTIST -> compareBy<VideoItem, String>(String.CASE_INSENSITIVE_ORDER) { it.title }
            SortBy.DATE -> compareBy<VideoItem> { it.dateAddedSec }
            SortBy.DURATION -> compareBy<VideoItem> { it.durationMs }
        }
        val sorted = list.sortedWith(cmp)
        return if (ascending) sorted else sorted.reversed()
    }

    fun searchSongs(list: List<Song>, query: String): List<Song> {
        val q = query.trim()
        if (q.isEmpty()) return list
        return list.filter {
            it.title.contains(q, true) || it.artist.contains(q, true) || it.album.contains(q, true)
        }
    }

    fun searchVideos(list: List<VideoItem>, query: String): List<VideoItem> {
        val q = query.trim()
        if (q.isEmpty()) return list
        return list.filter { it.title.contains(q, true) }
    }

    fun groupByAlbum(list: List<Song>): List<Group> =
        list.groupBy { it.albumId to it.album }
            .map { (k, v) ->
                Group("album:${k.first}", k.second, v.first().artist, v, v.first().artUri)
            }
            .sortedBy { it.title.lowercase(Locale.ROOT) }

    fun groupByArtist(list: List<Song>): List<Group> =
        list.groupBy { it.artist }
            .map { (k, v) -> Group("artist:$k", k, "${v.size}", v, v.first().artUri) }
            .sortedBy { it.title.lowercase(Locale.ROOT) }

    fun groupByFolder(list: List<Song>): List<Group> =
        list.groupBy { it.folderPath }
            .map { (k, v) -> Group("folder:$k", v.first().folderName, k, v, v.first().artUri) }
            .sortedBy { it.title.lowercase(Locale.ROOT) }

    fun groupVideosByFolder(list: List<VideoItem>): List<VideoGroup> =
        list.groupBy { it.folderPath }
            .map { (k, v) -> VideoGroup("vfolder:$k", v.first().folderName, v) }
            .sortedBy { it.title.lowercase(Locale.ROOT) }

    fun formatDuration(ms: Long): String {
        val total = (ms / 1000).coerceAtLeast(0)
        val h = total / 3600
        val m = (total % 3600) / 60
        val s = total % 60
        return if (h > 0) String.format(Locale.US, "%d:%02d:%02d", h, m, s)
        else String.format(Locale.US, "%02d:%02d", m, s)
    }

    fun formatSize(bytes: Long): String {
        val kb = 1024.0
        val mb = kb * 1024
        val gb = mb * 1024
        return when {
            bytes >= gb -> String.format(Locale.US, "%.2f GB", bytes / gb)
            bytes >= mb -> String.format(Locale.US, "%.1f MB", bytes / mb)
            else -> String.format(Locale.US, "%.0f KB", bytes / kb)
        }
    }
}

/** Minimal LRC parser: "[mm:ss.xx] text" lines, multiple time tags per line supported. */
object LrcParser {
    private val tag = Regex("\\[(\\d{1,3}):(\\d{2})(?:[.:](\\d{1,3}))?]")

    fun parse(text: String): List<LrcLine> {
        val out = ArrayList<LrcLine>()
        for (raw in text.lines()) {
            val matches = tag.findAll(raw).toList()
            if (matches.isEmpty()) continue
            val lyric = raw.substring(matches.last().range.last + 1).trim()
            for (m in matches) {
                val min = m.groupValues[1].toLong()
                val sec = m.groupValues[2].toLong()
                val fracStr = m.groupValues[3]
                val frac = if (fracStr.isEmpty()) 0L else when (fracStr.length) {
                    1 -> fracStr.toLong() * 100
                    2 -> fracStr.toLong() * 10
                    else -> fracStr.take(3).toLong()
                }
                out += LrcLine(min * 60_000 + sec * 1000 + frac, lyric)
            }
        }
        return out.sortedBy { it.timeMs }
    }

    /** Index of the line active at [positionMs], or -1 before the first line. */
    fun activeIndex(lines: List<LrcLine>, positionMs: Long): Int {
        var idx = -1
        for (i in lines.indices) {
            if (lines[i].timeMs <= positionMs) idx = i else break
        }
        return idx
    }
}
