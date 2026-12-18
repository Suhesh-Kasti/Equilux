package com.equilux.core.domain.nutrition

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test

class NutrientCatalogTest {
    @Test
    fun catalogHasAllReferenceNutrientsWithSources() {
        assertEquals(24, NutrientCatalog.targets.size)
        assertTrue(NutrientCatalog.targets.all { it.source.isNotBlank() })
        assertEquals(2300.0, NutrientCatalog.spec("sodium_mg")?.limit ?: 0.0, 0.0)
        assertEquals("limit", NutrientCatalog.spec("sodium_mg")?.kind)
        assertEquals(14.0, NutrientCatalog.spec("fiber_g")?.per1000Kcal ?: 0.0, 0.0)
    }

    @Test
    fun ageAndSexAdjustmentsApply() {
        assertNotNull(NutrientCatalog.spec("vitamin_d_ug"))
        assertEquals(15.0, NutrientCatalog.targetFor("vitamin_d_ug", Sex.MALE, 70) ?: 0.0, 0.0)
        assertEquals(20.0, NutrientCatalog.targetFor("vitamin_d_ug", Sex.MALE, 71) ?: 0.0, 0.0)
        assertEquals(400.0, NutrientCatalog.targetFor("magnesium_mg", Sex.MALE, 30) ?: 0.0, 0.0)
        assertEquals(420.0, NutrientCatalog.targetFor("magnesium_mg", Sex.MALE, 31) ?: 0.0, 0.0)
        assertEquals(320.0, NutrientCatalog.targetFor("magnesium_mg", Sex.FEMALE, 31) ?: 0.0, 0.0)
        assertEquals(8.0, NutrientCatalog.targetFor("iron_mg", Sex.FEMALE, 55) ?: 0.0, 0.0)
        assertEquals(1200.0, NutrientCatalog.targetFor("calcium_mg", Sex.FEMALE, 55) ?: 0.0, 0.0)
        assertEquals(1000.0, NutrientCatalog.targetFor("calcium_mg", Sex.MALE, 40) ?: 0.0, 0.0)
    }
}
