package com.moatab.app.overlay

import com.moatab.app.ui.theme.Radii
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.Density
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.ui.graphics.Outline
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.geometry.RoundRect
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.foundation.clickable
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.moatab.app.R

/** 최소 크기에서 손가락을 이만큼(dp) 더 끌면 놓았을 때 숨는다. */
internal const val FOLD_REACH_DP = 48

/** 바텀시트를 숨기고 남는 손잡이를 누르는 영역. */
internal val SheetTabWidth = 84.dp
internal val SheetTabHeight = 28.dp

/** 최소 크기를 넘어 이만큼(dp) 더 끄는 동안 창이 접힌 모양으로 다 바뀐다. */
internal const val FOLD_TRAVEL_DP = 96

/** 접힌 정도: 0 = 최소 크기의 창, 1 = 접힌 모양. */
internal fun foldProgress(over: Float, travel: Float): Float = (over / travel).coerceIn(0f, 1f)

/** 창의 왼쪽 위를 기준으로 [progress] 만큼 아이콘 크기의 원에 가까워지는 모양. */
private class IconMorphShape(private val progress: Float, private val iconPx: Float, private val cornerPx: Float) : Shape {
    override fun createOutline(size: Size, layoutDirection: LayoutDirection, density: Density): Outline {
        val width = size.width + (iconPx - size.width) * progress
        val height = size.height + (iconPx - size.height) * progress
        val radius = cornerPx + (iconPx / 2f - cornerPx) * progress
        return Outline.Rounded(RoundRect(0f, 0f, width, height, CornerRadius(radius)))
    }
}

/**
 * 팝업이 접히는 모습: [content] 의 오른쪽 아래가 손가락을 따라 오므라들며 둥글어지고, 그 자리에 아이콘이 떠오른다.
 * [progress] 는 그릴 때마다 읽는다.
 */
@Composable
internal fun PopupMorph(url: String, progress: () -> Float, modifier: Modifier = Modifier, content: @Composable () -> Unit) {
    Box(modifier) {
        Box(
            Modifier.graphicsLayer {
                val p = progress()
                clip = p > 0f
                shape = if (p > 0f) IconMorphShape(p, PopupIconSize.toPx(), Radii.sheet.toPx()) else RectangleShape
                alpha = 1f - 0.6f * p
            },
        ) { content() }
        // 웹 페이지 위로 떠오르게, 접히기 시작할 때부터 그린다.
        if (progress() > 0f) PopupIcon(url, onClick = null, modifier = Modifier.graphicsLayer { alpha = progress() })
    }
}

/** 숨긴 바텀시트의 손잡이: 가로 막대기만. 누르면 [onExpand]. */
@Composable
internal fun SheetTab(onExpand: () -> Unit) {
    val label = stringResource(R.string.overlay_unfold)
    Box(
        contentAlignment = Alignment.BottomCenter,
        modifier = Modifier
            .fillMaxSize()
            .semantics { contentDescription = label }
            .clickable(interactionSource = null, indication = null, onClick = onExpand),
    ) {
        Box(Modifier.padding(bottom = HandleBarInset).size(GrabberWidth, GrabberHeight).handleBar())
    }
}
