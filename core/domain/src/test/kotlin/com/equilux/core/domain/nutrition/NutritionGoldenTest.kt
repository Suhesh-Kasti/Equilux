package com.equilux.core.domain.nutrition

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate

class NutritionGoldenTest {
    @Test
    fun bmrGoldenCases() {
        assertEquals(1780.0, bmrKcal(Sex.MALE, 30, 180.0, 80.0), TOL)
        assertEquals(1345.25, bmrKcal(Sex.FEMALE, 25, 165.0, 60.0), TOL)
        assertEquals(1534.5, bmrKcal(Sex.UNSPECIFIED, 30, 170.0, 70.0), TOL)
    }

    @Test
    fun stepKcalGoldenCases() {
        assertEquals(7.2625, stepDistanceKm(10000, Sex.MALE, 175.0), TOL)
        assertEquals(272.3, stepKcal(10000, Sex.MALE, 175.0, 75.0), TOL)
        assertEquals(5.4516, stepDistanceKm(8000, Sex.FEMALE, 165.0), TOL)
        assertEquals(163.5, stepKcal(8000, Sex.FEMALE, 165.0, 60.0), TOL)
    }

    @Test
    fun gymKcalGoldenCases() {
        assertEquals(280.0, gymKcal(WorkoutIntensity.HARD, 80.0, 60.0), TOL)
        assertEquals(128.6, gymKcal(WorkoutIntensity.MODERATE, 70.0, 45.0), TOL)
    }

    @Test
    fun balanceGoldenCase() {
        val bmr = bmrKcal(Sex.MALE, 30, 180.0, 80.0)
        val steps = stepKcal(8000, Sex.MALE, 180.0, 80.0)
        val gym = gymKcal(WorkoutIntensity.HARD, 80.0, 60.0)
        val balance = energyBalance(bmr, steps, gym, intakeKcal = 2100.0)
        assertEquals(2655.0, balance.burnKcal, TOL)
        assertEquals(-555.0, balance.balanceKcal, TOL)
        val potential = musclePotentialDailyG(80.0, Experience.ADVANCED, Sex.MALE)
        val factor = energyFactor(balance.balanceKcal, balance.burnKcal, Experience.ADVANCED)
        val change = estimateBodyChange(potential, 1.0, 1.0, factor, balance.balanceKcal)
        assertEquals(-72.1, change.fatChangeG, TOL)
        assertEquals(0.0, change.leanGainG, TOL)
    }

    @Test
    fun surplusBeginnerGoldenCase() {
        val potential = musclePotentialDailyG(70.0, Experience.BEGINNER, Sex.MALE)
        val change = estimateBodyChange(potential, 1.0, 1.0, 1.0, balanceKcal = 300.0)
        assertEquals(23.3, change.leanChangeG, TOL)
        assertEquals(33.5, change.fatChangeG, TOL)
    }

    @Test
    fun calorieFloorGoldenCase() {
        val result = applyCalorieFloor(1050.0, Sex.FEMALE, bmrKcal = 900.0, goal = Goal.MAINTAIN)
        assertEquals(1200.0, result.kcal, 0.0)
        assertTrue(result.floorApplied)
        assertEquals(ScienceConstants.SAFETY_FLOOR_NOTE, result.safetyNote)
    }

    @Test
    fun underAgeRejected() {
        val today = LocalDate.of(2026, 12, 17)
        assertFalse(isAdult(LocalDate.of(2009, 12, 18), today))
        assertTrue(isAdult(LocalDate.of(2008, 12, 17), today))
    }

    @Test
    fun targetBuilderKeepsCarbsFloorAndBmiGuard() {
        val targets = computeMacroTargets(
            sex = Sex.FEMALE,
            ageYears = 30,
            heightCm = 165.0,
            weightKg = 60.0,
            activity = ActivityLevel.LIGHT,
            goal = Goal.LOSE,
            weeklyRateKg = 0.5,
        )
        assertTrue(targets.caloriesKcal >= bmrKcal(Sex.FEMALE, 30, 165.0, 60.0))
        assertTrue(targets.carbsG >= 129.9)
        assertEquals(8000, targets.stepGoal)
        assertTrue(targets.waterMl in 1800..4000)
        val underweight = computeMacroTargets(
            sex = Sex.FEMALE,
            ageYears = 25,
            heightCm = 165.0,
            weightKg = 48.0,
            activity = ActivityLevel.LIGHT,
            goal = Goal.LOSE,
            weeklyRateKg = 0.5,
        )
        assertTrue(underweight.safetyNote?.contains("BMI") == true)
    }

    private companion object {
        const val TOL = 0.05
    }
}
