package com.moatab.app.ui.taskcreate

import org.junit.Assert.assertEquals
import org.junit.Assert.assertSame
import org.junit.Test

class WindowOrderTest {
    private val views = listOf(WebViewDraft("a.com"), WebViewDraft("b.com"), WebViewDraft("c.com"))

    @Test
    fun `앞뒤를 정한 적이 없으면 마지막 창이 앞이다`() {
        assertEquals(2, views.frontIndex())
        assertSame(views, views.broughtToFront(2))
    }

    @Test
    fun `고른 창이 앞으로 오고 다시 고른 창이 그 앞으로 온다`() {
        val first = views.broughtToFront(0)
        assertEquals(0, first.frontIndex())
        assertEquals(1, first.broughtToFront(1).frontIndex())
    }
}
