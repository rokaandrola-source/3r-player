package com.mohamedgamil.r3player

import android.content.ComponentName
import android.content.Context
import androidx.media3.common.MediaItem
import androidx.media3.session.MediaController
import androidx.media3.session.SessionToken
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.mohamedgamil.r3player.audio.PlaybackService
import kotlinx.coroutines.guava.await
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Test
import org.junit.runner.RunWith

// 3R Player - Copyright (c) 2026 Mohamed Gamil. All Rights Reserved.
/** Connects to the real MediaSessionService on a device/emulator and exercises queue management. */
@RunWith(AndroidJUnit4::class)
class PlaybackServiceTest {
    @Test fun serviceAcceptsQueueAndNavigates() = runBlocking {
        val ctx = ApplicationProvider.getApplicationContext<Context>()
        val token = SessionToken(ctx, ComponentName(ctx, PlaybackService::class.java))
        val c = MediaController.Builder(ctx, token).buildAsync().await()
        try {
            c.setMediaItems((1..3).map { MediaItem.Builder().setMediaId("$it").setUri("content://invalid/$it").build() })
            assertEquals(3, c.mediaItemCount)
            c.moveMediaItem(0, 2); assertEquals("1", c.getMediaItemAt(2).mediaId)
            c.removeMediaItem(0); assertEquals(2, c.mediaItemCount)
            c.clearMediaItems()
        } finally { c.release() }
    }
}
