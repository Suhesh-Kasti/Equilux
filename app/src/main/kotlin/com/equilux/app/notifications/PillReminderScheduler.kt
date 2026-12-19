package com.equilux.app.notifications

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import com.equilux.app.MainActivity
import com.equilux.app.R
import com.equilux.core.domain.wellness.PillReminder
import java.time.LocalDateTime
import java.time.ZoneId

object PillReminderScheduler {
    const val ACTION_REMIND = "com.equilux.app.action.PILL_REMIND"
    const val ACTION_TAKEN = "com.equilux.app.action.PILL_TAKEN"
    const val EXTRA_ID = "pill_id"
    const val EXTRA_NAME = "pill_name"
    const val EXTRA_HOUR = "pill_hour"
    const val EXTRA_MINUTE = "pill_minute"

    fun scheduleAll(
        context: Context,
        reminders: List<PillReminder>,
    ) {
        reminders.filter { it.enabled }.forEach { schedule(context, it) }
    }

    fun schedule(
        context: Context,
        reminder: PillReminder,
    ) {
        val manager = context.getSystemService(Context.ALARM_SERVICE) as? AlarmManager ?: return
        val intent = Intent(context, PillReminderReceiver::class.java).apply {
            action = ACTION_REMIND
            putExtra(EXTRA_ID, reminder.id)
            putExtra(EXTRA_NAME, reminder.name)
            putExtra(EXTRA_HOUR, reminder.hour)
            putExtra(EXTRA_MINUTE, reminder.minute)
        }
        val pending = PendingIntent.getBroadcast(
            context,
            requestCode(reminder.id),
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
        val now = LocalDateTime.now()
        var next = now
            .withHour(
                reminder.hour.coerceIn(0, 23),
            ).withMinute(reminder.minute.coerceIn(0, 59))
            .withSecond(0)
            .withNano(0)
        if (!next.isAfter(now)) next = next.plusDays(1)
        val triggerAt = next.atZone(ZoneId.systemDefault()).toInstant().toEpochMilli()
        runCatching {
            if (manager.canScheduleExactAlarms()) {
                manager.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerAt, pending)
            } else {
                manager.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerAt, pending)
            }
        }
    }

    fun cancel(
        context: Context,
        id: String,
    ) {
        val manager = context.getSystemService(Context.ALARM_SERVICE) as? AlarmManager ?: return
        val intent = Intent(context, PillReminderReceiver::class.java).setAction(ACTION_REMIND)
        val pending = PendingIntent.getBroadcast(
            context,
            requestCode(id),
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
        manager.cancel(pending)
        EquiluxNotifications.cancelPillReminder(context, id)
    }

    private fun requestCode(id: String): Int = id.hashCode() and 0x7FFFFFF
}

class PillReminderReceiver : BroadcastReceiver() {
    override fun onReceive(
        context: Context,
        intent: Intent,
    ) {
        val id = intent.getStringExtra(PillReminderScheduler.EXTRA_ID).orEmpty()
        val name = intent.getStringExtra(PillReminderScheduler.EXTRA_NAME).orEmpty()
        val hour = intent.getIntExtra(PillReminderScheduler.EXTRA_HOUR, 8)
        val minute = intent.getIntExtra(PillReminderScheduler.EXTRA_MINUTE, 0)
        if (id.isBlank()) return
        when (intent.action) {
            PillReminderScheduler.ACTION_TAKEN -> {
                EquiluxNotifications.cancelPillReminder(context, id)
            }

            else -> {
                showPillNotification(context, id, name, hour, minute)
                PillReminderScheduler.schedule(context, PillReminder(id, name, hour, minute))
            }
        }
    }

    private fun showPillNotification(
        context: Context,
        id: String,
        name: String,
        hour: Int,
        minute: Int,
    ) {
        EquiluxNotifications.ensureChannels(context)
        val flags = PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        val open = PendingIntent.getActivity(context, 40, Intent(context, MainActivity::class.java), flags)
        val takenIntent = Intent(context, PillReminderReceiver::class.java).apply {
            action = PillReminderScheduler.ACTION_TAKEN
            putExtra(PillReminderScheduler.EXTRA_ID, id)
        }
        val taken = PendingIntent.getBroadcast(context, 41, takenIntent, flags)
        val time = String.format(java.util.Locale.US, "%02d:%02d", hour, minute)
        val notification = androidx.core.app.NotificationCompat
            .Builder(context, EquiluxNotifications.CHANNEL_PILL)
            .setSmallIcon(R.drawable.ic_stat_equilux)
            .setColor(0xFF2E9E6B.toInt())
            .setContentTitle(context.getString(R.string.pill_notif_title))
            .setContentText(context.getString(R.string.pill_notif_text, name.ifBlank { "Pill" }, time))
            .setStyle(
                androidx.core.app.NotificationCompat.BigTextStyle().bigText(
                    context.getString(R.string.pill_notif_text, name.ifBlank { "Pill" }, time),
                ),
            ).setContentIntent(open)
            .setAutoCancel(true)
            .setCategory(androidx.core.app.NotificationCompat.CATEGORY_REMINDER)
            .setVisibility(androidx.core.app.NotificationCompat.VISIBILITY_PRIVATE)
            .setPriority(androidx.core.app.NotificationCompat.PRIORITY_HIGH)
            .addAction(0, context.getString(R.string.pill_notif_taken), taken)
            .build()
        runCatching {
            val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as? android.app.NotificationManager
            manager?.notify(id.hashCode(), notification)
        }
    }
}
