package com.equilux.core.domain.data

data class StepSensorBaseline(
    val bootId: String,
    val baseline: Long,
    val lastValue: Long,
) {
    fun stepsSinceBoot(): Long = (lastValue - baseline).coerceAtLeast(0L)
}

object StepSensorCalculator {
    fun next(
        previous: StepSensorBaseline?,
        bootId: String,
        rawValue: Long,
    ): StepSensorBaseline {
        val needsRebase = previous == null || previous.bootId != bootId || rawValue < previous.lastValue
        return if (needsRebase) {
            StepSensorBaseline(bootId = bootId, baseline = rawValue, lastValue = rawValue)
        } else {
            previous.copy(lastValue = rawValue)
        }
    }
}
