package com.moatab.app.split

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class DividerDragTest {

    @Test
    fun `세로 화면은 가운데에서 위아래로 끈다`() {
        assertEquals(DividerDrag(540f, 1200f, 540f, 1680f), dividerDrag(1080, 2400, 0.7f))
    }

    @Test
    fun `가로 화면은 가운데에서 좌우로 끈다`() {
        assertEquals(DividerDrag(1200f, 540f, 720f, 540f), dividerDrag(2400, 1080, 0.3f))
    }

    @Test
    fun `분할이 끝나지 않게 가장자리까지는 끌지 않는다`() {
        assertEquals(600f, dividerDrag(1080, 2400, 0.1f).endY, 0.01f)
        assertEquals(1800f, dividerDrag(1080, 2400, 0.9f).endY, 0.01f)
    }

    @Test
    fun `반반이거나 비율이 없으면 끌지 않는다`() {
        assertFalse(needsDividerDrag(null))
        assertFalse(needsDividerDrag(0.5f))
        assertTrue(needsDividerDrag(0.52f))
    }
}
