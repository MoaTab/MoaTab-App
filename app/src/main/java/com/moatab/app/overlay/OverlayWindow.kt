package com.moatab.app.overlay

import androidx.compose.ui.platform.createLifecycleAwareWindowRecomposer
import androidx.compose.ui.InternalComposeUiApi
import androidx.compose.ui.platform.ViewCompositionStrategy
import android.widget.FrameLayout
import android.view.HapticFeedbackConstants
import android.content.Context
import android.annotation.SuppressLint
import android.view.MotionEvent
import android.view.View
import android.view.WindowManager
import androidx.compose.runtime.Composable
import androidx.compose.ui.platform.ComposeView

/** 다른 앱 위에 떠 있는 Compose 창 하나. 지울 때는 [remove]. */
internal class OverlayWindow(
    private val windowManager: WindowManager,
    private val view: View,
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

    /** 이 창을 만지고 손을 뗄 때마다 부른다. */
    var onTouched: (() -> Unit)? = null

    /** 같은 종류의 다른 창들보다 위로 올린다. 창을 다시 붙이지만 안의 화면(웹 페이지)은 그대로다. */
    fun raise() {
        try {
            windowManager.removeViewImmediate(view)
            windowManager.addView(view, params)
        } catch (_: IllegalArgumentException) {
            // 이미 지워진 창이다.
        }
    }

    /** 짧은 진동 한 번. */
    fun tick() {
        view.performHapticFeedback(HapticFeedbackConstants.LONG_PRESS)
    }

    /** 지금 그려진 창 너비(px). */
    val width: Int get() = view.width

    /** 지금 그려진 창 높이(px). */
    val height: Int get() = view.height

    /** 붙는 가장자리(gravity)와 거기서 떨어진 거리를 바꾼다. */
    fun place(gravity: Int, x: Int, y: Int) {
        params.gravity = gravity
        params.x = x
        params.y = y
        apply()
    }

    /** 창이 스스로 보이려 하는지. [setAllHidden] 으로 잠시 감춘 것은 여기에 남기지 않는다. */
    private var shown = true

    /** 창을 감추거나 다시 보인다. 감춘 창은 터치도 받지 않는다. 웹뷰는 지우지 않고 그대로 둔다. */
    fun setVisible(visible: Boolean) {
        shown = visible
        applyVisibility()
    }

    private fun applyVisibility() {
        val visible = shown && !allHidden
        view.visibility = if (visible) android.view.View.VISIBLE else android.view.View.GONE
        params.flags = if (visible) {
            params.flags and WindowManager.LayoutParams.FLAG_NOT_TOUCHABLE.inv()
        } else {
            params.flags or WindowManager.LayoutParams.FLAG_NOT_TOUCHABLE
        }
        apply()
    }

    private fun apply() {
        try {
            windowManager.updateViewLayout(view, params)
        } catch (_: IllegalArgumentException) {
            // 이미 지워진 창이다.
        }
    }

    fun remove() {
        live -= this
        try {
            windowManager.removeViewImmediate(view)
        } catch (_: IllegalArgumentException) {
            // 이미 지워진 창이다.
        }
        owner.destroy()
    }

    /** 창은 모두 메인 스레드에서만 만들고 바꾼다. */
    companion object {
        private val live = mutableSetOf<OverlayWindow>()
        private var allHidden = false

        /** 앱의 전면 광고를 가리지 않게 모든 창을 잠시 감춘다. 되돌리면 저마다의 상태로 돌아온다. */
        fun setAllHidden(hidden: Boolean) {
            allHidden = hidden
            live.forEach { it.applyVisibility() }
        }

        fun track(window: OverlayWindow) {
            live += window
            if (allHidden) window.applyVisibility()
        }
    }
}

/**
 * [params] 모양으로 오버레이 창을 만들고 [body] 를 그린다. 오버레이 권한이 있어야 한다.
 * [onVerticalDrag] 는 창을 위아래로 끈 거리. 끄는 동안 창도 움직이므로 화면 좌표로 잰다.
 * [windowDrag] 를 주면 안의 버튼을 누를 수 있으면서 창을 끌 수도 있다.
 */
@SuppressLint("ClickableViewAccessibility")
@OptIn(InternalComposeUiApi::class)
internal fun Context.addOverlayWindow(
    params: WindowManager.LayoutParams,
    onVerticalDrag: ((dy: Int) -> Unit)? = null,
    windowDrag: WindowDragListener? = null,
    body: @Composable () -> Unit,
): OverlayWindow {
    val windowManager = getSystemService(WindowManager::class.java)
    val owner = OverlayViewOwner()
    val content = ComposeView(this).apply {
        // 순서를 바꾸느라 잠시 떼어도 화면(웹 페이지)을 버리지 않는다. 아래의 재구성기와 함께여야 한다.
        setViewCompositionStrategy(ViewCompositionStrategy.DisposeOnViewTreeLifecycleDestroyed)
        setContent(body)
        if (onVerticalDrag != null) setOnTouchListener(VerticalDragListener(onVerticalDrag))
    }
    val inner = if (windowDrag != null) DraggableFrame(this, windowDrag).apply { addView(content) } else content
    var window: OverlayWindow? = null
    val view = TouchReportFrame(this) { window?.onTouched?.invoke() }.apply { addView(inner) }
    // 창의 맨 위 뷰에 달아야 Compose가 소유자를 찾는다.
    owner.attachTo(view)
    // 기본 재구성기는 창이 떨어지면 멈춰 화면을 새로 만든다(웹 페이지를 다시 읽는다). 창을 지울 때까지 사는 것을 쓴다.
    content.setParentCompositionContext(view.createLifecycleAwareWindowRecomposer(lifecycle = owner.lifecycle))
    owner.resume()
    windowManager.addView(view, params)
    return OverlayWindow(windowManager, view, owner, params).also {
        window = it
        OverlayWindow.track(it)
    }
}

/** 창 안에서 손을 뗀 것을 알려 준다. 터치는 그대로 안으로 보낸다. */
@SuppressLint("ViewConstructor")
private class TouchReportFrame(context: Context, private val onRelease: () -> Unit) : FrameLayout(context) {
    override fun dispatchTouchEvent(event: MotionEvent): Boolean {
        val handled = super.dispatchTouchEvent(event)
        // 누르는 중에 창을 옮겨 붙이면 그 터치가 끊기므로 손을 뗀 다음에 알린다.
        if (event.actionMasked == MotionEvent.ACTION_UP || event.actionMasked == MotionEvent.ACTION_CANCEL) post { onRelease() }
        return handled
    }
}

/** 손가락의 화면 좌표로 위아래 이동량을 알려 준다. */
private class VerticalDragListener(private val onDrag: (dy: Int) -> Unit) : View.OnTouchListener {
    private var lastY = 0f

    @SuppressLint("ClickableViewAccessibility")
    override fun onTouch(view: View, event: MotionEvent): Boolean {
        when (event.actionMasked) {
            MotionEvent.ACTION_DOWN -> lastY = event.rawY
            MotionEvent.ACTION_MOVE -> {
                val dy = (event.rawY - lastY).toInt()
                if (dy != 0) {
                    lastY += dy
                    onDrag(dy)
                }
            }
        }
        return true
    }
}
