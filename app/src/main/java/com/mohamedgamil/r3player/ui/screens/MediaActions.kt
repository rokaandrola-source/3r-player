package com.mohamedgamil.r3player.ui.screens

import android.app.RecoverableSecurityException
import android.content.ContentValues
import android.content.Context
import android.content.IntentSender
import android.net.Uri
import android.os.Build
import android.provider.DocumentsContract
import android.provider.MediaStore
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.IntentSenderRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.mohamedgamil.r3player.R
import com.mohamedgamil.r3player.domain.LibraryOps
import com.mohamedgamil.r3player.domain.model.Song
import com.mohamedgamil.r3player.domain.model.VideoItem
import com.mohamedgamil.r3player.ui.components.ActionRow
import com.mohamedgamil.r3player.ui.components.InfoRow
import com.mohamedgamil.r3player.ui.theme.LocalR3
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

// 3R Player - Copyright (c) 2026 Mohamed Gamil. All Rights Reserved.

/** One song or video, reduced to what the file operations need. */
data class MediaRef(
    val id: Long, val uri: String, val title: String, val path: String, val mime: String,
    val sizeBytes: Long, val durationMs: Long, val isVideo: Boolean,
    val artist: String = "", val album: String = "", val width: Int = 0, val height: Int = 0,
) {
    val fileName: String get() = path.substringAfterLast('/').ifBlank { title }
    val extension: String get() = fileName.substringAfterLast('.', "")
    val baseName: String get() = if (extension.isEmpty()) fileName else fileName.removeSuffix(".$extension")
}

fun Song.toRef() = MediaRef(id, uri, title, path, mime, sizeBytes, durationMs, false, artist = artist, album = album)
fun VideoItem.toRef() = MediaRef(id, uri, title, path, mime, sizeBytes, durationMs, true, width = width, height = height)

class SheetAction(val labelRes: Int, val run: () -> Unit)
class SheetRequest(val items: List<MediaRef>, val extras: List<SheetAction> = emptyList())

/**
 * Delete / rename / copy / move through the official Android flows (user-confirmed write requests,
 * and the folder picker for copy and move). State lives here; [MediaActionsHost] draws the UI.
 */
