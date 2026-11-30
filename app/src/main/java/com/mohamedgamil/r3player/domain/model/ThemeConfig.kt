package com.mohamedgamil.r3player.domain.model

import org.json.JSONArray
import org.json.JSONObject

// 3R Player - Copyright (c) 2026 Mohamed Gamil. All Rights Reserved.

/** Full description of an app theme. Colors are ARGB stored in a Long (e.g. 0xFFFFC83D). */
data class ThemeConfig(
    val id: String,
    val name: String,
    val primary: Long,
    val secondary: Long,
    val background: Long,
    val text: Long,
    val accent: Long,
    val glassAlpha: Float = 0.12f,
    val blurDp: Float = 24f,
    val cardRadiusDp: Float = 20f,
    val buttonShape: String = "circle",      // circle | rounded | square
    val iconSizeDp: Float = 24f,
    val font: String = "default",            // default | cairo | sans | serif | mono | cursive
    val animSpeed: Float = 1f,
    val playerLayout: String = "classic",    // classic | compact
    val progressStyle: String = "line",      // line | thick | wave
    val capsuleColor: Long = 0xFF000000,
    val albumArtBackground: Boolean = true,
    val isLight: Boolean = false,
    val dynamic: Boolean = false,
    val builtIn: Boolean = false,
    val backgroundStyle: String = "glow",    // glow | aurora | gradient | solid | dots | grid | stripes
    val surfaceStyle: String = "glass",      // glass | flat | outline | paper | bold
    val glowStrength: Float = 1f,            // 0..2 multiplier of the background lighting
    val borderWidthDp: Float = 1f,           // glass outline thickness (0 = none)
)

object ThemeJson {
    fun toJson(t: ThemeConfig): JSONObject = JSONObject().apply {
        put("id", t.id); put("name", t.name)
        put("primary", t.primary); put("secondary", t.secondary)
        put("background", t.background); put("text", t.text); put("accent", t.accent)
        put("glassAlpha", t.glassAlpha.toDouble()); put("blurDp", t.blurDp.toDouble())
        put("cardRadiusDp", t.cardRadiusDp.toDouble()); put("buttonShape", t.buttonShape)
        put("iconSizeDp", t.iconSizeDp.toDouble()); put("font", t.font)
        put("animSpeed", t.animSpeed.toDouble()); put("playerLayout", t.playerLayout)
        put("progressStyle", t.progressStyle); put("capsuleColor", t.capsuleColor)
        put("albumArtBackground", t.albumArtBackground); put("isLight", t.isLight)
        put("dynamic", t.dynamic)
        put("backgroundStyle", t.backgroundStyle); put("glowStrength", t.glowStrength.toDouble())
        put("borderWidthDp", t.borderWidthDp.toDouble())
        put("surfaceStyle", t.surfaceStyle)
    }

    fun fromJson(o: JSONObject): ThemeConfig {
        val d = ThemeConfig("", "", 0, 0, 0, 0, 0)
        return ThemeConfig(
            id = o.getString("id"),
            name = o.optString("name", "Theme"),
            primary = o.optLong("primary", 0xFFFFC83D),
            secondary = o.optLong("secondary", 0xFFB8860B),
            background = o.optLong("background", 0xFF000000),
            text = o.optLong("text", 0xFFFFFFFF),
            accent = o.optLong("accent", 0xFF7C4DFF),
            glassAlpha = o.optDouble("glassAlpha", d.glassAlpha.toDouble()).toFloat(),
            blurDp = o.optDouble("blurDp", d.blurDp.toDouble()).toFloat(),
            cardRadiusDp = o.optDouble("cardRadiusDp", d.cardRadiusDp.toDouble()).toFloat(),
            buttonShape = o.optString("buttonShape", d.buttonShape),
            iconSizeDp = o.optDouble("iconSizeDp", d.iconSizeDp.toDouble()).toFloat(),
            font = o.optString("font", d.font),
            animSpeed = o.optDouble("animSpeed", d.animSpeed.toDouble()).toFloat(),
            playerLayout = o.optString("playerLayout", d.playerLayout),
            progressStyle = o.optString("progressStyle", d.progressStyle),
            capsuleColor = o.optLong("capsuleColor", d.capsuleColor),
            albumArtBackground = o.optBoolean("albumArtBackground", true),
            isLight = o.optBoolean("isLight", false),
            dynamic = o.optBoolean("dynamic", false),
            builtIn = false,
            backgroundStyle = o.optString("backgroundStyle", d.backgroundStyle),
            glowStrength = o.optDouble("glowStrength", d.glowStrength.toDouble()).toFloat(),
            borderWidthDp = o.optDouble("borderWidthDp", d.borderWidthDp.toDouble()).toFloat(),
            surfaceStyle = o.optString("surfaceStyle", d.surfaceStyle),
        )
    }

