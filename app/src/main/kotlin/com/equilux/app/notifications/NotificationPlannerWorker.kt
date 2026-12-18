package com.equilux.app.notifications

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import androidx.core.content.edit
import androidx.work.Constraints
import androidx.work.CoroutineWorker
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import com.equilux.core.domain.data.ProfileRepository
import com.equilux.core.domain.data.StepDayRepository
import com.equilux.core.domain.wellness.NotificationRules
import com.equilux.core.domain.wellness.WellnessRepository
import com.equilux.core.domain.wellness.WellnessSnapshot
import dagger.hilt.EntryPoint
import dagger.hilt.InstallIn
import dagger.hilt.android.EntryPointAccessors
import dagger.hilt.components.SingletonComponent
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import java.time.LocalDate
import java.time.LocalTime
import java.util.concurrent.TimeUnit

@EntryPoint
@InstallIn(SingletonComponent::class)
interface PlannerEntryPoint {
    fun wellnessRepository(): WellnessRepository

    fun profileRepository(): ProfileRepository

    fun stepDayRepository(): StepDayRepository
}

class NotificationPlannerWorker(
    appContext: Context,
    params: WorkerParameters,
) : CoroutineWorker(appContext, params) {
    override suspend fun doWork(): Result {
        val entry = EntryPointAccessors.fromApplication(applicationContext, PlannerEntryPoint::class.java)
        val today = LocalDate.now().toString()
        val snapshot = entry.wellnessRepository().snapshot.first()
        val profile = entry.profileRepository().getProfile()
        val day = entry.stepDayRepository().getDay(today)
        EquiluxNotifications.ensureChannels(applicationContext)
        val waterGoal = profile?.waterGoalMl ?: 2500
        val waterMl = snapshot.waterFor(today)
        val prefs = applicationContext.getSharedPreferences("equilux_notif_planner", Context.MODE_PRIVATE)
        val sentToday = if (prefs.getString("date", "") == today) prefs.getInt("count", 0) else 0
        if (NotificationRules.canPostToday(LocalTime.now(), sentToday, day != null, waterMl < waterGoal)) {
            EquiluxNotifications.postToday(
                context = applicationContext,
                steps = day?.steps ?: 0,
                stepGoal = day?.goalAtTime?.takeIf { it > 0 } ?: profile?.stepGoal ?: 8000,
                waterMl = waterMl,
                waterGoalMl = waterGoal,
            )
            prefs.edit {
                putString("date", today)
                putInt("count", sentToday + 1)
            }
        }
        LivePillManager.refresh(applicationContext)
        return Result.success()
    }

    companion object {
        const val WORK_NAME = "equilux_notification_planner"

        fun schedule(context: Context) {
            val request = PeriodicWorkRequestBuilder<NotificationPlannerWorker>(60, TimeUnit.MINUTES)
                .setConstraints(Constraints.Builder().setRequiresBatteryNotLow(true).build())
                .build()
            WorkManager.getInstance(context).enqueueUniquePeriodicWork(
                WORK_NAME,
                ExistingPeriodicWorkPolicy.KEEP,
                request,
            )
        }
    }
}

class BootReceiver : BroadcastReceiver() {
    override fun onReceive(
        context: Context,
        intent: Intent,
    ) {
        if (intent.action == Intent.ACTION_BOOT_COMPLETED) {
            NotificationPlannerWorker.schedule(context)
            com.equilux.app.steps.StepSyncWorker
                .schedule(context)
            val pending = goAsync()
            CoroutineScope(Dispatchers.IO).launch {
                runCatching {
                    val entry = EntryPointAccessors.fromApplication(
                        context.applicationContext,
                        PlannerEntryPoint::class.java,
                    )
                    PillReminderScheduler.scheduleAll(
                        context.applicationContext,
                        entry
                            .wellnessRepository()
                            .snapshot
                            .first()
                            .pillReminders,
                    )
                }
                pending.finish()
            }
        }
    }
}
