package com.equilux.app.feature.onboarding

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.equilux.core.domain.account.OnboardingRepository
import com.equilux.core.domain.data.ProfileRepository
import com.equilux.core.domain.data.Units
import com.equilux.core.domain.data.UserProfile
import com.equilux.core.domain.ids.Ids
import com.equilux.core.domain.nutrition.ActivityLevel
import com.equilux.core.domain.nutrition.Experience
import com.equilux.core.domain.nutrition.Goal
import com.equilux.core.domain.nutrition.MacroTargets
import com.equilux.core.domain.nutrition.Sex
import com.equilux.core.domain.nutrition.ageYears
import com.equilux.core.domain.nutrition.computeMacroTargets
import com.equilux.core.domain.nutrition.isAdult
import com.equilux.core.domain.preferences.ThemeSettingsRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import java.time.LocalDate
import java.time.YearMonth
import javax.inject.Inject
import kotlin.math.roundToInt

data class OnboardingUiState(
    val step: Int = 0,
    val name: String = "",
    val birthDay: Int = 15,
    val birthMonth: Int = 6,
    val birthYear: Int = 1998,
    val sex: Sex = Sex.UNSPECIFIED,
    val heightCm: Int = 170,
    val weightKg: Int = 68,
    val goal: Goal = Goal.MAINTAIN,
    val activity: ActivityLevel = ActivityLevel.LIGHT,
    val experience: Experience = Experience.BEGINNER,
    val weeklyRateKg: Float = 0.25f,
    val stepGoal: Int = 8000,
    val saving: Boolean = false,
    val error: String? = null,
)

