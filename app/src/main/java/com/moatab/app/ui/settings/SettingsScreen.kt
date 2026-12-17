package com.moatab.app.ui.settings

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.moatab.app.R
import com.moatab.app.data.settings.QuickBarSide
import com.moatab.app.split.SplitScreenService
import com.moatab.app.ui.theme.Spacing

/** 설정 탭. 지금은 퀵 작업 바 위치만 있다. 오버레이 기본값 초기화, 라이선스 등은 이후 PR에서 채운다. */
@Composable
fun SettingsScreen(
    onOpenLicenses: () -> Unit,
    modifier: Modifier = Modifier,
    viewModel: SettingsViewModel = hiltViewModel(),
) {
    val side by viewModel.quickBarSide.collectAsStateWithLifecycle()
    SettingsContent(
        side = side,
        onSideChange = viewModel::setQuickBarSide,
        onOpenLicenses = onOpenLicenses,
        modifier = modifier,
    )
}

@Composable
internal fun SettingsContent(
    side: QuickBarSide,
    onSideChange: (QuickBarSide) -> Unit,
    onOpenLicenses: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = MaterialTheme.colorScheme
    Column(modifier = modifier.fillMaxSize().padding(Spacing.s4)) {
        Text(
            text = stringResource(R.string.tab_settings),
            style = MaterialTheme.typography.headlineMedium,
            color = colors.onSurface,
        )
        Text(
            text = stringResource(R.string.settings_quickbar_side),
            style = MaterialTheme.typography.titleMedium,
            color = colors.onSurface,
            modifier = Modifier.padding(top = Spacing.s4),
        )
        Text(
            text = stringResource(R.string.settings_quickbar_side_desc),
            style = MaterialTheme.typography.bodySmall,
            color = colors.onSurfaceVariant,
            modifier = Modifier.padding(top = Spacing.s1),
        )
        Row(
            horizontalArrangement = Arrangement.spacedBy(Spacing.s2),
            modifier = Modifier.padding(top = Spacing.s3),
        ) {
            FilterChip(
                selected = side == QuickBarSide.LEFT,
                onClick = { onSideChange(QuickBarSide.LEFT) },
                label = { Text(stringResource(R.string.settings_side_left)) },
            )
            FilterChip(
                selected = side == QuickBarSide.RIGHT,
                onClick = { onSideChange(QuickBarSide.RIGHT) },
                label = { Text(stringResource(R.string.settings_side_right)) },
            )
        }
        Text(
            text = stringResource(R.string.settings_split_title),
            style = MaterialTheme.typography.titleMedium,
            color = colors.onSurface,
            modifier = Modifier.padding(top = Spacing.s6),
        )
        Text(
            text = stringResource(R.string.settings_split_desc),
            style = MaterialTheme.typography.bodySmall,
            color = colors.onSurfaceVariant,
            modifier = Modifier.padding(top = Spacing.s1),
        )
        val context = LocalContext.current
        OutlinedButton(
            onClick = { SplitScreenService.openAccessibilitySettings(context) },
            modifier = Modifier.padding(top = Spacing.s3),
        ) {
            Text(stringResource(R.string.settings_split_open))
        }
        OutlinedButton(onClick = onOpenLicenses, modifier = Modifier.padding(top = Spacing.s6)) {
            Text(stringResource(R.string.settings_licenses))
        }
    }
}
