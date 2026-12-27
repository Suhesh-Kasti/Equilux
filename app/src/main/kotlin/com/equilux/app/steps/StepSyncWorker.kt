package com.equilux.app.steps

import android.content.Context
import android.util.Log
import androidx.core.content.edit
import androidx.work.Constraints
import androidx.work.CoroutineWorker
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.ExistingWorkPolicy
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import com.equilux.core.data.health.StepSensorFallback
import com.equilux.core.domain.data.HealthConnectGateway
import com.equilux.core.domain.data.ProfileRepository
import com.equilux.core.domain.data.StepDayRepository
import com.equilux.core.domain.data.StepSource
import com.equilux.core.domain.data.toStepDay
import com.equilux.core.domain.wellness.SleepEntry
import com.equilux.core.domain.wellness.WellnessRepository
import dagger.hilt.EntryPoint
import dagger.hilt.InstallIn
import dagger.hilt.android.EntryPointAccessors
import dagger.hilt.components.SingletonComponent
import java.time.LocalDate
import java.util.concurrent.TimeUnit

@EntryPoint
@InstallIn(SingletonComponent::class)
interface StepWorkerEntryPoint {
    fun healthConnectGateway(): HealthConnectGateway

    fun stepSensorFallback(): StepSensorFallback

    fun stepDayRepository(): StepDayRepository

    fun profileRepository(): ProfileRepository

    fun wellnessRepository(): WellnessRepository
}

object HealthSyncRunner {
    suspend fun runIfPermitted(context: Context) {
        val entry = EntryPointAccessors.fromApplication(context.applicationContext, StepWorkerEntryPoint::class.java)
        val gateway = entry.healthConnectGateway()
        if (gateway.hasStepsPermission() || gateway.hasSleepPermission()) {
            run(context)
        }
    }

    suspend fun run(context: Context) {
        val entry = EntryPointAccessors.fromApplication(context.applicationContext, StepWorkerEntryPoint::class.java)
        val gateway = entry.healthConnectGateway()
        val goal = entry.profileRepository().getProfile()?.stepGoal ?: StepSyncWorker.DEFAULT_GOAL
        val stepsRepo = entry.stepDayRepository()
        val prefs = context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        if (gateway.hasStepsPermission()) {
            syncSteps(gateway, stepsRepo, goal, prefs)
        }
        if (gateway.hasSleepPermission()) {
            syncSleep(gateway, entry.wellnessRepository())
        } else if (!gateway.hasStepsPermission()) {
            entry.stepSensorFallback().readSteps()?.let { aggregate ->
                stepsRepo.saveDay(aggregate.toStepDay(goalAtTime = goal, source = StepSource.SENSOR))
            }
        }
        runCatching {
            com.equilux.app.notifications.LivePillManager
                .refresh(context.applicationContext)
        }
    }

    private suspend fun syncSteps(
        gateway: HealthConnectGateway,
        repository: StepDayRepository,
        goal: Int,
        prefs: android.content.SharedPreferences,
    ) {
        val token = prefs.getString(KEY_TOKEN, null)
        val changes = if (token == null) null else gateway.readChanges(token)
        if (token == null || changes?.expired == true) {
            val days = backfillSteps(gateway, repository, goal)
            Log.w(
                "EquiluxHealth",
                "steps backfill days=" + days.size + " today=" + days.lastOrNull()?.localDate + " steps=" +
                    days.lastOrNull()?.steps,
            )
            saveToken(prefs, gateway.readChanges(null).nextToken)
        } else {
            changes?.changedDates.orEmpty().forEach { date ->
                gateway.readDaily(date, date).firstOrNull()?.let { aggregate ->
                    repository.saveDay(aggregate.toStepDay(goalAtTime = goal))
                }
            }
            if (changes?.changedDates.isNullOrEmpty()) {
                val days = backfillSteps(gateway, repository, goal)
                Log.w("EquiluxHealth", "steps refresh days=" + days.size + " today=" + days.lastOrNull()?.steps)
            }
            saveToken(prefs, changes?.nextToken)
        }
        val today = LocalDate.now()
        gateway.readDaily(today, today).firstOrNull()?.let { aggregate ->
            repository.saveDay(aggregate.toStepDay(goalAtTime = goal))
        }
    }

    private suspend fun syncSleep(
        gateway: HealthConnectGateway,
        wellness: WellnessRepository,
    ) {
        val today = LocalDate.now()
        val sleep = gateway.readSleep(today.minusDays(BACKFILL_DAYS - 1), today)
        if (sleep.isEmpty()) return
        wellness.update { snapshot ->
            val hcDates = sleep.map { it.localDate.toString() }.toSet()
            val entries = sleep.map { record ->
                SleepEntry(
                    id = "hc-${record.localDate}",
                    localDate = record.localDate.toString(),
                    bedtimeMinutes = record.bedtimeMinutes,
                    wakeMinutes = record.wakeMinutes,
                    deepMinutes = record.deepMinutes,
                    remMinutes = record.remMinutes,
                    source = "hc",
                )
            }
            snapshot.copy(sleep = snapshot.sleep.filterNot { it.localDate in hcDates } + entries)
        }
    }

    private suspend fun backfillSteps(
        gateway: HealthConnectGateway,
        repository: StepDayRepository,
        goal: Int,
    ): List<com.equilux.core.domain.data.StepDayAggregate> {
        val today = LocalDate.now()
        val days = gateway.readDaily(today.minusDays(BACKFILL_DAYS - 1), today)
        days.forEach { aggregate ->
            repository.saveDay(aggregate.toStepDay(goalAtTime = goal))
        }
        return days
    }

    private fun saveToken(
        prefs: android.content.SharedPreferences,
        token: String?,
    ) {
        if (token != null) prefs.edit { putString(KEY_TOKEN, token) }
    }

    private const val PREFS_NAME = "equilux_step_sync"
    private const val KEY_TOKEN = "hc_changes_token_v3"
    private const val BACKFILL_DAYS = 30L
}

class StepSyncWorker(
    appContext: Context,
    params: WorkerParameters,
) : CoroutineWorker(appContext, params) {
    override suspend fun doWork(): Result {
        runCatching { HealthSyncRunner.run(applicationContext) }
        return Result.success()
    }

    companion object {
        const val WORK_NAME = "equilux_step_sync"
        const val DEFAULT_GOAL = 8000

        fun schedule(context: Context) {
            val request = PeriodicWorkRequestBuilder<StepSyncWorker>(60, TimeUnit.MINUTES)
                .setConstraints(Constraints.Builder().setRequiresBatteryNotLow(true).build())
                .build()
            WorkManager.getInstance(context).enqueueUniquePeriodicWork(
                WORK_NAME,
                ExistingPeriodicWorkPolicy.KEEP,
                request,
            )
        }

        fun syncNow(context: Context) {
            val request = OneTimeWorkRequestBuilder<StepSyncWorker>().build()
            WorkManager.getInstance(context).enqueueUniqueWork(
                "equilux_step_sync_now",
                ExistingWorkPolicy.REPLACE,
                request,
            )
        }
    }
}
