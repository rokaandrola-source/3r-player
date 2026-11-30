package com.mohamedgamil.r3player.ui.viewmodel

import android.content.Context
import android.net.Uri
import androidx.appcompat.app.AppCompatDelegate
import androidx.core.os.LocaleListCompat
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import coil.imageLoader
import com.mohamedgamil.r3player.audio.EqCaps
import com.mohamedgamil.r3player.audio.EqPresets
import com.mohamedgamil.r3player.audio.EqualizerController
import com.mohamedgamil.r3player.audio.PlayerConnection
import com.mohamedgamil.r3player.audio.SleepTimer
import com.mohamedgamil.r3player.data.db.EqPresetDao
import com.mohamedgamil.r3player.data.db.EqPresetEntity
import com.mohamedgamil.r3player.data.db.FavoriteDao
import com.mohamedgamil.r3player.data.db.FavoriteEntity
import com.mohamedgamil.r3player.data.db.LyricsDao
import com.mohamedgamil.r3player.data.db.LyricsLinkEntity
import com.mohamedgamil.r3player.data.db.StatsDao
import com.mohamedgamil.r3player.data.settings.SettingsRepository
import com.mohamedgamil.r3player.data.settings.ThemeRepository
import com.mohamedgamil.r3player.domain.LrcParser
import com.mohamedgamil.r3player.domain.model.AppSettings
import com.mohamedgamil.r3player.domain.model.LrcLine
import com.mohamedgamil.r3player.domain.model.NowPlayingState
import com.mohamedgamil.r3player.domain.model.ThemeConfig
import com.mohamedgamil.r3player.domain.model.ThemePresets
import dagger.hilt.android.lifecycle.HiltViewModel
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import java.util.UUID
import javax.inject.Inject

// 3R Player - Copyright (c) 2026 Mohamed Gamil. All Rights Reserved.

@HiltViewModel
class SettingsViewModel @Inject constructor(
    @ApplicationContext private val ctx: Context,
    private val repo: SettingsRepository,
    private val statsDao: StatsDao,
) : ViewModel() {
    val settings: StateFlow<AppSettings> =
        repo.settings.stateIn(viewModelScope, SharingStarted.Eagerly, AppSettings())

    /** null until DataStore has delivered the real stored settings (so the start screen is chosen from real data). */
    val loadedSettings: StateFlow<AppSettings?> =
        repo.settings.map<AppSettings, AppSettings?> { it }.stateIn(viewModelScope, SharingStarted.Eagerly, null)

    fun update(t: (AppSettings) -> AppSettings) { viewModelScope.launch { repo.update(t) } }

    fun setLanguage(lang: String) {
        update { it.copy(language = lang) }
        AppCompatDelegate.setApplicationLocales(
            if (lang == "system") LocaleListCompat.getEmptyLocaleList() else LocaleListCompat.forLanguageTags(lang)
        )
    }

    fun resetAll() {
        viewModelScope.launch {
            repo.reset()
            AppCompatDelegate.setApplicationLocales(LocaleListCompat.getEmptyLocaleList())
        }
    }

    /** Copies the picked photo into app storage (downsized, rotation fixed) so it survives the picker's temporary access. */
    fun setBackgroundImage(uri: Uri, onDone: (Boolean) -> Unit = {}) {
        viewModelScope.launch {
            val path = withContext(Dispatchers.IO) { copyBackground(uri) }
            if (path != null) update { it.copy(bgImagePath = path) }
            onDone(path != null)
        }
    }

    fun clearBackgroundImage() {
        viewModelScope.launch(Dispatchers.IO) { deleteOldBackgrounds() }
        update { it.copy(bgImagePath = "") }
    }

    private fun deleteOldBackgrounds() {
        ctx.filesDir.listFiles()?.filter { it.name.startsWith("app_bg_") }?.forEach { it.delete() }
    }

    private fun copyBackground(uri: Uri): String? {
        return try {
            val bounds = android.graphics.BitmapFactory.Options().apply { inJustDecodeBounds = true }
            ctx.contentResolver.openInputStream(uri)?.use { android.graphics.BitmapFactory.decodeStream(it, null, bounds) }
            var sample = 1
            while (bounds.outWidth / sample > 2000 || bounds.outHeight / sample > 2000) sample *= 2
            val opts = android.graphics.BitmapFactory.Options().apply { inSampleSize = sample }
            val raw = ctx.contentResolver.openInputStream(uri)?.use { android.graphics.BitmapFactory.decodeStream(it, null, opts) }
                ?: return null
            val orientation = try {
                ctx.contentResolver.openInputStream(uri)?.use {
                    android.media.ExifInterface(it).getAttributeInt(android.media.ExifInterface.TAG_ORIENTATION, android.media.ExifInterface.ORIENTATION_NORMAL)
                } ?: android.media.ExifInterface.ORIENTATION_NORMAL
            } catch (_: Exception) { android.media.ExifInterface.ORIENTATION_NORMAL }
            val degrees = when (orientation) {
                android.media.ExifInterface.ORIENTATION_ROTATE_90 -> 90f
                android.media.ExifInterface.ORIENTATION_ROTATE_180 -> 180f
                android.media.ExifInterface.ORIENTATION_ROTATE_270 -> 270f
                else -> 0f
            }
            val bmp = if (degrees != 0f) {
                val m = android.graphics.Matrix().apply { postRotate(degrees) }
                android.graphics.Bitmap.createBitmap(raw, 0, 0, raw.width, raw.height, m, true)
            } else raw
            deleteOldBackgrounds()
            val out = java.io.File(ctx.filesDir, "app_bg_" + System.currentTimeMillis() + ".jpg")
            out.outputStream().use { bmp.compress(android.graphics.Bitmap.CompressFormat.JPEG, 90, it) }
            out.absolutePath
        } catch (_: Exception) {
            null
        }
    }

    fun clearHistory() { viewModelScope.launch { statsDao.clear() } }

    fun imageCacheBytes(): Long = ctx.imageLoader.diskCache?.size ?: 0L

    fun clearImageCache() {
        ctx.imageLoader.memoryCache?.clear()
        ctx.imageLoader.diskCache?.clear()
    }
}

