package com.equilux.app.feature.settings

import android.content.Context
import android.net.Uri
import com.equilux.core.domain.data.ProfileRepository
import com.equilux.core.domain.data.StepDay
import com.equilux.core.domain.data.StepDayRepository
import com.equilux.core.domain.data.StepSource
import com.equilux.core.domain.data.UserProfile
import com.equilux.core.domain.wellness.WellnessRepository
import com.equilux.core.domain.wellness.WellnessSnapshot
import dagger.hilt.EntryPoint
import dagger.hilt.InstallIn
import dagger.hilt.android.EntryPointAccessors
import dagger.hilt.components.SingletonComponent
import kotlinx.coroutines.flow.first
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.buildJsonArray
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.doubleOrNull
import kotlinx.serialization.json.intOrNull
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import kotlinx.serialization.json.put
import java.time.LocalDate

@EntryPoint
@InstallIn(SingletonComponent::class)
interface BackupEntryPoint {
    fun profileRepository(): ProfileRepository

    fun stepDayRepository(): StepDayRepository

    fun wellnessRepository(): WellnessRepository
}

object BackupController {
    private val json = Json {
        ignoreUnknownKeys = true
        encodeDefaults = true
        prettyPrint = true
    }

    private fun entry(context: Context): BackupEntryPoint =
        EntryPointAccessors.fromApplication(context.applicationContext, BackupEntryPoint::class.java)

    suspend fun exportBackup(
        context: Context,
        uri: Uri,
    ): Result<Int> =
        runCatching {
            val ep = entry(context)
            val profile = ep.profileRepository().getProfile()
            val today = LocalDate.now().toString()
            val steps = ep.stepDayRepository().observeDays("2000-01-01", today).first()
            val wellness = ep.wellnessRepository().snapshot.first()
            val payload = buildJsonObject {
                put("format", "equilux-backup-v1")
                put("exported_at", System.currentTimeMillis())
                profile?.let { p ->
                    put(
                        "profile",
                        buildJsonObject {
                            put("id", p.id)
                            put("sex", p.sex.name)
                            put("birth_date", p.birthDate)
                            put("height_cm", p.heightCm)
                            put("weight_kg", p.weightKg)
                            put("activity_level", p.activityLevel.name)
                            put("goal", p.goal.name)
                            put("weekly_rate_kg", p.weeklyRateKg)
                            put("experience", p.experience.name)
                            put("step_goal", p.stepGoal)
                            put("kcal_target", p.kcalTarget)
                            put("protein_target_g", p.proteinTargetG)
                            put("carbs_target_g", p.carbsTargetG)
                            put("fat_target_g", p.fatTargetG)
                            put("water_goal_ml", p.waterGoalMl)
                            put("units", p.units.name)
                        },
                    )
                }
                put(
                    "steps",
                    buildJsonArray {
                        steps.forEach { day ->
                            add(
                                buildJsonObject {
                                    put("local_date", day.localDate)
                                    put("steps", day.steps)
                                    put("distance_m", day.distanceM)
                                    put("active_kcal", day.activeKcal)
                                    put("source", day.source.name)
                                    put("goal_at_time", day.goalAtTime)
                                },
                            )
                        }
                    },
                )
                put("wellness", json.encodeToJsonElement(WellnessSnapshot.serializer(), wellness))
            }
            context.contentResolver.openOutputStream(uri, "wt")?.use { stream ->
                stream.write(payload.toString().toByteArray(Charsets.UTF_8))
            } ?: error("Could not open backup file")
            steps.size
        }

    suspend fun importBackup(
        context: Context,
        uri: Uri,
    ): Result<String> =
        runCatching {
            val text = context.contentResolver
                .openInputStream(uri)
                ?.bufferedReader()
                ?.use { it.readText() }
                ?: error("Could not read backup file")
            val ep = entry(context)
            val trimmed = text.trim()
            if (!trimmed.startsWith("{")) {
                return@runCatching importStepCsv(
                    trimmed,
                    ep.stepDayRepository(),
                    ep.profileRepository().getProfile()?.stepGoal ?: 8000,
                )
            }
            val root = json.parseToJsonElement(trimmed).jsonObject
            val profileObject = root["profile"]?.jsonObject
            if (profileObject != null) {
                val existing = ep.profileRepository().getProfile()
                val imported = parseProfile(profileObject, existing)
                ep.profileRepository().saveProfile(imported)
            }
            var stepCount = 0
            root["steps"]?.jsonArray?.forEach { element ->
                val obj = element.jsonObject
                val date = obj["local_date"]?.jsonPrimitive?.contentOrNull ?: return@forEach
                val steps = obj["steps"]?.jsonPrimitive?.intOrNull ?: return@forEach
                val source = runCatching { StepSource.valueOf(obj["source"]?.jsonPrimitive?.contentOrNull.orEmpty()) }
                    .getOrDefault(StepSource.MANUAL)
                ep.stepDayRepository().saveDay(
                    StepDay(
                        localDate = date,
                        steps = steps.coerceAtLeast(0),
                        distanceM = obj["distance_m"]?.jsonPrimitive?.doubleOrNull ?: 0.0,
                        activeKcal = obj["active_kcal"]?.jsonPrimitive?.doubleOrNull ?: 0.0,
                        source = source,
                        goalAtTime = obj["goal_at_time"]?.jsonPrimitive?.intOrNull ?: 8000,
                        dirty = true,
                    ),
                )
                stepCount++
            }
            val wellnessObject = root["wellness"]?.jsonObject
            if (wellnessObject != null) {
                val restored = json.decodeFromJsonElement(WellnessSnapshot.serializer(), wellnessObject)
                ep.wellnessRepository().update { current ->
                    current.copy(
                        sleep = restored.sleep,
                        moods = restored.moods,
                        workouts = restored.workouts,
                        meals = restored.meals,
                        waterByDate = restored.waterByDate,
                        plans = restored.plans,
                        aiSettings = restored.aiSettings.copy(
                            usedToday = current.aiSettings.usedToday,
                            usedDate = current.aiSettings.usedDate,
                        ),
                        livePill = restored.livePill,
                        lastInsight = restored.lastInsight,
                        sleepGoalHours = restored.sleepGoalHours,
                    )
                }
            }
            "Imported backup with $stepCount step days"
        }

