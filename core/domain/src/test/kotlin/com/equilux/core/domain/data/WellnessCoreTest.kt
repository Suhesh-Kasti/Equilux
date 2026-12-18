package com.equilux.core.domain.data

import com.equilux.core.domain.wellness.FoodNutrition
import com.equilux.core.domain.wellness.LlmResponseParser
import com.equilux.core.domain.wellness.LlmValidator
import com.equilux.core.domain.wellness.OpenFoodFactsMapper
import com.equilux.core.domain.wellness.sleepMinutes
import com.equilux.core.domain.wellness.waterTargetProgress
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class WellnessCoreTest {
    @Test
    fun sleepMinutesHandlesOvernightAndSameDay() {
        assertEquals(480, sleepMinutes(23 * 60, 7 * 60))
        assertEquals(90, sleepMinutes(13 * 60, 14 * 60 + 30))
        assertEquals(1440, sleepMinutes(60, 60))
    }

    @Test
    fun waterProgressClamps() {
        assertEquals(0.5f, waterTargetProgress(1250, 2500), 0.001f)
        assertEquals(1f, waterTargetProgress(4000, 2500), 0.001f)
        assertEquals(0f, waterTargetProgress(100, 0), 0.001f)
    }

    @Test
    fun endpointValidationRejectsInsecureAndBuildsAnthropicUrls() {
        assertTrue(LlmValidator.validateEndpoint("openai", "http://api.example.com/v1").isFailure)
        assertTrue(LlmValidator.validateEndpoint("openai", "https://user:pass@api.example.com/v1").isFailure)
        val endpoint = LlmValidator.validateEndpoint("anthropic", "https://api.anthropic.com").getOrThrow()
        assertEquals("https://api.anthropic.com/v1/messages", endpoint.chatUrl)
        assertEquals("https://api.anthropic.com/v1/models", endpoint.modelsUrl)
        val openAi = LlmValidator.validateEndpoint("openai", "http://127.0.0.1:11434/v1", true).getOrThrow()
        assertEquals("http://127.0.0.1:11434/v1/chat/completions", openAi.chatUrl)
    }

    @Test
    fun responseParserStripsEmojiAndCodeFencesAndRedactsSecrets() {
        val parsed = LlmResponseParser.extractJson("```json\n{\"title\":\"Oats\",\"kcal\":350}\n```")
        assertNotNull(parsed)
        assertEquals("350", parsed?.get("kcal")?.toString())
        assertEquals("Oats", LlmResponseParser.stripEmoji("Oats"))
        assertTrue(LlmResponseParser.extractJson("no json here") == null)
        assertEquals("key [redacted]", LlmResponseParser.redact("key sk-secret123456"))
    }

    @Test
    fun openFoodFactsMappingConvertsEnergyAndSodiumAndScalesPortion() {
        val nutrition = OpenFoodFactsMapper.map(
            mapOf(
                "energy_100g" to 836.8,
                "proteins_100g" to 10.0,
                "salt_100g" to 1.0,
                "fat_100g" to -1.0,
            ),
        )
        assertEquals(200.0, nutrition.kcalPer100g ?: 0.0, 0.01)
        assertEquals(400.0, nutrition.sodiumMg ?: 0.0, 0.01)
        assertEquals(0.0, nutrition.fatG ?: -1.0, 0.001)
        assertNull(nutrition.carbsG)
        val portion = OpenFoodFactsMapper.scale(FoodNutrition(200.0, 10.0, 20.0, 5.0, 2.0, 400.0), 50.0)
        assertEquals(100.0, portion.kcalPer100g ?: 0.0, 0.01)
        assertEquals(5.0, portion.proteinG ?: 0.0, 0.01)
        assertNull(OpenFoodFactsMapper.map(emptyMap()).kcalPer100g)
    }
}
