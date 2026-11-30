package com.mohamedgamil.r3player.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

// 3R Player - Copyright (c) 2026 Mohamed Gamil. All Rights Reserved.

class RingtoneMathTest {

    @Test fun emptyEnvelopeStartsAtZero() {
        assertEquals(0L, RingtoneMath.suggestStartMs(FloatArray(0), 250, 30_000))
    }

    @Test fun clipLongerThanSongStartsAtZero() {
        assertEquals(0L, RingtoneMath.suggestStartMs(FloatArray(20) { 0.5f }, 250, 30_000))
    }

    @Test fun picksStartOfTheLoudPart() {
        // 10 s quiet intro (40 steps of 0.1) then 20 s loud (80 steps of 0.9), 10 s clip (40 steps)
        val levels = FloatArray(120) { if (it < 40) 0.1f else 0.9f }
        assertEquals(10_000L, RingtoneMath.suggestStartMs(levels, 250, 10_000))
    }

    @Test fun resultAlwaysFitsInsideTheSong() {
        val levels = FloatArray(200) { (it % 17) / 17f }
        val start = RingtoneMath.suggestStartMs(levels, 250, 30_000)
        assertTrue(start >= 0)
        assertTrue(start + 30_000 <= 200 * 250L)
    }
}
