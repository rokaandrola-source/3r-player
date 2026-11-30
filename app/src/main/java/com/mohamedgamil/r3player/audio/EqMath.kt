package com.mohamedgamil.r3player.audio

import kotlin.math.ln
import kotlin.math.roundToInt

// 3R Player - Copyright (c) 2026 Mohamed Gamil. All Rights Reserved.

object EqMath {
    /** Center frequencies (Hz) of the 10 UI bands. */
    val UI_FREQS = floatArrayOf(31f, 62f, 125f, 250f, 500f, 1000f, 2000f, 4000f, 8000f, 16000f)
    const val MIN_DB = -12f
    const val MAX_DB = 12f

    /**
     * Android's system Equalizer exposes a device-defined number of bands (usually 5), so the 10 UI bands
     * are mapped onto the device bands by interpolating in log-frequency space.
     */
    fun deviceBandGainsDb(uiGainsDb: List<Float>, deviceCenterHz: List<Float>): List<Float> =
        deviceCenterHz.map { f -> interpolate(uiGainsDb, f) }

    private fun log2(x: Float) = (ln(x.toDouble()) / ln(2.0)).toFloat()

    fun interpolate(ui: List<Float>, freq: Float): Float {
        if (ui.isEmpty()) return 0f
        if (freq <= UI_FREQS.first()) return ui.first()
        if (freq >= UI_FREQS.last()) return ui.last()
        for (i in 0 until UI_FREQS.size - 1) {
            val a = UI_FREQS[i]
            val b = UI_FREQS[i + 1]
            if (freq in a..b) {
                val t = (log2(freq) - log2(a)) / (log2(b) - log2(a))
                val ga = ui.getOrElse(i) { 0f }
                val gb = ui.getOrElse(i + 1) { 0f }
                return ga + (gb - ga) * t
            }
        }
        return 0f
    }

    fun dbToMillibel(db: Float): Int = (db * 100f).roundToInt()
}

object EqPresets {
    val builtIn: LinkedHashMap<String, List<Float>> = linkedMapOf(
        "Normal" to listOf(0f, 0f, 0f, 0f, 0f, 0f, 0f, 0f, 0f, 0f),
        "Rock" to listOf(5f, 4f, 3f, 1f, -1f, -1f, 1f, 3f, 4f, 5f),
        "Pop" to listOf(-1f, 1f, 3f, 4f, 3f, 0f, -1f, -1f, 1f, 2f),
        "Jazz" to listOf(3f, 2f, 1f, 2f, -2f, -2f, 0f, 1f, 2f, 3f),
        "Classical" to listOf(4f, 3f, 2f, 1f, -1f, -1f, 0f, 2f, 3f, 4f),
        "Electronic" to listOf(5f, 4f, 1f, 0f, -2f, 2f, 1f, 1f, 4f, 5f),
        "Bass Boost" to listOf(7f, 6f, 5f, 3f, 1f, 0f, 0f, 0f, 0f, 0f),
        "Vocal" to listOf(-2f, -3f, -2f, 1f, 4f, 4f, 3f, 1f, 0f, -1f),
        "Acoustic" to listOf(4f, 3f, 2f, 1f, 2f, 1f, 2f, 3f, 3f, 2f),
    )
}
