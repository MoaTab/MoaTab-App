package com.moatab.app.overlay

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.RoundRect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Outline
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.lerp
import com.moatab.app.R
import com.moatab.app.ui.theme.OverlayColors
import com.moatab.app.ui.theme.openBorder

/** 바텀시트 위쪽의 드래그 핸들: 40x5dp, 흰색 75%. 시트 윗면에서 12dp 위에 뜬다. */
internal val GrabberWidth = 40.dp
internal val GrabberHeight = 5.dp
internal val GrabberGap = 12.dp

/** 핸들을 잡을 수 있는 영역(핸들 창의 크기). 시트 윗면 바로 위에 놓인다. */
internal val GrabberTouchWidth = 120.dp
internal val GrabberTouchHeight = 40.dp

@Composable
internal fun SheetGrabber() {
    Box(Modifier.fillMaxSize().padding(bottom = GrabberGap), contentAlignment = Alignment.BottomCenter) {
        Box(
            Modifier
                .size(GrabberWidth, GrabberHeight)
                .drawBehind {
                    // 밝은 화면 위에서도 보이게 하는 그림자(0 1px 3px, 검정 50%).
                    val step = 1.dp.toPx()
                    for (i in 3 downTo 1) {
                        val out = i * step * 0.75f
                        drawRoundRect(
                            Color.Black.copy(alpha = 0.14f),
                            topLeft = Offset(-out, -out + step),
                            size = Size(size.width + 2 * out, size.height + 2 * out),
                            cornerRadius = CornerRadius(3.dp.toPx() + out),
                        )
                    }
                }
                .clip(RoundedCornerShape(3.dp))
                .background(Color.White.copy(alpha = 0.75f)),
        )
    }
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

/**
 * 퀵 바 손잡이 모양. [lift] 0 이면 [EdgeTabShape] 처럼 가장자리 쪽이 평평한 탭, 1 이면 완전히 둥글다.
 * 안쪽 모서리 반경은 그대로 두고 가장자리 쪽만 둥글어진다.
 */
internal class LiftedTabShape(private val lift: Float, private val onRight: Boolean) : Shape {
    override fun createOutline(size: Size, layoutDirection: LayoutDirection, density: Density): Outline {
        val full = minOf(with(density) { HandleClosedWidth.toPx() }, size.width, size.height / 2)
        val inner = CornerRadius(full)
        val edge = CornerRadius(minOf(full * lift.coerceIn(0f, 1f), (size.width - full).coerceAtLeast(0f)))
        return Outline.Rounded(
            RoundRect(
                left = 0f,
                top = 0f,
                right = size.width,
                bottom = size.height,
                topLeftCornerRadius = if (onRight) inner else edge,
                topRightCornerRadius = if (onRight) edge else inner,
                bottomRightCornerRadius = if (onRight) edge else inner,
                bottomLeftCornerRadius = if (onRight) inner else edge,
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
): Modifier = openBorder(shape, OverlayColors.glassBorder, 1.dp, openLeft, openRight, openBottom)

/** 엣지 드로어 손잡이 크기. 접혔을 때 28x84dp, 펼쳤을 때 패널 바깥에 붙는 24x84dp. */
internal val HandleHeight = 84.dp
internal val HandleClosedWidth = 28.dp
internal val HandleOpenWidth = 24.dp

/** 퀵 바 손잡이를 가장자리에서 떼었을 때의 원 지름. */
internal val HandleLiftedSize = 56.dp

/**
 * 엣지 드로어 손잡이. 접힌 상태는 어두운 탭(테두리 1dp, 화면 가장자리 변 없음),
 * 펼친 상태는 패널과 같은 색의 테두리 없는 탭이고 화살표 방향이 바뀐다.
 * 안쪽 모서리 반경은 42dp 이고 탭 너비까지만 적용된다.
 */
@Composable
internal fun DrawerHandle(progress: Float, onRight: Boolean, pull: Float, onClick: () -> Unit) {
    // 접힌 손잡이를 떼면 퀵 바 손잡이처럼 용수철을 따라 원으로 바뀐다.
    val follow by animateFloatAsState(
        targetValue = pull,
        animationSpec = spring(dampingRatio = 0.6f, stiffness = 600f),
        label = "drawerHandleLift",
    )
    val lift = if (progress == 0f) follow else 0f
    val shape = if (lift == 0f) EdgeTabShape(42.dp, onRight) else LiftedTabShape(lift, onRight)
    val width = if (progress == 0f) {
        lerp(HandleClosedWidth, HandleLiftedSize, lift)
    } else {
        lerp(HandleClosedWidth, HandleOpenWidth, progress)
    }
    val expanded = progress > 0.5f
    Box(
        modifier = Modifier.fillMaxSize(),
        // 패널(또는 화면 가장자리)에 붙은 쪽을 기준으로 폭이 줄고 는다.
        contentAlignment = if (onRight) Alignment.CenterEnd else Alignment.CenterStart,
    ) {
        Box(
            modifier = Modifier
                .width(width)
                .height(lerp(HandleHeight, HandleLiftedSize, lift))
                .clip(shape)
                .background(OverlayColors.glass)
                // 열릴수록 테두리가 옅어진다.
                .openBorder(
                    shape,
                    OverlayColors.glassBorder.copy(alpha = OverlayColors.glassBorder.alpha * (1f - progress)),
                    1.dp,
                    openLeft = !onRight && lift == 0f,
                    openRight = onRight && lift == 0f,
                )
                .clickable(onClick = onClick),
            contentAlignment = Alignment.Center,
        ) {
            // 화살표는 열리는 만큼 돌아 접는 쪽을 가리킨다.
            Icon(
                painterResource(if (onRight) R.drawable.ic_chevron_left else R.drawable.ic_chevron_right),
                contentDescription = stringResource(
                    if (expanded) R.string.overlay_drawer_close else R.string.overlay_drawer_open,
                ),
                tint = Color.White.copy(alpha = 0.6f),
                modifier = Modifier.size(18.dp).rotate(180f * progress),
            )
        }
    }
}
