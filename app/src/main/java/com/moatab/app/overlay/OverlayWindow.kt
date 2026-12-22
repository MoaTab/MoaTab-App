package com.moatab.app.overlay

import android.content.Context
import android.annotation.SuppressLint
import android.graphics.Outline
import android.view.MotionEvent
import android.view.View
import android.view.ViewOutlineProvider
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
        view.invalidateOutline()
        try {
            windowManager.updateViewLayout(view, params)
        } catch (_: IllegalArgumentException) {
            // 이미 지워진 창이다.
        }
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
 * [params] 모양으로 오버레이 창을 만들고 [content] 를 그린다. 오버레이 권한이 있어야 한다.
 * [onOutsideTouch] 는 바깥 터치까지 받는 창(FLAG_NOT_TOUCH_MODAL 없음)에서 창 밖을 눌렀을 때 불린다.
 * 위에 겹친 다른 오버레이 창(드로어 손잡이 등)을 누른 것은 바깥 터치로 치지 않는다.
 * [shadow] 로 창 모양을 정하면 그 둘레에 그림자가 진다. 그림자 자리는 시스템이 창 바깥에 잡아 터치를 가리지 않는다.
 * [onVerticalDrag] 는 창을 위아래로 끈 거리. 끄는 동안 창도 움직이므로 화면 좌표로 잰다.
 */
@SuppressLint("ClickableViewAccessibility")
internal fun Context.addOverlayWindow(
    params: WindowManager.LayoutParams,
    onOutsideTouch: (() -> Unit)? = null,
    shadow: ((view: View, outline: Outline) -> Unit)? = null,
    onVerticalDrag: ((dy: Int) -> Unit)? = null,
    content: @Composable () -> Unit,
): OverlayWindow {
    val windowManager = getSystemService(WindowManager::class.java)
    val owner = OverlayViewOwner()
    val view = ComposeView(this).apply {
        owner.attachTo(this)
        setContent(content)
        if (shadow != null) {
            // 창을 붙이기 전에 정해야 시스템이 그림자 자리(surface inset)를 잡는다.
            elevation = SHADOW_ELEVATION_DP * resources.displayMetrics.density
            outlineProvider = object : ViewOutlineProvider() {
                override fun getOutline(view: View, outline: Outline) {
                    shadow(view, outline)
                    // 1 이면 시스템이 창을 불투명하다고 보고 안쪽 그림자를 일부만 그려 유리에 얼룩이 비친다.
                    outline.alpha = 0.99f
                }
            }
        }
        if (onVerticalDrag != null) setOnTouchListener(VerticalDragListener(onVerticalDrag))
        if (onOutsideTouch != null) {
            setOnTouchListener { v, event ->
                val inside = event.x >= 0 && event.y >= 0 && event.x < v.width && event.y < v.height
                if (event.action == MotionEvent.ACTION_DOWN && !inside) onOutsideTouch()
                false
            }
        }
    }
    owner.resume()
    windowManager.addView(view, params)
    return OverlayWindow(windowManager, view, owner, params)
}

private const val SHADOW_ELEVATION_DP = 12f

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
