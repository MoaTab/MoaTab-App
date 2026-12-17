package com.moatab.app.ui.tasks

import com.moatab.app.data.local.TaskType
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class TaskListLogicTest {

    @Test
    fun displayUrl_stripsSchemeWwwAndTrailingSlash() {
        assertEquals("m.youtube.com/shorts", displayUrl("https://m.youtube.com/shorts/"))
        assertEquals("example.com", displayUrl("http://www.example.com/"))
        assertEquals("example.com/a?b=1", displayUrl("  https://example.com/a?b=1 "))
    }

    @Test
    fun filter_all_matchesEveryType() {
        assertTrue(TaskFilter.ALL.matches(TaskType.WEBVIEW))
        assertTrue(TaskFilter.ALL.matches(TaskType.SPLIT))
    }

    @Test
    fun filter_specific_matchesOnlyItsType() {
        assertTrue(TaskFilter.WEBVIEW.matches(TaskType.WEBVIEW))
        assertFalse(TaskFilter.WEBVIEW.matches(TaskType.SPLIT))
        assertTrue(TaskFilter.SPLIT.matches(TaskType.SPLIT))
        assertFalse(TaskFilter.SPLIT.matches(TaskType.WEBVIEW))
    }
}
