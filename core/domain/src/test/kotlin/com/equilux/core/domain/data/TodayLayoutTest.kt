package com.equilux.core.domain.data

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class TodayLayoutTest {
    @Test
    fun defaultLayoutShowsAllCardsInOrder() {
        val layout = TodayLayout()
        assertEquals(TodayCards.defaultOrder, layout.visibleOrder())
        assertTrue(layout.hidden.isEmpty())
    }

    @Test
    fun moveReordersCardAndIgnoresOutOfBounds() {
        val layout = TodayLayout()
        val moved = layout.move(TodayCards.PLAN, -1)
        assertEquals(
            listOf(TodayCards.STEPS, TodayCards.STATS, TodayCards.PLAN, TodayCards.WEEK, TodayCards.INSIGHT),
            moved.order,
        )
        assertEquals(moved, moved.move(TodayCards.STEPS, -1))
        assertEquals(moved, moved.move(TodayCards.INSIGHT, 1))
    }

    @Test
    fun unknownCardCannotBeHiddenAndLastVisibleIsProtected() {
        val layout = TodayLayout()
        assertEquals(layout, layout.toggleHidden("unknown"))
        val hidden = layout.copy(hidden = setOf(TodayCards.STEPS, TodayCards.STATS, TodayCards.WEEK, TodayCards.PLAN))
        assertEquals(listOf(TodayCards.INSIGHT), hidden.visibleOrder())
        val stillVisible = hidden.toggleHidden(TodayCards.INSIGHT)
        assertEquals(listOf(TodayCards.INSIGHT), stillVisible.visibleOrder())
        val restored = hidden.toggleHidden(TodayCards.STEPS)
        assertFalse(TodayCards.STEPS in restored.hidden)
    }

    @Test
    fun sanitizeRepairsMissingAndDuplicateCardIds() {
        val layout = TodayLayout.sanitize(
            order = listOf(TodayCards.PLAN, "bogus", TodayCards.PLAN),
            hidden = setOf(TodayCards.WEEK, "bogus"),
        )
        assertEquals(
            listOf(TodayCards.PLAN, TodayCards.STEPS, TodayCards.STATS, TodayCards.WEEK, TodayCards.INSIGHT),
            layout.order,
        )
        assertEquals(setOf(TodayCards.WEEK), layout.hidden)
    }
}
