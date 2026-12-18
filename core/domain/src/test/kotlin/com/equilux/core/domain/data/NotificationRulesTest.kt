package com.equilux.core.domain.data

import com.equilux.core.domain.wellness.NotificationRules
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalTime

class NotificationRulesTest {
    @Test
    fun quietHoursAndDailyBudgetBlockNotifications() {
        assertFalse(NotificationRules.canPostToday(LocalTime.of(23, 0), 0, true, true))
        assertFalse(NotificationRules.canPostToday(LocalTime.of(6, 30), 0, true, true))
        assertFalse(NotificationRules.canPostToday(LocalTime.of(10, 0), 3, true, true))
        assertTrue(NotificationRules.canPostToday(LocalTime.of(10, 0), 0, true, false))
        assertFalse(NotificationRules.canPostToday(LocalTime.of(10, 0), 0, false, false))
    }

    @Test
    fun livePillSlotsMapByHour() {
        assertEquals("morning", NotificationRules.livePillSlot(8))
        assertEquals("afternoon", NotificationRules.livePillSlot(13))
        assertEquals("evening", NotificationRules.livePillSlot(19))
        assertEquals("night", NotificationRules.livePillSlot(2))
    }
}
