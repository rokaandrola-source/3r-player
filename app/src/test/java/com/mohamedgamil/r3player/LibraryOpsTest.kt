package com.mohamedgamil.r3player

import com.mohamedgamil.r3player.domain.LibraryOps
import com.mohamedgamil.r3player.domain.model.SortBy
import com.mohamedgamil.r3player.domain.model.Song
import org.junit.Assert.assertEquals
import org.junit.Test

// 3R Player - Copyright (c) 2026 Mohamed Gamil. All Rights Reserved.
class LibraryOpsTest {
    private fun song(id: Long, title: String, artist: String, album: String = "A", albumId: Long = 1, dur: Long = 1000, date: Long = 0, folder: String = "/m/x") =
        Song(id, title, artist, album, albumId, dur, "content://$id", "$folder/$title.mp3", folder, date, 10, "audio/mpeg")

    private val list = listOf(
        song(1, "banana", "Zed", dur = 300, date = 5),
        song(2, "Apple", "Amr", dur = 100, date = 9, albumId = 2, album = "B"),
        song(3, "cherry", "Mona", dur = 200, date = 1, folder = "/m/y"),
    )

    @Test fun sortByNameIsCaseInsensitive() = assertEquals(listOf(2L, 1L, 3L), LibraryOps.sortSongs(list, SortBy.NAME).map { it.id })
    @Test fun sortByDateDescending() = assertEquals(listOf(2L, 1L, 3L), LibraryOps.sortSongs(list, SortBy.DATE, false).map { it.id })
    @Test fun sortByDuration() = assertEquals(listOf(2L, 3L, 1L), LibraryOps.sortSongs(list, SortBy.DURATION).map { it.id })
    @Test fun sortByArtist() = assertEquals(listOf(2L, 3L, 1L), LibraryOps.sortSongs(list, SortBy.ARTIST).map { it.id })
    @Test fun searchMatchesTitleArtistAlbum() {
        assertEquals(listOf(2L), LibraryOps.searchSongs(list, "appl").map { it.id })
        assertEquals(listOf(3L), LibraryOps.searchSongs(list, "MONA").map { it.id })
        assertEquals(listOf(2L), LibraryOps.searchSongs(list, "b").filter { it.album == "B" }.map { it.id })
        assertEquals(3, LibraryOps.searchSongs(list, "  ").size)
    }
    @Test fun groupsByAlbumArtistFolder() {
        assertEquals(2, LibraryOps.groupByAlbum(list).size)
        assertEquals(3, LibraryOps.groupByArtist(list).size)
        assertEquals(listOf("x", "y"), LibraryOps.groupByFolder(list).map { it.title })
    }
    @Test fun formatDuration() {
        assertEquals("00:00", LibraryOps.formatDuration(-5))
        assertEquals("03:45", LibraryOps.formatDuration(225_000))
        assertEquals("1:01:01", LibraryOps.formatDuration(3_661_000))
    }
    @Test fun formatSize() {
        assertEquals("1.0 MB", LibraryOps.formatSize(1024 * 1024))
        assertEquals("2 KB", LibraryOps.formatSize(2048))
    }
    @Test fun emptyLibraryIsSafe() {
        assertEquals(0, LibraryOps.sortSongs(emptyList(), SortBy.NAME).size)
        assertEquals(0, LibraryOps.groupByAlbum(emptyList()).size)
    }
    @Test fun largeLibraryStress() {
        val big = (1..50_000L).map { song(it, "t$it", "a${it % 500}", "al${it % 2000}", it % 2000, it, it) }
        val t0 = System.nanoTime()
        val sorted = LibraryOps.sortSongs(big, SortBy.NAME)
        val groups = LibraryOps.groupByArtist(big)
        val found = LibraryOps.searchSongs(big, "t4999")
        val ms = (System.nanoTime() - t0) / 1_000_000
        assertEquals(50_000, sorted.size); assertEquals(500, groups.size); assert(found.isNotEmpty())
        assert(ms < 5_000) { "took ${ms}ms" }
    }
}
