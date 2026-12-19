package com.equilux.app

import android.content.Context
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.equilux.app.notifications.LivePillManager
import com.equilux.app.widgets.WidgetUpdater
import com.equilux.core.domain.data.ProfileRepository
import com.equilux.core.domain.data.StepDay
import com.equilux.core.domain.data.StepDayRepository
import com.equilux.core.domain.data.TodayLayout
import com.equilux.core.domain.data.TodayLayoutRepository
import com.equilux.core.domain.data.UserProfile
import com.equilux.core.domain.preferences.ThemeSettings
import com.equilux.core.domain.preferences.ThemeSettingsRepository
import com.equilux.core.domain.wellness.WellnessRepository
import com.equilux.core.domain.wellness.WellnessSnapshot
import dagger.hilt.android.lifecycle.HiltViewModel
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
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

data class MainUiState(
    val settings: ThemeSettings = ThemeSettings(),
    val loaded: Boolean = false,
    val profile: UserProfile? = null,
    val todayLayout: TodayLayout = TodayLayout(),
    val todaySteps: Int? = null,
    val stepStreak: Int = 0,
    val weekSteps: List<StepDay> = emptyList(),
    val monthSteps: List<StepDay> = emptyList(),
    val wellness: WellnessSnapshot = WellnessSnapshot(),
)

private data class StepState(
    val today: LocalDate,
    val stepDay: StepDay?,
    val monthDays: List<StepDay>,
)

@OptIn(ExperimentalCoroutinesApi::class)
@HiltViewModel
class MainViewModel
    @Inject
    constructor(
        private val themeSettingsRepository: ThemeSettingsRepository,
        private val profileRepository: ProfileRepository,
        private val todayLayoutRepository: TodayLayoutRepository,
        private val stepDayRepository: StepDayRepository,
        private val wellnessRepository: WellnessRepository,
        @ApplicationContext private val appContext: Context,
    ) : ViewModel() {
        private val currentDate = MutableStateFlow(LocalDate.now())

        private val stepState: Flow<StepState> = currentDate.flatMapLatest { today ->
            combine(
                stepDayRepository.observeDay(today.toString()),
                stepDayRepository.observeDays(today.withDayOfMonth(1).toString(), today.toString()),
            ) { stepDay, monthDays -> StepState(today, stepDay, monthDays) }
        }

        private val baseState: Flow<MainUiState> = combine(
            themeSettingsRepository.settings,
            profileRepository.observeProfile(),
            todayLayoutRepository.layout,
            stepState,
        ) { settings, profile, layout, steps ->
            val weekStart = steps.today.minusDays(6).toString()
            MainUiState(
                settings = settings,
                loaded = true,
                profile = profile,
                todayLayout = layout,
                todaySteps = steps.stepDay?.steps,
                stepStreak = computeStreak(steps.monthDays, steps.today, profile?.stepGoal ?: 8000),
                weekSteps = steps.monthDays.filter { it.localDate >= weekStart },
                monthSteps = steps.monthDays,
            )
        }

        init {
            viewModelScope.launch {
                while (isActive) {
                    val now = ZonedDateTime.now()
                    val nextMidnight = now.toLocalDate().plusDays(1).atStartOfDay(now.zone)
                    val waitMs = Duration.between(now, nextMidnight).toMillis().coerceAtLeast(1_000L) + 500L
                    delay(waitMs)
                    refreshDate()
                }
            }
        }

        fun refreshDate() {
            val today = LocalDate.now()
            if (today == currentDate.value) return
            currentDate.value = today
            viewModelScope.launch {
                runCatching { LivePillManager.refresh(appContext) }
                runCatching { WidgetUpdater.refresh(appContext) }
            }
        }

        val uiState: StateFlow<MainUiState> = combine(
            baseState,
            wellnessRepository.snapshot,
        ) { state, wellness -> state.copy(wellness = wellness) }
            .stateIn(
                scope = viewModelScope,
                started = SharingStarted.WhileSubscribed(5_000),
                initialValue = MainUiState(),
            )

        fun updateThemeSettings(transform: (ThemeSettings) -> ThemeSettings) {
            viewModelScope.launch {
                themeSettingsRepository.update(transform)
                runCatching { WidgetUpdater.refresh(appContext) }
            }
        }

        fun updateTodayLayout(layout: TodayLayout) {
            viewModelScope.launch {
                todayLayoutRepository.update(layout)
            }
        }

        fun updateWellness(transform: (WellnessSnapshot) -> WellnessSnapshot) {
            viewModelScope.launch {
                wellnessRepository.update(transform)
                runCatching { LivePillManager.refresh(appContext) }
                runCatching { WidgetUpdater.refresh(appContext) }
            }
        }

        fun updateStepGoal(goal: Int) {
            viewModelScope.launch {
                val profile = profileRepository.getProfile() ?: return@launch
                profileRepository.saveProfile(
                    profile.copy(
                        stepGoal = goal.coerceIn(MIN_STEP_GOAL, MAX_STEP_GOAL),
                        dirty = true,
                    ),
                )
            }
        }

        private fun computeStreak(
            days: List<StepDay>,
            today: LocalDate,
            defaultGoal: Int,
        ): Int {
            val byDate = days.associateBy { it.localDate }
            var streak = 0
            var cursor = today
            while (streak < MAX_STREAK_DAYS) {
                val day = byDate[cursor.toString()]
                val goal = day?.goalAtTime?.takeIf { it > 0 } ?: defaultGoal
                if (day == null || day.steps < goal) break
                streak++
                cursor = cursor.minusDays(1)
            }
            return streak
        }

        private companion object {
            const val MIN_STEP_GOAL = 2000
            const val MAX_STEP_GOAL = 30000
            const val MAX_STREAK_DAYS = 7
        }
    }