@Stable
class MediaActions(
    private val ctx: Context,
    private val scope: CoroutineScope,
    private val onChanged: () -> Unit,
) {
    var sheet by mutableStateOf<SheetRequest?>(null)
    var confirmDelete by mutableStateOf<List<MediaRef>?>(null)
    var edit by mutableStateOf<MediaRef?>(null)
    var details by mutableStateOf<MediaRef?>(null)
    var working by mutableStateOf(false)

    internal var launchSender: (IntentSender) -> Unit = {}
    internal var launchTree: () -> Unit = {}
    private var senderDone: ((Boolean) -> Unit)? = null
    private var transferItems: List<MediaRef> = emptyList()
    private var transferMove = false

    internal fun onSenderResult(ok: Boolean) { val cb = senderDone; senderDone = null; cb?.invoke(ok) }

    private fun send(sender: IntentSender, done: (Boolean) -> Unit) { senderDone = done; launchSender(sender) }
    private fun toast(text: String) = Toast.makeText(ctx, text, Toast.LENGTH_SHORT).show()

    // ---------- delete ----------
    fun delete(items: List<MediaRef>) {
        if (items.isEmpty()) return
        val uris = items.map { Uri.parse(it.uri) }
        if (Build.VERSION.SDK_INT >= 30) {
            try {
                send(MediaStore.createDeleteRequest(ctx.contentResolver, uris).intentSender) { ok ->
                    if (ok) toast(ctx.getString(R.string.act_deleted, items.size))
                    onChanged()
                }
            } catch (_: Exception) { toast(ctx.getString(R.string.act_failed)) }
            return
        }
        var done = 0
        for (u in uris) {
            try { if (ctx.contentResolver.delete(u, null, null) > 0) done++ }
            catch (e: SecurityException) {
                if (Build.VERSION.SDK_INT >= 29 && e is RecoverableSecurityException) {
                    send(e.userAction.actionIntent.intentSender) { ok -> if (ok) delete(listOf(items[uris.indexOf(u)])); onChanged() }
                    return
                }
            } catch (_: Exception) {}
        }
        toast(if (done > 0) ctx.getString(R.string.act_deleted, done) else ctx.getString(R.string.act_failed))
        onChanged()
    }

    // ---------- rename / edit details ----------
    fun applyEdit(ref: MediaRef, fileBase: String, title: String, artist: String, album: String) {
        val uri = Uri.parse(ref.uri)
        val cv = ContentValues()
        val cleanBase = fileBase.trim().replace('/', '_')
        if (cleanBase.isNotEmpty() && cleanBase != ref.baseName) {
            cv.put(MediaStore.MediaColumns.DISPLAY_NAME, if (ref.extension.isEmpty()) cleanBase else "$cleanBase.${ref.extension}")
        }
        if (!ref.isVideo) {
            if (title.isNotBlank() && title != ref.title) cv.put(MediaStore.Audio.Media.TITLE, title.trim())
            if (artist != ref.artist) cv.put(MediaStore.Audio.Media.ARTIST, artist.trim())
            if (album != ref.album) cv.put(MediaStore.Audio.Media.ALBUM, album.trim())
        } else if (title.isNotBlank() && title != ref.title) cv.put(MediaStore.Video.Media.TITLE, title.trim())
        if (cv.size() == 0) return

        fun update(): Boolean = try { ctx.contentResolver.update(uri, cv, null, null) > 0 } catch (_: Exception) { false }
        fun finish(ok: Boolean) {
            toast(ctx.getString(if (ok) R.string.act_saved else R.string.act_failed))
            onChanged()
        }
        if (Build.VERSION.SDK_INT >= 30) {
            try {
                send(MediaStore.createWriteRequest(ctx.contentResolver, listOf(uri)).intentSender) { granted -> finish(granted && update()) }
            } catch (_: Exception) { finish(false) }
            return
        }
        try {
            finish(ctx.contentResolver.update(uri, cv, null, null) > 0)
        } catch (e: SecurityException) {
            if (Build.VERSION.SDK_INT >= 29 && e is RecoverableSecurityException) {
                send(e.userAction.actionIntent.intentSender) { granted -> finish(granted && update()) }
            } else finish(false)
        } catch (_: Exception) { finish(false) }
    }

    // ---------- copy / move ----------
    fun startTransfer(items: List<MediaRef>, move: Boolean) {
        if (items.isEmpty()) return
        transferItems = items; transferMove = move
        launchTree()
    }

    internal fun onTreePicked(tree: Uri?) {
        if (tree == null) return
        val items = transferItems
        val move = transferMove
        scope.launch {
            working = true
            val copied = withContext(Dispatchers.IO) { copyAll(items, tree) }
            working = false
            if (copied.isEmpty()) { toast(ctx.getString(R.string.act_failed)); return@launch }
            if (move) {
                toast(ctx.getString(R.string.act_copied_then_delete, copied.size))
                delete(copied)           // originals are removed only after a user-confirmed delete
            } else {
                toast(ctx.getString(R.string.act_copied, copied.size))
                onChanged()
            }
        }
    }

    private fun copyAll(items: List<MediaRef>, tree: Uri): List<MediaRef> {
        val resolver = ctx.contentResolver
        val parent = DocumentsContract.buildDocumentUriUsingTree(tree, DocumentsContract.getTreeDocumentId(tree))
        val ok = ArrayList<MediaRef>()
        for (item in items) {
            try {
                val out = DocumentsContract.createDocument(
                    resolver, parent, item.mime.ifBlank { "application/octet-stream" }, item.fileName,
                ) ?: continue
                val copied = resolver.openInputStream(Uri.parse(item.uri))?.use { input ->
                    resolver.openOutputStream(out)?.use { output -> input.copyTo(output); true }
                } == true
                if (copied) ok += item else try { DocumentsContract.deleteDocument(resolver, out) } catch (_: Exception) {}
            } catch (_: Exception) {}
        }
        return ok
    }
}

@Composable
fun rememberMediaActions(onChanged: () -> Unit): MediaActions {
    val ctx = LocalContext.current
    val scope = rememberCoroutineScope()
    val latest = rememberUpdatedState(onChanged)
    val actions = remember { MediaActions(ctx, scope) { latest.value() } }
    val senderLauncher = rememberLauncherForActivityResult(ActivityResultContracts.StartIntentSenderForResult()) {
        actions.onSenderResult(it.resultCode == android.app.Activity.RESULT_OK)
    }
    val treeLauncher = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocumentTree()) { actions.onTreePicked(it) }
    actions.launchSender = { sender -> senderLauncher.launch(IntentSenderRequest.Builder(sender).build()) }
    actions.launchTree = { treeLauncher.launch(null) }
    return actions
}

