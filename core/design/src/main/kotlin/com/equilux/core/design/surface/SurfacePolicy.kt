package com.equilux.core.design.surface

import androidx.compose.runtime.Immutable
import com.equilux.core.design.platform.DeviceCapabilities
import com.equilux.core.design.theme.EqSurfaceStyle

enum class SurfaceDowngradeReason { BATTERY_SAVER, THERMAL, LOW_RAM, BENCHMARK_FAILED }

@Immutable
data class SurfaceDecision(
    val style: EqSurfaceStyle,
    val reason: SurfaceDowngradeReason?,
)

fun resolveSurfaceStyle(
    requested: EqSurfaceStyle,
    capabilities: DeviceCapabilities,
): SurfaceDecision {
    val strict = capabilities.batterySaver || capabilities.lowRam
    val reason = when {
        capabilities.batterySaver -> SurfaceDowngradeReason.BATTERY_SAVER
        capabilities.lowRam -> SurfaceDowngradeReason.LOW_RAM
        capabilities.thermalModerateOrWorse -> SurfaceDowngradeReason.THERMAL
        capabilities.benchmarkFailed -> SurfaceDowngradeReason.BENCHMARK_FAILED
        else -> null
    }
    val style = when {
        requested == EqSurfaceStyle.MATERIAL || reason == null -> requested
        strict -> EqSurfaceStyle.MATERIAL
        requested == EqSurfaceStyle.LIQUID -> EqSurfaceStyle.FROSTED
        else -> EqSurfaceStyle.MATERIAL
    }
    return SurfaceDecision(style, if (style == requested) null else reason)
}
