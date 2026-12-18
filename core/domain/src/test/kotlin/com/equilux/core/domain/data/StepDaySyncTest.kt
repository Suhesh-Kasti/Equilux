package com.equilux.core.domain.data

import com.equilux.core.domain.sync.StepDaySync
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class StepDaySyncTest {
    @Test
    fun idIsFifteenLowercaseAlphanumericCharsAndRoundTrips() {
        val id = StepDaySync.idFor("2026-12-17")
        assertEquals("20261217equilux", id)
        assertEquals(15, id.length)
        assertEquals("2026-12-17", StepDaySync.localDateFromId(id))
    }

    @Test
    fun invalidIdsAreIgnored() {
        assertNull(StepDaySync.localDateFromId("short"))
        assertNull(StepDaySync.localDateFromId("abcdefghiequilux"))
        assertNull(StepDaySync.localDateFromId("20261217otherss"))
    }
}
