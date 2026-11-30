package com.mohamedgamil.r3player

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.mohamedgamil.r3player.data.settings.SettingsRepository
import com.mohamedgamil.r3player.data.settings.ThemeRepository
import com.mohamedgamil.r3player.domain.model.ThemePresets
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith

// 3R Player - Copyright (c) 2026 Mohamed Gamil. All Rights Reserved.
@RunWith(AndroidJUnit4::class)
class ThemePersistenceTest {
    private val ctx: Context = ApplicationProvider.getApplicationContext()

    @Test fun customThemeIsSavedActivatedAndDeleted() = runBlocking {
        val repo = ThemeRepository(ctx)
        val t = ThemePresets.default.copy(id = "custom_test", name = "T", primary = 0xFF112233, builtIn = false)
        repo.save(t); repo.setActive(t.id)
        assertEquals(0xFF112233, repo.active.first().primary)
        // a fresh repository instance (≈ app restart) sees the same data
        assertEquals("custom_test", ThemeRepository(ctx).activeId.first())
        repo.delete(t.id)
        assertEquals(ThemePresets.default.id, repo.activeId.first())
    }
    @Test fun importRenamesClashingIds() = runBlocking {
        val repo = ThemeRepository(ctx)
        val before = repo.customThemes.first().size
        val json = com.mohamedgamil.r3player.domain.model.ThemeJson.listToJson(listOf(ThemePresets.all[1]))
        assertEquals(1, repo.importJson(json))
        val added = repo.customThemes.first().drop(before).single()
        assertTrue(added.id.startsWith("custom_"))
        repo.delete(added.id)
    }
    @Test fun settingsPersistAcrossInstances() = runBlocking {
        SettingsRepository(ctx).update { it.copy(duckPercent = 42) }
        assertEquals(42, SettingsRepository(ctx).current().duckPercent)
        SettingsRepository(ctx).reset()
    }
}
