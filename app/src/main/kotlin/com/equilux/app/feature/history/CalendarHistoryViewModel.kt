package com.equilux.app.feature.history

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.equilux.core.domain.data.ProfileRepository
import com.equilux.core.domain.data.StepDay
import com.equilux.core.domain.data.StepDayRepository
import com.equilux.core.domain.wellness.WellnessRepository
import com.equilux.core.domain.wellness.WellnessSnapshot
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import java.time.LocalDate
import java.time.YearMonth
import javax.inject.Inject

data class CalendarHistoryUiState(
    val month: YearMonth = YearMonth.now(),
    val stepDays: List<StepDay> = emptyList(),
    val stepGoal: Int = 8000,
    val wellness: WellnessSnapshot = WellnessSnapshot(),
    val loaded: Boolean = false,
) {
    fun daySummary(date: LocalDate): DayHistorySummary =
        buildDaySummary(
            date = date,
            stepDay = stepDays.firstOrNull { it.localDate == date.toString() },
            wellness = wellness,
            defaultStepGoal = stepGoal,
        )

    fun monthSummary(): MonthHistorySummary = buildMonthSummary(month, stepDays, wellness)
}

@HiltViewModel
class CalendarHistoryViewModel
    @Inject
    constructor(
        private val stepDayRepository: StepDayRepository,
        private val wellnessRepository: WellnessRepository,
        private val profileRepository: ProfileRepository,
    ) : ViewModel() {
        private val today = LocalDate.now()
        private val selectedMonth = MutableStateFlow(YearMonth.from(today))
        private val historyStart = today.minusMonths(12).withDayOfMonth(1).toString()
        private val historyEnd = today.toString()

        val uiState: StateFlow<CalendarHistoryUiState> =
            combine(
                selectedMonth,
                stepDayRepository.observeDays(historyStart, historyEnd),
                wellnessRepository.snapshot,
                profileRepository.observeProfile(),
            ) { month, days, wellness, profile ->
                CalendarHistoryUiState(
                    month = month,
                    stepDays = days,
                    stepGoal = profile?.stepGoal ?: 8000,
                    wellness = wellness,
                    loaded = true,
                )
            }.stateIn(
                scope = viewModelScope,
                started = SharingStarted.WhileSubscribed(5_000),
                initialValue = CalendarHistoryUiState(),
            )

        fun previousMonth() {
            selectedMonth.value = selectedMonth.value.minusMonths(1)
        }

        fun nextMonth() {
            val next = selectedMonth.value.plusMonths(1)
            if (next <= YearMonth.from(today)) selectedMonth.value = next
        }

        fun canGoNext(): Boolean = selectedMonth.value < YearMonth.from(today)
    }
