package com.mohamedgamil.r3player.domain.model

import org.json.JSONObject

// 3R Player - Copyright (c) 2026 Mohamed Gamil. All Rights Reserved.

data class AppSettings(
    // Appearance / performance
    val language: String = "system",        // system | en | ar
    val appearanceMode: String = "theme",   // theme | system
    val fontScale: Float = 1f,
    val highRefresh: Boolean = true,
    val reduceMotion: Boolean = false,
    // Playback
    val resumeOnStart: Boolean = true,
    val crossfadeMs: Int = 0,
    val skipSilence: Boolean = false,
    val defaultSpeed: Float = 1f,
    val balance: Float = 0f,                // -1 (left) .. +1 (right)
    // Audio focus
    val pauseOnCall: Boolean = true,
    val resumeAfterCall: Boolean = true,
    val duckOnFocusLoss: Boolean = true,
    val duckPercent: Int = 30,
    val restorePreviousVolume: Boolean = true,
    val focusMode: String = "smart",        // smart | pause | duck | ignore
    // Equalizer
    val eqEnabled: Boolean = false,
    val eqPreset: String = "Normal",
    val eqGainsCsv: String = "0,0,0,0,0,0,0,0,0,0",
    val bassStrength: Int = 0,
    val virtStrength: Int = 0,
    val loudnessMb: Int = 0,
    val reverbPreset: Int = 0,
    // Floating capsule
    val capsuleEnabled: Boolean = false,
    val capsuleStyle: String = "compact",   // mini | compact | expanded
    val capsuleScale: Float = 1f,
    val capsuleAlpha: Float = 0.92f,
    val capsuleYdp: Int = 12,
    val capsuleXdp: Int = 0,
    // Lock screen
    val lockScreenArtwork: Boolean = true,
    // Library
    val minDurationSec: Int = 30,
    val includeVideos: Boolean = true,
    val autoRescan: Boolean = true,
    // Gestures
    val videoGestures: Boolean = true,
    val shakeToChange: Boolean = false,
    val shakeThreshold: Float = 15f,
    // Now Playing look
    val ringStyle: String = "bars",         // bars | dots | line | off
    val ringIntensity: Float = 1f,          // 0.4 .. 1.6
    val artShape: String = "theme",         // theme | circle | square
    val spinArt: Boolean = false,           // circle art rotates while playing
    val keepScreenOnPlayer: Boolean = false,
    // Feel
    val haptics: Boolean = true,
    val seekStepSec: Int = 10,
    val pauseOnUnplug: Boolean = true,
    val videoImmersive: Boolean = true,
    // App
    val onboardingDone: Boolean = false,
    val defaultPromptShown: Boolean = false,
    // App look
    val bgImagePath: String = "",           // user photo behind the whole app (copied into app storage)
    val bgBlur: Int = 0,                    // 0..25 dp (needs Android 12+)
    val bgDim: Float = 0.35f,               // 0..0.85 scrim over the photo
    val accentOverride: Long = 0L,          // 0 = use the theme's own primary colour
) {
    val eqGains: List<Float>
        get() {
            val parsed = eqGainsCsv.split(',').mapNotNull { it.trim().toFloatOrNull() }
            return List(10) { parsed.getOrElse(it) { 0f } }
        }

    fun toJson(): String = JSONObject().apply {
        put("language", language); put("appearanceMode", appearanceMode)
        put("fontScale", fontScale.toDouble()); put("highRefresh", highRefresh)
        put("reduceMotion", reduceMotion); put("resumeOnStart", resumeOnStart)
        put("crossfadeMs", crossfadeMs); put("skipSilence", skipSilence)
        put("defaultSpeed", defaultSpeed.toDouble()); put("balance", balance.toDouble())
        put("pauseOnCall", pauseOnCall); put("resumeAfterCall", resumeAfterCall)
        put("duckOnFocusLoss", duckOnFocusLoss); put("duckPercent", duckPercent)
        put("restorePreviousVolume", restorePreviousVolume); put("focusMode", focusMode)
        put("eqEnabled", eqEnabled); put("eqPreset", eqPreset); put("eqGainsCsv", eqGainsCsv)
        put("bassStrength", bassStrength); put("virtStrength", virtStrength)
        put("loudnessMb", loudnessMb); put("reverbPreset", reverbPreset)
        put("capsuleEnabled", capsuleEnabled); put("capsuleStyle", capsuleStyle)
        put("capsuleScale", capsuleScale.toDouble()); put("capsuleAlpha", capsuleAlpha.toDouble())
        put("capsuleYdp", capsuleYdp); put("capsuleXdp", capsuleXdp)
        put("lockScreenArtwork", lockScreenArtwork)
        put("minDurationSec", minDurationSec); put("includeVideos", includeVideos)
        put("autoRescan", autoRescan); put("videoGestures", videoGestures)
        put("shakeToChange", shakeToChange); put("shakeThreshold", shakeThreshold.toDouble())
        put("ringStyle", ringStyle); put("ringIntensity", ringIntensity.toDouble())
        put("artShape", artShape); put("spinArt", spinArt); put("keepScreenOnPlayer", keepScreenOnPlayer)
        put("haptics", haptics); put("seekStepSec", seekStepSec); put("pauseOnUnplug", pauseOnUnplug)
        put("videoImmersive", videoImmersive)
        put("onboardingDone", onboardingDone); put("defaultPromptShown", defaultPromptShown)
        put("bgImagePath", bgImagePath); put("bgBlur", bgBlur); put("bgDim", bgDim.toDouble()); put("accentOverride", accentOverride)
    }.toString()

    companion object {
        fun fromJson(s: String?): AppSettings {
            val d = AppSettings()
            if (s.isNullOrBlank()) return d
            return try {
                val o = JSONObject(s)
                fun f(k: String, def: Float) = o.optDouble(k, def.toDouble()).toFloat()
                AppSettings(
                    language = o.optString("language", d.language),
                    appearanceMode = o.optString("appearanceMode", d.appearanceMode),
                    fontScale = f("fontScale", d.fontScale),
                    highRefresh = o.optBoolean("highRefresh", d.highRefresh),
                    reduceMotion = o.optBoolean("reduceMotion", d.reduceMotion),
                    resumeOnStart = o.optBoolean("resumeOnStart", d.resumeOnStart),
                    crossfadeMs = o.optInt("crossfadeMs", d.crossfadeMs),
                    skipSilence = o.optBoolean("skipSilence", d.skipSilence),
                    defaultSpeed = f("defaultSpeed", d.defaultSpeed),
                    balance = f("balance", d.balance),
                    pauseOnCall = o.optBoolean("pauseOnCall", d.pauseOnCall),
                    resumeAfterCall = o.optBoolean("resumeAfterCall", d.resumeAfterCall),
                    duckOnFocusLoss = o.optBoolean("duckOnFocusLoss", d.duckOnFocusLoss),
                    duckPercent = o.optInt("duckPercent", d.duckPercent),
                    restorePreviousVolume = o.optBoolean("restorePreviousVolume", d.restorePreviousVolume),
                    focusMode = o.optString("focusMode", d.focusMode),
                    eqEnabled = o.optBoolean("eqEnabled", d.eqEnabled),
                    eqPreset = o.optString("eqPreset", d.eqPreset),
                    eqGainsCsv = o.optString("eqGainsCsv", d.eqGainsCsv),
                    bassStrength = o.optInt("bassStrength", d.bassStrength),
                    virtStrength = o.optInt("virtStrength", d.virtStrength),
                    loudnessMb = o.optInt("loudnessMb", d.loudnessMb),
                    reverbPreset = o.optInt("reverbPreset", d.reverbPreset),
                    capsuleEnabled = o.optBoolean("capsuleEnabled", d.capsuleEnabled),
                    capsuleStyle = o.optString("capsuleStyle", d.capsuleStyle),
                    capsuleScale = f("capsuleScale", d.capsuleScale),
                    capsuleAlpha = f("capsuleAlpha", d.capsuleAlpha),
                    capsuleYdp = o.optInt("capsuleYdp", d.capsuleYdp),
                    capsuleXdp = o.optInt("capsuleXdp", d.capsuleXdp),
                    lockScreenArtwork = o.optBoolean("lockScreenArtwork", d.lockScreenArtwork),
                    minDurationSec = o.optInt("minDurationSec", d.minDurationSec),
                    includeVideos = o.optBoolean("includeVideos", d.includeVideos),
                    autoRescan = o.optBoolean("autoRescan", d.autoRescan),
                    videoGestures = o.optBoolean("videoGestures", d.videoGestures),
                    shakeToChange = o.optBoolean("shakeToChange", d.shakeToChange),
                    shakeThreshold = f("shakeThreshold", d.shakeThreshold),
                    ringStyle = o.optString("ringStyle", d.ringStyle),
                    ringIntensity = f("ringIntensity", d.ringIntensity),
                    artShape = o.optString("artShape", d.artShape),
                    spinArt = o.optBoolean("spinArt", d.spinArt),
                    keepScreenOnPlayer = o.optBoolean("keepScreenOnPlayer", d.keepScreenOnPlayer),
                    haptics = o.optBoolean("haptics", d.haptics),
                    seekStepSec = o.optInt("seekStepSec", d.seekStepSec),
                    pauseOnUnplug = o.optBoolean("pauseOnUnplug", d.pauseOnUnplug),
                    videoImmersive = o.optBoolean("videoImmersive", d.videoImmersive),
                    onboardingDone = o.optBoolean("onboardingDone", d.onboardingDone),
                    defaultPromptShown = o.optBoolean("defaultPromptShown", d.defaultPromptShown),
                    bgImagePath = o.optString("bgImagePath", d.bgImagePath),
                    bgBlur = o.optInt("bgBlur", d.bgBlur).coerceIn(0, 25),
                    bgDim = f("bgDim", d.bgDim).coerceIn(0f, 0.85f),
                    accentOverride = o.optLong("accentOverride", d.accentOverride),
                )
            } catch (_: Exception) {
                d
            }
        }
    }
}
