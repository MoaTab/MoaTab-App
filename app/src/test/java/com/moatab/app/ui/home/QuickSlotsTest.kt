package com.moatab.app.ui.home

import org.junit.Assert.assertEquals
import org.junit.Test

class QuickSlotsTest {

    @Test
    fun nextQuickSlot_startsAtZero() {
        assertEquals(0, nextQuickSlot(emptyList()))
    }

    @Test
    fun nextQuickSlot_followsHighestUsed() {
        assertEquals(3, nextQuickSlot(listOf(0, 1, 2)))
        assertEquals(5, nextQuickSlot(listOf(4, 1)))
    }
}
