package com.equilux.app.notifications

import android.content.Context
import com.equilux.core.domain.preferences.ThemeSettingsRepository
import com.equilux.core.domain.sleep.sleepScore
import com.equilux.core.domain.wellness.LivePillContent
import com.equilux.core.domain.wellness.bedtimeStdDevMinutes
import com.equilux.core.domain.wellness.sleepMinutes
import dagger.hilt.EntryPoint
import dagger.hilt.InstallIn
import dagger.hilt.android.EntryPointAccessors
import dagger.hilt.components.SingletonComponent
import kotlinx.coroutines.flow.first
import java.time.LocalDate
import java.time.LocalTime

@EntryPoint
@InstallIn(SingletonComponent::class)
interface LivePillEntryPoint {
    fun wellnessRepository(): com.equilux.core.domain.wellness.WellnessRepository

    fun profileRepository(): com.equilux.core.domain.data.ProfileRepository

    fun stepDayRepository(): com.equilux.core.domain.data.StepDayRepository

    fun themeSettingsRepository(): ThemeSettingsRepository
}

object LivePillManager {
    suspend fun refresh(context: Context) {
        val entry = EntryPointAccessors.fromApplication(context.applicationContext, LivePillEntryPoint::class.java)
        val snapshot = entry.wellnessRepository().snapshot.first()
        if (!snapshot.livePill.enabled || LivePillDismissReceiver.isDismissed(context)) {
            EquiluxNotifications.cancelLivePill(context)
            return
        }
        val today = LocalDate.now()
        val key = today.toString()
        val profile = entry.profileRepository().getProfile()
        val day = entry.stepDayRepository().getDay(key)
        val meals = snapshot.mealsFor(key)
        val sleep = snapshot.sleep.lastOrNull { it.localDate == key }
        val mins = sleep?.let { sleepMinutes(it.bedtimeMinutes, it.wakeMinutes) } ?: 0
        val recentSleep = snapshot.sleep.filter { it.localDate >= today.minusDays(6).toString() }
        val score = if (sleep != null) {
            sleepScore(
                totalHours = mins / 60.0,
                goalHours = snapshot.sleepGoalHours.toDouble().coerceAtLeast(1.0),
                bedtimeStdDevMinutes = bedtimeStdDevMinutes(recentSleep),
                nightsWithBedtimes = recentSleep.size,
                stagesKnown = sleep.deepMinutes + sleep.remMinutes > 0,
                awakeShare = 0.05,
            )
        } else {
            0
        }
        val payload = LivePillContent.build(
            hour = LocalTime.now().hour,
            steps = day?.steps ?: 0,
            stepGoal = day?.goalAtTime?.takeIf { it > 0 } ?: profile?.stepGoal ?: 8000,
            caloriesKcal = meals.sumOf { it.kcal },
            calorieGoal = (profile?.kcalTarget ?: 2000.0).toInt(),
            waterMl = snapshot.waterFor(key),
            waterGoalMl = profile?.waterGoalMl ?: 2500,
            sleepMinutes = mins,
            sleepScore = score,
            activeWorkoutName = snapshot.activeWorkoutName,
            workoutStartedAt = snapshot.activeWorkoutStartedAt,
            minuteOfDay = LocalTime.now().let { it.hour * 60 + it.minute },
            sleepStartedAt = snapshot.sleepStartedAt,
            pillSettings = snapshot.livePill,
        )
        val settings = entry.themeSettingsRepository().settings.first()
        val accent = when (settings.themePack.name) {
            "PEACH" -> 0xFFE07A5F.toInt()
            "MINT" -> 0xFF3FA796.toInt()
            "BUTTER" -> 0xFFC9972C.toInt()
            "SKY" -> 0xFF3F7CC4.toInt()
            "ROSE" -> 0xFFC85C86.toInt()
            "MIDNIGHT" -> 0xFF6C7BFF.toInt()
            "MONO" -> 0xFF444450.toInt()
            else -> 0xFF2E9E6B.toInt()
        }
        EquiluxNotifications.postLivePill(
            context = context,
            payload = payload,
            activeWorkoutName = snapshot.activeWorkoutName,
            accentColor = accent,
            sleepActive = snapshot.sleepStartedAt != null,
        )
    }
}
