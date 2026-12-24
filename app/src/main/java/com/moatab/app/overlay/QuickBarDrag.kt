package com.moatab.app.overlay

import android.annotation.SuppressLint
import android.content.Context
import android.graphics.Rect
import android.os.Build
import android.view.MotionEvent
import android.view.View
import android.view.ViewConfiguration
import android.widget.FrameLayout
import kotlin.math.abs
import kotlin.math.roundToInt

/** 창을 끄는 동안의 알림. 거리는 누른 곳에서부터 잰 화면 좌표 차이다. */
internal interface WindowDragListener {
    /** 누른 곳(창 안 좌표). [onStart] 보다 먼저 불린다. */
    fun onGrab(x: Float, y: Float) = Unit

    /** 이 방향으로 움직이기 시작한 것을 창 끌기로 받을지. 아니면 안쪽(넘기는 목록)에 맡긴다. */
    fun canStart(dx: Float, dy: Float): Boolean = true

    fun onStart()

    /** 끄는 동안 손가락의 화면 좌표. [onDrag] 보다 먼저 불린다. */
    fun onPointer(rawX: Float, rawY: Float) = Unit

    fun onDrag(dx: Int, dy: Int)

    /** 손을 뗐다. [rawX] 는 뗀 곳의 화면 x 좌표. */
    fun onEnd(rawX: Float)
}

/**
 * 안의 버튼은 그대로 눌리고, 손가락이 일정 거리 넘게 움직이면 터치를 가로채 창 끌기로 바꾸는 틀.
 * 끄는 동안 창도 움직이므로 화면 좌표(rawX·rawY)로 잰다.
 */
@SuppressLint("ViewConstructor")
internal class DraggableFrame(
    context: Context,
    private val listener: WindowDragListener,
) : FrameLayout(context) {
    private val slop = ViewConfiguration.get(context).scaledTouchSlop
    private var downX = 0f
    private var downY = 0f
    private var dragging = false

    /** 이번 손짓은 안쪽에 맡겼다. */
    private var passed = false

    /** 제스처 내비게이션에서 가장자리 손잡이를 끌 때 뒤로 가기로 먹히지 않게 한다. */
    override fun onLayout(changed: Boolean, left: Int, top: Int, right: Int, bottom: Int) {
        super.onLayout(changed, left, top, right, bottom)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            systemGestureExclusionRects = listOf(Rect(0, 0, width, height))
        }
    }

    override fun onInterceptTouchEvent(event: MotionEvent): Boolean = track(event)

    @SuppressLint("ClickableViewAccessibility")
    override fun onTouchEvent(event: MotionEvent): Boolean {
        track(event)
        return true
    }

    // 안쪽 뷰가 가로채지 말라고 해도 끌기는 받아야 한다.
    override fun requestDisallowInterceptTouchEvent(disallowIntercept: Boolean) = Unit

    private fun track(event: MotionEvent): Boolean {
        when (event.actionMasked) {
            MotionEvent.ACTION_DOWN -> {
                downX = event.rawX
                downY = event.rawY
                dragging = false
                passed = false
                listener.onGrab(event.x, event.y)
            }
            MotionEvent.ACTION_MOVE -> {
                val dx = event.rawX - downX
                val dy = event.rawY - downY
                if (!dragging && !passed && (abs(dx) > slop || abs(dy) > slop)) {
                    if (listener.canStart(dx, dy)) {
                        dragging = true
                        listener.onStart()
                    } else {
                        passed = true
                    }
                }
                if (dragging) {
                    listener.onPointer(event.rawX, event.rawY)
                    listener.onDrag(dx.roundToInt(), dy.roundToInt())
                }
            }
            MotionEvent.ACTION_UP, MotionEvent.ACTION_CANCEL -> if (dragging) {
                dragging = false
                listener.onEnd(event.rawX)
            }
        }
        return dragging
    }
}

/** 가운데 기준 세로 위치 [y] 를, 높이 [height] 인 바가 [areaHeight] 밖으로 나가지 않게 줄인다. */
internal fun clampBarOffset(y: Int, areaHeight: Int, height: Int): Int {
    val room = ((areaHeight - height) / 2).coerceAtLeast(0)
    return y.coerceIn(-room, room)
}
