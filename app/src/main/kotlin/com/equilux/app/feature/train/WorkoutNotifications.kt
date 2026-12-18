package com.equilux.app.feature.train

import android.app.NotificationChannel
import android.app.NotificationManager
import android.content.Context
import androidx.core.app.NotificationCompat
import com.equilux.app.R

object WorkoutNotifications {
    private const val CHANNEL_ID = "equilux_workout_timer"
    private const val NOTIFICATION_ID = 4101

    fun start(
        context: Context,
        title: String,
        startedAt: Long,
    ) {
        val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager ?: return
        manager.createNotificationChannel(
            NotificationChannel(CHANNEL_ID, "Equilux workout timer", NotificationManager.IMPORTANCE_LOW),
        )
        val notification = NotificationCompat
            .Builder(context, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_launcher_fg_daybreak)
            .setContentTitle(title)
            .setContentText(context.getString(R.string.train_active_title, title))
            .setUsesChronometer(true)
            .setWhen(startedAt)
            .setShowWhen(true)
            .setOngoing(true)
            .setOnlyAlertOnce(true)
            .build()
        runCatching { manager.notify(NOTIFICATION_ID, notification) }
    }

    fun stop(context: Context) {
        val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager ?: return
        manager.cancel(NOTIFICATION_ID)
    }
}
