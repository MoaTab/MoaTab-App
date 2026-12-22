package com.moatab.app.overlay

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.RoundRect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Outline
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.drawOutline
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import com.moatab.app.R
import com.moatab.app.ui.theme.OverlayColors

/** 바텀시트 위쪽의 드래그 핸들 표시: 40x5dp, 흰색 75%. 시트 윗면에서 12dp 위에 뜬다. */
internal val GrabberWidth = 40.dp
internal val GrabberHeight = 5.dp
internal val GrabberGap = 12.dp

@Composable
internal fun SheetGrabber() {
    Box(
        Modifier
            .fillMaxSize()
            .clip(RoundedCornerShape(3.dp))
            .background(Color.White.copy(alpha = 0.75f)),
    )
}

/**
 * 화면 가장자리에 붙는 탭 모양. 안쪽 두 모서리만 [radius] 로 둥글다.
 * RoundedCornerShape 는 두 반경의 합을 짧은 변에 맞춰 줄여 좁은 탭에서 곡률이 디자인의 절반이 되므로,
 * CSS 처럼 너비와 높이의 절반까지만 제한한다.
 */
internal class EdgeTabShape(private val radius: Dp, private val onRight: Boolean) : Shape {
    override fun createOutline(size: Size, layoutDirection: LayoutDirection, density: Density): Outline {
        val r = CornerRadius(minOf(with(density) { radius.toPx() }, size.width, size.height / 2))
        val none = CornerRadius.Zero
        return Outline.Rounded(
            RoundRect(
                left = 0f,
                top = 0f,
                right = size.width,
                bottom = size.height,
                topLeftCornerRadius = if (onRight) r else none,
                topRightCornerRadius = if (onRight) none else r,
                bottomRightCornerRadius = if (onRight) none else r,
                bottomLeftCornerRadius = if (onRight) r else none,
            ),
        )
    }
}

/** 유리 테두리 1dp. 화면 가장자리에 붙는 변([openLeft] 등)에는 그리지 않는다. [shape] 로 자른 뒤에 쓴다. */
internal fun Modifier.glassBorder(
    shape: Shape,
    openLeft: Boolean = false,
    openRight: Boolean = false,
    openBottom: Boolean = false,
): Modifier = drawWithContent {
    drawContent()
    val w = 1.dp.toPx()
    // 열린 변은 창 밖으로 밀어내 보이지 않게 한다. 선의 바깥 절반은 clip 이 잘라 1dp 만 남는다.
    val outer = Size(
        size.width + (if (openLeft) w else 0f) + (if (openRight) w else 0f),
        size.height + if (openBottom) w else 0f,
    )
    translate(left = if (openLeft) -w else 0f) {
        drawOutline(
            shape.createOutline(outer, layoutDirection, this),
            OverlayColors.glassBorder,
            style = Stroke(2 * w),
        )
    }
}

/** 엣지 드로어 손잡이 크기. 접혔을 때 28x84dp, 펼쳤을 때 패널 바깥에 붙는 24x84dp. */
internal val HandleHeight = 84.dp
internal val HandleClosedWidth = 28.dp
internal val HandleOpenWidth = 24.dp

/**
 * 엣지 드로어 손잡이. 접힌 상태는 유리(glass) 탭(테두리 1dp, 안쪽 변 없음),
 * 펼친 상태는 패널과 같은 불투명 유리(glass-strong) 탭이고 화살표 방향이 바뀐다.
 * 안쪽 모서리 반경은 42dp 이고 탭 너비까지만 적용된다.
 */
@Composable
internal fun DrawerHandle(expanded: Boolean, onRight: Boolean, onClick: () -> Unit) {
    val shape = EdgeTabShape(42.dp, onRight)
    // 화살표: 접힘 = 펼치는 쪽(안쪽), 펼침 = 접는 쪽(가장자리 쪽).
    val pointsLeft = expanded != onRight
    val base = Modifier.fillMaxSize().clip(shape)
    Box(
        modifier = if (expanded) {
            base.background(OverlayColors.glassStrong)
        } else {
            base.background(OverlayColors.glass)
                .glassBorder(shape, openLeft = !onRight, openRight = onRight)
        }.clickable(onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        Icon(
            painterResource(if (pointsLeft) R.drawable.ic_chevron_left else R.drawable.ic_chevron_right),
            contentDescription = stringResource(
                if (expanded) R.string.overlay_drawer_close else R.string.overlay_drawer_open,
            ),
            tint = Color.White.copy(alpha = 0.6f),
            modifier = Modifier.size(18.dp),
        )
    }
}
