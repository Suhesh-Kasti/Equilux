package com.equilux.app.notifications

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.app.RemoteInput
import com.equilux.app.MainActivity
import com.equilux.app.R

object EquiluxNotifications {
    const val CHANNEL_TODAY = "equilux_today"
    const val CHANNEL_LIVE_PILL = "equilux_live_pill_v2"
    const val CHANNEL_WORKOUT = "equilux_workout_timer"
    const val CHANNEL_PILL = "equilux_pill_reminders"
    const val TODAY_ID = 4201
    const val LIVE_PILL_ID = 4202
    const val ACTION_ADD_WATER = "com.equilux.app.action.ADD_WATER"
    const val ACTION_UNDO_WATER = "com.equilux.app.action.UNDO_WATER"
    const val ACTION_MEAL_REPLY = "com.equilux.app.action.MEAL_REPLY"
    const val ACTION_START_WORKOUT = "com.equilux.app.action.START_WORKOUT"
    const val ACTION_FINISH_WORKOUT = "com.equilux.app.action.FINISH_WORKOUT"
    const val ACTION_START_SLEEP = "com.equilux.app.action.START_SLEEP"
    const val KEY_MEAL_REPLY = "meal_reply"
    const val EXTRA_OPEN_AI_MEAL = "open_ai_meal"

    fun ensureChannels(context: Context) {
        val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager ?: return
        manager.createNotificationChannel(
            NotificationChannel(CHANNEL_TODAY, "Daily summary", NotificationManager.IMPORTANCE_DEFAULT),
        )
        manager.createNotificationChannel(
            NotificationChannel(CHANNEL_WORKOUT, "Workout timer", NotificationManager.IMPORTANCE_LOW),
        )
        manager.createNotificationChannel(
            NotificationChannel(CHANNEL_PILL, "Pill reminders", NotificationManager.IMPORTANCE_HIGH),
        )
        manager.deleteNotificationChannel("equilux_live_pill")
        val liveChannel = NotificationChannel(
            CHANNEL_LIVE_PILL,
            "Live pill",
            NotificationManager.IMPORTANCE_DEFAULT,
        ).apply {
            description = "Silent ongoing summary of steps, calories, water, sleep and workout timer"
            setSound(null, null)
            enableVibration(false)
            setShowBadge(false)
            lockscreenVisibility = Notification.VISIBILITY_PRIVATE
        }
        manager.createNotificationChannel(liveChannel)
    }

    fun postToday(
        context: Context,
        steps: Int,
        stepGoal: Int,
        waterMl: Int,
        waterGoalMl: Int,
    ) {
        ensureChannels(context)
        val flags = PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        val open = PendingIntent.getActivity(context, 0, Intent(context, MainActivity::class.java), flags)
        val addWater = PendingIntent.getBroadcast(
            context,
            1,
            Intent(context, TodayActionReceiver::class.java).setAction(ACTION_ADD_WATER),
            flags,
        )
        val undoWater = PendingIntent.getBroadcast(
            context,
            2,
            Intent(context, TodayActionReceiver::class.java).setAction(ACTION_UNDO_WATER),
            flags,
        )
        val replyIntent = Intent(context, TodayActionReceiver::class.java).setAction(ACTION_MEAL_REPLY)
        val reply = RemoteInput
            .Builder(KEY_MEAL_REPLY)
            .setLabel(context.getString(R.string.notif_meal_reply_label))
            .build()
        val replyAction = NotificationCompat.Action
            .Builder(
                0,
                context.getString(R.string.notif_log_meal),
                PendingIntent.getBroadcast(context, 3, replyIntent, flags),
            ).addRemoteInput(reply)
            .build()
        val notification = NotificationCompat
            .Builder(context, CHANNEL_TODAY)
            .setSmallIcon(R.drawable.ic_stat_equilux)
            .setColor(0xFF2E9E6B.toInt())
            .setContentTitle(context.getString(R.string.notif_today_title))
            .setContentText(context.getString(R.string.notif_today_text, steps, stepGoal, waterMl, waterGoalMl))
            .setStyle(
                NotificationCompat.BigTextStyle().bigText(
                    context.getString(R.string.notif_today_big_text, steps, stepGoal, waterMl, waterGoalMl),
                ),
            ).setContentIntent(open)
            .setAutoCancel(false)
            .setOnlyAlertOnce(true)
            .setCategory(NotificationCompat.CATEGORY_STATUS)
            .setVisibility(NotificationCompat.VISIBILITY_PRIVATE)
            .addAction(0, context.getString(R.string.notif_live_add_water), addWater)
            .addAction(0, context.getString(R.string.notif_undo_water), undoWater)
            .addAction(replyAction)
            .build()
        runCatching {
            (context.getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager)
                ?.notify(TODAY_ID, notification)
        }
    }

