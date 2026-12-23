package com.moatab.app.ui.common

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.moatab.app.R
import com.moatab.app.ui.theme.Radii

/**
 * 화면 맨 위의 배너 광고 자리(320x50). 아직 광고를 불러오지 않고 자리만 잡는다.
 * 하단 내비게이션 옆은 잘못 누르기 쉬워 위에 두고, 선으로 내용과 나눈다.
 */
@Composable
internal fun AdSlot(modifier: Modifier = Modifier) {
    val colors = MaterialTheme.colorScheme
    Column(modifier = modifier.fillMaxWidth().background(colors.surface).statusBarsPadding()) {
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier.fillMaxWidth().padding(vertical = 8.dp),
        ) {
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .width(320.dp)
                    .height(50.dp)
                    .background(colors.surfaceContainer, RoundedCornerShape(Radii.card))
                    .border(1.dp, colors.outlineVariant, RoundedCornerShape(Radii.card)),
            ) {
                Text(
                    text = stringResource(R.string.ad_slot_label),
                    style = MaterialTheme.typography.labelMedium,
                    color = colors.onSurfaceVariant,
                )
            }
        }
        Box(modifier = Modifier.fillMaxWidth().height(1.dp).background(colors.outlineVariant))
    }
}
