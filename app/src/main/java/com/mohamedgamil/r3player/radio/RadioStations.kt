// 3R Player - Copyright (c) 2026 Mohamed Gamil. All Rights Reserved.
package com.mohamedgamil.r3player.radio

import android.content.Context
import org.json.JSONArray
import org.json.JSONObject

data class RadioStation(
    val id: String,
    val name: String,
    val desc: String,
    val url: String,
    val category: String,      // quran | tarab | news | custom
    val custom: Boolean = false,
)

/** Built-in stations plus the user's own links and favorites, kept in SharedPreferences. */
object RadioStations {
    private const val PREFS = "radio"
    private const val KEY_FAVS = "favs"
    private const val KEY_CUSTOM = "custom"
    private const val KEY_CURRENT = "current"

    val builtIns = listOf(
        RadioStation("nogoum", "نجوم إف إم 100.6", "طرب وشعبي · القاهرة", "https://audio.nrpstream.com/listen/nogoumfm/radio.mp3", "tarab"),
        RadioStation("quran", "إذاعة القرآن الكريم", "تلاوات 24 ساعة · مصر", "https://qurango.net/radio/mix", "quran"),
        RadioStation("tarateel", "تراتيل", "تراتيل وأناشيد", "https://qurango.net/radio/tarateel", "quran"),
        RadioStation("tafseer", "تفسير القرآن الكريم", "التفسير الميسر", "https://qurango.net/radio/tafseer", "quran"),
        RadioStation("sahabah", "قصص الصحابة", "سيرة وقصص", "https://qurango.net/radio/sahabah", "quran"),
        RadioStation("maher", "ماهر المعيقلي", "تلاوة خاشعة", "https://qurango.net/radio/maher_almuaigly", "quran"),
        RadioStation("bbc", "BBC عربي", "أخبار وبرامج · لندن", "http://stream.live.vc.bbcmedia.co.uk/bbc_arabic_radio", "news"),
    )

    private fun prefs(c: Context) = c.getSharedPreferences(PREFS, 0)

    fun favorites(c: Context): Set<String> = prefs(c).getStringSet(KEY_FAVS, emptySet()) ?: emptySet()

    fun toggleFavorite(c: Context, id: String) {
        val f = favorites(c).toMutableSet()
        if (!f.remove(id)) f.add(id)
        prefs(c).edit().putStringSet(KEY_FAVS, f).apply()
    }

    fun custom(c: Context): List<RadioStation> = try {
        val arr = JSONArray(prefs(c).getString(KEY_CUSTOM, "[]"))
        (0 until arr.length()).mapNotNull { i ->
            val o = arr.optJSONObject(i) ?: return@mapNotNull null
            RadioStation(
                id = "u" + o.optString("id"),
                name = o.optString("name"),
                desc = o.optString("desc"),
                url = o.optString("url"),
                category = "custom",
                custom = true,
            )
        }
    } catch (_: Exception) { emptyList() }

    fun addCustom(c: Context, name: String, url: String) {
        try {
            val arr = JSONArray(prefs(c).getString(KEY_CUSTOM, "[]"))
            val o = JSONObject()
            o.put("id", System.currentTimeMillis().toString())
            o.put("name", name)
            o.put("desc", c.getString(com.mohamedgamil.r3player.R.string.radio_my))
            o.put("url", url)
            arr.put(o)
            prefs(c).edit().putString(KEY_CUSTOM, arr.toString()).apply()
        } catch (_: Exception) {}
    }

    fun removeCustom(c: Context, id: String) {
        try {
            val raw = id.removePrefix("u")
            val arr = JSONArray(prefs(c).getString(KEY_CUSTOM, "[]"))
            val keep = JSONArray()
            for (i in 0 until arr.length()) {
                val o = arr.optJSONObject(i) ?: continue
                if (o.optString("id") == raw) continue
                keep.put(o)
            }
            prefs(c).edit().putString(KEY_CUSTOM, keep.toString()).apply()
        } catch (_: Exception) {}
    }

    fun all(c: Context): List<RadioStation> = builtIns + custom(c)

    fun currentId(c: Context): String = prefs(c).getString(KEY_CURRENT, "") ?: ""
    fun setCurrent(c: Context, id: String) = prefs(c).edit().putString(KEY_CURRENT, id).apply()
}
