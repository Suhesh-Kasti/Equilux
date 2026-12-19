package com.equilux.app.feature.fuel

import android.content.Context
import android.util.Base64
import com.equilux.core.data.ai.LlmHttpClient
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
    private const val KEY_NAME = "ai_api_key"

    private const val SYSTEM_PROMPT =
        "You are Equilux's nutrition parser. Return only valid JSON nutrition data with item quantities, units, " +
            "calories, protein, carbs, fat, fiber and micronutrients. No prose, no markdown, no emoji."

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
        entry(context).secretStore().put(KEY_NAME, key.trim().toByteArray(Charsets.UTF_8))
    }

    suspend fun hasApiKey(context: Context): Boolean =
        entry(context)
            .secretStore()
            .get(KEY_NAME)
            ?.decodeToString()
            ?.isNotBlank() == true

    private suspend fun loadKey(
        context: Context,
        baseUrl: String,
        overrideKey: String? = null,
    ): String? {
        val stored = overrideKey?.trim()?.takeIf { it.isNotBlank() }
            ?: entry(context)
                .secretStore()
                .get(KEY_NAME)
                ?.decodeToString()
                ?.trim()
                ?.takeIf { it.isNotBlank() }
        return stored ?: if (LlmValidator.isLocalEndpoint(baseUrl)) "" else null
    }

    suspend fun testConnection(
        context: Context,
        settings: AiSettings,
        overrideKey: String? = null,
    ): Result<String> {
        val key = loadKey(context, settings.baseUrl, overrideKey)
        val model = LlmValidator.normalizeModelId(settings.model)
        return when {
            key == null -> Result.failure(IllegalStateException("Add an API key first."))

            model.isBlank() -> Result.failure(IllegalStateException("Add a model name first."))

            else -> entry(context).llmHttpClient().chat(
                protocol = settings.protocol,
                baseUrl = settings.baseUrl,
                apiKey = key,
                model = model,
                systemPrompt = "Reply with one short word.",
                userPrompt = "Reply with OK.",
                maxTokens = 24,
            )
        }
    }

    suspend fun fetchModels(
        context: Context,
        settings: AiSettings,
        overrideKey: String? = null,
    ): Result<List<String>> {
        val key = loadKey(context, settings.baseUrl, overrideKey)
            ?: return Result.failure(IllegalStateException("Add an API key first."))
        return entry(context).llmHttpClient().fetchModels(settings.protocol, settings.baseUrl, key)
    }

    suspend fun analyzeMeal(
        context: Context,
        imageBytes: ByteArray?,
        mimeType: String?,
        foodDescription: String,
        settings: AiSettings,
        overrideKey: String? = null,
    ): Result<AnalyzedMeal> {
        val key = loadKey(context, settings.baseUrl, overrideKey)
        val snapshot = entry(context).wellnessRepository().snapshot.first()
        val today = LocalDate.now().toString()
        val used = if (snapshot.aiSettings.usedDate == today) snapshot.aiSettings.usedToday else 0
        val capReached = used >= snapshot.aiSettings.dailyCap.coerceAtLeast(1)
        val noInput = imageBytes == null && foodDescription.isBlank()
        val validation = when {
            key == null -> "Add an API key in Settings first."
            capReached -> "Daily AI request cap reached."
            noInput -> "Add a food description or a photo first."
            else -> null
        }
        return if (validation != null || key == null) {
            Result.failure(IllegalStateException(validation ?: "AI unavailable"))
        } else {
            val prompt = buildMealPrompt(foodDescription, imageBytes != null)
            val first = requestMealJson(context, settings, key, prompt, imageBytes, mimeType)
            val firstMeal = first.getOrNull()?.let(::parseMealResponse)
            if (firstMeal != null) {
                Result.success(firstMeal)
            } else {
                val retry = if (first.isFailure) {
                    first
                } else {
                    val repairPrompt = "$prompt Your previous answer was not valid JSON. " +
                        "Return ONLY the required JSON object."
                    requestMealJson(context, settings, key, repairPrompt, imageBytes, mimeType)
                }
                retry.getOrNull()?.let(::parseMealResponse)?.let { Result.success(it) }
                    ?: Result.failure(
                        retry.exceptionOrNull()
                            ?: first.exceptionOrNull()
                            ?: IllegalStateException("The AI response was not valid JSON. Please retry."),
                    )
            }
        }
    }

    private fun buildMealPrompt(
        foodDescription: String,
        hasImage: Boolean,
    ): String =
        buildString {
            append("Return ONLY JSON for this meal: ")
            append(RESPONSE_SCHEMA)
            append(" Quantities in metric units; nutrients are for each item's quantity. Insight: one short sentence. ")
            if (foodDescription.isNotBlank()) append("Food: $foodDescription")
            if (hasImage) append(" Identify the food in the photo.")
        }

    private suspend fun requestMealJson(
        context: Context,
        settings: AiSettings,
        key: String,
        prompt: String,
        imageBytes: ByteArray?,
        mimeType: String?,
    ): Result<String> =
        try {
            withTimeout(45_000) {
                entry(context).llmHttpClient().chat(
                    protocol = settings.protocol,
                    baseUrl = settings.baseUrl,
                    apiKey = key,
                    model = settings.model.ifBlank { "gemini-2.5-flash" },
                    systemPrompt = SYSTEM_PROMPT,
                    userPrompt = prompt,
                    maxTokens = 900,
                    imageBase64 = imageBytes?.let { Base64.encodeToString(it, Base64.NO_WRAP) },
                    imageMimeType = mimeType,
                )
            }
        } catch (_: TimeoutCancellationException) {
            Result.failure(IllegalStateException("AI took too long. Try a shorter description or retry."))
        }

    private fun parseMealResponse(text: String): AnalyzedMeal? =
        if (text.isBlank()) null else LlmResponseParser.extractJson(text)?.let(::parseMealJson)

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
        val itemsJson = json["items"]?.jsonArray.orEmpty()
        val items = itemsJson.mapNotNull { element ->
            val obj = element.jsonObject
            val name = obj["name"]?.jsonPrimitive?.contentOrNull?.takeIf { it.isNotBlank() } ?: return@mapNotNull null
            val quantity = obj["quantity"]?.jsonPrimitive?.doubleOrNull ?: 1.0
            val unit = obj["unit"]?.jsonPrimitive?.contentOrNull?.takeIf { it.isNotBlank() } ?: "g"
            val micros = obj["micronutrients"]
                ?.jsonObject
                ?.mapNotNull { (key, value) ->
                    value.jsonPrimitive.doubleOrNull?.let { key to it }
                }?.toMap()
                .orEmpty()
            AnalyzedItem(
                name = name.take(60),
                quantity = quantity.coerceAtLeast(0.0),
                unit = unit,
                kcal = obj["kcal"]?.jsonPrimitive?.doubleOrNull ?: 0.0,
                proteinG = obj["protein_g"]?.jsonPrimitive?.doubleOrNull ?: 0.0,
                carbsG = obj["carbs_g"]?.jsonPrimitive?.doubleOrNull ?: 0.0,
                fatG = obj["fat_g"]?.jsonPrimitive?.doubleOrNull ?: 0.0,
                fiberG = obj["fiber_g"]?.jsonPrimitive?.doubleOrNull ?: 0.0,
                micronutrients = micros,
            )
        }
        val title = json["meal_name"]?.jsonPrimitive?.contentOrNull?.takeIf { it.isNotBlank() } ?: "Meal"
        val mealType = json["meal_type"]
            ?.jsonPrimitive
            ?.contentOrNull
            ?.takeIf { it in setOf("breakfast", "lunch", "dinner", "snack") } ?: defaultMealType()
        val insight = json["insight"]
            ?.jsonPrimitive
            ?.contentOrNull
            .orEmpty()
            .take(240)
        return AnalyzedMeal(title = title.take(80), mealType = mealType, items = items, insight = insight)
    }

    private fun defaultMealType(): String =
        when (LocalTime.now().hour) {
            in 5..10 -> "breakfast"
            in 11..14 -> "lunch"
            in 17..21 -> "dinner"
            else -> "snack"
        }
}
