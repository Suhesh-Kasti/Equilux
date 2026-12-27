@file:Suppress("ReturnCount", "LoopWithTooManyJumpStatements", "TooGenericExceptionCaught")

package com.equilux.app.feature.fuel

import android.content.Context
import android.util.Base64
import com.equilux.core.data.ai.LlmHttpClient
import com.equilux.core.domain.data.UserProfile
import com.equilux.core.domain.ids.Ids
import com.equilux.core.domain.security.SecretStore
import com.equilux.core.domain.wellness.AiSettings
import com.equilux.core.domain.wellness.LlmResponseParser
import com.equilux.core.domain.wellness.LlmValidator
import com.equilux.core.domain.wellness.MealEntry
import com.equilux.core.domain.wellness.WellnessRepository
import dagger.hilt.EntryPoint
import dagger.hilt.InstallIn
import dagger.hilt.android.EntryPointAccessors
import dagger.hilt.components.SingletonComponent
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.withTimeout
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.doubleOrNull
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import java.net.URI
import java.time.LocalDate
import java.time.LocalTime
import kotlin.math.roundToInt

@EntryPoint
@InstallIn(SingletonComponent::class)
interface AiEntryPoint {
    fun wellnessRepository(): WellnessRepository

    fun secretStore(): SecretStore

    fun llmHttpClient(): LlmHttpClient
}

data class AnalyzedItem(
    val name: String,
    val quantity: Double,
    val unit: String,
    val kcal: Double,
    val proteinG: Double,
    val carbsG: Double,
    val fatG: Double,
    val fiberG: Double,
    val micronutrients: Map<String, Double>,
) {
    fun scaled(newQuantity: Double): AnalyzedItem {
        val factor = if (quantity > 0.0) newQuantity.coerceAtLeast(0.0) / quantity else 1.0
        return copy(
            quantity = newQuantity.coerceAtLeast(0.0),
            kcal = kcal * factor,
            proteinG = proteinG * factor,
            carbsG = carbsG * factor,
            fatG = fatG * factor,
            fiberG = fiberG * factor,
            micronutrients = micronutrients.mapValues { it.value * factor },
        )
    }
}

data class AnalyzedMeal(
    val title: String,
    val mealType: String,
    val items: List<AnalyzedItem>,
    val insight: String,
) {
    fun totals(itemsOverride: List<AnalyzedItem> = items): AnalyzedTotals =
        AnalyzedTotals(
            kcal = itemsOverride.sumOf { it.kcal }.roundToInt(),
            proteinG = itemsOverride.sumOf { it.proteinG },
            carbsG = itemsOverride.sumOf { it.carbsG },
            fatG = itemsOverride.sumOf { it.fatG },
            fiberG = itemsOverride.sumOf { it.fiberG },
            micronutrients = itemsOverride
                .flatMap { it.micronutrients.entries }
                .groupBy({ it.key }, { it.value })
                .mapValues { it.value.sum() },
        )
}

data class AnalyzedTotals(
    val kcal: Int,
    val proteinG: Double,
    val carbsG: Double,
    val fatG: Double,
    val fiberG: Double,
    val micronutrients: Map<String, Double>,
)

object AiController {
    private const val SYSTEM_PROMPT =
        "You are Equilux's nutrition analyst. Inspect the meal photo and/or description carefully. " +
            "Return ONLY one valid JSON object with no markdown. Identify every visible food and drink, " +
            "including packaged products and drinks. Nutrition values are estimates."

    private const val RESPONSE_SCHEMA =
        "{\"meal_name\":\"string\",\"meal_type\":\"breakfast|lunch|dinner|snack\"," +
            "\"items\":[{\"name\":\"string\",\"quantity\":number,\"unit\":\"g|ml|piece|slice|cup|tbsp|tsp\"," +
            "\"kcal\":number,\"protein_g\":number,\"carbs_g\":number,\"fat_g\":number,\"fiber_g\":number," +
            "\"micronutrients\":{\"iron_mg\":number}}],\"insight\":\"one short helpful sentence\"}"

    private fun entry(context: Context): AiEntryPoint =
        EntryPointAccessors.fromApplication(context.applicationContext, AiEntryPoint::class.java)

    suspend fun saveApiKey(
        context: Context,
        key: String,
    ) {
        AiKeyStore.addKey(context, key)
    }

    suspend fun addApiKey(
        context: Context,
        key: String,
    ): Boolean = AiKeyStore.addKey(context, key)