    fun listToJson(list: List<ThemeConfig>): String =
        JSONArray().apply { list.forEach { put(toJson(it)) } }.toString()

    fun listFromJson(s: String?): List<ThemeConfig> {
        if (s.isNullOrBlank()) return emptyList()
        return try {
            val arr = JSONArray(s)
            (0 until arr.length()).mapNotNull { i ->
                try { fromJson(arr.getJSONObject(i)) } catch (_: Exception) { null }
            }
        } catch (_: Exception) {
            emptyList()
        }
    }
}

object ThemePresets {
    private fun p(
        id: String, name: String, primary: Long, secondary: Long, bg: Long, text: Long, accent: Long,
        glass: Float = 0.12f, blur: Float = 24f, radius: Float = 20f, light: Boolean = false,
        dynamic: Boolean = false, capsule: Long = 0xFF000000,
        bgStyle: String = "glow", glow: Float = 1f, border: Float = 1f, surface: String = "glass",
        font: String = "default", button: String = "circle", art: Boolean = true,
    ) = ThemeConfig(
        id = id, name = name, primary = primary, secondary = secondary, background = bg,
        text = text, accent = accent, glassAlpha = glass, blurDp = blur, cardRadiusDp = radius,
        capsuleColor = capsule, isLight = light, dynamic = dynamic, builtIn = true,
        backgroundStyle = bgStyle, glowStrength = glow, borderWidthDp = border, surfaceStyle = surface,
        font = font, buttonShape = button, albumArtBackground = art,
    )

