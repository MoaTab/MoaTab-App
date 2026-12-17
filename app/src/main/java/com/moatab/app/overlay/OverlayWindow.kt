package com.moatab.app.overlay

import android.content.Context
import android.view.WindowManager
import androidx.compose.runtime.Composable
import androidx.compose.ui.platform.ComposeView

/** 다른 앱 위에 떠 있는 Compose 창 하나. 지울 때는 [remove]. */
internal class OverlayWindow(
    private val windowManager: WindowManager,
    private val view: ComposeView,
    private val owner: OverlayViewOwner,
    private val params: WindowManager.LayoutParams,
) {
    /** 위치·크기를 바꾼다. */
    fun update(rect: WindowRect) {
        params.x = rect.x
        params.y = rect.y
        params.width = rect.width
        params.height = rect.height
        try {
            windowManager.updateViewLayout(view, params)
        } catch (_: IllegalArgumentException) {
            // 이미 지워진 창이다.
        }
    }

    /** 붙는 가장자리(gravity)를 바꾼다. */
    fun setGravity(gravity: Int) {
        params.gravity = gravity
        try {
            windowManager.updateViewLayout(view, params)
        } catch (_: IllegalArgumentException) {
            // 이미 지워진 창이다.
        }
    }

    fun remove() {
        try {
            windowManager.removeViewImmediate(view)
        } catch (_: IllegalArgumentException) {
            // 이미 지워진 창이다.
        }
        owner.destroy()
    }
}

/** [params] 모양으로 오버레이 창을 만들고 [content] 를 그린다. 오버레이 권한이 있어야 한다. */
internal fun Context.addOverlayWindow(
    params: WindowManager.LayoutParams,
    content: @Composable () -> Unit,
): OverlayWindow {
    val windowManager = getSystemService(WindowManager::class.java)
    val owner = OverlayViewOwner()
    val view = ComposeView(this).apply {
        owner.attachTo(this)
        setContent(content)
    }
    owner.resume()
    windowManager.addView(view, params)
    return OverlayWindow(windowManager, view, owner, params)
}
