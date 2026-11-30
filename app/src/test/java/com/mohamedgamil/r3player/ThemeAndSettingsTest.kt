package com.mohamedgamil.r3player

import com.mohamedgamil.r3player.domain.model.AppSettings
import com.mohamedgamil.r3player.domain.model.ThemeJson
import com.mohamedgamil.r3player.domain.model.ThemePresets
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

// 3R Player - Copyright (c) 2026 Mohamed Gamil. All Rights Reserved.
class ThemeAndSettingsTest {
    @Test fun tenBuiltInThemesWithUniqueIds() {
        assertEquals(16, ThemePresets.all.size)
        assertEquals(16, ThemePresets.all.map { it.id }.toSet().size)
        assertTrue(ThemePresets.all.all { it.builtIn })
    }
    @Test fun themeJsonRoundTrip() {
        val t = ThemePresets.all[4].copy(id = "custom_1", name = "Mine", cardRadiusDp = 31f, font = "serif", progressStyle = "wave", builtIn = false)
        val back = ThemeJson.listFromJson(ThemeJson.listToJson(listOf(t))).single()
        assertEquals(t, back)
    }
    @Test fun brokenThemeJsonIsIgnored() {
        assertEquals(0, ThemeJson.listFromJson("{not json").size)
        assertEquals(0, ThemeJson.listFromJson(null).size)
        assertEquals(1, ThemeJson.listFromJson("""[{"nope":1},{"id":"a","name":"ok"}]""").size)
    }
    @Test fun settingsRoundTrip() {
        val s = AppSettings(language = "ar", duckPercent = 55, capsuleEnabled = true, eqGainsCsv = "1,2,3,4,5,6,7,8,9,10", balance = -0.4f, onboardingDone = true)
        assertEquals(s, AppSettings.fromJson(s.toJson()))
    }
    @Test fun settingsFallBackToDefaultsOnGarbage() {
        assertEquals(AppSettings(), AppSettings.fromJson("###"))
        assertEquals(AppSettings(), AppSettings.fromJson(null))
    }
    @Test fun eqGainsAlwaysTenValues() {
        assertEquals(10, AppSettings(eqGainsCsv = "1,2").eqGains.size)
        assertEquals(10, AppSettings(eqGainsCsv = "x,y").eqGains.size)
    }
}