    suspend fun removeApiKey(
        context: Context,
        index: Int,
    ) {
        AiKeyStore.removeKey(context, index)
    }

    suspend fun listApiKeys(context: Context): List<String> = AiKeyStore.listKeys(context)

    suspend fun hasApiKey(context: Context): Boolean = AiKeyStore.hasKeys(context)

    suspend fun testConnection(
        context: Context,
        settings: AiSettings,
        overrideKey: String? = null,
    ): Result<String> {
        val keys = AiKeyStore.availableKeys(context, settings.baseUrl, overrideKey)
        val model = LlmValidator.normalizeModelId(settings.model)
        val baseFailure = when {
            keys.isEmpty() -> "No API keys available. Add a key in Settings > AI provider."
            model.isBlank() -> "Add a model name first."
            else -> null
        }
        if (baseFailure != null) return Result.failure(IllegalStateException(baseFailure))
        var lastError: Throwable? = null
        keys.forEachIndexed { index, key ->
            val result = entry(context).llmHttpClient().chat(
                protocol = settings.protocol,
                baseUrl = settings.baseUrl,
                apiKey = key,
                model = model,
                systemPrompt = "Reply with one short word.",
                userPrompt = "Reply with OK.",
                maxTokens = 24,
            )
            if (result.isSuccess) {
                return Result.success("Connection works with $model (key ${index + 1} of ${keys.size})")
            }
            val error = result.exceptionOrNull()
            lastError = error
            val message = error?.message.orEmpty()
            if (isKeyOrQuotaError(message)) {
                handleKeyFailure(context, key, message)
            } else {
                return result
            }
        }
        return Result.failure(lastError ?: IllegalStateException("Connection failed."))
    }

    suspend fun fetchModels(
        context: Context,
        settings: AiSettings,
        overrideKey: String? = null,
    ): Result<List<String>> {
        val keys = AiKeyStore.availableKeys(context, settings.baseUrl, overrideKey)
        if (keys.isEmpty()) return Result.failure(IllegalStateException("Add an API key first."))
        var lastError: Throwable? = null
        for (key in keys) {
            val result = entry(context).llmHttpClient().fetchModels(settings.protocol, settings.baseUrl, key)
            if (result.isSuccess) return result
            val error = result.exceptionOrNull()
            lastError = error
            val message = error?.message.orEmpty()
            if (!isKeyOrQuotaError(message)) return result
            handleKeyFailure(context, key, message)
        }
        return Result.failure(lastError ?: IllegalStateException("Could not load models."))
    }

    suspend fun analyzeMeal(
        context: Context,
        imageBytes: ByteArray?,
        mimeType: String?,
        foodDescription: String,
        settings: AiSettings,
        overrideKey: String? = null,
    ): Result<AnalyzedMeal> {
        val snapshot = entry(context).wellnessRepository().snapshot.first()
        val today = LocalDate.now().toString()
        val used = if (snapshot.aiSettings.usedDate == today) snapshot.aiSettings.usedToday else 0
        val keys = AiKeyStore.availableKeys(context, settings.baseUrl, overrideKey)
        val savedCount = if (overrideKey.isNullOrBlank()) AiKeyStore.savedKeyCount(context).coerceAtLeast(1) else 1
        val cap = snapshot.aiSettings.dailyCap.coerceAtLeast(1) * savedCount
        val noInput = imageBytes == null && foodDescription.isBlank()
        val validation = when {
            keys.isEmpty() -> {
                "All API keys reached today's limit or none are saved. Add another key in Settings > AI provider."
            }

            used >= cap -> {
                "Daily AI request cap reached ($used/$cap). Add another API key or raise the cap."
            }

            noInput -> {
                "Add a food description or a photo first."
            }

            else -> {
                null
            }
        }
        if (validation != null) return Result.failure(IllegalStateException(validation))
        val prompt = buildMealPrompt(foodDescription, imageBytes != null)
        return analyzeAcrossKeys(
            context = context,
            settings = settings,
            keys = keys,
            models = candidateModels(settings),
            prompt = prompt,
            imageBytes = imageBytes,
            mimeType = mimeType,
        )
    }

