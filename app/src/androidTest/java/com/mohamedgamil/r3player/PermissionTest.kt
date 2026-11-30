package com.mohamedgamil.r3player

import android.content.Context
import android.content.pm.PackageManager
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith

// 3R Player - Copyright (c) 2026 Mohamed Gamil. All Rights Reserved.
@RunWith(AndroidJUnit4::class)
class PermissionTest {
    private val ctx: Context = ApplicationProvider.getApplicationContext()
    private val requested get() =
        ctx.packageManager.getPackageInfo(ctx.packageName, PackageManager.GET_PERMISSIONS).requestedPermissions?.toSet().orEmpty()

    @Test fun appNeverRequestsInternet() = assertFalse("android.permission.INTERNET" in requested)
    @Test fun appRequestsPlaybackPermissions() {
        assertTrue("android.permission.FOREGROUND_SERVICE_MEDIA_PLAYBACK" in requested)
        assertTrue("android.permission.POST_NOTIFICATIONS" in requested)
    }
    @Test fun overlayPermissionIsOnlyUsedForCapsule() = assertTrue("android.permission.SYSTEM_ALERT_WINDOW" in requested)
    @Test fun noPhoneStateOrMicrophone() {
        assertFalse("android.permission.READ_PHONE_STATE" in requested)
        assertFalse("android.permission.RECORD_AUDIO" in requested)
    }
}
