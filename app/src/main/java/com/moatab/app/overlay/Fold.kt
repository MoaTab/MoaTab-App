package com.moatab.app.overlay

import androidx.compose.foundation.clickable
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.moatab.app.R

/** 최소 크기에서 손가락을 이만큼(dp) 더 끌면 놓았을 때 숨는다. */
internal const val FOLD_REACH_DP = 48

/** 바텀시트를 숨기고 남는 손잡이를 누르는 영역. */
internal val SheetTabWidth = 84.dp
internal val SheetTabHeight = 28.dp

private val Face = Color(0xF0141619)
private val Line = Color(0x29FFFFFF)

/** 숨기기 준비 상태의 안내 글. */
@Composable
internal fun FoldHint(text: String) {
    val shape = RoundedCornerShape(8.dp)
    Box(
        contentAlignment = Alignment.Center,
        modifier = Modifier
            .height(32.dp)
            .background(Face, shape)
            .border(1.dp, Line, shape)
            .padding(horizontal = 12.dp),
    ) {
        Text(text, style = TextStyle(fontSize = 13.sp, lineHeight = 18.sp, fontWeight = FontWeight.SemiBold), color = Color.White)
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
