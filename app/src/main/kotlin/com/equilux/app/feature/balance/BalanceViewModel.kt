package com.equilux.app.feature.balance

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.equilux.core.domain.data.ProfileRepository
import com.equilux.core.domain.data.StepDay
import com.equilux.core.domain.data.StepDayRepository
import com.equilux.core.domain.data.UserProfile
import com.equilux.core.domain.wellness.BalanceReport
import com.equilux.core.domain.wellness.InsightEngine
import com.equilux.core.domain.wellness.InsightInput
import com.equilux.core.domain.wellness.StreakSummary
import com.equilux.core.domain.wellness.WeeklyRecap
import com.equilux.core.domain.wellness.WellnessRepository
import com.equilux.core.domain.wellness.WellnessSnapshot
import com.equilux.core.domain.wellness.ageFromBirthDate
import com.equilux.core.domain.wellness.buildWeeklyRecap
import com.equilux.core.domain.wellness.calculateBalance
import com.equilux.core.domain.wellness.companionReactionForStreak
import com.equilux.core.domain.wellness.sleepMinutes
import com.equilux.core.domain.wellness.stepStreaks
import com.equilux.core.domain.wellness.stickerForStreak
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import java.time.Duration
import java.time.LocalDate
import java.time.ZonedDateTime
import javax.inject.Inject

data class BalanceUiState(
    val loaded: Boolean = false,
    val profile: UserProfile? = null,
    val report: BalanceReport? = null,
    val insights: List<String> = emptyList(),
    val streak: StreakSummary = StreakSummary(0, 0, 0),
    val recap: WeeklyRecap? = null,
    val sticker: String? = null,
    val reaction: String = "calm",
)

@OptIn(ExperimentalCoroutinesApi::class)
@HiltViewModel
class BalanceViewModel
    @Inject
    constructor(
        profileRepository: ProfileRepository,
        stepDayRepository: StepDayRepository,
        wellnessRepository: WellnessRepository,
    ) : ViewModel() {
        private val currentDate = MutableStateFlow(LocalDate.now())

        init {
            viewModelScope.launch {
                while (isActive) {
                    val now = ZonedDateTime.now()
                    val nextMidnight = now.toLocalDate().plusDays(1).atStartOfDay(now.zone)
                    delay(Duration.between(now, nextMidnight).toMillis().coerceAtLeast(1_000L) + 500L)
                    val today = LocalDate.now()
                    if (today != currentDate.value) currentDate.value = today
                }
            }
        }

        private val stateFlow: StateFlow<BalanceUiState> = currentDate
            .flatMapLatest { today ->
                combine(
                    profileRepository.observeProfile(),
                    stepDayRepository.observeDay(today.toString()),
                    stepDayRepository.observeDays(today.minusDays(6).toString(), today.toString()),
                    wellnessRepository.snapshot,
                ) { profile, todayDay, weekDays, wellness ->
                    buildState(profile, todayDay, weekDays, wellness, today)
                }
            }.stateIn(
                scope = viewModelScope,
                started = SharingStarted.WhileSubscribed(5_000),
                initialValue = BalanceUiState(),
            )

        val uiState: StateFlow<BalanceUiState> = stateFlow

        private fun buildState(
            profile: UserProfile?,
            todayDay: StepDay?,
            weekDays: List<StepDay>,
            wellness: WellnessSnapshot,
            today: LocalDate,
        ): BalanceUiState {
            val todayKey = today.toString()
            val meals = wellness.mealsFor(todayKey)
            val intake = meals.sumOf { it.kcal }.toDouble()
            val protein = meals.sumOf { it.proteinG }
            val sleep = wellness.sleep.lastOrNull { it.localDate == todayKey }
            val sleepMins = sleep?.let { sleepMinutes(it.bedtimeMinutes, it.wakeMinutes) } ?: 0
            val workoutsToday = wellness.workouts.filter { it.localDate == todayKey }
            val sessions7 = wellness.workouts.count { it.localDate >= today.minusDays(6).toString() }
            val report = profile?.let {
                calculateBalance(
                    profile = it,
                    ageYears = ageFromBirthDate(it.birthDate, today),
                    intakeKcal = intake,
                    todaySteps = todayDay?.steps ?: 0,
                    workoutMinutes = workoutsToday.sumOf { workout -> workout.durationMinutes },
                    sessionsLast7Days = sessions7,
                    proteinG = protein,
                )
            }
            val stepGoal = profile?.stepGoal ?: 8000
            val insights = InsightEngine.generate(
                InsightInput(
                    steps = todayDay?.steps ?: 0,
                    stepGoal = stepGoal,
                    waterMl = wellness.waterFor(todayKey),
                    waterGoalMl = profile?.waterGoalMl ?: 2500,
                    caloriesKcal = intake.toInt(),
                    proteinG = protein,
                    proteinGoalG = profile?.proteinTargetG ?: 100.0,
                    sleepMinutes = sleepMins,
                    workouts = workoutsToday.size,
                ),
            )
            val allStepDays = weekDays
            val streak = stepStreaks(allStepDays, today, stepGoal)
            return BalanceUiState(
                loaded = true,
                profile = profile,
                report = report,
                insights = insights,
                streak = streak,
                recap = buildWeeklyRecap(allStepDays, wellness, today),
                sticker = stickerForStreak(streak.bestStepsStreak),
                reaction = companionReactionForStreak(streak.currentStepsStreak),
            )
        }
    }
