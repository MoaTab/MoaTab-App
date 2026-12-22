package com.moatab.app.overlay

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

    /** 뒤 화면을 [amount](0..1) 만큼 어둡게 한다(스크림). 0이면 끈다. */
    fun setDim(amount: Float) {
        if (amount > 0f) {
            params.flags = params.flags or WindowManager.LayoutParams.FLAG_DIM_BEHIND
            params.dimAmount = amount
        } else {
            params.flags = params.flags and WindowManager.LayoutParams.FLAG_DIM_BEHIND.inv()
            params.dimAmount = 0f
        }
        apply()
    }

    /** 창을 감추거나 다시 보인다. 감춘 창은 터치도 받지 않는다. 웹뷰는 지우지 않고 그대로 둔다. */
    fun setVisible(visible: Boolean) {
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
        try {
            windowManager.removeViewImmediate(view)
        } catch (_: IllegalArgumentException) {
            // 이미 지워진 창이다.
        }
        owner.destroy()
    }
}

/**
 * [params] 모양으로 오버레이 창을 만들고 [body] 를 그린다. 오버레이 권한이 있어야 한다.
 * [onOutsideTouch] 는 바깥 터치까지 받는 창(FLAG_NOT_TOUCH_MODAL 없음)에서 창 밖을 눌렀을 때 불린다.
 * 위에 겹친 다른 오버레이 창(드로어 손잡이 등)을 누른 것은 바깥 터치로 치지 않는다.
 * [onVerticalDrag] 는 창을 위아래로 끈 거리. 끄는 동안 창도 움직이므로 화면 좌표로 잰다.
 * [windowDrag] 를 주면 안의 버튼을 누를 수 있으면서 창을 끌 수도 있다.
 */
@SuppressLint("ClickableViewAccessibility")
internal fun Context.addOverlayWindow(
    params: WindowManager.LayoutParams,
    onOutsideTouch: (() -> Unit)? = null,
    onVerticalDrag: ((dy: Int) -> Unit)? = null,
    windowDrag: WindowDragListener? = null,
    body: @Composable () -> Unit,
): OverlayWindow {
    val windowManager = getSystemService(WindowManager::class.java)
    val owner = OverlayViewOwner()
    val content = ComposeView(this).apply {
        setContent(body)
        if (onVerticalDrag != null) setOnTouchListener(VerticalDragListener(onVerticalDrag))
        if (onOutsideTouch != null) {
            setOnTouchListener { v, event ->
                val inside = event.x >= 0 && event.y >= 0 && event.x < v.width && event.y < v.height
                if (event.action == MotionEvent.ACTION_DOWN && !inside) onOutsideTouch()
                false
            }
        }
    }
    val view = if (windowDrag != null) DraggableFrame(this, windowDrag).apply { addView(content) } else content
    // 창의 맨 위 뷰에 달아야 Compose가 소유자를 찾는다.
    owner.attachTo(view)
    owner.resume()
    windowManager.addView(view, params)
    return OverlayWindow(windowManager, view, owner, params)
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
