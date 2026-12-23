package com.moatab.app.web

import android.content.Context
import android.view.View
import android.widget.FrameLayout
import kotlin.math.roundToInt

/** 웹 페이지를 배치하는 최소 너비(dp). 이보다 좁게 그리면 대부분의 페이지가 잘리거나 비율이 깨진다. */
const val MIN_PAGE_WIDTH_DP = 360

/**
 * 안의 웹뷰를 적어도 [pageWidthPx] 너비로 배치한 뒤 이 칸에 맞게 통째로 줄인다.
 * 뷰의 배율로 줄이므로 터치 좌표도 함께 맞는다.
 */
open class ScaledPageLayout(context: Context) : FrameLayout(context) {
    var pageWidthPx: Int = 0
        set(value) {
            if (field != value) {
                field = value
                requestLayout()
            }
        }

    /** 창 크기를 끌어 바꾸는 동안. 페이지를 매번 다시 배치하면 버벅이므로 크기를 그대로 두고 놓을 때 맞춘다. */
    var holdPage: Boolean = false
        set(value) {
            if (field != value) {
                field = value
                if (!value) requestLayout()
            }
        }

    override fun onMeasure(widthMeasureSpec: Int, heightMeasureSpec: Int) {
        val width = MeasureSpec.getSize(widthMeasureSpec)
        val height = MeasureSpec.getSize(heightMeasureSpec)
        setMeasuredDimension(width, height)
        val page: View = getChildAt(0) ?: return
        if (holdPage && page.measuredWidth > 0) return
        val factor = if (pageWidthPx > width && width > 0) width.toFloat() / pageWidthPx else 1f
        page.pivotX = 0f
        page.pivotY = 0f
        page.scaleX = factor
        page.scaleY = factor
        page.measure(
            MeasureSpec.makeMeasureSpec((width / factor).roundToInt(), MeasureSpec.EXACTLY),
            MeasureSpec.makeMeasureSpec((height / factor).roundToInt(), MeasureSpec.EXACTLY),
        )
    }

    override fun onLayout(changed: Boolean, left: Int, top: Int, right: Int, bottom: Int) {
        val page = getChildAt(0) ?: return
        page.layout(0, 0, page.measuredWidth, page.measuredHeight)
    }
}