@HiltViewModel
class ThemeViewModel @Inject constructor(
    @ApplicationContext private val ctx: Context,
    private val repo: ThemeRepository,
) : ViewModel() {
    val themes: StateFlow<List<ThemeConfig>> =
        repo.allThemes.stateIn(viewModelScope, SharingStarted.Eagerly, ThemePresets.all)
    val activeId: StateFlow<String> =
        repo.activeId.stateIn(viewModelScope, SharingStarted.Eagerly, ThemePresets.default.id)
    val active: StateFlow<ThemeConfig> =
        repo.active.stateIn(viewModelScope, SharingStarted.Eagerly, ThemePresets.default)

    /** While the editor is open, this overrides the app-wide theme so changes are visible live everywhere. */
    val preview = MutableStateFlow<ThemeConfig?>(null)

    fun setActive(id: String) { viewModelScope.launch { repo.setActive(id) } }

    fun newDraftFrom(base: ThemeConfig): ThemeConfig =
        if (base.builtIn) base.copy(id = "custom_" + UUID.randomUUID().toString().take(8), name = base.name + " *", builtIn = false)
        else base

    fun save(theme: ThemeConfig, activate: Boolean = true) {
        viewModelScope.launch {
            repo.save(theme)
            if (activate) repo.setActive(theme.id)
        }
    }

    fun delete(id: String) { viewModelScope.launch { repo.delete(id) } }

    suspend fun export(uri: Uri): Boolean = withContext(Dispatchers.IO) {
        try { ctx.contentResolver.openOutputStream(uri, "wt")?.use { it.write(repo.exportJson().toByteArray()) } != null }
        catch (_: Exception) { false }
    }

    suspend fun import(uri: Uri): Int = withContext(Dispatchers.IO) {
        try {
            val text = ctx.contentResolver.openInputStream(uri)?.use { String(it.readBytes()) } ?: return@withContext -1
            repo.importJson(text)
        } catch (_: Exception) { -1 }
    }
}

@HiltViewModel
class EqualizerViewModel @Inject constructor(
    private val repo: SettingsRepository,
    private val controller: EqualizerController,
    private val presetDao: EqPresetDao,
) : ViewModel() {
    val settings: StateFlow<AppSettings> = repo.settings.stateIn(viewModelScope, SharingStarted.Eagerly, AppSettings())
    val caps: StateFlow<EqCaps> = controller.caps
    val customPresets: StateFlow<List<EqPresetEntity>> =
        presetDao.observe().stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())

    private fun upd(t: (AppSettings) -> AppSettings) { viewModelScope.launch { repo.update(t) } }

    fun setEnabled(on: Boolean) = upd { it.copy(eqEnabled = on) }
    fun setBand(i: Int, db: Float) = upd { s ->
        val g = s.eqGains.toMutableList(); g[i] = db.coerceIn(-12f, 12f)
        s.copy(eqGainsCsv = g.joinToString(",") { "%.1f".format(java.util.Locale.US, it) }, eqPreset = "Custom")
    }
    fun applyPreset(name: String, gains: List<Float>) = upd {
        it.copy(eqPreset = name, eqGainsCsv = gains.joinToString(",") { g -> "%.1f".format(java.util.Locale.US, g) })
    }
    fun savePreset(name: String) {
        viewModelScope.launch {
            val g = repo.current().eqGainsCsv
            presetDao.upsert(EqPresetEntity(name.trim(), g))
            repo.update { it.copy(eqPreset = name.trim()) }
        }
    }
    fun deletePreset(name: String) { viewModelScope.launch { presetDao.delete(name) } }
    fun setBass(v: Int) = upd { it.copy(bassStrength = v) }
    fun setVirtualizer(v: Int) = upd { it.copy(virtStrength = v) }
    fun setLoudness(v: Int) = upd { it.copy(loudnessMb = v) }
    fun setReverb(v: Int) = upd { it.copy(reverbPreset = v) }
    fun reset() = upd {
        it.copy(eqPreset = "Normal", eqGainsCsv = EqPresets.builtIn.getValue("Normal").joinToString(",") { g -> g.toString() },
            bassStrength = 0, virtStrength = 0, loudnessMb = 0, reverbPreset = 0)
    }
}