    private suspend fun analyzeAcrossKeys(
        context: Context,
        settings: AiSettings,
        keys: List<String>,
        models: List<String>,
        prompt: String,
        imageBytes: ByteArray?,
        mimeType: String?,
    ): Result<AnalyzedMeal> {
        var lastError: Throwable? = null
        for ((keyIndex, key) in keys.withIndex()) {
            for ((modelIndex, model) in models.withIndex()) {
                val attempt = analyzeWithKey(
                    context = context,
                    settings = settings.copy(model = model),
                    key = key,
                    prompt = prompt,
                    imageBytes = imageBytes,
                    mimeType = mimeType,
                )
                if (attempt.isSuccess) {
                    android.util.Log.i("EquiluxAI", "Meal analyzed with model=$model key=${keyIndex + 1}")
                    return attempt
                }
                val error = attempt.exceptionOrNull()
                lastError = error
                val message = error?.message.orEmpty()
                android.util.Log.w(
                    "EquiluxAI",
                    "Key ${keyIndex + 1} model $model failed: ${LlmResponseParser.redact(message.take(220))}",
                )
                if (isConfigError(message)) return Result.failure(error ?: IllegalStateException(message))
                if (isKeyError(message) && keyFailureEndsKey(message, modelIndex == models.lastIndex)) {
                    handleKeyFailure(context, key, message)
                    break
                }
            }
        }
        val summary = lastError?.message ?: "AI analysis failed on all keys and models."
        return Result.failure(
            IllegalStateException(
                if (keys.size > 1 || models.size > 1) "All keys/models were tried. Last error: $summary" else summary,
            ),
        )
    }

    private fun keyFailureEndsKey(
        message: String,
        lastModelForKey: Boolean,
    ): Boolean {
        val lower = message.lowercase()
        val invalidKey = lower.contains("401") || lower.contains("403") || lower.contains("api key rejected")
        return invalidKey || lastModelForKey
    }

    suspend fun generateWorkoutAdvice(
        context: Context,
        settings: AiSettings,
        wellness: com.equilux.core.domain.wellness.WellnessSnapshot,
        profile: UserProfile?,
        overrideKey: String? = null,
    ): Result<String> {
        val keys = AiKeyStore.availableKeys(context, settings.baseUrl, overrideKey)
        if (keys.isEmpty()) return Result.failure(IllegalStateException("Add an AI API key in Settings first."))
        val models = candidateModels(settings)
        val today = LocalDate.now()
        val weekDay = today.dayOfWeek.value
        val planned = wellness.plannedExercises.filter { it.weekday == weekDay }
        val recent = wellness.workouts.filter { it.localDate >= today.minusDays(6).toString() }
        val profileLine = profile?.let {
            "Goal ${it.goal.name.lowercase()}, sex ${it.sex.name.lowercase()}, age approx " +
                runCatching {
                    java.time.Period
                        .between(LocalDate.parse(it.birthDate), today)
                        .years
                }.getOrDefault(25) +
                ", ${it.heightCm.roundToInt()} cm, ${it.weightKg.roundToInt()} kg, " +
                "experience ${it.experience.name.lowercase()}."
        } ?: "No profile."
        val planLine = if (planned.isEmpty()) {
            "No exercises selected for today."
        } else {
            planned.joinToString(
                "; ",
            ) { "${it.name} ${it.sets}x${it.reps} ${it.unit} (${it.muscleGroup}, ${it.equipment})" }
        }
        val prompt =
            """
            Give practical training advice for today in at most 90 words, plain text with 3-5 short lines.
            $profileLine
            Today's planned exercises: $planLine
            Workouts in last 7 days: ${recent.size}, total minutes ${recent.sumOf { it.durationMinutes }}.
            Include a brief warm-up, one form or pacing cue, and recovery or nutrition tip. No emoji, no medical claims.
            """.trimIndent()
        var lastError: Throwable? = null
        for (key in keys) {
            for (model in models) {
                val result = entry(context).llmHttpClient().chat(
                    protocol = settings.protocol,
                    baseUrl = settings.baseUrl,
                    apiKey = key,
                    model = model,
                    systemPrompt = "You are a certified strength and conditioning coach. Be concise and safe.",
                    userPrompt = prompt,
                    maxTokens = 500,
                )
                if (result.isSuccess) return result
                val error = result.exceptionOrNull()
                lastError = error
                val message = error?.message.orEmpty()
                android.util.Log.w(
                    "EquiluxAI",
                    "Coach model $model failed: ${LlmResponseParser.redact(message.take(200))}",
                )
                if (isConfigError(message)) return Result.failure(error ?: IllegalStateException(message))
                if (isKeyError(message)) {
                    handleKeyFailure(context, key, message)
                    break
                }
            }
        }
        return Result.failure(lastError ?: IllegalStateException("AI coach is unavailable right now."))
    }

