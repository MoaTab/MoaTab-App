package com.moatab.app.overlay

import org.junit.Assert.assertEquals
import org.junit.Test

class KeyboardFitTest {
    @Test
    fun `아래 창은 빈 자리의 일부만 차지한다`() {
        assertEquals(612 to 780, keyboardFit(top = 1100, height = 1165, keyboardTop = 1392, areaTop = 92))
    }

    @Test
    fun `위쪽이 넉넉한 창은 위를 두고 아래만 줄인다`() {
        assertEquals(300 to 1092, keyboardFit(top = 300, height = 1500, keyboardTop = 1392, areaTop = 92))
    }

    @Test
    fun `원래 작은 창은 크기를 두고 올리기만 한다`() {
        assertEquals(992 to 400, keyboardFit(top = 1500, height = 400, keyboardTop = 1392, areaTop = 92))
    }
}