/** Bottom sheet, edit dialog, details dialog, delete confirmation and the "working" spinner. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MediaActionsHost(actions: MediaActions) {
    val r3 = LocalR3.current

    actions.sheet?.let { req ->
        val items = req.items
        val single = items.singleOrNull()
        ModalBottomSheet(onDismissRequest = { actions.sheet = null }, containerColor = r3.background) {
            Column(Modifier.verticalScroll(rememberScrollState()).padding(start = 8.dp, end = 8.dp, bottom = 28.dp)) {
                Text(
                    single?.title ?: stringResource(R.string.selected_count, items.size),
                    color = r3.text, fontSize = 17.sp, maxLines = 1, overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp),
                )
                req.extras.forEach { a -> ActionRow(stringResource(a.labelRes)) { actions.sheet = null; a.run() } }
                if (single != null) {
                    ActionRow(stringResource(R.string.edit_rename)) { actions.sheet = null; actions.edit = single }
                    ActionRow(stringResource(R.string.file_details)) { actions.sheet = null; actions.details = single }
                }
                ActionRow(stringResource(R.string.copy_to)) { actions.sheet = null; actions.startTransfer(items, move = false) }
                ActionRow(stringResource(R.string.move_to)) { actions.sheet = null; actions.startTransfer(items, move = true) }
                ActionRow(stringResource(R.string.delete)) { actions.sheet = null; actions.confirmDelete = items }
            }
        }
    }

    actions.confirmDelete?.let { list ->
        AlertDialog(
            onDismissRequest = { actions.confirmDelete = null }, containerColor = r3.background,
            title = { Text(stringResource(R.string.delete_confirm_title), color = r3.text) },
            text = { Text(stringResource(R.string.delete_confirm_body, list.size), color = r3.subtleText) },
            confirmButton = {
                TextButton({ actions.confirmDelete = null; actions.delete(list) }) {
                    Text(stringResource(R.string.delete), color = Color(0xFFFF5252))
                }
            },
            dismissButton = { TextButton({ actions.confirmDelete = null }) { Text(stringResource(R.string.cancel)) } },
        )
    }

    actions.edit?.let { ref ->
        var fileBase by remember(ref) { mutableStateOf(ref.baseName) }
        var title by remember(ref) { mutableStateOf(ref.title) }
        var artist by remember(ref) { mutableStateOf(ref.artist) }
        var album by remember(ref) { mutableStateOf(ref.album) }
        AlertDialog(
            onDismissRequest = { actions.edit = null }, containerColor = r3.background,
            title = { Text(stringResource(R.string.edit_rename), color = r3.text) },
            text = {
                Column(Modifier.verticalScroll(rememberScrollState())) {
                    OutlinedTextField(fileBase, { fileBase = it }, singleLine = true, label = { Text(stringResource(R.string.file_name)) })
                    OutlinedTextField(title, { title = it }, singleLine = true, label = { Text(stringResource(R.string.title)) }, modifier = Modifier.padding(top = 8.dp))
                    if (!ref.isVideo) {
                        OutlinedTextField(artist, { artist = it }, singleLine = true, label = { Text(stringResource(R.string.artist)) }, modifier = Modifier.padding(top = 8.dp))
                        OutlinedTextField(album, { album = it }, singleLine = true, label = { Text(stringResource(R.string.album)) }, modifier = Modifier.padding(top = 8.dp))
                    }
                }
            },
            confirmButton = {
                TextButton({ actions.edit = null; actions.applyEdit(ref, fileBase, title, artist, album) }) { Text(stringResource(R.string.save)) }
            },
            dismissButton = { TextButton({ actions.edit = null }) { Text(stringResource(R.string.cancel)) } },
        )
    }

    actions.details?.let { ref ->
        AlertDialog(
            onDismissRequest = { actions.details = null }, containerColor = r3.background,
            confirmButton = { TextButton({ actions.details = null }) { Text(stringResource(R.string.close)) } },
            title = { Text(stringResource(R.string.file_details), color = r3.text) },
            text = {
                Column(Modifier.verticalScroll(rememberScrollState())) {
                    InfoRow(stringResource(R.string.title), ref.title)
                    if (!ref.isVideo) {
                        InfoRow(stringResource(R.string.artist), ref.artist)
                        InfoRow(stringResource(R.string.album), ref.album)
                    } else InfoRow(stringResource(R.string.resolution), "${ref.width}x${ref.height}")
                    InfoRow(stringResource(R.string.duration), LibraryOps.formatDuration(ref.durationMs))
                    InfoRow(stringResource(R.string.size), LibraryOps.formatSize(ref.sizeBytes))
                    InfoRow(stringResource(R.string.format), ref.mime)
                    InfoRow(stringResource(R.string.path), ref.path)
                }
            },
        )
    }

    if (actions.working) {
        AlertDialog(
            onDismissRequest = {}, containerColor = r3.background, confirmButton = {},
            title = { Text(stringResource(R.string.act_working), color = r3.text) },
            text = { Row { CircularProgressIndicator(color = r3.primary) } },
        )
    }
}
