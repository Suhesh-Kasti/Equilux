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
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.doubleOrNull
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import kotlinx.serialization.json.put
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
    val customTargets: Boolean = false,
    val customKcal: String = "",
    val customProtein: String = "",
    val customCarbs: String = "",
    val customFat: String = "",
    val customWater: String = "",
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
                        customTargets = profile.targetsOverrideJson != null,
                        customKcal = profile.targetsOverrideJson?.let { readOverride(it, "kcal") } ?: "",
                        customProtein = profile.targetsOverrideJson?.let { readOverride(it, "protein_g") } ?: "",
                        customCarbs = profile.targetsOverrideJson?.let { readOverride(it, "carbs_g") } ?: "",
                        customFat = profile.targetsOverrideJson?.let { readOverride(it, "fat_g") } ?: "",
                        customWater = profile.targetsOverrideJson?.let { readOverride(it, "water_ml") } ?: "",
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

        fun onCustomTargetsChange(enabled: Boolean) {
            val state = _uiState.value
            if (!enabled) {
                _uiState.value = state.copy(customTargets = false, error = null)
                return
            }
            val computed = targetsFor(state.copy(customTargets = false))
            _uiState.value = state.copy(
                customTargets = true,
                customKcal = state.customKcal.ifBlank { computed.caloriesKcal.roundToInt().toString() },
                customProtein = state.customProtein.ifBlank { computed.proteinG.roundToInt().toString() },
                customCarbs = state.customCarbs.ifBlank { computed.carbsG.roundToInt().toString() },
                customFat = state.customFat.ifBlank { computed.fatG.roundToInt().toString() },
                customWater = state.customWater.ifBlank { computed.waterMl.toString() },
                error = null,
            )
        }

        fun onCustomFieldChange(
            field: String,
            value: String,
        ) {
            val clean = value.filter { it.isDigit() || it == '.' }.take(7)
            val state = _uiState.value
            _uiState.value = when (field) {
                "kcal" -> state.copy(customKcal = clean, error = null)
                "protein" -> state.copy(customProtein = clean, error = null)
                "carbs" -> state.copy(customCarbs = clean, error = null)
                "fat" -> state.copy(customFat = clean, error = null)
                else -> state.copy(customWater = clean, error = null)
            }
        }

        fun ageFor(state: ProfileEditUiState): Int {
            val birth = runCatching { LocalDate.parse(state.birthDate) }.getOrDefault(LocalDate.of(1998, 6, 15))
            return Period.between(birth, LocalDate.now()).years.coerceAtLeast(1)
        }

        fun targetsFor(state: ProfileEditUiState): MacroTargets {
            val computed = computeMacroTargets(
                sex = state.sex,
                ageYears = ageFor(state),
                heightCm = state.heightCm.toDouble(),
                weightKg = state.weightKg.toDouble(),
                activity = state.activity,
                goal = state.goal,
                weeklyRateKg = if (state.goal == Goal.MAINTAIN) 0.0 else state.weeklyRateKg.toDouble(),
            )
            if (!state.customTargets) return computed
            val kcal = state.customKcal.toDoubleOrNull()?.takeIf { it >= 800.0 } ?: computed.caloriesKcal
            return computed.copy(
                caloriesKcal = kcal,
                proteinG = state.customProtein.toDoubleOrNull()?.coerceAtLeast(0.0) ?: computed.proteinG,
                carbsG = state.customCarbs.toDoubleOrNull()?.coerceAtLeast(0.0) ?: computed.carbsG,
                fatG = state.customFat.toDoubleOrNull()?.coerceAtLeast(0.0) ?: computed.fatG,
                waterMl = state.customWater.toIntOrNull()?.coerceIn(500, 8000) ?: computed.waterMl,
                fiberG = 14.0 * kcal / 1000.0,
            )
        }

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

        private fun readOverride(
            raw: String,
            key: String,
        ): String? =
            runCatching {
                val obj: JsonObject = Json.parseToJsonElement(raw).jsonObject
                val primitive = obj[key]?.jsonPrimitive
                (
                    primitive?.doubleOrNull?.let {
                        if (it ==
                            it.toLong().toDouble()
                        ) {
                            it.toLong().toString()
                        } else {
                            it.toString()
                        }
                    }
                        ?: primitive?.contentOrNull
                )
            }.getOrNull()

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
                targetsOverrideJson = if (state.customTargets) {
                    buildJsonObject {
                        put("kcal", targets.caloriesKcal)
                        put("protein_g", targets.proteinG)
                        put("carbs_g", targets.carbsG)
                        put("fat_g", targets.fatG)
                        put("water_ml", targets.waterMl)
                    }.toString()
                } else {
                    null
                },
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
