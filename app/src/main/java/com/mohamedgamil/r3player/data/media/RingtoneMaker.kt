package com.mohamedgamil.r3player.data.media

import android.content.ContentValues
import android.content.Context
import android.media.RingtoneManager
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import android.provider.Settings
import androidx.media3.common.MediaItem
import androidx.media3.common.MimeTypes
import androidx.media3.common.util.UnstableApi
import androidx.media3.transformer.Composition
import androidx.media3.transformer.EditedMediaItem
import androidx.media3.transformer.ExportException
import androidx.media3.transformer.ExportResult
import androidx.media3.transformer.Transformer
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withContext
import java.io.File
import javax.inject.Inject
import javax.inject.Singleton
import kotlin.coroutines.resume

// 3R Player - Copyright (c) 2026 Mohamed Gamil. All Rights Reserved.

enum class RingKind(val type: Int, val folder: String) {
    RINGTONE(RingtoneManager.TYPE_RINGTONE, Environment.DIRECTORY_RINGTONES),
    NOTIFICATION(RingtoneManager.TYPE_NOTIFICATION, Environment.DIRECTORY_NOTIFICATIONS),
    ALARM(RingtoneManager.TYPE_ALARM, Environment.DIRECTORY_ALARMS),
}

/** Cuts a clip out of a song (AAC/M4A, on-device) and registers it as a system sound. */
@UnstableApi
@Singleton
class RingtoneMaker @Inject constructor(@ApplicationContext private val ctx: Context) {

    val supported: Boolean get() = Build.VERSION.SDK_INT >= 29
    fun canSetDefault(): Boolean = Settings.System.canWrite(ctx)

    /** Returns the new MediaStore uri of the saved clip, or null on failure. */
    suspend fun make(source: String, title: String, startMs: Long, endMs: Long, kind: RingKind): Uri? {
        if (!supported) return null
        val cache = File(ctx.cacheDir, "ringtone_" + System.currentTimeMillis() + ".m4a")
        val ok = try { cut(source, startMs, endMs, cache) } catch (_: Exception) { false }
        if (!ok || !cache.exists() || cache.length() == 0L) { cache.delete(); return null }
        return withContext(Dispatchers.IO) {
            try {
                val values = ContentValues().apply {
                    put(MediaStore.Audio.Media.DISPLAY_NAME, "$title.m4a")
                    put(MediaStore.Audio.Media.TITLE, title)
                    put(MediaStore.Audio.Media.MIME_TYPE, "audio/mp4")
                    put(MediaStore.Audio.Media.RELATIVE_PATH, kind.folder)
                    put(MediaStore.Audio.Media.IS_MUSIC, 0)
                    put(MediaStore.Audio.Media.IS_RINGTONE, if (kind == RingKind.RINGTONE) 1 else 0)
                    put(MediaStore.Audio.Media.IS_NOTIFICATION, if (kind == RingKind.NOTIFICATION) 1 else 0)
                    put(MediaStore.Audio.Media.IS_ALARM, if (kind == RingKind.ALARM) 1 else 0)
                }
                val collection = MediaStore.Audio.Media.getContentUri(MediaStore.VOLUME_EXTERNAL_PRIMARY)
                val uri = ctx.contentResolver.insert(collection, values) ?: return@withContext null
                ctx.contentResolver.openOutputStream(uri)?.use { out -> cache.inputStream().use { it.copyTo(out) } }
                    ?: return@withContext null
                uri
            } catch (_: Exception) {
                null
            } finally {
                cache.delete()
            }
        }
    }

    /** Makes [uri] the default sound of [kind]. Needs the user's "Modify system settings" permission. */
    fun setDefault(uri: Uri, kind: RingKind): Boolean = try {
        if (!canSetDefault()) false
        else { RingtoneManager.setActualDefaultRingtoneUri(ctx, kind.type, uri); true }
    } catch (_: Exception) {
        false
    }

    private suspend fun cut(source: String, startMs: Long, endMs: Long, out: File): Boolean =
        withContext(Dispatchers.Main) {   // Transformer must be used from a thread with a Looper
            suspendCancellableCoroutine { cont ->
                val clip = MediaItem.ClippingConfiguration.Builder()
                    .setStartPositionMs(startMs).setEndPositionMs(endMs).build()
                val item = MediaItem.Builder().setUri(Uri.parse(source)).setClippingConfiguration(clip).build()
                val edited = EditedMediaItem.Builder(item).setRemoveVideo(true).build()
                val transformer = Transformer.Builder(ctx)
                    .setAudioMimeType(MimeTypes.AUDIO_AAC)
                    .addListener(object : Transformer.Listener {
                        override fun onCompleted(composition: Composition, exportResult: ExportResult) {
                            if (cont.isActive) cont.resume(true)
                        }
                        override fun onError(composition: Composition, exportResult: ExportResult, exportException: ExportException) {
                            if (cont.isActive) cont.resume(false)
                        }
                    })
                    .build()
                cont.invokeOnCancellation { try { transformer.cancel() } catch (_: Exception) {} }
                transformer.start(edited, out.absolutePath)
            }
        }
}