    val all: List<ThemeConfig> = listOf(
        p("luxury_gold", "Luxury Gold", 0xFFFFC83D, 0xFFB8860B, 0xFF000000, 0xFFFFFFFF, 0xFF7C4DFF),
        p("liquid_glass", "Liquid Glass", 0xFF9C7BFF, 0xFF4FC3F7, 0xFF05060F, 0xFFFFFFFF, 0xFFFFC83D, glass = 0.2f, blur = 32f, radius = 26f, capsule = 0xFF0B0C1A, bgStyle = "aurora"),
        p("midnight_black", "Midnight Black", 0xFFB0B8C8, 0xFF6C7A99, 0xFF000000, 0xFFEDEFF4, 0xFF8AB4FF),
        p("amoled_pro", "AMOLED Pro", 0xFFFFFFFF, 0xFF9E9E9E, 0xFF000000, 0xFFFFFFFF, 0xFF00E5FF, glass = 0.08f),
        p("cyber_neon", "Cyber Neon", 0xFFFF2BD6, 0xFF00F0FF, 0xFF0A0014, 0xFFFFFFFF, 0xFFB6FF00, capsule = 0xFF14002A, bgStyle = "aurora", glow = 1.4f, border = 1.5f),
        p("ocean_blue", "Ocean Blue", 0xFF29B6F6, 0xFF0277BD, 0xFF021524, 0xFFEAF6FF, 0xFF4DD0E1, capsule = 0xFF03223A),
        p("rose_pink", "Rose Pink", 0xFFFF6FA5, 0xFFC2185B, 0xFF1A0510, 0xFFFFEEF4, 0xFFFFC1D9, capsule = 0xFF2A0A18),
        p("pure_white", "Pure White", 0xFF5B3FD8, 0xFF00897B, 0xFFFFFFFF, 0xFF111111, 0xFFFFB300, glass = 0.06f, light = true, capsule = 0xFFFFFFFF),
        p("material_you", "Material You", 0xFF6750A4, 0xFF625B71, 0xFF141218, 0xFFE6E0E9, 0xFF7D5260, dynamic = true, capsule = 0xFF1D1B20),
        p("purple_galaxy", "Purple Galaxy", 0xFFB388FF, 0xFF7C4DFF, 0xFF0B0221, 0xFFF3EAFF, 0xFF40C4FF, glass = 0.16f, capsule = 0xFF160536, bgStyle = "aurora"),
        p("sunset_blaze", "Sunset Blaze", 0xFFFF8A3D, 0xFFE0457B, 0xFF12060F, 0xFFFFF1E6, 0xFFFFD166, glass = 0.14f, radius = 28f, capsule = 0xFF1E0A14, bgStyle = "aurora", glow = 1.3f),
        p("emerald_night", "Emerald Night", 0xFF2EE6A6, 0xFF0E9F6E, 0xFF02100C, 0xFFE8FFF6, 0xFF7CFFCB, glass = 0.12f, radius = 22f, capsule = 0xFF031A13, bgStyle = "gradient"),
        p("retro_wave", "Retro Wave", 0xFFFF4FD8, 0xFF7B5CFF, 0xFF0D0221, 0xFFFFE9FF, 0xFF00E5FF, glass = 0.18f, radius = 14f, capsule = 0xFF1A0436, bgStyle = "aurora", glow = 1.6f, border = 2f),
        p("ruby_royale", "Ruby Royale", 0xFFFF3B5C, 0xFF9E1B32, 0xFF0A0306, 0xFFFFEDEF, 0xFFFFC857, glass = 0.1f, radius = 18f, capsule = 0xFF1A060C, bgStyle = "gradient", glow = 1.2f),
        p("arctic_ice", "Arctic Ice", 0xFF7FDBFF, 0xFF3A86FF, 0xFF040B16, 0xFFEAF6FF, 0xFFB8F2E6, glass = 0.2f, blur = 40f, radius = 30f, capsule = 0xFF07162B, bgStyle = "aurora", glow = 0.9f),
        p("desert_sand", "Desert Sand", 0xFFB45309, 0xFF7C2D12, 0xFFFBF3E4, 0xFF2B1B0E, 0xFF0F766E, glass = 0.06f, radius = 24f, light = true, capsule = 0xFFFBF3E4, bgStyle = "gradient", glow = 0.8f),

        // ---- Calm, eye-friendly styles: muted warm colours, no neon, no glass ----
        p("paper_cream", "Paper Cream", 0xFFB4542B, 0xFF6B7F5E, 0xFFF4EDE0, 0xFF2A2420, 0xFFC9962B, radius = 14f, light = true, capsule = 0xFFF4EDE0, bgStyle = "dots", glow = 0.7f, border = 1f, surface = "paper", button = "rounded", art = false),
        p("warm_charcoal", "Warm Charcoal", 0xFFE0A458, 0xFF8FA58A, 0xFF1C1917, 0xFFEDE6DA, 0xFFD9775B, radius = 12f, capsule = 0xFF262220, bgStyle = "solid", surface = "flat", button = "rounded", art = false),
        p("olive_grove", "Olive Grove", 0xFFA3B86C, 0xFF6D8B5A, 0xFF161A14, 0xFFE6E8DC, 0xFFE2B15C, radius = 16f, capsule = 0xFF1E2419, bgStyle = "solid", surface = "flat", button = "rounded", art = false),
        p("coffee_house", "Coffee House", 0xFFD39A6A, 0xFF9C6B45, 0xFF1F1612, 0xFFEFE2D3, 0xFFB5C99A, radius = 18f, capsule = 0xFF2A1E18, bgStyle = "gradient", glow = 0.5f, surface = "paper", button = "rounded", art = false),
        p("soft_mint", "Soft Mint", 0xFF2F7D5B, 0xFF5B8E7D, 0xFFEAF2EC, 0xFF1B2B22, 0xFFE07A5F, radius = 20f, light = true, capsule = 0xFFEAF2EC, bgStyle = "solid", surface = "paper", button = "rounded", art = false),
        p("ink_and_sand", "Ink & Sand", 0xFF1A1A1A, 0xFF8A8A8A, 0xFFFAF7F2, 0xFF1A1A1A, 0xFFD64933, radius = 4f, light = true, capsule = 0xFFFAF7F2, bgStyle = "solid", border = 1.2f, surface = "outline", button = "square", art = false),
        p("slate_dusk", "Slate Dusk", 0xFF7FA6C9, 0xFF5E7F9C, 0xFF171B21, 0xFFE4E8EE, 0xFFE6B17E, radius = 14f, capsule = 0xFF1F252D, bgStyle = "solid", surface = "flat", button = "rounded", art = false),
        p("dusty_rose", "Dusty Rose", 0xFFD8A7B1, 0xFFA97C86, 0xFF211A1D, 0xFFF0E4E6, 0xFFC9B79C, radius = 22f, capsule = 0xFF2B2124, bgStyle = "gradient", glow = 0.4f, surface = "flat", art = false),
        p("linen_mono", "Linen Mono", 0xFF4A4A48, 0xFF8C8C88, 0xFFEFEDE8, 0xFF22221F, 0xFF3D7A6A, radius = 10f, light = true, capsule = 0xFFEFEDE8, bgStyle = "solid", surface = "flat", button = "rounded", art = false),
        p("nile_night", "Nile Night", 0xFFD4A94F, 0xFF2F7F86, 0xFF0F1A1F, 0xFFE9E4D6, 0xFFC8553D, radius = 16f, capsule = 0xFF16252B, bgStyle = "stripes", glow = 0.8f, surface = "paper", button = "rounded", art = false),
        // ---- Busy / playful styles ----
        p("sunday_pop", "Sunday Pop", 0xFFFF5C39, 0xFF2D6BFF, 0xFFFFF4D6, 0xFF1B1B1B, 0xFF14B88A, radius = 10f, light = true, capsule = 0xFFFFF4D6, bgStyle = "dots", glow = 1.3f, border = 2f, surface = "bold", button = "rounded", art = false),
        p("arcade_night", "Arcade Night", 0xFFFFD23F, 0xFFEE4266, 0xFF14122B, 0xFFF5F1FF, 0xFF3BCEAC, radius = 8f, capsule = 0xFF1D1A3D, bgStyle = "grid", glow = 1.2f, border = 2f, surface = "bold", button = "square", art = false),
        // ---- Glass looks (frosted panes over bright washes) and colourful cards ----
        p("glass_blue", "Glass Blue", 0xFF3B82F6, 0xFF60A5FA, 0xFF7482D0, 0xFFFFFFFF, 0xFF9BE7FF, glass = 0.22f, blur = 30f, radius = 28f, capsule = 0xFF5A67B8, bgStyle = "bubbles", border = 1.6f, button = "rounded", art = false),
        p("glass_violet", "Glass Violet", 0xFFB16CF0, 0xFF8B5CF6, 0xFF6A4BB8, 0xFFFFFFFF, 0xFFFFA8DA, glass = 0.22f, blur = 30f, radius = 28f, capsule = 0xFF52388F, bgStyle = "bubbles", border = 1.6f, button = "rounded", art = false),
        p("glass_aurora", "Glass Aurora", 0xFF2EE6C5, 0xFF38BDF8, 0xFF0E3B4C, 0xFFEFFFFB, 0xFF8C7BFF, glass = 0.2f, blur = 30f, radius = 28f, capsule = 0xFF0A2C39, bgStyle = "aurora", glow = 1.2f, border = 1.6f, button = "rounded", art = false),
        p("glass_frost", "Frost White", 0xFF2F6BF0, 0xFF6DB3FF, 0xFFE9F0FB, 0xFF111827, 0xFF7FB2FF, radius = 26f, light = true, capsule = 0xFFFFFFFF, bgStyle = "glow", surface = "frost", button = "rounded", art = false),
        p("color_cards", "Colour Cards", 0xFF5B8CFF, 0xFF8E6CD8, 0xFF0F1B33, 0xFFFFFFFF, 0xFFF29B6B, radius = 26f, capsule = 0xFF16264A, bgStyle = "gradient", glow = 0.8f, border = 1.5f, surface = "tinted", art = false),
    )

    val default: ThemeConfig = all.firstOrNull { it.id == "glass_blue" } ?: all.first()
    fun byId(id: String): ThemeConfig? = all.firstOrNull { it.id == id }
}
