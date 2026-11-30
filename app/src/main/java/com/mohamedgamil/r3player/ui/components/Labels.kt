package com.mohamedgamil.r3player.ui.components

import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource
import com.mohamedgamil.r3player.R
import com.mohamedgamil.r3player.domain.model.ThemeConfig

// 3R Player - Copyright (c) 2026 Mohamed Gamil. All Rights Reserved.

/** Built-in themes are named in the user's language; custom themes keep the name the user typed. */
@Composable
fun themeLabel(t: ThemeConfig): String {
    if (!t.builtIn) return t.name
    val res = when (t.id) {
        "luxury_gold" -> R.string.theme_luxury_gold
        "liquid_glass" -> R.string.theme_liquid_glass
        "midnight_black" -> R.string.theme_midnight_black
        "amoled_pro" -> R.string.theme_amoled_pro
        "cyber_neon" -> R.string.theme_cyber_neon
        "ocean_blue" -> R.string.theme_ocean_blue
        "rose_pink" -> R.string.theme_rose_pink
        "pure_white" -> R.string.theme_pure_white
        "material_you" -> R.string.theme_material_you
        "purple_galaxy" -> R.string.theme_purple_galaxy
        "sunset_blaze" -> R.string.theme_sunset_blaze
        "emerald_night" -> R.string.theme_emerald_night
        "retro_wave" -> R.string.theme_retro_wave
        "ruby_royale" -> R.string.theme_ruby_royale
        "arctic_ice" -> R.string.theme_arctic_ice
        "desert_sand" -> R.string.theme_desert_sand
        "paper_cream" -> R.string.theme_paper_cream
        "warm_charcoal" -> R.string.theme_warm_charcoal
        "olive_grove" -> R.string.theme_olive_grove
        "coffee_house" -> R.string.theme_coffee_house
        "soft_mint" -> R.string.theme_soft_mint
        "ink_and_sand" -> R.string.theme_ink_and_sand
        "slate_dusk" -> R.string.theme_slate_dusk
        "dusty_rose" -> R.string.theme_dusty_rose
        "linen_mono" -> R.string.theme_linen_mono
        "nile_night" -> R.string.theme_nile_night
        "sunday_pop" -> R.string.theme_sunday_pop
        "arcade_night" -> R.string.theme_arcade_night
        "glass_blue" -> R.string.theme_glass_blue
        "glass_violet" -> R.string.theme_glass_violet
        "glass_aurora" -> R.string.theme_glass_aurora
        "glass_frost" -> R.string.theme_glass_frost
        "color_cards" -> R.string.theme_color_cards
        else -> null
    }
    return if (res != null) stringResource(res) else t.name
}

/** Built-in equalizer presets are stored under their English key; this shows them in the UI language. */
@Composable
fun eqPresetLabel(key: String): String {
    val res = when (key) {
        "Normal" -> R.string.eqp_normal
        "Rock" -> R.string.eqp_rock
        "Pop" -> R.string.eqp_pop
        "Jazz" -> R.string.eqp_jazz
        "Classical" -> R.string.eqp_classical
        "Electronic" -> R.string.eqp_electronic
        "Bass Boost" -> R.string.eqp_bass_boost
        "Vocal" -> R.string.eqp_vocal
        "Acoustic" -> R.string.eqp_acoustic
        else -> null
    }
    return if (res != null) stringResource(res) else key
}
