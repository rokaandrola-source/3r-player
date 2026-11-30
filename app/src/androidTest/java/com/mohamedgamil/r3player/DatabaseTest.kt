package com.mohamedgamil.r3player

import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.mohamedgamil.r3player.data.db.AppDatabase
import com.mohamedgamil.r3player.data.db.FavoriteEntity
import com.mohamedgamil.r3player.data.db.PlaylistEntity
import com.mohamedgamil.r3player.data.db.PlaylistItemEntity
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith

// 3R Player - Copyright (c) 2026 Mohamed Gamil. All Rights Reserved.
@RunWith(AndroidJUnit4::class)
class DatabaseTest {
    private lateinit var db: AppDatabase

    @Before fun setUp() {
        db = Room.inMemoryDatabaseBuilder(ApplicationProvider.getApplicationContext<Context>(), AppDatabase::class.java).build()
    }
    @After fun tearDown() = db.close()

    @Test fun playlistsKeepOrderAndCascadeOnDelete() = runBlocking {
        val dao = db.playlistDao()
        val id = dao.insertPlaylist(PlaylistEntity(name = "p", createdAt = 1))
        dao.insertItems((0 until 3).map { PlaylistItemEntity(playlistId = id, mediaId = it.toLong(), title = "t$it", artist = "a", durationMs = 1, position = it) })
        assertEquals(listOf(0L, 1L, 2L), dao.observeItems().first().map { it.mediaId })
        assertEquals(2, dao.maxPosition(id))
        dao.deletePlaylist(id)
        assertEquals(0, dao.observeItems().first().size)
    }
    @Test fun favoritesAddAndRemove() = runBlocking {
        val dao = db.favoriteDao()
        dao.add(FavoriteEntity("a:1", 1, false, 0)); assertEquals(1, dao.count("a:1"))
        dao.remove("a:1"); assertEquals(0, dao.count("a:1"))
    }
    @Test fun playCountIncrements() = runBlocking {
        val dao = db.statsDao()
        dao.increment(7, false, 10); dao.increment(7, false, 20)
        val s = dao.get("a:7")!!
        assertEquals(2, s.playCount); assertEquals(20L, s.lastPlayedAt)
    }
    @Test fun manyRowsStress() = runBlocking {
        val dao = db.playlistDao()
        val id = dao.insertPlaylist(PlaylistEntity(name = "big", createdAt = 1))
        dao.insertItems((0 until 5000).map { PlaylistItemEntity(playlistId = id, mediaId = it.toLong(), title = "t", artist = "a", durationMs = 1, position = it) })
        assertEquals(5000, dao.observeItems().first().size)
    }
}
