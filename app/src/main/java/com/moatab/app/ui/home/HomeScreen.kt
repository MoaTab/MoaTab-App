package com.moatab.app.ui.home

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.moatab.app.R
import com.moatab.app.overlay.OverlayPermission
import com.moatab.app.overlay.OverlayService
import com.moatab.app.ui.theme.MoaTabTheme
import com.moatab.app.ui.theme.Sizes
import com.moatab.app.ui.theme.Spacing

@Composable
fun HomeRoute(viewModel: HomeViewModel = hiltViewModel()) {
    val context = LocalContext.current
    val enabled by viewModel.overlayEnabled.collectAsStateWithLifecycle()

    HomeScreen(
        overlayEnabled = enabled,
        onPowerClick = {
            if (!enabled && !OverlayPermission.isGranted(context)) {
                // 권한 배너/온보딩은 다음 단계. 지금은 설정 화면으로 바로 보낸다.
                context.startActivity(OverlayPermission.settingsIntent(context))
                return@HomeScreen
            }
            val next = !enabled
            viewModel.setOverlayEnabled(next)
            if (next) OverlayService.start(context) else OverlayService.stop(context)
        },
        onAddQuickTask = { /* TODO: 작업 등록 마법사 */ },
    )
}

/**
 * 홈: VPN 앱처럼 큰 원형 전원 버튼 + 상태 문구를 화면 세로 중앙에 두고,
 * 켜짐/꺼짐에서 버튼 위치가 같다. 아래쪽에 가로 퀵 작업 칩.
 */
@Composable
fun HomeScreen(
    overlayEnabled: Boolean,
    onPowerClick: () -> Unit,
    onAddQuickTask: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Scaffold(modifier = modifier) { padding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding),
        ) {
            Column(
                modifier = Modifier.align(Alignment.Center),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                PowerButton(on = overlayEnabled, onClick = onPowerClick)
                Spacer(Modifier.height(Spacing.s6))
                Text(
                    text = stringResource(
                        if (overlayEnabled) R.string.home_status_on else R.string.home_status_off,
                    ),
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurface,
                    textAlign = TextAlign.Center,
                )
            }

            LazyRow(
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .fillMaxWidth()
                    .padding(bottom = Spacing.s8),
                horizontalArrangement = Arrangement.spacedBy(Spacing.s2, Alignment.CenterHorizontally),
            ) {
                item { AddQuickChip(onClick = onAddQuickTask) }
            }
        }
    }
}

@Composable
private fun PowerButton(on: Boolean, onClick: () -> Unit) {
    val colors = MaterialTheme.colorScheme
    val label = stringResource(if (on) R.string.home_power_off else R.string.home_power_on)
    Surface(
        onClick = onClick,
        shape = CircleShape,
        color = if (on) colors.primary else colors.surfaceContainerHigh,
        contentColor = if (on) colors.onPrimary else colors.onSurfaceVariant,
        modifier = Modifier
            .size(160.dp)
            .semantics(mergeDescendants = true) { contentDescription = label },
    ) {
        Box(contentAlignment = Alignment.Center) {
            Icon(
                painter = painterResource(R.drawable.ic_power),
                contentDescription = null,
                modifier = Modifier.size(56.dp),
            )
        }
    }
}

/** 빈 퀵 작업 슬롯 '추가'. 캡슐 카드 폭 = 원형 아이콘 폭, 제목만 표시. */
@Composable
private fun AddQuickChip(onClick: () -> Unit) {
    val colors = MaterialTheme.colorScheme
    Surface(
        onClick = onClick,
        shape = CircleShape,
        color = colors.surfaceContainer,
        modifier = Modifier.width(Sizes.quickSlot),
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier.padding(vertical = Spacing.s3),
        ) {
            Surface(
                shape = CircleShape,
                color = colors.surfaceContainerHighest,
                modifier = Modifier.size(Sizes.railItem),
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        painter = painterResource(R.drawable.ic_add),
                        contentDescription = null,
                        tint = colors.onSurfaceVariant,
                    )
                }
            }
            Spacer(Modifier.height(Spacing.s1))
            Text(
                text = stringResource(R.string.home_quick_add),
                style = MaterialTheme.typography.labelMedium,
                color = colors.onSurfaceVariant,
                maxLines = 2,
            )
        }
    }
}

@Preview(showBackground = true)
@Composable
private fun HomeOffPreview() {
    MoaTabTheme { HomeScreen(overlayEnabled = false, onPowerClick = {}, onAddQuickTask = {}) }
}

@Preview(showBackground = true)
@Composable
private fun HomeOnDarkPreview() {
    MoaTabTheme(darkTheme = true) { HomeScreen(overlayEnabled = true, onPowerClick = {}, onAddQuickTask = {}) }
}
