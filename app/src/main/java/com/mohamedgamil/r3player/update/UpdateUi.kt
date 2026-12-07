// 3R Player - Copyright (c) 2026 Mohamed Gamil. All Rights Reserved.
package com.mohamedgamil.r3player.update

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.mohamedgamil.r3player.R
import java.util.Locale
import kotlin.math.roundToInt

/** Shared optional-update dialog: real download progress, a working cancel, and retry on failure. */
@Composable
fun UpdateDialog(
    info: Updater.Info,
    downloading: Boolean,
    progress: Updater.Progress?,
    error: String?,
    onUpdate: () -> Unit,
    onCancel: () -> Unit,
    onLater: () -> Unit,
    onDismiss: () -> Unit,
) {
    AlertDialog(
        onDismissRequest = { if (!downloading) onDismiss() },
        title = { Text(stringResource(R.string.update_available) + " · " + info.versionName) },
        text = {
            when {
                error != null -> Text(stringResource(R.string.update_download_failed) + "\n" + error)
                downloading -> DownloadBody(progress)
                else -> Text(info.notes)
            }
        },
        confirmButton = {
            when {
                error != null -> TextButton(onClick = onUpdate) { Text(stringResource(R.string.update_retry)) }
                downloading -> TextButton(onClick = onCancel) { Text(stringResource(R.string.update_cancel)) }
                else -> TextButton(onClick = onUpdate) { Text(stringResource(R.string.update_now)) }
            }
        },
        dismissButton = {
            when {
                error != null -> TextButton(onClick = onDismiss) { Text(stringResource(R.string.update_close)) }
                downloading -> Unit
                !info.mandatory -> TextButton(onClick = onLater) { Text(stringResource(R.string.update_later)) }
                else -> Unit
            }
        },
    )
}

@Composable
private fun DownloadBody(p: Updater.Progress?) {
    val fraction = if (p != null && p.total > 0) (p.downloaded.toFloat() / p.total).coerceIn(0f, 1f) else null
    Column(Modifier.fillMaxWidth()) {
        Text(
            when {
                p == null -> stringResource(R.string.update_downloading)
                fraction != null -> stringResource(
                    R.string.update_progress,
                    (fraction * 100).roundToInt(),
                    mb(p.downloaded),
                    mb(p.total),
                )
                else -> stringResource(R.string.update_progress_unknown, mb(p.downloaded))
            }
        )
        Spacer(Modifier.height(14.dp))
        if (fraction != null) {
            LinearProgressIndicator(progress = { fraction }, modifier = Modifier.fillMaxWidth())
        } else {
            LinearProgressIndicator(modifier = Modifier.fillMaxWidth())
        }
    }
}

private fun mb(bytes: Long): String = String.format(Locale.US, "%.1f", bytes / 1048576.0)
