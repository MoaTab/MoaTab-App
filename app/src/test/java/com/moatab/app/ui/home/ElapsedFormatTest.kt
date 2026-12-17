package com.moatab.app.ui.home

import org.junit.Assert.assertEquals
import org.junit.Test

class ElapsedFormatTest {
    @Test
    fun underAnHour_showsMinutesAndSeconds() {
        assertEquals("0:00", formatElapsed(0))
        assertEquals("0:59", formatElapsed(59_999))
        assertEquals("1:05", formatElapsed(65_000))
        assertEquals("59:59", formatElapsed(3_599_000))
    }

    @Test
    fun anHourOrMore_showsHours() {
        assertEquals("1:00:00", formatElapsed(3_600_000))
        assertEquals("2:03:04", formatElapsed(7_384_000))
    }

    @Test
    fun negative_isZero() {
        assertEquals("0:00", formatElapsed(-5_000))
    }
}
