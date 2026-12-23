package com.moatab.app.ui.common

import com.moatab.app.ui.theme.MoaTabTheme
import com.moatab.app.overlay.OverlayWindow
import androidx.lifecycle.compose.LifecycleResumeEffect
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.moatab.app.R

/**
 * 작업을 저장한 뒤 가끔 뜨는 전면 광고 자리. 광고 SDK 를 붙이면 SDK 의 전면 광고가 대신한다.
 * 닫기(✕·뒤로)는 바로 누를 수 있다.
 */
@Composable
internal fun AdInterstitialPreview(onClose: () -> Unit) {
    val colors = MaterialTheme.colorScheme
    // 퀵 바와 웹 창은 광고를 가리므로 광고가 앞에 있는 동안만 감춘다.
    LifecycleResumeEffect(Unit) {
        OverlayWindow.setAllHidden(true)
        onPauseOrDispose { OverlayWindow.setAllHidden(false) }
    }
    Dialog(
        onDismissRequest = onClose,
        properties = DialogProperties(usePlatformDefaultWidth = false, dismissOnClickOutside = false),
    ) {
        Box(modifier = Modifier.fillMaxSize().background(colors.surface).safeDrawingPadding()) {
            // '광고' 표시와 ✕ 는 같은 줄에서 세로 가운데를 맞춘다.
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier.fillMaxWidth().padding(start = 16.dp, end = 6.dp, top = 8.dp).height(44.dp),
            ) {
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .height(22.dp)
                        .border(1.dp, MoaTabTheme.extraColors.outlineStrong, RoundedCornerShape(4.dp))
                        .padding(horizontal = 7.dp),
                ) {
                    Text(
                        text = stringResource(R.string.ad_badge),
                        style = MaterialTheme.typography.labelMedium,
                        color = colors.onSurfaceVariant,
                    )
                }
                IconButton(onClick = onClose) {
                    Icon(
                        painter = painterResource(R.drawable.ic_close_line),
                        contentDescription = stringResource(R.string.ad_close),
                        tint = colors.onSurface,
                        modifier = Modifier.size(24.dp),
                    )
                }
            }
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(12.dp, Alignment.CenterVertically),
                modifier = Modifier
                    .fillMaxSize()
                    .padding(start = 16.dp, end = 16.dp, top = 64.dp, bottom = 24.dp)
                    .background(colors.surfaceContainerLow, RoundedCornerShape(8.dp))
                    .border(1.dp, colors.outlineVariant, RoundedCornerShape(8.dp)),
            ) {
                Icon(
                    painter = painterResource(R.drawable.ic_image_line),
                    contentDescription = null,
                    tint = colors.onSurfaceVariant,
                    modifier = Modifier.size(48.dp),
                )
                Text(stringResource(R.string.ad_interstitial_sample), style = MaterialTheme.typography.titleMedium, color = colors.onSurface)
            }
        }
    }
}
