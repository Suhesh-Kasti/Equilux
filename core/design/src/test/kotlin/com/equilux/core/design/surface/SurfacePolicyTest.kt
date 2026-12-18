package com.equilux.core.design.surface

import com.equilux.core.design.platform.DeviceCapabilities
import com.equilux.core.design.theme.EqSurfaceStyle
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class SurfacePolicyTest {
    @Test
    fun materialAlwaysStaysMaterialWithoutReason() {
        val result = resolveSurfaceStyle(
            requested = EqSurfaceStyle.MATERIAL,
            capabilities = DeviceCapabilities(batterySaver = true),
        )
        assertEquals(EqSurfaceStyle.MATERIAL, result.style)
        assertNull(result.reason)
    }

    @Test
    fun healthyDeviceKeepsRequestedStyle() {
        val liquid = resolveSurfaceStyle(EqSurfaceStyle.LIQUID, DeviceCapabilities())
        assertEquals(EqSurfaceStyle.LIQUID, liquid.style)
        assertNull(liquid.reason)
        val frosted = resolveSurfaceStyle(EqSurfaceStyle.FROSTED, DeviceCapabilities())
        assertEquals(EqSurfaceStyle.FROSTED, frosted.style)
        assertNull(frosted.reason)
    }

    @Test
    fun thermalDowngradesLiquidToFrostedAndReportsReason() {
        val result = resolveSurfaceStyle(
            requested = EqSurfaceStyle.LIQUID,
            capabilities = DeviceCapabilities(thermalModerateOrWorse = true),
        )
        assertEquals(EqSurfaceStyle.FROSTED, result.style)
        assertEquals(SurfaceDowngradeReason.THERMAL, result.reason)
    }

    @Test
    fun thermalDowngradesFrostedToMaterial() {
        val result = resolveSurfaceStyle(
            requested = EqSurfaceStyle.FROSTED,
            capabilities = DeviceCapabilities(thermalModerateOrWorse = true),
        )
        assertEquals(EqSurfaceStyle.MATERIAL, result.style)
        assertEquals(SurfaceDowngradeReason.THERMAL, result.reason)
    }

    @Test
    fun batterySaverAndLowRamGoStraightToMaterial() {
        val battery = resolveSurfaceStyle(
            requested = EqSurfaceStyle.LIQUID,
            capabilities = DeviceCapabilities(batterySaver = true),
        )
        assertEquals(EqSurfaceStyle.MATERIAL, battery.style)
        assertEquals(SurfaceDowngradeReason.BATTERY_SAVER, battery.reason)
        val lowRam = resolveSurfaceStyle(
            requested = EqSurfaceStyle.LIQUID,
            capabilities = DeviceCapabilities(lowRam = true),
        )
        assertEquals(EqSurfaceStyle.MATERIAL, lowRam.style)
        assertEquals(SurfaceDowngradeReason.LOW_RAM, lowRam.reason)
    }

    @Test
    fun failedBenchmarkDowngradesLiquidToFrosted() {
        val result = resolveSurfaceStyle(
            requested = EqSurfaceStyle.LIQUID,
            capabilities = DeviceCapabilities(benchmarkFailed = true),
        )
        assertEquals(EqSurfaceStyle.FROSTED, result.style)
        assertEquals(SurfaceDowngradeReason.BENCHMARK_FAILED, result.reason)
    }
}
