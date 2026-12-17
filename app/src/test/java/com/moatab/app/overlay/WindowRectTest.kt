package com.moatab.app.overlay

import org.junit.Assert.assertEquals
import org.junit.Test

class WindowRectTest {
    @Test
    fun ratios_becomePixels() {
        val rect = windowRect(0.1f, 0.5f, 0.8f, 0.4f, 1000, 2000)
        assertEquals(WindowRect(100, 1000, 800, 800), rect)
    }

    @Test
    fun rect_isClampedInsideScreen() {
        val rect = windowRect(0.9f, 0.9f, 0.5f, 0.5f, 1000, 2000)
        assertEquals(WindowRect(500, 1000, 500, 1000), rect)
    }

    @Test
    fun outOfRangeRatios_areClamped() {
        val rect = windowRect(-1f, 2f, 2f, -1f, 1000, 2000)
        assertEquals(1000, rect.width)
        assertEquals(1, rect.height)
        assertEquals(0, rect.x)
    }
}