    private suspend fun importStepCsv(
        text: String,
        stepRepo: StepDayRepository,
        goal: Int,
    ): String {
        var count = 0
        text.lines().drop(1).forEach { line ->
            val parts = line.split(",", ";", "\t").map { it.trim() }
            if (parts.size < 2) return@forEach
            val date = runCatching { LocalDate.parse(parts[0]) }.getOrNull() ?: return@forEach
            val steps = parts[1].toIntOrNull() ?: return@forEach
            stepRepo.saveDay(
                StepDay(
                    localDate = date.toString(),
                    steps = steps.coerceAtLeast(0),
                    distanceM = steps * 0.762,
                    activeKcal = steps * 0.04,
                    source = StepSource.MANUAL,
                    goalAtTime = goal,
                    dirty = true,
                ),
            )
            count++
        }
        return "Imported $count step days from CSV"
    }

    private fun parseProfile(
        obj: JsonObject,
        existing: UserProfile?,
    ): UserProfile {
        val defaults = existing ?: UserProfile(
            id = "imported-profile",
            sex = com.equilux.core.domain.nutrition.Sex.UNSPECIFIED,
            birthDate = "1995-01-01",
            heightCm = 170.0,
            weightKg = 70.0,
            activityLevel = com.equilux.core.domain.nutrition.ActivityLevel.LIGHT,
            goal = com.equilux.core.domain.nutrition.Goal.MAINTAIN,
            targetWeightKg = null,
            weeklyRateKg = 0.0,
            experience = com.equilux.core.domain.nutrition.Experience.BEGINNER,
            stepGoal = 8000,
            kcalTarget = 2000.0,
            proteinTargetG = 100.0,
            carbsTargetG = 250.0,
            fatTargetG = 70.0,
            waterGoalMl = 2500,
        )
        return defaults.copy(
            sex = runCatching {
                com.equilux.core.domain.nutrition.Sex
                    .valueOf(obj["sex"]?.jsonPrimitive?.contentOrNull.orEmpty())
            }.getOrDefault(defaults.sex),
            birthDate = obj["birth_date"]?.jsonPrimitive?.contentOrNull ?: defaults.birthDate,
            heightCm = obj["height_cm"]?.jsonPrimitive?.doubleOrNull ?: defaults.heightCm,
            weightKg = obj["weight_kg"]?.jsonPrimitive?.doubleOrNull ?: defaults.weightKg,
            activityLevel = runCatching {
                com.equilux.core.domain.nutrition.ActivityLevel.valueOf(
                    obj["activity_level"]?.jsonPrimitive?.contentOrNull.orEmpty(),
                )
            }.getOrDefault(defaults.activityLevel),
            goal = runCatching {
                com.equilux.core.domain.nutrition.Goal
                    .valueOf(obj["goal"]?.jsonPrimitive?.contentOrNull.orEmpty())
            }.getOrDefault(defaults.goal),
            weeklyRateKg = obj["weekly_rate_kg"]?.jsonPrimitive?.doubleOrNull ?: defaults.weeklyRateKg,
            experience = runCatching {
                com.equilux.core.domain.nutrition.Experience.valueOf(
                    obj["experience"]?.jsonPrimitive?.contentOrNull.orEmpty(),
                )
            }.getOrDefault(defaults.experience),
            stepGoal = obj["step_goal"]?.jsonPrimitive?.intOrNull ?: defaults.stepGoal,
            kcalTarget = obj["kcal_target"]?.jsonPrimitive?.doubleOrNull ?: defaults.kcalTarget,
            proteinTargetG = obj["protein_target_g"]?.jsonPrimitive?.doubleOrNull ?: defaults.proteinTargetG,
            carbsTargetG = obj["carbs_target_g"]?.jsonPrimitive?.doubleOrNull ?: defaults.carbsTargetG,
            fatTargetG = obj["fat_target_g"]?.jsonPrimitive?.doubleOrNull ?: defaults.fatTargetG,
            waterGoalMl = obj["water_goal_ml"]?.jsonPrimitive?.intOrNull ?: defaults.waterGoalMl,
            dirty = true,
        )
    }
}
