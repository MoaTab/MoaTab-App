package com.moatab.app.overlay

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import com.moatab.app.ui.theme.OverlayColors
import com.moatab.app.ui.theme.Radii
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.moatab.app.R

/** 끄기 영역 원의 지름과, 창(커진 원까지 담는다)의 한 변, 화면 아래에서 띄우는 거리(dp). */
internal const val REMOVE_TARGET_DP = 64
internal const val REMOVE_WINDOW_DP = 88
internal const val REMOVE_MARGIN_DP = 24

/** 손가락이 원 가운데에서 이 거리(dp) 안이면 놓았을 때 오버레이를 끈다. */
internal const val REMOVE_REACH_DP = 72

/** 놓으면 꺼지는 상태의 원 색. */
private val ArmedRed = Color(0xFFC62828)

/** 끄기 영역 창의 높이. 원을 담은 창 위로 안내 글 자리를 둔다. */
private const val REMOVE_HINT_WINDOW_DP = 128

/** 안내 글의 아래 끝. 원 가운데에서 52dp 위라 원이 커져도 겹치지 않는다. */
private const val REMOVE_HINT_BOTTOM_DP = 96

/** 퀵 바를 끄는 동안 화면 아래에 뜨는 ✕ 원과 안내 글. 손가락이 가까워지면([armed]) 커지고 붉어진다. */
@Composable
internal fun RemoveTarget(
    armed: Boolean,
    label: Int = R.string.overlay_remove,
    armedLabel: Int = R.string.overlay_remove_armed,
) {
    // 다른 앱 위에 뜨므로 테마와 상관없이 어두운 판을 쓴다.
    val fill by animateColorAsState(if (armed) ArmedRed else OverlayColors.glass, label = "fill")
    val line by animateColorAsState(if (armed) ArmedRed else OverlayColors.glassBorder, label = "line")
    val scale by animateFloatAsState(if (armed) 1.25f else 1f, label = "scale")
    Box(contentAlignment = Alignment.BottomCenter, modifier = Modifier.height(REMOVE_HINT_WINDOW_DP.dp)) {
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .padding(bottom = REMOVE_HINT_BOTTOM_DP.dp)
                .height(32.dp)
                .background(OverlayColors.glass, RoundedCornerShape(Radii.card))
                .border(1.dp, OverlayColors.glassBorder, RoundedCornerShape(Radii.card))
                .padding(horizontal = 12.dp),
        ) {
            Text(
                text = stringResource(if (armed) armedLabel else label),
                color = Color.White,
                fontSize = 13.sp,
                lineHeight = 18.sp,
                fontWeight = FontWeight.SemiBold,
                maxLines = 1,
            )
        }
        Box(contentAlignment = Alignment.Center, modifier = Modifier.size(REMOVE_WINDOW_DP.dp)) {
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .size(REMOVE_TARGET_DP.dp)
                .graphicsLayer {
                    scaleX = scale
                    scaleY = scale
                }
                .background(fill, CircleShape)
                .border(1.dp, line, CircleShape),
        ) {
            Icon(
                painter = painterResource(R.drawable.ic_close_line),
                contentDescription = null,
                tint = Color.White,
                modifier = Modifier.size(24.dp),
            )
        }
        }
    }
}
