package com.equilux.core.domain.wellness

data class FoodNutrition(
    val kcalPer100g: Double?,
    val proteinG: Double?,
    val carbsG: Double?,
    val fatG: Double?,
    val fiberG: Double?,
    val sodiumMg: Double?,
)

object OpenFoodFactsMapper {
    private const val KJ_PER_KCAL = 4.184

    fun map(nutriments: Map<String, Double>): FoodNutrition {
        val kcal = nutriments["energy-kcal_100g"]
            ?: nutriments["energy_100g"]?.let { it / KJ_PER_KCAL }
        val sodiumG = nutriments["sodium_100g"] ?: nutriments["salt_100g"]?.let { it / 2.5 }
        return FoodNutrition(
            kcalPer100g = kcal?.coerceAtLeast(0.0),
            proteinG = nutriments["proteins_100g"]?.coerceAtLeast(0.0),
            carbsG = nutriments["carbohydrates_100g"]?.coerceAtLeast(0.0),
            fatG = nutriments["fat_100g"]?.coerceAtLeast(0.0),
            fiberG = nutriments["fiber_100g"]?.coerceAtLeast(0.0),
            sodiumMg = sodiumG?.let { it * 1000.0 }?.coerceAtLeast(0.0),
        )
    }

    fun scale(
        nutrition: FoodNutrition,
        grams: Double,
    ): FoodNutrition {
        val factor = grams.coerceAtLeast(0.0) / 100.0
        return FoodNutrition(
            kcalPer100g = nutrition.kcalPer100g?.times(factor),
            proteinG = nutrition.proteinG?.times(factor),
            carbsG = nutrition.carbsG?.times(factor),
            fatG = nutrition.fatG?.times(factor),
            fiberG = nutrition.fiberG?.times(factor),
            sodiumMg = nutrition.sodiumMg?.times(factor),
        )
    }
}
