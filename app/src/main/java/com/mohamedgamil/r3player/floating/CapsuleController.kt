package com.mohamedgamil.r3player.floating

import android.content.Context
import android.content.Intent
import android.graphics.PixelFormat
import android.provider.Settings
import android.view.Gravity
import android.view.View
import android.view.WindowManager
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.SkipNext
import androidx.compose.material.icons.rounded.SkipPrevious
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.ComposeView
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleOwner
import androidx.lifecycle.LifecycleRegistry
import androidx.lifecycle.ViewModelStore
import androidx.lifecycle.ViewModelStoreOwner
import androidx.lifecycle.setViewTreeLifecycleOwner
import androidx.lifecycle.setViewTreeViewModelStoreOwner
import androidx.media3.common.MediaItem
import androidx.media3.common.Player
import androidx.savedstate.SavedStateRegistry
import androidx.savedstate.SavedStateRegistryController
import androidx.savedstate.SavedStateRegistryOwner
import androidx.savedstate.setViewTreeSavedStateRegistryOwner
import coil.compose.AsyncImage
import com.mohamedgamil.r3player.MainActivity
import com.mohamedgamil.r3player.data.settings.SettingsRepository
import com.mohamedgamil.r3player.data.settings.ThemeRepository
import com.mohamedgamil.r3player.domain.model.AppSettings
import com.mohamedgamil.r3player.domain.model.ThemeConfig
import com.mohamedgamil.r3player.domain.model.ThemePresets
import com.mohamedgamil.r3player.ui.components.AudioWave
import dagger.hilt.EntryPoint
import dagger.hilt.InstallIn
import dagger.hilt.android.EntryPointAccessors
import dagger.hilt.components.SingletonComponent
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.launch

// 3R Player - Copyright (c) 2026 Mohamed Gamil. All Rights Reserved.

@EntryPoint
@InstallIn(SingletonComponent::class)
interface CapsuleEntryPoint {
    fun settingsRepository(): SettingsRepository
    fun themeRepository(): ThemeRepository
}

data class CapsuleUi(
    val title: String = "",
    val artist: String = "",
    val artUri: String? = null,
    val playing: Boolean = false,
    val progress: Float = 0f,
    val style: String = "compact",
    val scale: Float = 1f,
    val alpha: Float = 0.92f,
    val color: Color = Color.Black,
    val accent: Color = Color(0xFFFFC83D),
    val text: Color = Color.White,
)

private class OverlayOwner : LifecycleOwner, SavedStateRegistryOwner, ViewModelStoreOwner {
    private val registry = LifecycleRegistry(this)
    private val controller = SavedStateRegistryController.create(this)
    override val viewModelStore = ViewModelStore()
    override val lifecycle: Lifecycle get() = registry
    override val savedStateRegistry: SavedStateRegistry get() = controller.savedStateRegistry

    fun start() {
        controller.performAttach()
        controller.performRestore(null)
        registry.currentState = Lifecycle.State.RESUMED
    }

    fun stop() {
        registry.currentState = Lifecycle.State.DESTROYED
        viewModelStore.clear()
    }
}

/**
 * Floating "Dynamic Island" style capsule drawn with the official TYPE_APPLICATION_OVERLAY window.
 * It needs the user-granted "Display over other apps" permission and is simply not shown without it.
 * It lives inside the playback service, so no extra service/permission is required.
 */
class CapsuleController(private val context: Context, private val player: Player) {
    private val wm = context.getSystemService(Context.WINDOW_SERVICE) as WindowManager
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private val ui = MutableStateFlow(CapsuleUi())
    private var view: ComposeView? = null
    private var owner: OverlayOwner? = null
    private var params: WindowManager.LayoutParams? = null
    private var settings = AppSettings()
    private var theme: ThemeConfig = ThemePresets.default
    private var hiddenBySwipe = false
    private var tickJob: Job? = null

    private val listener = object : Player.Listener {
        override fun onEvents(p: Player, events: Player.Events) {
            if (events.contains(Player.EVENT_MEDIA_ITEM_TRANSITION)) hiddenBySwipe = false
            refresh()
        }
    }

    init {
        val ep = EntryPointAccessors.fromApplication(context.applicationContext, CapsuleEntryPoint::class.java)
        player.addListener(listener)
        scope.launch { ep.settingsRepository().settings.collect { settings = it; refresh() } }
        scope.launch { ep.themeRepository().active.collect { theme = it; refresh() } }
        tickJob = scope.launch {
            while (true) {
                if (view != null) updateProgress()
                delay(500)
            }
        }
    }

    private fun updateProgress() {
        val d = player.duration
        val prog = if (d > 0) (player.currentPosition.toFloat() / d).coerceIn(0f, 1f) else 0f
        ui.value = ui.value.copy(progress = prog)
    }

    private fun shouldShow(): Boolean =
        settings.capsuleEnabled && Settings.canDrawOverlays(context) && !hiddenBySwipe &&
            player.mediaItemCount > 0 &&
            (player.playbackState == Player.STATE_READY || player.playbackState == Player.STATE_BUFFERING)

