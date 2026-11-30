// 3R Player - Copyright (c) 2026 Mohamed Gamil. All Rights Reserved.
package com.mohamedgamil.r3player.update

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.provider.Settings
import androidx.core.content.FileProvider
import com.mohamedgamil.r3player.BuildConfig
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.io.File
import java.net.HttpURLConnection
import java.net.URL
import java.security.MessageDigest

/**
 * Optional self-update from the project's GitHub Pages feed. The user can
 * always decline; "Later" snoozes the prompt for two days.
 */
object Updater {
    private const val FEED = "https://rokaandrola-source.github.io/3r-player/update.json"
    private const val PREFS = "updater"
    private const val KEY_SNOOZE = "snoozeUntil"
    private const val KEY_LAST_CHECK = "lastCheck"
    private const val SNOOZE_MS = 2L * 24 * 60 * 60 * 1000
    private const val CHECK_EVERY_MS = 12L * 60 * 60 * 1000
    private val scope = CoroutineScope(Dispatchers.Main)

    data class Info(val versionCode: Int, val versionName: String, val apkUrl: String, val notes: String, val sha256: String, val mandatory: Boolean)

    fun snooze(c: Context) = prefs(c).edit().putLong(KEY_SNOOZE, System.currentTimeMillis() + SNOOZE_MS).apply()
    private fun snoozed(c: Context) = System.currentTimeMillis() < prefs(c).getLong(KEY_SNOOZE, 0)
    private fun prefs(c: Context) = c.getSharedPreferences(PREFS, 0)

    /** Silent auto-check, at most twice a day; result only when an update exists and isn't snoozed. */
    fun autoCheck(c: Context, onUpdate: (Info) -> Unit) {
        val p = prefs(c.applicationContext)
        if (System.currentTimeMillis() - p.getLong(KEY_LAST_CHECK, 0) < CHECK_EVERY_MS) return
        p.edit().putLong(KEY_LAST_CHECK, System.currentTimeMillis()).apply()
        fetch(c, manual = false, onUpdate = onUpdate, onNone = {}, onError = {})
    }

    fun checkNow(c: Context, onUpdate: (Info) -> Unit, onNone: () -> Unit, onError: () -> Unit) =
        fetch(c, manual = true, onUpdate = onUpdate, onNone = onNone, onError = onError)

    private fun fetch(c: Context, manual: Boolean, onUpdate: (Info) -> Unit, onNone: () -> Unit, onError: () -> Unit) {
        val app = c.applicationContext
        if (!manual && snoozed(app)) return
        scope.launch {
            val info = withContext(Dispatchers.IO) {
                runCatching {
                    val con = (URL(FEED).openConnection() as HttpURLConnection).apply {
                        connectTimeout = 8000; readTimeout = 8000
                    }
                    val body = con.inputStream.bufferedReader().readText()
                    con.disconnect()
                    val o = JSONObject(body)
                    Info(
                        o.optInt("versionCode"), o.optString("versionName"), o.optString("apkUrl"),
                        o.optString("notes"), o.optString("sha256"), o.optBoolean("mandatory"),
                    )
                }.getOrNull()
            }
            when {
                info == null -> onError()
                info.versionCode > BuildConfig.VERSION_CODE -> {
                    if (manual) prefs(app).edit().remove(KEY_SNOOZE).apply()
                    if (manual || !snoozed(app) || info.mandatory) onUpdate(info) else onNone()
                }
                else -> onNone()
            }
        }
    }

    /** Download with sha256 verification, then hand the APK to the system installer. */
    fun downloadAndInstall(c: Context, info: Info, onProgress: (String) -> Unit, onError: () -> Unit) {
        val app = c.applicationContext
        scope.launch {
            val ok = withContext(Dispatchers.IO) {
                runCatching {
                    val con = (URL(info.apkUrl).openConnection() as HttpURLConnection).apply {
                        connectTimeout = 15000; readTimeout = 30000
                    }
                    val out = File(app.cacheDir, "update.apk")
                    con.inputStream.use { it.copyTo(out.outputStream()) }
                    con.disconnect()
                    if (info.sha256.isNotBlank()) {
                        val digest = MessageDigest.getInstance("SHA-256")
                        out.inputStream().use { s ->
                            val buf = ByteArray(65536)
                            while (true) { val n = s.read(buf); if (n < 0) break; digest.update(buf, 0, n) }
                        }
                        val hex = digest.digest().joinToString("") { "%02x".format(it) }
                        if (!hex.equals(info.sha256, ignoreCase = true)) { out.delete(); return@runCatching false }
                    }
                    true
                }.getOrDefault(false)
            }
            if (!ok) { onError(); return@launch }
            if (Build.VERSION.SDK_INT >= 26 && !app.packageManager.canRequestPackageInstalls()) {
                app.startActivity(Intent(Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES, Uri.parse("package:${app.packageName}")).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
                return@launch
            }
            val uri = FileProvider.getUriForFile(app, "${app.packageName}.files", File(app.cacheDir, "update.apk"))
            app.startActivity(
                Intent(Intent.ACTION_VIEW).setDataAndType(uri, "application/vnd.android.package-archive")
                    .addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_ACTIVITY_NEW_TASK)
            )
            onProgress("")
        }
    }
}