@OptIn(ExperimentalCoroutinesApi::class)
@HiltViewModel
class PlayerViewModel @Inject constructor(
    @ApplicationContext private val ctx: Context,
    private val connection: PlayerConnection,
    private val favoriteDao: FavoriteDao,
    private val lyricsDao: LyricsDao,
    private val sleepTimer: SleepTimer,
) : ViewModel() {
    val state: StateFlow<NowPlayingState> = connection.state
    val sleepRemaining: StateFlow<Long?> = sleepTimer.remainingMs

    val isFavorite: StateFlow<Boolean> =
        combine(connection.state.map { it.mediaId }.distinctUntilChanged(), favoriteDao.observe()) { id, favs ->
            id != null && favs.any { it.itemKey == "a:$id" }
        }.stateIn(viewModelScope, SharingStarted.Eagerly, false)

    private val lyricsReload = MutableStateFlow(0)
    val lyrics: StateFlow<List<LrcLine>> =
        combine(connection.state.map { it.mediaId to it.path }.distinctUntilChanged(), lyricsReload) { k, _ -> k }
            .flatMapLatest { (id, path) -> flow { emit(loadLyrics(id, path)) } }
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    private suspend fun loadLyrics(id: String?, path: String?): List<LrcLine> = withContext(Dispatchers.IO) {
        try {
            val mediaId = id?.toLongOrNull() ?: return@withContext emptyList()
            val linked = lyricsDao.uriFor(mediaId)
            if (linked != null) {
                ctx.contentResolver.openInputStream(Uri.parse(linked))?.use { return@withContext LrcParser.parse(String(it.readBytes())) }
            }
            if (path != null) {
                val f = File(path.substringBeforeLast('.') + ".lrc")
                if (f.canRead()) return@withContext LrcParser.parse(f.readText())
            }
            emptyList()
        } catch (_: Exception) { emptyList() }
    }

    fun linkLyrics(uri: Uri) {
        val id = state.value.mediaId?.toLongOrNull() ?: return
        viewModelScope.launch {
            try { ctx.contentResolver.takePersistableUriPermission(uri, android.content.Intent.FLAG_GRANT_READ_URI_PERMISSION) } catch (_: Exception) {}
            lyricsDao.upsert(LyricsLinkEntity(id, uri.toString()))
            lyricsReload.value++
        }
    }

    fun toggleFavorite() {
        val id = state.value.mediaId?.toLongOrNull() ?: return
        viewModelScope.launch {
            val key = "a:$id"
            if (favoriteDao.count(key) > 0) favoriteDao.remove(key)
            else favoriteDao.add(FavoriteEntity(key, id, false, System.currentTimeMillis()))
        }
    }

    fun togglePlay() = connection.togglePlay()
    fun close() = connection.closePlayer()
    fun next() = connection.next()
    fun previous() = connection.previous()
    fun seekFraction(f: Float) = connection.seekTo((state.value.durationMs * f).toLong())
    fun setShuffle(on: Boolean) = connection.setShuffle(on)
    fun cycleRepeat() = connection.cycleRepeat()
    fun setSpeed(s: Float) = connection.setSpeed(s)
    fun skipTo(i: Int) = connection.skipTo(i)
    fun removeFromQueue(i: Int) = connection.removeFromQueue(i)
    fun moveInQueue(from: Int, to: Int) = connection.moveInQueue(from, to)
    fun startSleep(min: Int) = sleepTimer.start(min)
    fun cancelSleep() = sleepTimer.cancel()
    fun connect() = connection.connect()
    fun pause() = connection.pause()
    fun playExternal(uri: Uri, title: String?) = connection.playExternal(uri, title)
}
