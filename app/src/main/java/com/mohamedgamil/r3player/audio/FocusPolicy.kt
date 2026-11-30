package com.mohamedgamil.r3player.audio

// 3R Player - Copyright (c) 2026 Mohamed Gamil. All Rights Reserved.

enum class FocusMode {
    SMART, ALWAYS_PAUSE, ALWAYS_DUCK, IGNORE;

    companion object {
        fun from(s: String): FocusMode = when (s) {
            "pause" -> ALWAYS_PAUSE
            "duck" -> ALWAYS_DUCK
            "ignore" -> IGNORE
            else -> SMART
        }
    }
}

enum class FocusLoss { PERMANENT, TRANSIENT, TRANSIENT_CAN_DUCK }

enum class FocusAction { NONE, PAUSE_RESUMABLE, PAUSE_FOR_GOOD, DUCK }

data class FocusConfig(
    val mode: FocusMode,
    val pauseOnCall: Boolean,
    val duckOnFocusLoss: Boolean,
)

/** Pure decision table for audio-focus loss. Unit-tested without Android. */
object FocusPolicy {
    fun decide(loss: FocusLoss, inCall: Boolean, cfg: FocusConfig): FocusAction {
        if (cfg.mode == FocusMode.IGNORE) return FocusAction.NONE
        if (loss == FocusLoss.PERMANENT) return FocusAction.PAUSE_FOR_GOOD
        if (inCall) return if (cfg.pauseOnCall) FocusAction.PAUSE_RESUMABLE else FocusAction.DUCK
        return when (cfg.mode) {
            FocusMode.ALWAYS_PAUSE -> FocusAction.PAUSE_RESUMABLE
            FocusMode.ALWAYS_DUCK -> FocusAction.DUCK
            else -> if (cfg.duckOnFocusLoss) FocusAction.DUCK else FocusAction.PAUSE_RESUMABLE
        }
    }

    fun duckLevel(percent: Int): Float = (percent.coerceIn(0, 100)) / 100f
}
