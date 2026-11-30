package com.mohamedgamil.r3player.widget

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.widget.RemoteViews
import androidx.media3.common.util.UnstableApi
import com.mohamedgamil.r3player.MainActivity
import com.mohamedgamil.r3player.R
import com.mohamedgamil.r3player.audio.PlaybackService

// 3R Player - Copyright (c) 2026 Mohamed Gamil. All Rights Reserved.

@UnstableApi
class PlayerWidgetProvider : AppWidgetProvider() {

    override fun onUpdate(context: Context, manager: AppWidgetManager, ids: IntArray) {
        ids.forEach { manager.updateAppWidget(it, build(context, null, null, false)) }
    }

    companion object {
        @UnstableApi
        fun build(context: Context, title: String?, artist: String?, playing: Boolean): RemoteViews {
            val rv = RemoteViews(context.packageName, R.layout.widget_player)
            rv.setTextViewText(R.id.widget_title, title ?: context.getString(R.string.app_name))
            rv.setTextViewText(R.id.widget_artist, artist ?: "")
            rv.setImageViewResource(
                R.id.widget_play,
                if (playing) android.R.drawable.ic_media_pause else android.R.drawable.ic_media_play,
            )
            rv.setOnClickPendingIntent(R.id.widget_prev, service(context, PlaybackService.ACTION_PREV, 1))
            rv.setOnClickPendingIntent(R.id.widget_play, service(context, PlaybackService.ACTION_TOGGLE, 2))
            rv.setOnClickPendingIntent(R.id.widget_next, service(context, PlaybackService.ACTION_NEXT, 3))
            rv.setOnClickPendingIntent(
                R.id.widget_root,
                PendingIntent.getActivity(
                    context, 4, Intent(context, MainActivity::class.java),
                    PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT,
                ),
            )
            return rv
        }

        @UnstableApi
        private fun service(context: Context, action: String, code: Int): PendingIntent =
            PendingIntent.getService(
                context, code,
                Intent(context, PlaybackService::class.java).setAction(action),
                PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT,
            )

        @UnstableApi
        fun push(context: Context, title: String?, artist: String?, playing: Boolean) {
            val mgr = AppWidgetManager.getInstance(context)
            val ids = mgr.getAppWidgetIds(ComponentName(context, PlayerWidgetProvider::class.java))
            if (ids.isEmpty()) return
            val rv = build(context, title, artist, playing)
            ids.forEach { mgr.updateAppWidget(it, rv) }
        }
    }
}
