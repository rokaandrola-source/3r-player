package com.mohamedgamil.r3player.ui.viewmodel

import android.content.Context
import android.net.Uri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.media3.common.util.UnstableApi
import com.mohamedgamil.r3player.data.media.AudioAnalyzer
import com.mohamedgamil.r3player.data.media.Envelope
import com.mohamedgamil.r3player.data.media.LibraryRepository
import com.mohamedgamil.r3player.data.media.RingKind
import com.mohamedgamil.r3player.data.media.RingtoneMaker
import com.mohamedgamil.r3player.domain.RingtoneMath
import com.mohamedgamil.r3player.domain.model.Song
import dagger.hilt.android.lifecycle.HiltViewModel
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

// 3R Player - Copyright (c) 2026 Mohamed Gamil. All Rights Reserved.

enum class RingStatus { NONE, SAVING, SET, SAVED_ONLY, FAILED, UNSUPPORTED }

data class RingUi(
    val song: Song? = null,
    val loading: Boolean = true,
    val notFound: Boolean = false,
    val envelope: Envelope? = null,
    val startMs: Long = 0L,
    val lengthMs: Long = 30_000L,
    val kind: RingKind = RingKind.RINGTONE,
    val status: RingStatus = RingStatus.NONE,
) {
    val durationMs: Long get() = envelope?.durationMs ?: song?.durationMs ?: 0L
    val effectiveLengthMs: Long get() = minOf(lengthMs, durationMs.coerceAtLeast(1_000L))
}

@UnstableApi
@HiltViewModel
class RingtoneViewModel @Inject constructor(
    @ApplicationContext private val ctx: Context,
    private val library: LibraryRepository,
    private val maker: RingtoneMaker,
) : ViewModel() {

    private val _ui = MutableStateFlow(RingUi())
    val ui: StateFlow<RingUi> = _ui.asStateFlow()
    private var loadedId = -1L
    private var analysis: Job? = null
    private var savedUri: Uri? = null

    fun load(songId: Long) {
        if (songId == loadedId) return
        loadedId = songId
        analysis?.cancel()
        val song = library.songs.value.firstOrNull { it.id == songId }
        if (song == null) { _ui.value = RingUi(loading = false, notFound = true); return }
        _ui.value = RingUi(song = song, loading = true)
        analysis = viewModelScope.launch {
            val env = AudioAnalyzer.analyze(ctx, Uri.parse(song.uri))
            _ui.update { cur ->
                if (env == null) cur.copy(loading = false)
                else {
                    val len = cur.lengthMs
                    cur.copy(
                        loading = false, envelope = env,
                        startMs = RingtoneMath.suggestStartMs(env.values, env.stepMs, len.toInt()),
                    )
                }
            }
        }
    }

    private fun clampStart(start: Long, state: RingUi): Long =
        start.coerceIn(0L, (state.durationMs - state.effectiveLengthMs).coerceAtLeast(0L))

    fun setStart(ms: Long) = _ui.update { it.copy(startMs = clampStart(ms, it), status = RingStatus.NONE) }

    fun setLength(ms: Long) = _ui.update {
        val next = it.copy(lengthMs = ms)
        next.copy(startMs = clampStart(it.startMs, next))
    }

    fun setKind(kind: RingKind) = _ui.update { it.copy(kind = kind, status = RingStatus.NONE) }

    /** Jumps back to the automatically suggested part for the current length. */
    fun suggest() = _ui.update { cur ->
        val env = cur.envelope ?: return@update cur
        cur.copy(startMs = clampStart(RingtoneMath.suggestStartMs(env.values, env.stepMs, cur.effectiveLengthMs.toInt()), cur))
    }

    fun save() {
        val cur = _ui.value
        val song = cur.song ?: return
        if (!maker.supported) { _ui.update { it.copy(status = RingStatus.UNSUPPORTED) }; return }
        _ui.update { it.copy(status = RingStatus.SAVING) }
        viewModelScope.launch {
            val end = cur.startMs + cur.effectiveLengthMs
            val uri = maker.make(song.uri, song.title, cur.startMs, end, cur.kind)
            if (uri == null) { _ui.update { it.copy(status = RingStatus.FAILED) }; return@launch }
            savedUri = uri
            _ui.update { it.copy(status = if (maker.setDefault(uri, cur.kind)) RingStatus.SET else RingStatus.SAVED_ONLY) }
        }
    }

    /** After the user granted "Modify system settings": apply the clip that was already saved. */
    fun applySaved() {
        val uri = savedUri ?: return
        val ok = maker.setDefault(uri, _ui.value.kind)
        _ui.update { it.copy(status = if (ok) RingStatus.SET else RingStatus.SAVED_ONLY) }
    }
}
