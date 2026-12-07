package com.mohamedgamil.r3player

import android.content.Intent
import android.os.Build
import android.os.Bundle
import android.view.WindowManager
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.appcompat.app.AppCompatActivity
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Density
import androidx.core.splashscreen.SplashScreen.Companion.installSplashScreen
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.media3.common.util.UnstableApi
import androidx.compose.material3.Text
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import com.mohamedgamil.r3player.update.UpdateDialog
import com.mohamedgamil.r3player.update.Updater
import com.mohamedgamil.r3player.ui.screens.AppNav
import com.mohamedgamil.r3player.ui.theme.R3Theme
import com.mohamedgamil.r3player.ui.viewmodel.SettingsViewModel
import com.mohamedgamil.r3player.ui.viewmodel.ThemeViewModel
import dagger.hilt.android.AndroidEntryPoint

// 3R Player - Copyright (c) 2026 Mohamed Gamil. All Rights Reserved.

@UnstableApi
@AndroidEntryPoint
class MainActivity : AppCompatActivity() {
    /** A file opened from another app / file manager ("Open with 3R Player"). Consumed by AppNav. */
    private val externalView = mutableStateOf<Intent?>(null)

    override fun onCreate(savedInstanceState: Bundle?) {
        installSplashScreen()
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        if (savedInstanceState == null) captureView(intent)
        setContent { Root() }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        captureView(intent)
    }

    private fun captureView(i: Intent?) {
        if (i?.action == Intent.ACTION_VIEW && i.data != null) externalView.value = i
    }

    @Composable
    private fun Root() {
        val themeVm: ThemeViewModel = hiltViewModel()
        val settingsVm: SettingsViewModel = hiltViewModel()
        val active by themeVm.active.collectAsStateWithLifecycle()
        val preview by themeVm.preview.collectAsStateWithLifecycle()
        val settings by settingsVm.settings.collectAsStateWithLifecycle()
        val baseTheme = preview ?: active
        val themeCfg = if (settings.accentOverride != 0L) baseTheme.copy(primary = settings.accentOverride) else baseTheme

        // Ask the display for its highest refresh rate (60/90/120 Hz as the device supports) or fall back to default.
        LaunchedEffect(settings.highRefresh) { applyRefreshRate(settings.highRefresh) }

        val d = LocalDensity.current
        CompositionLocalProvider(LocalDensity provides Density(d.density, d.fontScale * settings.fontScale)) {
            androidx.compose.runtime.CompositionLocalProvider(
                com.mohamedgamil.r3player.ui.theme.LocalHaptics provides settings.haptics,
                com.mohamedgamil.r3player.ui.theme.LocalBgImage provides com.mohamedgamil.r3player.ui.theme.BgImage(settings.bgImagePath, settings.bgBlur, settings.bgDim),
            ) {
                R3Theme(themeCfg, reduceMotion = settings.reduceMotion) {
                    AppNav(externalIntent = externalView.value, onExternalHandled = { externalView.value = null })
                    // Optional self-update: silent check at most twice a day; the user can always decline.
                    var updateInfo by remember { mutableStateOf<Updater.Info?>(null) }
                    var downloading by remember { mutableStateOf(false) }
                    var updateProgress by remember { mutableStateOf<Updater.Progress?>(null) }
                    var updateError by remember { mutableStateOf<String?>(null) }
                    var updateTask by remember { mutableStateOf<Updater.DownloadTask?>(null) }
                    LaunchedEffect(Unit) { Updater.autoCheck(this@MainActivity) { updateInfo = it } }
                    updateInfo?.let { info ->
                        UpdateDialog(
                            info = info,
                            downloading = downloading,
                            progress = updateProgress,
                            error = updateError,
                            onUpdate = {
                                updateError = null
                                updateProgress = null
                                downloading = true
                                updateTask = Updater.downloadAndInstall(
                                    this@MainActivity, info,
                                    onProgress = { updateProgress = it },
                                    onError = { downloading = false; updateError = it },
                                )
                            },
                            onCancel = {
                                updateTask?.cancel()
                                updateTask = null
                                downloading = false
                                updateProgress = null
                                updateError = null
                                updateInfo = null
                            },
                            onLater = { Updater.snooze(this@MainActivity); updateInfo = null },
                            onDismiss = {
                                if (!downloading) {
                                    updateInfo = null
                                    updateError = null
                                    updateProgress = null
                                }
                            },
                        )
                    }
                }
            }
        }
    }

    @Suppress("DEPRECATION")
    private fun applyRefreshRate(high: Boolean) {
        try {
            val disp = if (Build.VERSION.SDK_INT >= 30) this.display else windowManager.defaultDisplay
            val modes = disp?.supportedModes ?: return
            val best = if (high) modes.maxByOrNull { it.refreshRate } else null
            val lp: WindowManager.LayoutParams = window.attributes
            lp.preferredDisplayModeId = best?.modeId ?: 0
            window.attributes = lp
        } catch (_: Exception) {
        }
    }
}