@HiltViewModel
class OnboardingViewModel
    @Inject
    constructor(
        private val profileRepository: ProfileRepository,
        private val onboardingRepository: OnboardingRepository,
        private val themeSettingsRepository: ThemeSettingsRepository,
    ) : ViewModel() {
        private val _uiState = MutableStateFlow(OnboardingUiState())
        val uiState: StateFlow<OnboardingUiState> = _uiState.asStateFlow()

        fun onNameChange(value: String) {
            _uiState.value = _uiState.value.copy(name = value.take(24), error = null)
        }

        fun onBirthDateChange(
            day: Int,
            month: Int,
            year: Int,
        ) {
            val safeMonth = month.coerceIn(1, 12)
            val safeYear = year.coerceIn(MIN_YEAR, maxBirthYear())
            val maxDay = YearMonth.of(safeYear, safeMonth).lengthOfMonth()
            _uiState.value = _uiState.value.copy(
                birthDay = day.coerceIn(1, maxDay),
                birthMonth = safeMonth,
                birthYear = safeYear,
                error = null,
            )
        }

        fun onSexChange(sex: Sex) {
            _uiState.value = _uiState.value.copy(sex = sex, error = null)
        }

        fun onHeightChange(delta: Int) {
            _uiState.value = _uiState.value.copy(
                heightCm = (_uiState.value.heightCm + delta).coerceIn(120, 230),
                error = null,
            )
        }

        fun onWeightChange(delta: Int) {
            _uiState.value = _uiState.value.copy(
                weightKg = (_uiState.value.weightKg + delta).coerceIn(30, 250),
                error = null,
            )
        }

        fun onGoalChange(goal: Goal) {
            val rate = when (goal) {
                Goal.LOSE -> 0.5f
                Goal.MAINTAIN -> 0f
                Goal.GAIN -> 0.25f
            }
            _uiState.value = _uiState.value.copy(goal = goal, weeklyRateKg = rate, error = null)
        }

        fun onActivityChange(activity: ActivityLevel) {
            _uiState.value = _uiState.value.copy(
                activity = activity,
                stepGoal = activity.defaultStepGoal,
                error = null,
            )
        }

        fun onExperienceChange(experience: Experience) {
            _uiState.value = _uiState.value.copy(experience = experience, error = null)
        }

        fun onPaceChange(delta: Float) {
            val next = (_uiState.value.weeklyRateKg + delta).coerceIn(0.1f, 1.0f)
            _uiState.value = _uiState.value.copy(weeklyRateKg = ((next * 20f).roundToInt() / 20f), error = null)
        }

        fun onStepGoalChange(delta: Int) {
            _uiState.value = _uiState.value.copy(
                stepGoal = (_uiState.value.stepGoal + delta).coerceIn(2000, 30000),
                error = null,
            )
        }

        fun nextStep() {
            val state = _uiState.value
            val problem = validateStep(state)
            if (problem != null) {
                _uiState.value = state.copy(error = problem)
                return
            }
            if (state.step < LAST_STEP) {
                _uiState.value = state.copy(step = state.step + 1, error = null)
            } else {
                finish()
            }
        }

        fun backStep() {
            val state = _uiState.value
            if (state.saving) return
            _uiState.value = state.copy(step = (state.step - 1).coerceAtLeast(0), error = null)
        }

        private fun validateStep(state: OnboardingUiState): String? =
            when (state.step) {
                0 -> if (state.name.isBlank()) "Tell me what to call you." else null
                1 -> if (!isAdult(birthDate(state), LocalDate.now())) ADULT_MESSAGE else null
                else -> null
            }

        private fun finish() {
            val state = _uiState.value
            val birth = birthDate(state)
            if (!isAdult(birth, LocalDate.now())) {
                _uiState.value = state.copy(error = ADULT_MESSAGE)
                return
            }
            _uiState.value = state.copy(saving = true, error = null)
            viewModelScope.launch {
                val result = runCatching { saveProfile(state, birth) }
                result
                    .onSuccess {
                        _uiState.value = _uiState.value.copy(saving = false, error = null)
                    }.onFailure {
                        _uiState.value = _uiState.value.copy(
                            saving = false,
                            error = "Couldn't save your profile. Please try again.",
                        )
                    }
            }
        }

        private suspend fun saveProfile(
            state: OnboardingUiState,
            birth: LocalDate,
        ) {
            val targets = targetsFor(state)
            val existing = profileRepository.getProfile()
            val profile = UserProfile(
                id = existing?.id ?: Ids.newId(),
                sex = state.sex,
                birthDate = birth.toString(),
                heightCm = state.heightCm.toDouble(),
                weightKg = state.weightKg.toDouble(),
                activityLevel = state.activity,
                goal = state.goal,
                targetWeightKg = existing?.targetWeightKg,
                weeklyRateKg = if (state.goal == Goal.MAINTAIN) 0.0 else state.weeklyRateKg.toDouble(),
                experience = state.experience,
                stepGoal = state.stepGoal,
                kcalTarget = targets.caloriesKcal,
                proteinTargetG = targets.proteinG,
                carbsTargetG = targets.carbsG,
                fatTargetG = targets.fatG,
                waterGoalMl = targets.waterMl,
                units = Units.METRIC,
            )
            profileRepository.saveProfile(profile)
            themeSettingsRepository.update { it.copy(displayName = state.name.trim().take(24)) }
            onboardingRepository.setOnboardingDone(true)
        }

        fun ageFor(state: OnboardingUiState): Int = ageYears(birthDate(state), LocalDate.now())

        fun targetsFor(state: OnboardingUiState): MacroTargets {
            val birth = birthDate(state)
            val age = ageYears(birth, LocalDate.now()).coerceAtLeast(1)
            return computeMacroTargets(
                sex = state.sex,
                ageYears = age,
                heightCm = state.heightCm.toDouble(),
                weightKg = state.weightKg.toDouble(),
                activity = state.activity,
                goal = state.goal,
                weeklyRateKg = if (state.goal == Goal.MAINTAIN) 0.0 else state.weeklyRateKg.toDouble(),
            )
        }

        private fun birthDate(state: OnboardingUiState): LocalDate {
            val month = YearMonth.of(state.birthYear, state.birthMonth)
            return month.atDay(state.birthDay.coerceIn(1, month.lengthOfMonth()))
        }

        companion object {
            const val LAST_STEP = 4
            const val MIN_YEAR = 1935
            const val ADULT_MESSAGE = "Equilux is for adults 18 and over. Please check your birthday."

            fun maxBirthYear(today: LocalDate = LocalDate.now()): Int = today.year - 18
        }
    }
