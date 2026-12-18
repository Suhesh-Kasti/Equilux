package com.equilux.core.domain.nutrition

import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.doubleOrNull
import kotlinx.serialization.json.intOrNull
import kotlinx.serialization.json.jsonPrimitive

data class NutrientAgeAdjustment(
    val minAge: Int?,
    val maxAge: Int?,
    val sex: String?,
    val male: Double?,
    val female: Double?,
)

data class NutrientTargetSpec(
    val key: String,
    val name: String,
    val unit: String,
    val kind: String,
    val male: Double?,
    val female: Double?,
    val ageAdjustments: List<NutrientAgeAdjustment>,
    val upperLimit: Double?,
    val upperLimitNote: String?,
    val limit: Double?,
    val per1000Kcal: Double?,
    val note: String?,
    val source: String,
)

object NutrientCatalog {
    val targets: List<NutrientTargetSpec> by lazy { parseCatalog(loadCatalogText()) }
    val byKey: Map<String, NutrientTargetSpec> by lazy { targets.associateBy { it.key } }

    fun spec(key: String): NutrientTargetSpec? = byKey[key]

    fun targetFor(
        key: String,
        sex: Sex,
        ageYears: Int,
    ): Double? {
        val spec = spec(key) ?: return null
        var value = when (sex) {
            Sex.MALE -> spec.male
            Sex.FEMALE -> spec.female
            Sex.UNSPECIFIED -> averageOrSingle(spec.male, spec.female)
        }
        for (adjustment in spec.ageAdjustments) {
            if (matchesAge(adjustment, ageYears) && matchesSex(adjustment, sex)) {
                val override = when (sex) {
                    Sex.MALE -> adjustment.male
                    Sex.FEMALE -> adjustment.female
                    Sex.UNSPECIFIED -> averageOrSingle(adjustment.male, adjustment.female)
                }
                if (override != null) value = override
            }
        }
        return value
    }

    private fun averageOrSingle(
        male: Double?,
        female: Double?,
    ): Double? =
        when {
            male != null && female != null -> (male + female) / 2.0
            else -> male ?: female
        }

    private fun matchesAge(
        adjustment: NutrientAgeAdjustment,
        ageYears: Int,
    ): Boolean {
        val minOk = adjustment.minAge?.let { ageYears >= it } ?: true
        val maxOk = adjustment.maxAge?.let { ageYears <= it } ?: true
        return minOk && maxOk
    }

    private fun matchesSex(
        adjustment: NutrientAgeAdjustment,
        sex: Sex,
    ): Boolean {
        val expected = adjustment.sex ?: return true
        return when (sex) {
            Sex.MALE -> expected == "male"
            Sex.FEMALE -> expected == "female"
            Sex.UNSPECIFIED -> true
        }
    }
}

private fun loadCatalogText(): String =
    NutrientCatalog::class.java
        .getResourceAsStream("/nutrient_targets.json")
        ?.bufferedReader()
        ?.use { it.readText() }
        ?: error("nutrient_targets.json is missing from core:domain resources")

private fun parseCatalog(raw: String): List<NutrientTargetSpec> {
    val root = Json.parseToJsonElement(raw) as? JsonObject
        ?: error("nutrient_targets.json root must be an object")
    val array = root["nutrients"] as? JsonArray
        ?: error("nutrient_targets.json must contain a nutrients array")
    return array.map { element ->
        val obj = element as? JsonObject ?: error("nutrient entry must be an object")
        parseSpec(obj)
    }
}

private fun parseSpec(obj: JsonObject): NutrientTargetSpec {
    val key = obj.text("key") ?: error("nutrient entry is missing key")
    val name = obj.text("name") ?: key
    val unit = obj.text("unit") ?: ""
    val kind = obj.text("kind") ?: "rda"
    val source = obj.text("source")
        ?: error("nutrient $key is missing source")
    val adjustments = (obj["age_adjustments"] as? JsonArray)
        ?.mapNotNull { parseAdjustment(it as? JsonObject) }
        ?: emptyList()
    return NutrientTargetSpec(
        key = key,
        name = name,
        unit = unit,
        kind = kind,
        male = obj["male"]?.jsonPrimitive?.doubleOrNull,
        female = obj["female"]?.jsonPrimitive?.doubleOrNull,
        ageAdjustments = adjustments,
        upperLimit = obj["upper_limit"]?.jsonPrimitive?.doubleOrNull,
        upperLimitNote = obj.text("upper_limit_note"),
        limit = obj["limit"]?.jsonPrimitive?.doubleOrNull,
        per1000Kcal = obj["per_1000_kcal"]?.jsonPrimitive?.doubleOrNull,
        note = obj.text("note"),
        source = source,
    )
}

private fun parseAdjustment(obj: JsonObject?): NutrientAgeAdjustment? {
    if (obj == null) return null
    return NutrientAgeAdjustment(
        minAge = obj["min_age"]?.jsonPrimitive?.intOrNull,
        maxAge = obj["max_age"]?.jsonPrimitive?.intOrNull,
        sex = obj.text("sex"),
        male = obj["male"]?.jsonPrimitive?.doubleOrNull,
        female = obj["female"]?.jsonPrimitive?.doubleOrNull,
    )
}

private fun JsonObject.text(key: String): String? = this[key]?.jsonPrimitive?.contentOrNull
