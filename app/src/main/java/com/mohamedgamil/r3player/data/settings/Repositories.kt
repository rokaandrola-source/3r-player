package com.mohamedgamil.r3player.data.settings

import android.content.Context
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.mohamedgamil.r3player.domain.model.AppSettings
import com.mohamedgamil.r3player.domain.model.ThemeConfig
import com.mohamedgamil.r3player.domain.model.ThemeJson
import com.mohamedgamil.r3player.domain.model.ThemePresets
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import java.util.UUID
import javax.inject.Inject
import javax.inject.Singleton

// 3R Player - Copyright (c) 2026 Mohamed Gamil. All Rights Reserved.

private val Context.settingsDs by preferencesDataStore("r3_settings")
private val Context.themeDs by preferencesDataStore("r3_theme")
private val Context.sessionDs by preferencesDataStore("r3_session")

@Singleton
class SettingsRepository @Inject constructor(@ApplicationContext private val ctx: Context) {
    private val key = stringPreferencesKey("app_settings_json")

    val settings: Flow<AppSettings> =
        ctx.settingsDs.data.map { AppSettings.fromJson(it[key]) }.distinctUntilChanged()

    suspend fun current(): AppSettings = settings.first()

    suspend fun update(transform: (AppSettings) -> AppSettings) {
        ctx.settingsDs.edit { p ->
            p[key] = transform(AppSettings.fromJson(p[key])).toJson()
        }
    }

    /** Resets everything except the onboarding flag. */
    suspend fun reset() = update { AppSettings(onboardingDone = it.onboardingDone) }
}

@Singleton
class ThemeRepository @Inject constructor(@ApplicationContext private val ctx: Context) {
    private val activeKey = stringPreferencesKey("active_theme_v2")   // v2: one-time switch of everyone to the new glass default
    private val customKey = stringPreferencesKey("custom_themes")

    val customThemes: Flow<List<ThemeConfig>> =
        ctx.themeDs.data.map { ThemeJson.listFromJson(it[customKey]) }

    val allThemes: Flow<List<ThemeConfig>> = customThemes.map { ThemePresets.all + it }

    val activeId: Flow<String> = ctx.themeDs.data.map { it[activeKey] ?: ThemePresets.default.id }

    val active: Flow<ThemeConfig> = combine(allThemes, activeId) { list, id ->
        list.firstOrNull { it.id == id } ?: ThemePresets.default
    }.distinctUntilChanged()

    suspend fun setActive(id: String) {
        ctx.themeDs.edit { it[activeKey] = id }
    }

    /** Saves a user theme (built-in themes are never overwritten; they get copied by the editor). */
    suspend fun save(theme: ThemeConfig) {
        val t = theme.copy(builtIn = false)
        ctx.themeDs.edit { p ->
            val list = ThemeJson.listFromJson(p[customKey]).toMutableList()
            val i = list.indexOfFirst { it.id == t.id }
            if (i >= 0) list[i] = t else list += t
            p[customKey] = ThemeJson.listToJson(list)
        }
    }

    suspend fun delete(id: String) {
        ctx.themeDs.edit { p ->
            val list = ThemeJson.listFromJson(p[customKey]).filterNot { it.id == id }
            p[customKey] = ThemeJson.listToJson(list)
            if (p[activeKey] == id) p[activeKey] = ThemePresets.default.id
        }
    }

    suspend fun exportJson(): String = ThemeJson.listToJson(customThemes.first())

    /** Returns the number of imported themes. Ids that clash with built-ins/existing themes are renewed. */
    suspend fun importJson(text: String): Int {
        val incoming = ThemeJson.listFromJson(text)
        if (incoming.isEmpty()) return 0
        ctx.themeDs.edit { p ->
            val list = ThemeJson.listFromJson(p[customKey]).toMutableList()
            val taken = (ThemePresets.all.map { it.id } + list.map { it.id }).toMutableSet()
            incoming.forEach { t ->
                var id = t.id
                if (id in taken) id = "custom_" + UUID.randomUUID().toString().take(8)
                taken += id
                list += t.copy(id = id, builtIn = false)
            }
            p[customKey] = ThemeJson.listToJson(list)
        }
        return incoming.size
    }
}

data class SavedSession(val ids: List<String>, val index: Int, val positionMs: Long)

@Singleton
class SessionStore @Inject constructor(@ApplicationContext private val ctx: Context) {
    private val idsKey = stringPreferencesKey("ids")
    private val indexKey = intPreferencesKey("index")
    private val posKey = longPreferencesKey("pos")

    suspend fun save(ids: List<String>, index: Int, positionMs: Long) {
        ctx.sessionDs.edit {
            it[idsKey] = ids.joinToString(",")
            it[indexKey] = index
            it[posKey] = positionMs
        }
    }

    suspend fun clear() {
        ctx.sessionDs.edit { it.clear() }
    }

    suspend fun load(): SavedSession? {
        val p = ctx.sessionDs.data.first()
        val s = p[idsKey]
        if (s.isNullOrBlank()) return null
        return SavedSession(s.split(','), p[indexKey] ?: 0, p[posKey] ?: 0L)
    }
}