    suspend fun explainExercise(
        context: Context,
        settings: AiSettings,
        exerciseName: String,
        muscleGroup: String,
        equipment: String,
        overrideKey: String? = null,
    ): Result<String> {
        val keys = AiKeyStore.availableKeys(context, settings.baseUrl, overrideKey)
        if (keys.isEmpty()) return Result.failure(IllegalStateException("Add an AI API key in Settings first."))
        val models = candidateModels(settings)
        val prompt =
            """
            Explain the exercise "$exerciseName" (primary area: $muscleGroup, equipment: $equipment).
            Reply in at most 110 words, plain text with short lines:
            Target muscles: ...
            Setup: ...
            Execution: 2-3 steps
            Common mistakes: 1-2 points
            Safety: one sentence. No emoji, no medical claims.
            """.trimIndent()
        var lastError: Throwable? = null
        for (key in keys) {
            for (model in models) {
                val result = entry(context).llmHttpClient().chat(
                    protocol = settings.protocol,
                    baseUrl = settings.baseUrl,
                    apiKey = key,
                    model = model,
                    systemPrompt = "You are a certified strength coach explaining exercise technique safely " +
                        "and concisely.",
                    userPrompt = prompt,
                    maxTokens = 1_200,
                )
                if (result.isSuccess) return result
                val error = result.exceptionOrNull()
                lastError = error
                val message = error?.message.orEmpty()
                if (isConfigError(message)) return Result.failure(error ?: IllegalStateException(message))
                if (isKeyError(message)) {
                    handleKeyFailure(context, key, message)
                    break
                }
            }
        }
        return Result.failure(lastError ?: IllegalStateException("AI exercise details unavailable right now."))
    }

    private fun candidateModels(settings: AiSettings): List<String> {
        val configured = LlmValidator.normalizeModelId(settings.model).ifBlank { "gemini-4-hydrogen" }
        val host = runCatching { URI(settings.baseUrl.trim()).host?.lowercase() }.getOrNull().orEmpty()
        val fallback = when {
            host.contains("generativelanguage.googleapis.com") || configured.contains("gemini", true) -> listOf(
                "gemini-4-hydrogen",
                "gemini-3.8-flash",
                "gemini-3.5-flash-lite",
            )

            host == "api.openai.com" -> listOf("gpt-6-luna", "gpt-6.1-terra", "gpt-6.2-sol")

            host.contains("anthropic.com") -> listOf("claude-haiku-5-5", "claude-sonnet-5-5")

            else -> emptyList()
        }
        return (listOf(configured) + fallback).distinct().take(3)
    }

    private fun isConfigError(message: String): Boolean =
        message.contains("Invalid AI endpoint") || message.contains("Add your API key and model") ||
            message.contains("Add a model name")

    private fun isKeyError(message: String): Boolean {
        val lower = message.lowercase()
        return lower.contains("api key rejected") || lower.contains("401") || lower.contains("403") ||
            lower.contains("429") || lower.contains("quota") || lower.contains("rate limit") ||
            lower.contains("exhausted") || lower.contains("billing") || lower.contains("permission")
    }

    private fun handleKeyFailure(
        context: Context,
        key: String,
        message: String,
    ) {
        val lower = message.lowercase()
        val temporary = lower.contains("perminute") || lower.contains("per minute") ||
            lower.contains("retry in") || lower.contains("try again") ||
            (
                lower.contains("429") && !lower.contains("perday") && !lower.contains("per day") &&
                    !lower.contains("daily")
            )
        if (temporary) {
            AiKeyStore.markCooldown(context, key)
        } else {
            AiKeyStore.markExhausted(context, key)
        }
    }

    private suspend fun analyzeWithKey(
        context: Context,
        settings: AiSettings,
        key: String,
        prompt: String,
        imageBytes: ByteArray?,
        mimeType: String?,
    ): Result<AnalyzedMeal> {
        val client = entry(context).llmHttpClient()
        val first = requestMealJson(client, settings, key, prompt, imageBytes, mimeType)
        if (first.isFailure) {
            return Result.failure(first.exceptionOrNull() ?: IllegalStateException("AI request failed"))
        }
        val text = first.getOrNull().orEmpty()
        val parsed = parseMealResponse(text)
        if (parsed != null) return Result.success(parsed)
        val repairPrompt = "$prompt IMPORTANT: previous answer was invalid JSON. Return ONLY the JSON object."
        val repaired = requestMealJson(client, settings, key, repairPrompt, imageBytes, mimeType)
        val repairedMeal = repaired.getOrNull()?.let(::parseMealResponse)
        return if (repairedMeal != null) {
            Result.success(repairedMeal)
        } else {
            Result.failure(
                repaired.exceptionOrNull() ?: IllegalStateException("The AI response was not valid JSON."),
            )
        }
    }

