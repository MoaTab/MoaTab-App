package com.moatab.app.overlay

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

/** 숨기기로 끌려가는 동안 창이 옅어지는 정도. [over] 는 최소 크기를 넘어 끈 거리, [reach] 는 숨기기까지의 거리. */
internal fun foldAlpha(over: Float, reach: Float): Float = 1f - 0.45f * (over / reach).coerceIn(0f, 1f)

/** 최소 크기를 넘어 끈 만큼 팝업이 작아지는 비율. */
internal fun foldScale(over: Float, side: Float): Float = (1f - over / side).coerceIn(0.4f, 1f)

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
