// 3R Player - Copyright (c) 2026 Mohamed Gamil. All Rights Reserved.
package com.mohamedgamil.r3player.support

import android.content.Context
import android.content.Intent
import android.net.Uri
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL

/** Developer support details (InstaPay / Vodafone Cash / WhatsApp) and the Top Supporters feed. */
object Support {
    const val INSTAPAY = "01025796968"
    const val VODAFONE_CASH = "01025796968"
    const val WHATSAPP = "201025796968"
    private const val FEED = "https://rokaandrola-source.github.io/3r-player/supporters.json"

    data class Supporter(val name: String, val amount: String)

    fun openWhatsApp(c: Context) {
        val uri = Uri.parse("https://wa.me/$WHATSAPP")
        runCatching { c.startActivity(Intent(Intent.ACTION_VIEW, uri).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)) }
    }

    /** Admin-approved supporters only; failures just return an empty list. */
    suspend fun supporters(): List<Supporter> = withContext(Dispatchers.IO) {
        runCatching {
            val con = (URL(FEED).openConnection() as HttpURLConnection).apply {
                connectTimeout = 8000; readTimeout = 8000
            }
            val body = con.inputStream.bufferedReader().readText()
            con.disconnect()
            val arr = JSONObject(body).optJSONArray("supporters")
            buildList {
                if (arr != null) for (i in 0 until arr.length()) {
                    val o = arr.optJSONObject(i) ?: continue
                    add(Supporter(o.optString("name"), o.optString("amount")))
                }
            }
        }.getOrDefault(emptyList())
    }
}
