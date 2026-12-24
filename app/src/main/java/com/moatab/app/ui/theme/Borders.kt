package com.moatab.app.ui.theme

import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.drawOutline
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.unit.Dp

/**
 * [shape] 를 따라 그리는 [width] 두께 테두리. 화면 가장자리에 붙는 변([openLeft] 등)에는 그리지 않는다.
 * [shape] 로 자른(clip) 뒤에 쓴다.
 */
internal fun Modifier.openBorder(
    shape: Shape,
    color: Color,
    width: Dp,
    openLeft: Boolean = false,
    openRight: Boolean = false,
    openBottom: Boolean = false,
): Modifier = drawWithContent {
    drawContent()
    val w = width.toPx()
    // 열린 변은 밖으로 밀어내 보이지 않게 한다. 선의 바깥 절반은 clip 이 잘라 [width] 만 남는다.
    val outer = Size(
        size.width + (if (openLeft) w else 0f) + (if (openRight) w else 0f),
        size.height + if (openBottom) w else 0f,
    )
    translate(left = if (openLeft) -w else 0f) {
        drawOutline(shape.createOutline(outer, layoutDirection, this), color, style = Stroke(2 * w))
    }
}
