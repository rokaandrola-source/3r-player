package com.mohamedgamil.r3player.ui.screens

import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.provider.OpenableColumns
import android.provider.Settings
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource
import com.mohamedgamil.r3player.R
import com.mohamedgamil.r3player.ui.theme.LocalR3

// 3R Player - Copyright (c) 2026 Mohamed Gamil. All Rights Reserved.

/** File name of a content/file URI (used as the title of a file opened from outside the library). */
fun displayNameOf(ctx: Context, uri: Uri): String? {
    if (uri.scheme == "content") {
        try {
            ctx.contentResolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)?.use { c ->
                if (c.moveToFirst()) {
                    val n = c.getString(0)
                    if (!n.isNullOrBlank()) return n.substringBeforeLast('.')
                }
            }
        } catch (_: Exception) {
        }
    }
    return uri.lastPathSegment?.substringAfterLast('/')?.substringBeforeLast('.')
}

/** True when the system would open a file of this type straight in 3R Player (we are the chosen default). */
@Suppress("DEPRECATION")
fun isDefaultFor(ctx: Context, video: Boolean): Boolean {
    return try {
        val i = Intent(Intent.ACTION_VIEW).setDataAndType(
            Uri.parse(if (video) "content://media/external/video/media/1" else "content://media/external/audio/media/1"),
            if (video) "video/mp4" else "audio/mpeg",
        )
        ctx.packageManager.resolveActivity(i, PackageManager.MATCH_DEFAULT_ONLY)?.activityInfo?.packageName == ctx.packageName
    } catch (_: Exception) {
        false
    }
}

fun isDefaultMediaApp(ctx: Context): Boolean = isDefaultFor(ctx, false) && isDefaultFor(ctx, true)

/**
 * Android does not let an app silently make itself the default. The system "Default apps" screen is the
 * official place; opening any song/video with "Always" -> 3R Player works too.
 */
fun openDefaultAppsSettings(ctx: Context) {
    val tries = listOf(
        Intent(Settings.ACTION_MANAGE_DEFAULT_APPS_SETTINGS),
        Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, Uri.parse("package:${ctx.packageName}")),
    )
    for (i in tries) {
        try {
            ctx.startActivity(i)
            return
        } catch (_: Exception) {
        }
    }
}

@Composable
fun DefaultAppDialog(onOpenSettings: () -> Unit, onLater: () -> Unit) {
    val r3 = LocalR3.current
    AlertDialog(
        onDismissRequest = onLater, containerColor = r3.background,
        title = { Text(stringResource(R.string.default_dialog_title), color = r3.text) },
        text = { Text(stringResource(R.string.default_dialog_body), color = r3.subtleText) },
        confirmButton = { TextButton(onOpenSettings) { Text(stringResource(R.string.default_dialog_open), color = r3.primary) } },
        dismissButton = { TextButton(onLater) { Text(stringResource(R.string.later), color = r3.subtleText) } },
    )
}
