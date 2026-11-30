package com.mohamedgamil.r3player.domain

import kotlin.math.abs

// 3R Player - Copyright (c) 2026 Mohamed Gamil. All Rights Reserved.

/** Pure logic for picking a good ringtone clip out of a loudness envelope. */
object RingtoneMath {

    /**
     * Suggests where a clip of [windowMs] should start: the loudest stretch of the song (usually the chorus),
     * snapped to the strongest nearby onset so the clip begins on a hit instead of in the middle of a phrase.
     *
     * [levels] holds one loudness value (0..1) per [stepMs] of audio. Returns the start position in ms.
     */
    fun suggestStartMs(levels: FloatArray, stepMs: Int, windowMs: Int): Long {
        val n = levels.size
        if (n == 0 || stepMs <= 0) return 0L
        val w = (windowMs / stepMs).coerceIn(1, n)
        if (w >= n) return 0L

        val prefix = DoubleArray(n + 1)
        for (i in 0 until n) prefix[i + 1] = prefix[i] + levels[i]
        fun mean(from: Int, len: Int): Double = if (len <= 0) 0.0 else (prefix[from + len] - prefix[from]) / len

        // 1) the loudest window (first one wins ties)
        var best = 0
        var bestScore = -1.0
        for (s in 0..(n - w)) {
            val m = mean(s, w)
            if (m > bestScore + 1e-9) { bestScore = m; best = s }
        }

        // 2) snap to the strongest rise in loudness within +-4 s of that window
        val look = (4000 / stepMs).coerceAtLeast(1)
        var snapped = best
        var bestRise = Double.NEGATIVE_INFINITY
        for (c in (best - look).coerceAtLeast(0)..(best + look).coerceAtMost(n - w)) {
            val after = mean(c, minOf(4, n - c))
            val prevFrom = maxOf(0, c - 4)
            val before = if (c > 0) mean(prevFrom, c - prevFrom) else 0.0
            val rise = after - before - 0.002 * abs(c - best)   // mild preference for staying near the loudest part
            if (rise > bestRise) { bestRise = rise; snapped = c }
        }
        return snapped.toLong() * stepMs
    }
}