    fun cancelPillReminder(
        context: Context,
        id: String,
    ) {
        val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager
        manager?.cancel(id.hashCode())
    }

    fun cancelLivePill(context: Context) {
        val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager
        manager?.cancel(LIVE_PILL_ID)
    }

    fun canPromoteLivePill(context: Context): Boolean =
        runCatching { NotificationManagerCompat.from(context).canPostPromotedNotifications() }.getOrDefault(false)

    fun postLivePill(
        context: Context,
        payload: com.equilux.core.domain.wellness.LivePillPayload,
        activeWorkoutName: String? = null,
        accentColor: Int = 0xFF2E9E6B.toInt(),
        sleepActive: Boolean = false,
    ) {
        ensureChannels(context)
        val flags = PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        val open = PendingIntent.getActivity(context, 4, Intent(context, MainActivity::class.java), flags)
        val dismiss = PendingIntent.getBroadcast(
            context,
            5,
            Intent(context, LivePillDismissReceiver::class.java),
            flags,
        )
        val addWater = PendingIntent.getBroadcast(
            context,
            6,
            Intent(context, TodayActionReceiver::class.java).setAction(ACTION_ADD_WATER),
            flags,
        )
        val mealPhoto = PendingIntent.getActivity(
            context,
            7,
            Intent(context, MainActivity::class.java)
                .putExtra(EXTRA_OPEN_AI_MEAL, true)
                .addFlags(Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP),
            flags,
        )
        val workoutAction = if (activeWorkoutName != null) {
            PendingIntent.getBroadcast(
                context,
                8,
                Intent(context, TodayActionReceiver::class.java).setAction(ACTION_FINISH_WORKOUT),
                flags,
            )
        } else {
            PendingIntent.getBroadcast(
                context,
                8,
                Intent(context, TodayActionReceiver::class.java).setAction(ACTION_START_WORKOUT),
                flags,
            )
        }
        val sleepAction = PendingIntent.getBroadcast(
            context,
            9,
            Intent(context, TodayActionReceiver::class.java).setAction(ACTION_START_SLEEP),
            flags,
        )
        val builder = NotificationCompat
            .Builder(context, CHANNEL_LIVE_PILL)
            .setSmallIcon(R.drawable.ic_stat_equilux)
            .setColor(accentColor)
            .setColorized(false)
            .setContentTitle(payload.title)
            .setContentText(payload.headline)
            .setContentIntent(open)
            .setDeleteIntent(dismiss)
            .setOngoing(true)
            .setOnlyAlertOnce(true)
            .setSilent(true)
            .setShowWhen(false)
            .setPriority(NotificationCompat.PRIORITY_DEFAULT)
            .setCategory(NotificationCompat.CATEGORY_PROGRESS)
            .setVisibility(NotificationCompat.VISIBILITY_PRIVATE)
            .setShortCriticalText(payload.compact)
            .setRequestPromotedOngoing(true)
            .addAction(
                R.drawable.ic_notif_dumbbell,
                context.getString(
                    if (activeWorkoutName != null) R.string.notif_finish_workout else R.string.notif_start_workout,
                ),
                workoutAction,
            ).addAction(R.drawable.ic_notif_water, context.getString(R.string.notif_live_add_water), addWater)
            .addAction(
                R.drawable.ic_notif_moon,
                context.getString(if (sleepActive) R.string.notif_wake_action else R.string.notif_sleep_action),
                sleepAction,
            ).addAction(R.drawable.ic_notif_camera, context.getString(R.string.notif_meal_photo), mealPhoto)
        val started = payload.chronometerStartedAt
        if (started != null) {
            builder.setStyle(NotificationCompat.BigTextStyle().bigText(payload.headline + "\n" + payload.summary))
            builder.setUsesChronometer(true).setWhen(started).setShowWhen(true)
        } else {
            if (Build.VERSION.SDK_INT >= 36) {
                val progressStyle = NotificationCompat
                    .ProgressStyle()
                    .setProgress(payload.progressPercent.coerceIn(0, 100))
                    .setStyledByProgress(true)
                builder.setStyle(progressStyle)
                builder.setSubText(payload.summary)
            } else {
                builder.setSubText(payload.title)
                builder.setStyle(
                    NotificationCompat.BigTextStyle().bigText(
                        payload.headline + "\n" + payload.summary + "\n" + payload.details,
                    ),
                )
                builder.setProgress(100, payload.progressPercent.coerceIn(0, 100), false)
            }
        }
        runCatching {
            (context.getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager)
                ?.notify(LIVE_PILL_ID, builder.build())
        }
    }
}
