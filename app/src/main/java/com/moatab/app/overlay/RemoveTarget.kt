package com.moatab.app.overlay

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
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

/** 퀵 바를 끄는 동안 화면 아래에 뜨는 ✕ 원. 손가락이 가까워지면([armed]) 커지고 붉어진다. */
@Composable
internal fun RemoveTarget(armed: Boolean, label: Int = R.string.overlay_remove) {
    val colors = MaterialTheme.colorScheme
    val fill by animateColorAsState(if (armed) colors.error else colors.surfaceContainerHigh, label = "fill")
    val tint by animateColorAsState(if (armed) colors.onError else colors.onSurface, label = "tint")
    val scale by animateFloatAsState(if (armed) 1.25f else 1f, label = "scale")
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
                .border(1.dp, colors.outline, CircleShape),
        ) {
            Icon(
                painter = painterResource(R.drawable.ic_close_line),
                contentDescription = stringResource(label),
                tint = tint,
                modifier = Modifier.size(28.dp),
            )
        }
    }
}
