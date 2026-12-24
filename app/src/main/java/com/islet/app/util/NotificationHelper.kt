package com.islet.app.util

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import androidx.core.app.NotificationCompat
import com.islet.app.R
import com.islet.app.ui.MainActivity

object NotificationHelper {

    const val CHANNEL_OVERLAY_ID = "islet_overlay_channel"
    const val CHANNEL_TIMER_ID = "islet_timer_channel"
    const val NOTIF_OVERLAY_ID = 1001
    const val NOTIF_TIMER_DONE_ID = 1002

    fun createChannels(context: Context) {
        val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager
            ?: return

        val overlayChannel = NotificationChannel(
            CHANNEL_OVERLAY_ID,
            context.getString(R.string.channel_overlay_name),
            NotificationManager.IMPORTANCE_LOW
        ).apply {
            description = context.getString(R.string.channel_overlay_desc)
            setShowBadge(false)
            enableLights(false)
            enableVibration(false)
        }

        val timerChannel = NotificationChannel(
            CHANNEL_TIMER_ID,
            context.getString(R.string.channel_timer_name),
            NotificationManager.IMPORTANCE_HIGH
        ).apply {
            description = context.getString(R.string.channel_timer_desc)
            enableVibration(true)
        }

        manager.createNotificationChannel(overlayChannel)
        manager.createNotificationChannel(timerChannel)
    }

    fun buildOverlayNotification(context: Context): Notification {
        val openIntent = Intent(context, MainActivity::class.java)
            .addFlags(Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP)
        val pendingOpen = PendingIntent.getActivity(
            context,
            0,
            openIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        return NotificationCompat.Builder(context, CHANNEL_OVERLAY_ID)
            .setSmallIcon(R.drawable.ic_stat_islet)
            .setContentTitle("Islet is active")
            .setContentText("Floating island and pet are running locally.")
            .setContentIntent(pendingOpen)
            .setOngoing(true)
            .setPriority(NotificationCompat.PRIORITY_LOW)
            .setCategory(NotificationCompat.CATEGORY_SERVICE)
            .setSilent(true)
            .build()
    }

    fun showTimerFinishedNotification(context: Context, label: String) {
        val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager
            ?: return
        val openIntent = Intent(context, MainActivity::class.java)
            .addFlags(Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP)
        val pendingOpen = PendingIntent.getActivity(
            context,
            1,
            openIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        val notif = NotificationCompat.Builder(context, CHANNEL_TIMER_ID)
            .setSmallIcon(R.drawable.ic_stat_islet)
            .setContentTitle(label.ifBlank { "Timer" })
            .setContentText("Time's up!")
            .setContentIntent(pendingOpen)
            .setAutoCancel(true)
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setCategory(NotificationCompat.CATEGORY_ALARM)
            .build()
        manager.notify(NOTIF_TIMER_DONE_ID, notif)
    }
}
