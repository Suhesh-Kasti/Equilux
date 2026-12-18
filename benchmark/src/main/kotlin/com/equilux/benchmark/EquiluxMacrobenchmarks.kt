package com.equilux.benchmark

import androidx.benchmark.ExperimentalBenchmarkConfigApi
import androidx.benchmark.ExperimentalConfig
import androidx.benchmark.macro.BaselineProfileMode
import androidx.benchmark.macro.CompilationMode
import androidx.benchmark.macro.FrameTimingMetric
import androidx.benchmark.macro.StartupMode
import androidx.benchmark.macro.StartupTimingMetric
import androidx.benchmark.macro.junit4.MacrobenchmarkRule
import androidx.benchmark.perfetto.ExperimentalPerfettoCaptureApi
import androidx.test.ext.junit.runners.AndroidJUnit4
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

@OptIn(ExperimentalBenchmarkConfigApi::class, ExperimentalPerfettoCaptureApi::class)
@RunWith(AndroidJUnit4::class)
class EquiluxMacrobenchmarks {
    @get:Rule
    val rule = MacrobenchmarkRule()

    private val perfettoConfig = ExperimentalConfig(perfettoConfig = EquiluxPerfettoConfig)

    @Test
    fun startupColdWithBaselineProfile() {
        rule.measureRepeated(
            packageName = APP_PACKAGE,
            metrics = listOf(StartupTimingMetric()),
            iterations = 5,
            experimentalConfig = perfettoConfig,
            compilationMode = CompilationMode.Partial(BaselineProfileMode.Require),
            startupMode = StartupMode.COLD,
        ) {
            launchToToday()
        }
    }

    @Test
    fun tabSwitchingFrames() {
        rule.measureRepeated(
            packageName = APP_PACKAGE,
            metrics = listOf(FrameTimingMetric()),
            iterations = 3,
            experimentalConfig = perfettoConfig,
            compilationMode = CompilationMode.Partial(BaselineProfileMode.Require),
            setupBlock = { launchToTodayAndSettle() },
        ) {
            clickText("Move")
            waitForText("Steps")
            clickText("Fuel")
            waitForText("Calories")
            clickText("Train")
            waitForText("Start workout")
            clickText("Today")
            waitForText("Good evening")
        }
    }

    @Test
    fun quickLogFrames() {
        rule.measureRepeated(
            packageName = APP_PACKAGE,
            metrics = listOf(FrameTimingMetric()),
            iterations = 3,
            experimentalConfig = perfettoConfig,
            compilationMode = CompilationMode.Partial(BaselineProfileMode.Require),
            setupBlock = { launchToTodayAndSettle() },
        ) {
            openQuickLog()
            closeQuickLog()
        }
    }

    @Test
    fun settingsThemeChangeFrames() {
        rule.measureRepeated(
            packageName = APP_PACKAGE,
            metrics = listOf(FrameTimingMetric()),
            iterations = 3,
            experimentalConfig = perfettoConfig,
            compilationMode = CompilationMode.Partial(BaselineProfileMode.Require),
            setupBlock = { launchToTodayAndSettle() },
        ) {
            openSettings()
            clickText("Dark")
            clickText("Light")
            backFromSettings()
        }
    }

    @Test
    fun materialTodayScrollFrames() {
        rule.measureRepeated(
            packageName = APP_PACKAGE,
            metrics = listOf(FrameTimingMetric()),
            iterations = 3,
            experimentalConfig = perfettoConfig,
            compilationMode = CompilationMode.Partial(BaselineProfileMode.Require),
            setupBlock = {
                launchToTodayAndSettle()
                scrollTodayToTop()
            },
        ) {
            repeat(4) { swipeUpDown() }
        }
    }

    @Test
    fun liquidTodayScrollFrames() {
        rule.measureRepeated(
            packageName = APP_PACKAGE,
            metrics = listOf(FrameTimingMetric()),
            iterations = 3,
            experimentalConfig = perfettoConfig,
            compilationMode = CompilationMode.Partial(BaselineProfileMode.Require),
            setupBlock = { enableLiquidStyle() },
        ) {
            repeat(4) { swipeUpDown() }
        }
    }
}
