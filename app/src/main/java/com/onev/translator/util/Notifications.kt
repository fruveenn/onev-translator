package com.onev.translator.util

import android.app.NotificationChannel
import android.app.NotificationManager
import android.content.Context
import android.os.Build
import androidx.core.app.NotificationCompat
import com.onev.translator.R

object Notifications {
    const val CHANNEL_BUBBLE = "onev_bubble"
    const val CHANNEL_CAPTURE = "onev_capture"
    const val ID_BUBBLE = 1001
    const val ID_CAPTURE = 1002

    fun ensureChannels(context: Context) {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) return
        val manager = context.getSystemService(NotificationManager::class.java) ?: return
        val bubble = NotificationChannel(
            CHANNEL_BUBBLE,
            context.getString(R.string.bubble_channel_name),
            NotificationManager.IMPORTANCE_LOW,
        ).apply { description = context.getString(R.string.bubble_channel_description) }

        val capture = NotificationChannel(
            CHANNEL_CAPTURE,
            context.getString(R.string.capture_channel_name),
            NotificationManager.IMPORTANCE_LOW,
        ).apply { description = context.getString(R.string.capture_channel_description) }

        manager.createNotificationChannel(bubble)
        manager.createNotificationChannel(capture)
    }

    fun bubbleNotification(context: Context): NotificationCompat.Builder {
        return NotificationCompat.Builder(context, CHANNEL_BUBBLE)
            .setSmallIcon(R.drawable.ic_stat_translate)
            .setContentTitle(context.getString(R.string.notification_bubble_title))
            .setContentText(context.getString(R.string.notification_bubble_text))
            .setOngoing(true)
            .setCategory(NotificationCompat.CATEGORY_SERVICE)
            .setPriority(NotificationCompat.PRIORITY_LOW)
    }

    fun captureNotification(context: Context): NotificationCompat.Builder {
        return NotificationCompat.Builder(context, CHANNEL_CAPTURE)
            .setSmallIcon(R.drawable.ic_stat_translate)
            .setContentTitle(context.getString(R.string.notification_capture_title))
            .setContentText(context.getString(R.string.notification_capture_text))
            .setOngoing(true)
            .setCategory(NotificationCompat.CATEGORY_SERVICE)
            .setPriority(NotificationCompat.PRIORITY_LOW)
    }
}
