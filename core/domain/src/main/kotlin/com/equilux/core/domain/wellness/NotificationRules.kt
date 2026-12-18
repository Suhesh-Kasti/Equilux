package com.equilux.core.domain.wellness

import java.time.LocalTime

object NotificationRules {
    const val DAILY_BUDGET = 3
    private val quietStart = LocalTime.of(22, 0)
    private val quietEnd = LocalTime.of(7, 0)

    fun isQuietHour(time: LocalTime): Boolean = !time.isBefore(quietStart) || time.isBefore(quietEnd)

    fun canPostToday(
        time: LocalTime,
        sentToday: Int,
        hasSteps: Boolean,
        hasWaterBelowGoal: Boolean,
    ): Boolean = !isQuietHour(time) && sentToday < DAILY_BUDGET && (hasSteps || hasWaterBelowGoal)

    fun livePillSlot(hour: Int): String =
        when (hour) {
            in 5..11 -> "morning"
            in 12..16 -> "afternoon"
            in 17..21 -> "evening"
            else -> "night"
        }
}
