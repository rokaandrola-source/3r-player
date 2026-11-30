package com.mohamedgamil.r3player.data.db

import androidx.room.Dao
import androidx.room.Database
import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.PrimaryKey
import androidx.room.Query
import androidx.room.RoomDatabase
import androidx.room.Transaction
import kotlinx.coroutines.flow.Flow

// 3R Player - Copyright (c) 2026 Mohamed Gamil. All Rights Reserved.

@Entity(tableName = "favorites")
data class FavoriteEntity(
    @PrimaryKey val itemKey: String,          // "a:<id>" audio, "v:<id>" video
    val mediaId: Long,
    val isVideo: Boolean,
    val addedAt: Long,
)

@Entity(tableName = "playlists")
data class PlaylistEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
    val createdAt: Long,
)

@Entity(
    tableName = "playlist_items",
    foreignKeys = [ForeignKey(
        entity = PlaylistEntity::class,
        parentColumns = ["id"],
        childColumns = ["playlistId"],
        onDelete = ForeignKey.CASCADE,
    )],
    indices = [Index("playlistId")],
)
data class PlaylistItemEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val playlistId: Long,
    val mediaId: Long,
    val title: String,
    val artist: String,
    val durationMs: Long,
    val position: Int,
)

@Entity(tableName = "play_stats")
data class PlayStatEntity(
    @PrimaryKey val itemKey: String,
    val mediaId: Long,
    val isVideo: Boolean,
    val playCount: Int,
    val lastPlayedAt: Long,
)

@Entity(tableName = "eq_presets")
data class EqPresetEntity(
    @PrimaryKey val name: String,
    val gainsCsv: String,
)

@Entity(tableName = "lyrics_links")
data class LyricsLinkEntity(
    @PrimaryKey val mediaId: Long,
    val uri: String,
)

@Dao
interface FavoriteDao {
    @Query("SELECT * FROM favorites")
    fun observe(): Flow<List<FavoriteEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun add(e: FavoriteEntity)

    @Query("DELETE FROM favorites WHERE itemKey = :key")
    suspend fun remove(key: String)

    @Query("SELECT COUNT(*) FROM favorites WHERE itemKey = :key")
    suspend fun count(key: String): Int
}

@Dao
interface PlaylistDao {
    @Query("SELECT * FROM playlists ORDER BY createdAt DESC")
    fun observePlaylists(): Flow<List<PlaylistEntity>>

    @Query("SELECT * FROM playlist_items ORDER BY playlistId, position")
    fun observeItems(): Flow<List<PlaylistItemEntity>>

    @Insert
    suspend fun insertPlaylist(p: PlaylistEntity): Long

    @Insert
    suspend fun insertItems(items: List<PlaylistItemEntity>)

    @Query("UPDATE playlists SET name = :name WHERE id = :id")
    suspend fun rename(id: Long, name: String)

    @Query("DELETE FROM playlists WHERE id = :id")
    suspend fun deletePlaylist(id: Long)

    @Query("DELETE FROM playlist_items WHERE id = :itemId")
    suspend fun deleteItem(itemId: Long)

    @Query("SELECT COALESCE(MAX(position), -1) FROM playlist_items WHERE playlistId = :id")
    suspend fun maxPosition(id: Long): Int

    @Query("SELECT * FROM playlists")
    suspend fun allPlaylists(): List<PlaylistEntity>
}

@Dao
abstract class StatsDao {
    @Query("SELECT * FROM play_stats")
    abstract fun observe(): Flow<List<PlayStatEntity>>

    @Query("SELECT * FROM play_stats WHERE itemKey = :key")
    abstract suspend fun get(key: String): PlayStatEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    abstract suspend fun upsert(e: PlayStatEntity)

    @Query("DELETE FROM play_stats")
    abstract suspend fun clear()

    @Transaction
    open suspend fun increment(mediaId: Long, isVideo: Boolean, now: Long) {
        val key = (if (isVideo) "v:" else "a:") + mediaId
        val old = get(key)
        upsert(PlayStatEntity(key, mediaId, isVideo, (old?.playCount ?: 0) + 1, now))
    }
}

@Dao
interface EqPresetDao {
    @Query("SELECT * FROM eq_presets ORDER BY name")
    fun observe(): Flow<List<EqPresetEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(e: EqPresetEntity)

    @Query("DELETE FROM eq_presets WHERE name = :name")
    suspend fun delete(name: String)
}

@Dao
interface LyricsDao {
    @Query("SELECT uri FROM lyrics_links WHERE mediaId = :id")
    suspend fun uriFor(id: Long): String?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(e: LyricsLinkEntity)
}

@Database(
    entities = [
        FavoriteEntity::class, PlaylistEntity::class, PlaylistItemEntity::class,
        PlayStatEntity::class, EqPresetEntity::class, LyricsLinkEntity::class,
    ],
    version = 1,
    exportSchema = false,
)
abstract class AppDatabase : RoomDatabase() {
    abstract fun favoriteDao(): FavoriteDao
    abstract fun playlistDao(): PlaylistDao
    abstract fun statsDao(): StatsDao
    abstract fun eqPresetDao(): EqPresetDao
    abstract fun lyricsDao(): LyricsDao
}
