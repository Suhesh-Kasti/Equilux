package com.equilux.core.domain.cycle

import java.time.LocalDate
import java.time.temporal.ChronoUnit

enum class CyclePhase(
    val label: String,
) {
    MENSTRUAL("Menstrual"),
    FOLLICULAR("Follicular"),
    OVULATION("Ovulation"),
    LUTEAL("Luteal"),
}

data class CyclePrediction(
    val cycleDay: Int,
    val phase: CyclePhase,
    val nextPeriodDate: LocalDate,
    val daysUntilNextPeriod: Long,
    val fertileStart: LocalDate,
    val fertileEnd: LocalDate,
)

object CycleCalculator {
    fun predict(
        lastPeriodStart: LocalDate,
        cycleLength: Int,
        periodLength: Int,
        today: LocalDate,
    ): CyclePrediction? {
        if (!isValid(lastPeriodStart, cycleLength, periodLength, today)) return null
        val daysSince = ChronoUnit.DAYS.between(lastPeriodStart, today)
        val cyclesCompleted = daysSince / cycleLength
        val cycleDay = (daysSince % cycleLength).toInt() + 1
        val nextPeriod = lastPeriodStart.plusDays((cyclesCompleted + 1) * cycleLength)
        val ovulation = nextPeriod.minusDays(OVULATION_OFFSET_DAYS)
        val fertileStart = ovulation.minusDays(2)
        val fertileEnd = ovulation.plusDays(1)
        val phase = when {
            cycleDay <= periodLength -> CyclePhase.MENSTRUAL
            today.isBefore(fertileStart) -> CyclePhase.FOLLICULAR
            !today.isAfter(fertileEnd) -> CyclePhase.OVULATION
            else -> CyclePhase.LUTEAL
        }
        return CyclePrediction(
            cycleDay = cycleDay,
            phase = phase,
            nextPeriodDate = nextPeriod,
            daysUntilNextPeriod = ChronoUnit.DAYS.between(today, nextPeriod),
            fertileStart = fertileStart,
            fertileEnd = fertileEnd,
        )
    }

    private fun isValid(
        lastPeriodStart: LocalDate,
        cycleLength: Int,
        periodLength: Int,
        today: LocalDate,
    ): Boolean =
        cycleLength in 20..45 && periodLength in 1..10 &&
            periodLength < cycleLength && lastPeriodStart <= today

    private const val OVULATION_OFFSET_DAYS = 14L
}
