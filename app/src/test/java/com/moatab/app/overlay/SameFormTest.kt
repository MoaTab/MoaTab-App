package com.moatab.app.overlay

import com.moatab.app.data.local.OverlayDisplay.DRAWER
import com.moatab.app.data.local.OverlayDisplay.POPUP
import org.junit.Assert.assertEquals
import org.junit.Test

class SameFormTest {
    @Test
    fun windowsReplacedBy_closesOnlyTheSameForm() {
        val open = mapOf(1L to mapOf(10L to DRAWER, 11L to POPUP), 2L to mapOf(20L to POPUP))
        assertEquals(listOf(1L to 10L), windowsReplacedBy(open, setOf(DRAWER)))
        assertEquals(listOf(1L to 11L, 2L to 20L), windowsReplacedBy(open, setOf(POPUP)))
    }
}
