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

class TaskSectionsTest {
    private fun task(id: Long, groupId: Long?) = com.moatab.app.data.local.TaskWithWebViews(
        task = com.moatab.app.data.local.TaskEntity(id = id, title = "t$id", type = TaskType.WEBVIEW, groupId = groupId, createdAt = id),
        webViews = emptyList(),
    )

    private fun group(id: Long, position: Int) =
        com.moatab.app.data.local.TaskGroupEntity(id = id, name = "g$id", position = position)

    @Test
    fun buildSections_keepsGroupOrderAndPutsUncategorizedLast() {
        val sections = buildSections(listOf(group(1, 0), group(2, 1)), listOf(task(1, 2), task(2, 1), task(3, null)))
        assertEquals(listOf(1L, 2L, null), sections.map { it.group?.id })
        assertEquals(listOf(2L), sections[0].tasks.map { it.task.id })
        assertEquals(listOf(3L), sections[2].tasks.map { it.task.id })
    }

    @Test
    fun buildSections_danglingGroupFallsBackToUncategorized() {
        val sections = buildSections(emptyList(), listOf(task(1, 99)))
        assertEquals(1, sections.size)
        assertEquals(listOf(1L), sections[0].tasks.map { it.task.id })
    }
}
