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

    @Test
    fun premium_removesTheQuickLimit() {
        org.junit.Assert.assertFalse(canAddQuick(3, premium = false))
        org.junit.Assert.assertTrue(canAddQuick(3, premium = true))
        org.junit.Assert.assertTrue(com.moatab.app.ui.taskcreate.TaskDraft(premium = true).canAddWebView)
    }
}
