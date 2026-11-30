// 3R Player - Copyright (c) 2026 Mohamed Gamil. All Rights Reserved.
package com.mohamedgamil.r3player.update

import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource
import com.mohamedgamil.r3player.R

/** Shared optional-update dialog: Update / Later (snoozes 2 days) / dismiss. */
@Composable
fun UpdateDialog(info: Updater.Info, downloading: Boolean, onUpdate: () -> Unit, onLater: () -> Unit, onDismiss: () -> Unit) {
    AlertDialog(
        onDismissRequest = { if (!info.mandatory) onDismiss() },
        title = { Text(stringResource(R.string.update_available) + " · " + info.versionName) },
        text = { Text(info.notes) },
        confirmButton = {
            TextButton(onClick = onUpdate, enabled = !downloading) {
                Text(stringResource(if (downloading) R.string.update_downloading else R.string.update_now))
            }
        },
        dismissButton = {
            if (!info.mandatory) {
                TextButton(onClick = onLater, enabled = !downloading) { Text(stringResource(R.string.update_later)) }
            }
        },
    )
}