    private fun isKeyOrQuotaError(message: String): Boolean {
        val lower = message.lowercase()
        return lower.contains("429") || lower.contains("quota") || lower.contains("rate limit") ||
            lower.contains("api key") || lower.contains("401") || lower.contains("403") ||
            lower.contains("exhausted") || lower.contains("billing") || lower.contains("permission")
    }

    private fun buildMealPrompt(
        foodDescription: String,
        hasImage: Boolean,
    ): String =
        buildString {
            append("Analyze this meal and return ONLY one JSON object matching this schema: ")
            append(RESPONSE_SCHEMA)
            append(" Rules: every numeric value must be a JSON number, not a string. ")
            append("Include every distinct food and drink; bottle, glass and side dishes are separate items. ")
            append("For packaged food read the brand and product name if visible and estimate one package. ")
            append("Quantities metric (g, ml, piece, slice, cup, tbsp, tsp); nutrients match quantity. ")
            append("Micronutrient keys snake_case e.g. iron_mg, calcium_mg, sodium_mg, potassium_mg. ")
            append("Insight: one short, kind, practical sentence. No markdown, no prose outside JSON. ")
            if (foodDescription.isNotBlank()) append("User description: $foodDescription ")
            if (hasImage) append("Use the attached photo as the primary source.")
        }

    private suspend fun requestMealJson(
        client: LlmHttpClient,
        settings: AiSettings,
        key: String,
        prompt: String,
        imageBytes: ByteArray?,
        mimeType: String?,
    ): Result<String> =
        try {
            withTimeout(30_000) {
                client.chat(
                    protocol = settings.protocol,
                    baseUrl = settings.baseUrl,
                    apiKey = key,
                    model = settings.model.ifBlank { "gemini-4-hydrogen" },
                    systemPrompt = SYSTEM_PROMPT,
                    userPrompt = prompt,
                    maxTokens = 1800,
                    imageBase64 = imageBytes?.let { Base64.encodeToString(it, Base64.NO_WRAP) },
                    imageMimeType = mimeType,
                )
            }
        } catch (_: TimeoutCancellationException) {
            Result.failure(IllegalStateException("AI request timed out after 30 seconds."))
        } catch (cancel: kotlinx.coroutines.CancellationException) {
            throw cancel
        } catch (error: Exception) {
            Result.failure(error)
        }

    private fun parseMealResponse(text: String): AnalyzedMeal? {
        if (text.isBlank()) return null
        val json = LlmResponseParser.extractJson(text) ?: return null
        return parseMealJson(json)
    }

    suspend fun saveReviewedMeal(
        context: Context,
        meal: AnalyzedMeal,
        editedItems: List<AnalyzedItem>,
    ) {
        val totals = meal.totals(editedItems)
        val entry = MealEntry(
            id = Ids.newId(),
            localDate = LocalDate.now().toString(),
            mealType = meal.mealType.ifBlank { defaultMealType() },
            title = meal.title.ifBlank { "Meal" }.take(80),
            kcal = totals.kcal,
            proteinG = totals.proteinG,
            carbsG = totals.carbsG,
            fatG = totals.fatG,
            fiberG = totals.fiberG,
            micronutrients = totals.micronutrients,
            source = "ai",
        )
        val repo = entry(context).wellnessRepository()
        val today = LocalDate.now().toString()
        repo.update { current ->
            val used = if (current.aiSettings.usedDate == today) current.aiSettings.usedToday else 0
            val duplicate = current.meals.any {
                it.localDate == today && it.title == entry.title && it.kcal == entry.kcal && it.source == "ai"
            }
            if (duplicate) {
                current.copy(lastInsight = meal.insight)
            } else {
                current.copy(
                    meals = current.meals + entry,
                    lastInsight = meal.insight,
                    aiSettings = current.aiSettings.copy(usedToday = used + 1, usedDate = today),
                )
            }
        }
    }

