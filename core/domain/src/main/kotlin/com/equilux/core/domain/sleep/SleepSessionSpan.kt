package com.equilux.core.domain.sleep

import java.time.Duration
import java.time.LocalDateTime
import java.time.LocalTime
import kotlin.math.floor
import kotlin.math.max

data class SleepSessionSpan(
    val start: LocalDateTime,
    val end: LocalDateTime,
) {
    val durationMinutes: Long
        get() = Duration.between(start, end).toMinutes()
}

fun sleepDurationScore(
    totalHours: Double,
    goalHours: Double,
): Double {
    require(goalHours > 0.0) { "goalHours must be positive" }
    val total = totalHours.coerceAtLeast(0.0)
    return if (total <= goalHours) {
        50.0 * total / goalHours
    } else {
        val beyondGoalGrace = total - (goalHours + 1.5)
        if (beyondGoalGrace <= 0.0) 50.0 else max(35.0, 50.0 - 5.0 * beyondGoalGrace)
    }
}

fun sleepConsistencyScore(
    bedtimeStdDevMinutes: Double?,
    nightsWithBedtimes: Int,
): Double {
    if (nightsWithBedtimes < 4 || bedtimeStdDevMinutes == null) return 20.0
    val sd = bedtimeStdDevMinutes.coerceAtLeast(0.0)
    return when {
        sd <= 30.0 -> 30.0
        sd >= 120.0 -> 0.0
        else -> 30.0 * (120.0 - sd) / 90.0
    }
}

fun sleepContinuityScore(
    stagesKnown: Boolean,
    awakeShare: Double,
): Double {
    if (!stagesKnown) return 14.0
    val share = awakeShare.coerceIn(0.0, 1.0)
    return when {
        share <= 0.05 -> 20.0
        share >= 0.25 -> 0.0
        else -> 20.0 * (0.25 - share) / 0.20
    }
}

fun sleepScore(
    totalHours: Double,
    goalHours: Double,
    bedtimeStdDevMinutes: Double?,
    nightsWithBedtimes: Int,
    stagesKnown: Boolean,
    awakeShare: Double,
): Int {
    val raw = sleepDurationScore(totalHours, goalHours) +
        sleepConsistencyScore(bedtimeStdDevMinutes, nightsWithBedtimes) +
        sleepContinuityScore(stagesKnown, awakeShare)
    return floor(raw + 0.5).toInt().coerceIn(0, 100)
}

fun isNap(
    start: LocalTime,
    durationMinutes: Long,
): Boolean {
    if (durationMinutes <= 0L || durationMinutes >= 90L) return false
    val afterStart = !start.isBefore(LocalTime.of(9, 0))
    val beforeEnd = !start.isAfter(LocalTime.of(20, 0))
    return afterStart && beforeEnd
}

fun mergeNightSessions(
    sessions: List<SleepSessionSpan>,
    maxGapMinutes: Long = 30L,
): List<SleepSessionSpan> {
    if (sessions.isEmpty()) return emptyList()
    val sorted = sessions.sortedBy { it.start }
    val merged = mutableListOf<SleepSessionSpan>()
    var current = sorted.first()
    for (next in sorted.drop(1)) {
        val gapMinutes = Duration.between(current.end, next.start).toMinutes()
        if (gapMinutes < maxGapMinutes) {
            current = SleepSessionSpan(current.start, maxOf(current.end, next.end))
        } else {
            merged.add(current)
            current = next
        }
    }
    merged.add(current)
    return merged
}
