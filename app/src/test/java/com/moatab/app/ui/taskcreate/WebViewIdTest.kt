package com.moatab.app.ui.taskcreate

import com.moatab.app.data.local.OverlayDisplay
import com.moatab.app.data.local.TaskEntity
import com.moatab.app.data.local.TaskType
import com.moatab.app.data.local.TaskWebViewEntity
import com.moatab.app.data.local.TaskWithWebViews
import org.junit.Assert.assertEquals
import org.junit.Test

class WebViewIdTest {
    private fun web(id: Long, position: Int) = TaskWebViewEntity(
        id = id,
        taskId = 1,
        url = "https://a$id.com",
        display = OverlayDisplay.POPUP,
        x = 0f,
        y = 0f,
        width = 0.5f,
        height = 0.5f,
        position = position,
    )

    @Test
    fun editingKeepsWebViewIds() {
        val saved = TaskWithWebViews(
            TaskEntity(id = 1, title = "t", type = TaskType.WEBVIEW, createdAt = 0),
            listOf(web(7, 0), web(9, 1)),
        )
        val draft = saved.toDraft()
        val edited = draft.copy(webViews = draft.webViews + WebViewDraft(url = "new.com"))

        assertEquals(listOf(7L, 9L, 0L), edited.toEntities(now = 0).second.map { it.id })
    }
}
