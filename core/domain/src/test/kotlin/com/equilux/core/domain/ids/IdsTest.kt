package com.equilux.core.domain.ids

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class IdsTest {
    @Test
    fun newIdIsFifteenLowercaseBase36Characters() {
        val ids = List(200) { Ids.newId() }
        assertTrue(ids.all { it.length == 15 && it.all { ch -> ch in 'a'..'z' || ch in '0'..'9' } })
        assertEquals(200, ids.toSet().size)
    }
}
