package com.mohamedgamil.r3player

import com.mohamedgamil.r3player.audio.BalanceAudioProcessor
import com.mohamedgamil.r3player.audio.EqMath
import com.mohamedgamil.r3player.audio.EqPresets
import org.junit.Assert.assertEquals
import org.junit.Test

// 3R Player - Copyright (c) 2026 Mohamed Gamil. All Rights Reserved.
class EqMathTest {
    @Test fun flatStaysFlat() = assertEquals(listOf(0f, 0f, 0f), EqMath.deviceBandGainsDb(List(10) { 0f }, listOf(60f, 1000f, 14000f)))
    @Test fun exactBandCenterReturnsItsGain() {
        val g = List(10) { it.toFloat() }
        assertEquals(5f, EqMath.interpolate(g, 1000f), 0.001f)
    }
    @Test fun outOfRangeClampsToEnds() {
        val g = List(10) { it.toFloat() }
        assertEquals(0f, EqMath.interpolate(g, 10f), 0f); assertEquals(9f, EqMath.interpolate(g, 20000f), 0f)
    }
    @Test fun betweenBandsInterpolates() {
        val v = EqMath.interpolate(List(10) { it.toFloat() }, 1414f)   // roughly half an octave above 1k
        assert(v > 5f && v < 6f) { "got $v" }
    }
    @Test fun millibel() = assertEquals(450, EqMath.dbToMillibel(4.5f))
    @Test fun allPresetsHaveTenBandsInRange() {
        assertEquals(9, EqPresets.builtIn.size)
        EqPresets.builtIn.values.forEach { g -> assertEquals(10, g.size); g.forEach { assert(it in EqMath.MIN_DB..EqMath.MAX_DB) } }
    }
    @Test fun balanceGains() {
        assertEquals(1f to 1f, BalanceAudioProcessor.gains(0f))
        assertEquals(0f to 1f, BalanceAudioProcessor.gains(1f))
        assertEquals(1f to 0.5f, BalanceAudioProcessor.gains(-0.5f))
    }
}
