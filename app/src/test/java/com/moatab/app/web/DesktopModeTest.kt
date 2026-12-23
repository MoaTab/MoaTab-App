package com.moatab.app.web

import org.junit.Assert.assertEquals
import org.junit.Test

class DesktopModeTest {
    @Test
    fun desktopUserAgent_dropsMobileMarks_keepsChromeVersion() {
        val mobile = "Mozilla/5.0 (Linux; Android 13; SM-N981N; wv) AppleWebKit/537.36 " +
            "(KHTML, like Gecko) Version/4.0 Chrome/131.0.6778.135 Mobile Safari/537.36"
        assertEquals(
            "Mozilla/5.0 (X11; Linux x86_64) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/131.0.6778.135 Safari/537.36",
            desktopUserAgent(mobile),
        )
    }
}
