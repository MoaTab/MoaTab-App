package com.moatab.app.data

import com.moatab.app.data.local.OverlayDisplay
import com.moatab.app.data.local.TaskType
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class BackupTest {
    private fun web(url: String) = BackupWebView(url, OverlayDisplay.POPUP, 0f, 0f, 1f, 1f)

    @Test
    fun roundTrips() {
        val file = BackupFile(
            groups = listOf("영상"),
            tasks = listOf(BackupTask("유튜브", TaskType.WEBVIEW, group = "영상", webViews = listOf(web("https://youtube.com")))),
        )
        assertEquals(file, decodeBackup(encodeBackup(file)))
    }

    @Test
    fun dropsNonWebAddresses() {
        val file = BackupFile(
            tasks = listOf(
                BackupTask("섞임", TaskType.WEBVIEW, webViews = listOf(web("file:///etc/hosts"), web("https://a.com"))),
                BackupTask("나쁨", TaskType.WEBVIEW, webViews = listOf(web("javascript:alert(1)"))),
            ),
        )
        val read = decodeBackup(encodeBackup(file))!!
        assertEquals(listOf("섞임"), read.tasks.map { it.title })
        assertEquals(listOf("https://a.com"), read.tasks[0].webViews.map { it.url })
    }

    @Test
    fun rejectsOtherFiles() {
        assertNull(decodeBackup("hello"))
        assertNull(decodeBackup("""{"app":"Other"}"""))
    }
}