    private fun refresh() {
        val md = player.mediaMetadata
        ui.value = CapsuleUi(
            title = md.title?.toString() ?: "",
            artist = md.artist?.toString() ?: "",
            artUri = md.artworkUri?.toString(),
            playing = player.isPlaying,
            progress = ui.value.progress,
            style = settings.capsuleStyle,
            scale = settings.capsuleScale,
            alpha = settings.capsuleAlpha,
            color = Color(theme.capsuleColor),
            accent = Color(theme.primary),
            text = Color(theme.text),
        )
        if (shouldShow()) {
            show()
            params?.let { lp ->
                val d = context.resources.displayMetrics.density
                lp.y = (settings.capsuleYdp * d).toInt()
                lp.x = (settings.capsuleXdp * d).toInt()
                try { view?.let { wm.updateViewLayout(it, lp) } } catch (_: Exception) {}
            }
        } else hide()
    }

    private fun show() {
        if (view != null) return
        val o = OverlayOwner().also { it.start() }
        val lp = WindowManager.LayoutParams(
            WindowManager.LayoutParams.WRAP_CONTENT,
            WindowManager.LayoutParams.WRAP_CONTENT,
            WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY,
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or
                WindowManager.LayoutParams.FLAG_NOT_TOUCH_MODAL or
                WindowManager.LayoutParams.FLAG_LAYOUT_NO_LIMITS,
            PixelFormat.TRANSLUCENT,
        ).apply { gravity = Gravity.TOP or Gravity.CENTER_HORIZONTAL }

        val cv = ComposeView(context).apply {
            setViewTreeLifecycleOwner(o)
            setViewTreeSavedStateRegistryOwner(o)
            setViewTreeViewModelStoreOwner(o)
            setContent {
                val s by ui.collectAsState()
                CapsuleContent(
                    s,
                    onOpen = {
                        context.startActivity(
                            Intent(context, MainActivity::class.java)
                                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP)
                        )
                    },
                    onToggle = { if (player.isPlaying) player.pause() else player.play() },
                    onNext = { player.seekToNextMediaItem() },
                    onPrev = { player.seekToPreviousMediaItem() },
                    onDismiss = { hiddenBySwipe = true; hide() },
                )
            }
        }
        try {
            wm.addView(cv, lp)
            view = cv; owner = o; params = lp
            val d = context.resources.displayMetrics.density
            lp.y = (settings.capsuleYdp * d).toInt()
            lp.x = (settings.capsuleXdp * d).toInt()
            wm.updateViewLayout(cv, lp)
        } catch (_: Exception) {
            o.stop()
        }
    }

    private fun hide() {
        view?.let { try { wm.removeView(it) } catch (_: Exception) {} }
        owner?.stop()
        view = null; owner = null; params = null
    }

    fun release() {
        player.removeListener(listener)
        hide()
        tickJob?.cancel()
        scope.cancel()
    }
}

@Composable
private fun CapsuleContent(
    s: CapsuleUi,
    onOpen: () -> Unit,
    onToggle: () -> Unit,
    onNext: () -> Unit,
    onPrev: () -> Unit,
    onDismiss: () -> Unit,
) {
    val shape = RoundedCornerShape(if (s.style == "expanded") 28.dp else 50.dp)
    val widthDp = when (s.style) { "mini" -> 150; "expanded" -> 320; else -> 250 } * s.scale
    val dragAcc = androidx.compose.runtime.remember { floatArrayOf(0f) }
    Column(
        Modifier
            .padding(top = 4.dp)
            .width(widthDp.dp)
            .alpha(s.alpha)
            .clip(shape)
            .background(s.color)
            .border(1.dp, s.accent.copy(alpha = 0.7f), shape)
            .pointerInput(Unit) {
                detectVerticalDragGestures(
                    onDragEnd = { if (dragAcc[0] < -30f) onDismiss(); dragAcc[0] = 0f },
                ) { _, amount -> dragAcc[0] += amount }
            }
            .clickable(onClick = onOpen)
            .padding(horizontal = 10.dp, vertical = 8.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Box(Modifier.size((if (s.style == "mini") 28 else 38).dp).clip(CircleShape).background(s.accent.copy(0.25f))) {
                AsyncImage(model = s.artUri, contentDescription = null, modifier = Modifier.size(38.dp))
            }
            if (s.style != "mini") {
                Column(Modifier.weight(1f)) {
                    Text(s.title, color = s.text, fontSize = 13.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    Text(s.artist, color = s.accent, fontSize = 11.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
            } else Box(Modifier.weight(1f))
            AudioWave(playing = s.playing, color = s.accent, modifier = Modifier.width(26.dp).height(18.dp))
            Icon(
                if (s.playing) Icons.Rounded.Pause else Icons.Rounded.PlayArrow, null, tint = s.text,
                modifier = Modifier.size(28.dp).clip(CircleShape).clickable(onClick = onToggle),
            )
        }
        if (s.style == "expanded") {
            Row(
                Modifier.fillMaxWidth().padding(top = 6.dp),
                horizontalArrangement = Arrangement.SpaceEvenly,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Icon(Icons.Rounded.SkipPrevious, null, tint = s.text, modifier = Modifier.size(30.dp).clickable(onClick = onPrev))
                Icon(Icons.Rounded.SkipNext, null, tint = s.text, modifier = Modifier.size(30.dp).clickable(onClick = onNext))
            }
        }
        if (s.style != "mini") {
            LinearProgressIndicator(
                progress = { s.progress },
                modifier = Modifier.fillMaxWidth().padding(top = 6.dp).height(2.dp),
                color = s.accent,
                trackColor = s.accent.copy(alpha = 0.2f),
            )
        }
    }
}
