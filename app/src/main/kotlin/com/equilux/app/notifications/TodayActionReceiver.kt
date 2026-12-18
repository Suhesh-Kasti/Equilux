package com.equilux.app.notifications

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import androidx.core.app.RemoteInput
import com.equilux.app.feature.train.WorkoutNotifications
import com.equilux.core.domain.data.ProfileRepository
import com.equilux.core.domain.data.StepDayRepository
import com.equilux.core.domain.ids.Ids
import com.equilux.core.domain.wellness.MealEntry
import com.equilux.core.domain.wellness.WellnessRepository
import com.equilux.core.domain.wellness.WellnessSnapshot
import com.equilux.core.domain.wellness.WorkoutEntry
import dagger.hilt.EntryPoint
import dagger.hilt.InstallIn
import dagger.hilt.android.EntryPointAccessors
import dagger.hilt.components.SingletonComponent
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import java.time.LocalDate
import kotlin.math.max

@EntryPoint
@InstallIn(SingletonComponent::class)
interface NotificationEntryPoint {
    fun wellnessRepository(): WellnessRepository

    fun profileRepository(): ProfileRepository

    fun stepDayRepository(): StepDayRepository
}

class TodayActionReceiver : BroadcastReceiver() {
    override fun onReceive(
        context: Context,
        intent: Intent,
    ) {
        val pending = goAsync()
        val entryPoint = EntryPointAccessors.fromApplication(
            context.applicationContext,
            NotificationEntryPoint::class.java,
        )
        val today = LocalDate.now().toString()
        CoroutineScope(Dispatchers.IO).launch {
            try {
                val wellness = entryPoint.wellnessRepository()
                when (intent.action) {
                    EquiluxNotifications.ACTION_ADD_WATER -> {
                        wellness.update { addWater(it, today, 250) }
                    }

                    EquiluxNotifications.ACTION_UNDO_WATER -> {
                        wellness.update { addWater(it, today, -250) }
                    }

                    EquiluxNotifications.ACTION_MEAL_REPLY -> {
                        val reply = RemoteInput
                            .getResultsFromIntent(intent)
                            ?.getCharSequence(EquiluxNotifications.KEY_MEAL_REPLY)
                            ?.toString()
                            ?.trim()
                            .orEmpty()
                        if (reply.isNotBlank()) {
                            val meal = MealEntry(
                                id = Ids.newId(),
                                localDate = today,
                                mealType = "snack",
                                title = reply.take(120),
                                kcal = 0,
                                source = "ai_reply",
                                needsReview = true,
                            )
                            wellness.update { it.copy(meals = it.meals + meal) }
                        }
                    }

                    EquiluxNotifications.ACTION_START_WORKOUT -> {
                        val startedAt = System.currentTimeMillis()
                        wellness.update { snapshot ->
                            if (snapshot.activeWorkoutStartedAt != null) {
                                snapshot
                            } else {
                                snapshot.copy(
                                    activeWorkoutId = Ids.newId(),
                                    activeWorkoutStartedAt = startedAt,
                                    activeWorkoutName = "Workout",
                                )
                            }
                        }
                        WorkoutNotifications.start(context, "Workout", startedAt)
                    }

                    EquiluxNotifications.ACTION_FINISH_WORKOUT -> {
                        val snapshot = wellness.snapshot.first()
                        val startedAt = snapshot.activeWorkoutStartedAt
                        if (startedAt != null) {
                            val minutes = max(1, ((System.currentTimeMillis() - startedAt) / 60000L).toInt())
                            val entry = WorkoutEntry(
                                id = snapshot.activeWorkoutId ?: Ids.newId(),
                                localDate = today,
                                name = snapshot.activeWorkoutName ?: "Workout",
                                durationMinutes = minutes,
                                intensity = "moderate",
                                kcalEstimate = minutes * 6,
                                startedAt = startedAt,
                                finishedAt = System.currentTimeMillis(),
                            )
                            wellness.update { current ->
                                current.copy(
                                    workouts = current.workouts + entry,
                                    activeWorkoutId = null,
                                    activeWorkoutStartedAt = null,
                                    activeWorkoutName = null,
                                )
                            }
                        }
                        WorkoutNotifications.stop(context)
                    }
                }
                repost(context, entryPoint, today)
                kotlinx.coroutines.delay(150)
                runCatching { LivePillManager.refresh(context) }
            } finally {
                pending.finish()
            }
        }
    }

    private fun addWater(
        snapshot: WellnessSnapshot,
        today: String,
        deltaMl: Int,
    ): WellnessSnapshot {
        val next = (snapshot.waterFor(today) + deltaMl).coerceAtLeast(0)
        return snapshot.copy(waterByDate = snapshot.waterByDate + (today to next))
    }

    private suspend fun repost(
        context: Context,
        entryPoint: NotificationEntryPoint,
        today: String,
    ) {
        val snapshot = entryPoint.wellnessRepository().snapshot.first()
        val goal = entryPoint.profileRepository().getProfile()?.stepGoal ?: 8000
        val day = entryPoint.stepDayRepository().getDay(today)
        EquiluxNotifications.postToday(
            context = context,
            steps = day?.steps ?: 0,
            stepGoal = day?.goalAtTime?.takeIf { it > 0 } ?: goal,
            waterMl = snapshot.waterFor(today),
            waterGoalMl = 2500,
        )
    }
}
