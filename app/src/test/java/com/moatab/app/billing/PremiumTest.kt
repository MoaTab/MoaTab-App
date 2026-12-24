package com.moatab.app.billing

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class PremiumTest {
    @Test
    fun freeUsers_canKeepUpToFiveTasks() {
        assertTrue(canAddTask(4, premium = false))
        assertFalse(canAddTask(5, premium = false))
        assertFalse(canAddTask(7, premium = false))
        assertTrue(canAddTask(7, premium = true))
    }
}
