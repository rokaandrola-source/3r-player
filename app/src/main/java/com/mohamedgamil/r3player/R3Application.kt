package com.mohamedgamil.r3player

import android.app.Application
import coil.ImageLoader
import coil.ImageLoaderFactory
import coil.decode.VideoFrameDecoder
import coil.disk.DiskCache
import coil.memory.MemoryCache
import dagger.hilt.android.HiltAndroidApp

// 3R Player - Copyright (c) 2026 Mohamed Gamil. All Rights Reserved.

@HiltAndroidApp
class R3Application : Application(), ImageLoaderFactory {
    override fun newImageLoader(): ImageLoader =
        ImageLoader.Builder(this)
            .crossfade(true)
            .components { add(VideoFrameDecoder.Factory()) }   // video thumbnails
            .memoryCache { MemoryCache.Builder(this).maxSizePercent(0.15).build() }
            .diskCache {
                DiskCache.Builder()
                    .directory(cacheDir.resolve("img"))
                    .maxSizeBytes(64L * 1024 * 1024)
                    .build()
            }
            .build()
}
