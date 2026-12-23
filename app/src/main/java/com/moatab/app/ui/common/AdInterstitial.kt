package com.moatab.app.ui.common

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
    Dialog(
        onDismissRequest = onClose,
        properties = DialogProperties(usePlatformDefaultWidth = false, dismissOnClickOutside = false),
    ) {
        Box(modifier = Modifier.fillMaxSize().background(colors.surface).safeDrawingPadding()) {
            Text(
                text = stringResource(R.string.ad_badge),
                style = MaterialTheme.typography.labelMedium,
                color = colors.onSurfaceVariant,
                modifier = Modifier
                    .align(Alignment.TopStart)
                    .padding(16.dp)
                    .border(1.dp, colors.outlineVariant, RoundedCornerShape(4.dp))
                    .padding(horizontal = 6.dp, vertical = 2.dp),
            )
            IconButton(onClick = onClose, modifier = Modifier.align(Alignment.TopEnd).padding(8.dp)) {
                Icon(
                    painter = painterResource(R.drawable.ic_close_line),
                    contentDescription = stringResource(R.string.ad_close),
                    tint = colors.onSurface,
                    modifier = Modifier.size(24.dp),
                )
            }
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(12.dp),
                modifier = Modifier.align(Alignment.Center),
            ) {
                Icon(
                    painter = painterResource(R.drawable.ic_image_line),
                    contentDescription = null,
                    tint = colors.onSurfaceVariant,
                    modifier = Modifier.size(64.dp),
                )
                Text(stringResource(R.string.ad_interstitial_sample), style = MaterialTheme.typography.titleMedium, color = colors.onSurface)
            }
        }
    }
}
