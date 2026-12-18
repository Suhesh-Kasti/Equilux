package com.equilux.benchmark

import androidx.benchmark.macro.junit4.BaselineProfileRule
import org.junit.Rule
import org.junit.Test

class BaselineProfileGenerator {
    @get:Rule
    val rule = BaselineProfileRule()

    @Test
    fun startupProfile() {
        rule.collect(
            packageName = APP_PACKAGE,
            maxIterations = 5,
            stableIterations = 2,
            includeInStartupProfile = true,
        ) {
            launchToToday()
        }
    }

    @Test
    fun journeyProfile() {
        rule.collect(
            packageName = APP_PACKAGE,
            maxIterations = 5,
            stableIterations = 2,
        ) {
            launchToToday()
            swipeUpDown()
            swipeUpDown()
            scrollTodayToTop()
            clickText("Move")
            waitForText("Steps")
            swipeUpDown()
            clickText("Fuel")
            waitForText("Calories")
            swipeUpDown()
            clickText("Train")
            waitForText("Start workout")
            swipeUpDown()
            clickText("Today")
            waitForText("Good evening")
            openQuickLog()
            closeQuickLog()
            openSettings()
            clickText("Peach")
            clickText("Cloud")
            scrollUntilText("Liquid")
            clickText("Liquid")
            clickText("Material")
            backFromSettings()
        }
    }
}
