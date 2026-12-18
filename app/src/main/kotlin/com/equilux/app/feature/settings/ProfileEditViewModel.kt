package com.equilux.app.feature.settings

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.equilux.core.domain.data.ProfileHistoryRepository
import com.equilux.core.domain.data.ProfileRepository
import com.equilux.core.domain.data.TargetSnapshot
import com.equilux.core.domain.data.UserProfile
import com.equilux.core.domain.nutrition.ActivityLevel
import com.equilux.core.domain.nutrition.Experience
import com.equilux.core.domain.nutrition.Goal
import com.equilux.core.domain.nutrition.MacroTargets
import com.equilux.core.domain.nutrition.Sex
import com.equilux.core.domain.nutrition.computeMacroTargets
import com.equilux.core.domain.preferences.ThemeSettingsRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.time.LocalDate
import java.time.Period
import javax.inject.Inject
import kotlin.math.roundToInt

data class ProfileEditUiState(
    val loaded: Boolean = false,
    val name: String = "",
    val sex: Sex = Sex.UNSPECIFIED,
    val birthDate: String = "1998-06-15",
    val heightCm: Int = 170,
    val weightKg: Int = 68,
    val goal: Goal = Goal.MAINTAIN,
    val activity: ActivityLevel = ActivityLevel.LIGHT,
    val experience: Experience = Experience.BEGINNER,
    val weeklyRateKg: Float = 0.25f,
    val stepGoal: Int = 8000,
    val saving: Boolean = false,
    val saved: Boolean = false,
    val error: String? = null,
)

@HiltViewModel
class ProfileEditViewModel
    @Inject
    constructor(
        private val profileRepository: ProfileRepository,
        private val themeSettingsRepository: ThemeSettingsRepository,
        private val historyRepository: ProfileHistoryRepository,
    ) : ViewModel() {
        private val _uiState = MutableStateFlow(ProfileEditUiState())
        val uiState: StateFlow<ProfileEditUiState> = _uiState.asStateFlow()
        val history: StateFlow<List<TargetSnapshot>> = historyRepository.history.stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000),
            initialValue = emptyList(),
        )
        private var baseProfile: UserProfile? = null

        init {
            viewModelScope.launch {
                val profile = profileRepository.getProfile()
                val name = themeSettingsRepository.settings.first().displayName
                if (profile != null) {
                    baseProfile = profile
                    _uiState.value = ProfileEditUiState(
                        loaded = true,
                        name = name,
                        sex = profile.sex,
                        birthDate = profile.birthDate,
                        heightCm = profile.heightCm.roundToInt(),
                        weightKg = profile.weightKg.roundToInt(),
                        goal = profile.goal,
                        activity = profile.activityLevel,
                        experience = profile.experience,
                        weeklyRateKg = profile.weeklyRateKg.toFloat().coerceAtLeast(0.1f),
                        stepGoal = profile.stepGoal,
                    )
                } else {
                    _uiState.value = ProfileEditUiState(loaded = true, name = name)
                }
            }
        }

        fun onNameChange(value: String) {
            _uiState.value = _uiState.value.copy(name = value.take(24), error = null)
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
            _uiState.value = _uiState.value.copy(activity = activity, error = null)
        }

        fun onExperienceChange(experience: Experience) {
            _uiState.value = _uiState.value.copy(experience = experience, error = null)
        }

        fun onPaceChange(delta: Float) {
            val next = (_uiState.value.weeklyRateKg + delta).coerceIn(0.1f, 1.0f)
            _uiState.value = _uiState.value.copy(
                weeklyRateKg = ((next * 20f).roundToInt() / 20f),
                error = null,
            )
        }

        fun onStepGoalChange(delta: Int) {
            _uiState.value = _uiState.value.copy(
                stepGoal = (_uiState.value.stepGoal + delta).coerceIn(2000, 30000),
                error = null,
            )
        }

        fun ageFor(state: ProfileEditUiState): Int {
            val birth = runCatching { LocalDate.parse(state.birthDate) }.getOrDefault(LocalDate.of(1998, 6, 15))
            return Period.between(birth, LocalDate.now()).years.coerceAtLeast(1)
        }

        fun targetsFor(state: ProfileEditUiState): MacroTargets =
            computeMacroTargets(
                sex = state.sex,
                ageYears = ageFor(state),
                heightCm = state.heightCm.toDouble(),
                weightKg = state.weightKg.toDouble(),
                activity = state.activity,
                goal = state.goal,
                weeklyRateKg = if (state.goal == Goal.MAINTAIN) 0.0 else state.weeklyRateKg.toDouble(),
            )

        fun save() {
            val state = _uiState.value
            if (state.saving) return
            if (state.name.isBlank()) {
                _uiState.value = state.copy(error = "Tell us what to call you.")
                return
            }
            val targets = targetsFor(state)
            _uiState.value = state.copy(saving = true, error = null)
            viewModelScope.launch {
                val result = runCatching { persist(state, targets) }
                _uiState.value = _uiState.value.copy(
                    saving = false,
                    saved = result.isSuccess,
                    error = if (result.isSuccess) null else "Couldn't save your profile. Please try again.",
                )
            }
        }

        private suspend fun persist(
            state: ProfileEditUiState,
            targets: MacroTargets,
        ) {
            val base = baseProfile ?: return
            val updated = base.copy(
                sex = state.sex,
                birthDate = state.birthDate,
                heightCm = state.heightCm.toDouble(),
                weightKg = state.weightKg.toDouble(),
                activityLevel = state.activity,
                goal = state.goal,
                weeklyRateKg = if (state.goal == Goal.MAINTAIN) 0.0 else state.weeklyRateKg.toDouble(),
                experience = state.experience,
                stepGoal = state.stepGoal,
                kcalTarget = targets.caloriesKcal,
                proteinTargetG = targets.proteinG,
                carbsTargetG = targets.carbsG,
                fatTargetG = targets.fatG,
                waterGoalMl = targets.waterMl,
                dirty = true,
            )
            profileRepository.saveProfile(updated)
            themeSettingsRepository.update { it.copy(displayName = state.name.trim().take(24)) }
            historyRepository.record(
                TargetSnapshot(
                    recordedAt = System.currentTimeMillis(),
                    kcal = targets.caloriesKcal.roundToInt(),
                    proteinG = targets.proteinG.roundToInt(),
                    carbsG = targets.carbsG.roundToInt(),
                    fatG = targets.fatG.roundToInt(),
                    waterMl = targets.waterMl,
                    stepGoal = state.stepGoal,
                    goal = state.goal.name,
                    weightKg = state.weightKg.toDouble(),
                ),
            )
        }
    }
