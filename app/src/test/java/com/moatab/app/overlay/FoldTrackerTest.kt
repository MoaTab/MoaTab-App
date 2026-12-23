package com.moatab.app.overlay

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class FoldTrackerTest {
    private fun tracker(vararg moves: Pair<Float, Long>) = FoldTracker().apply {
        moves.forEach { (over, at) -> move(over, at) }
    }

    @Test
    fun `기준을 넘겨 놓으면 접는다`() {
        assertTrue(tracker(0f to 100L, 200f to 600L).shouldFold(reach = 135f, fling = 2000f, atMs = 900L))
    }

    @Test
    fun `천천히 조금만 끌면 접지 않는다`() {
        assertFalse(tracker(0f to 100L, 60f to 600L).shouldFold(reach = 135f, fling = 2000f, atMs = 610L))
    }

    @Test
    fun `조금만 끌어도 빠르게 튕기면 접는다`() {
        assertTrue(tracker(0f to 100L, 40f to 110L, 80f to 120L).shouldFold(reach = 135f, fling = 2000f, atMs = 130L))
    }

    @Test
    fun `튕긴 뒤 멈춰 있다 놓으면 접지 않는다`() {
        assertFalse(tracker(0f to 100L, 40f to 110L, 80f to 120L).shouldFold(reach = 135f, fling = 2000f, atMs = 500L))
    }

    @Test
    fun `최소 크기 안에서는 빨라도 접지 않는다`() {
        assertFalse(tracker(0f to 100L, 0f to 110L).shouldFold(reach = 135f, fling = 2000f, atMs = 120L))
    }
}