    private fun parseMealJson(json: JsonObject): AnalyzedMeal? {
        val rawItems = json["items"]?.let { runCatching { it.jsonArray }.getOrNull() }
            ?: json["foods"]?.let { runCatching { it.jsonArray }.getOrNull() }
            ?: json["meal"]?.jsonObject?.get("items")?.let { runCatching { it.jsonArray }.getOrNull() }
            ?: return null
        val items = rawItems.mapNotNull { element ->
            val obj = runCatching { element.jsonObject }.getOrNull() ?: return@mapNotNull null
            val name = obj.text("name", "food", "item", "title")?.takeIf { it.isNotBlank() }
                ?: return@mapNotNull null
            val quantity = obj.number("quantity", "amount", "weight_g", "grams") ?: 1.0
            val unit = normalizeUnit(obj.text("unit", "unit_name") ?: "g")
            val micros = obj["micronutrients"]
                ?.let { runCatching { it.jsonObject }.getOrNull() }
                ?.mapNotNull { (key, value) -> microDouble(value)?.let { key to it } }
                ?.toMap()
                .orEmpty()
            AnalyzedItem(
                name = name.take(80),
                quantity = quantity.coerceAtLeast(0.0),
                unit = unit,
                kcal = (obj.number("kcal", "calories", "calorie") ?: 0.0).coerceAtLeast(0.0),
                proteinG = (obj.number("protein_g", "protein", "protein_grams") ?: 0.0).coerceAtLeast(0.0),
                carbsG = (
                    obj.number("carbs_g", "carbs", "carbohydrates_g", "carbohydrates", "carbs_grams")
                        ?: 0.0
                ).coerceAtLeast(0.0),
                fatG = (obj.number("fat_g", "fat", "fats_g") ?: 0.0).coerceAtLeast(0.0),
                fiberG = (obj.number("fiber_g", "fiber", "fibre_g") ?: 0.0).coerceAtLeast(0.0),
                micronutrients = micros,
            )
        }
        if (items.isEmpty()) return null
        val root = json["meal"]?.let { runCatching { it.jsonObject }.getOrNull() } ?: json
        val title = root.text("meal_name", "name", "title", "dish")?.takeIf { it.isNotBlank() } ?: "Meal"
        val mealType = root
            .text("meal_type", "type")
            ?.lowercase()
            ?.takeIf { it in setOf("breakfast", "lunch", "dinner", "snack") }
            ?: defaultMealType()
        val insight = root.text("insight", "note", "advice").orEmpty().take(260)
        return AnalyzedMeal(title = title.take(80), mealType = mealType, items = items, insight = insight)
    }

    private fun JsonObject.text(vararg keys: String): String? {
        for (key in keys) {
            val value = this[key] ?: continue
            val primitive = runCatching { value.jsonPrimitive }.getOrNull() ?: continue
            primitive.contentOrNull
                ?.trim()
                ?.takeIf { it.isNotBlank() }
                ?.let { return it }
        }
        return null
    }

    private fun JsonObject.number(vararg keys: String): Double? {
        for (key in keys) {
            val value = this[key] ?: continue
            val primitive = runCatching { value.jsonPrimitive }.getOrNull() ?: continue
            primitive.doubleOrNull?.let { return it }
            val text = primitive.contentOrNull
                ?.replace(",", "")
                ?.trim()
                .orEmpty()
            Regex("-?\\d+(\\.\\d+)?")
                .find(text)
                ?.value
                ?.toDoubleOrNull()
                ?.let { return it }
        }
        return null
    }

    private fun microDouble(value: kotlinx.serialization.json.JsonElement): Double? {
        val primitive = runCatching { value.jsonPrimitive }.getOrNull()
        if (primitive != null) {
            primitive.doubleOrNull?.let { return it }
            return primitive.contentOrNull?.let { text ->
                Regex("-?\\d+(\\.\\d+)?").find(text.replace(",", ""))?.value?.toDoubleOrNull()
            }
        }
        val obj = runCatching { value.jsonObject }.getOrNull() ?: return null
        return obj.number("amount", "value", "mg", "g")
    }

    private fun normalizeUnit(unit: String): String {
        val clean = unit.trim().lowercase()
        return when (clean) {
            "gm", "gram", "grams", "g" -> "g"
            "ml", "milliliter", "milliliters", "millilitre", "millilitres" -> "ml"
            "pc", "pcs", "piece", "pieces" -> "piece"
            "slice", "slices" -> "slice"
            "cup", "cups" -> "cup"
            "tbsp", "tablespoon", "tablespoons" -> "tbsp"
            "tsp", "teaspoon", "teaspoons" -> "tsp"
            else -> clean.ifBlank { "g" }
        }
    }

    private fun defaultMealType(): String =
        when (LocalTime.now().hour) {
            in 5..10 -> "breakfast"
            in 11..14 -> "lunch"
            in 17..21 -> "dinner"
            else -> "snack"
        }
}
