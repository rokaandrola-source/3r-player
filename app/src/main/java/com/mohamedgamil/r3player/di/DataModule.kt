package com.mohamedgamil.r3player.di

import android.content.Context
import androidx.room.Room
import com.mohamedgamil.r3player.data.db.AppDatabase
import com.mohamedgamil.r3player.data.db.EqPresetDao
import com.mohamedgamil.r3player.data.db.FavoriteDao
import com.mohamedgamil.r3player.data.db.LyricsDao
import com.mohamedgamil.r3player.data.db.PlaylistDao
import com.mohamedgamil.r3player.data.db.StatsDao
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

// 3R Player - Copyright (c) 2026 Mohamed Gamil. All Rights Reserved.

@Module
@InstallIn(SingletonComponent::class)
object DataModule {
    @Provides
    @Singleton
    fun database(@ApplicationContext c: Context): AppDatabase =
        Room.databaseBuilder(c, AppDatabase::class.java, "r3player.db").build()

    @Provides fun favoriteDao(db: AppDatabase): FavoriteDao = db.favoriteDao()
    @Provides fun playlistDao(db: AppDatabase): PlaylistDao = db.playlistDao()
    @Provides fun statsDao(db: AppDatabase): StatsDao = db.statsDao()
    @Provides fun eqPresetDao(db: AppDatabase): EqPresetDao = db.eqPresetDao()
    @Provides fun lyricsDao(db: AppDatabase): LyricsDao = db.lyricsDao()
}
