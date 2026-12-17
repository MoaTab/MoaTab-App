package com.moatab.app.ui.home

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Warning
import androidx.compose.material3.TextButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.produceState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.LifecycleResumeEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.moatab.app.R
import com.moatab.app.overlay.OverlayService
import com.moatab.app.permission.AppPermission
import com.moatab.app.permission.PermissionState
import com.moatab.app.permission.rememberPermissionRequester
import com.moatab.app.ui.theme.MoaTabTheme
import com.moatab.app.ui.theme.Sizes
import com.moatab.app.ui.theme.Spacing
import kotlinx.coroutines.delay

@Composable
fun HomeRoute(viewModel: HomeViewModel = hiltViewModel()) {
    val context = LocalContext.current
    val enabled by viewModel.overlayEnabled.collectAsStateWithLifecycle()
    val permissions by viewModel.permissions.collectAsStateWithLifecycle()
    val quick by viewModel.quickState.collectAsStateWithLifecycle()
    val startedAt by viewModel.overlayStartedAt.collectAsStateWithLifecycle()
    val requestPermission = rememberPermissionRequester()

    // 설정 화면에서 돌아오면 권한 상태를 다시 읽어 배너를 갱신한다.
    LifecycleResumeEffect(Unit) {
        viewModel.refreshPermissions()
        onPauseOrDispose { }
    }

    HomeScreen(
        overlayEnabled = enabled,
        permissions = permissions,
        onPowerClick = {
            if (!enabled && !permissions.overlay) {
                // 오버레이 권한이 없으면 켤 수 없다. 설정으로 보낸다.
                requestPermission(AppPermission.OVERLAY)
                return@HomeScreen
            }
            val next = !enabled
            viewModel.setOverlayEnabled(next)
            if (next) OverlayService.start(context) else OverlayService.stop(context)
        },
        onPermissionAction = requestPermission,
        quick = quick,
        onPickQuickTask = viewModel::addQuickTask,
        startedAtMillis = startedAt,
    )
}

/**
 * 홈: VPN 앱처럼 큰 원형 전원 버튼 + 상태 문구를 화면 세로 중앙에 두고,
 * 켜짐/꺼짐에서 버튼 위치가 같다. 아래쪽에 가로 퀵 작업 칩.
 * 필수 권한이 빠졌을 때만 위쪽에 배너가 쌓이고, 배너가 전원 버튼을 밀지 않는다.
 */
@Composable
fun HomeScreen(
    overlayEnabled: Boolean,
    permissions: PermissionState,
    onPowerClick: () -> Unit,
    onPermissionAction: (AppPermission) -> Unit,
    quick: QuickState,
    onPickQuickTask: (Long) -> Unit,
    modifier: Modifier = Modifier,
    startedAtMillis: Long? = null,
) {
    var showPicker by rememberSaveable { mutableStateOf(false) }

    // 하단 탭이 있는 MainScreen 안에 놓이므로 시스템 인셋은 바깥 Scaffold 가 처리한다.
    Scaffold(
        modifier = modifier,
        containerColor = Color.Transparent,
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
    ) { padding ->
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
                // 켜져 있을 때만 경과 시간을 보여주되, 자리는 늘 잡아 두어 전원 버튼 위치가 그대로이게 한다.
                Box(modifier = Modifier.height(Spacing.s6), contentAlignment = Alignment.Center) {
                    if (overlayEnabled && startedAtMillis != null) ElapsedTime(startedAtMillis)
                }
            }

            Column(
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .fillMaxWidth()
                    .padding(horizontal = Spacing.s4, vertical = Spacing.s2),
                verticalArrangement = Arrangement.spacedBy(Spacing.s2),
            ) {
                permissions.missing.forEach { permission ->
                    PermissionBanner(permission = permission, onClick = { onPermissionAction(permission) })
                }
            }

            QuickRail(
                tasks = quick.tasks,
                canAdd = quick.canAdd,
                onAddClick = { showPicker = true },
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .padding(bottom = Spacing.s6),
            )

            if (showPicker) {
                QuickTaskPickerSheet(
                    candidates = quick.candidates,
                    onPick = {
                        onPickQuickTask(it)
                        showPicker = false
                    },
                    onDismiss = { showPicker = false },
                )
            }
        }
    }
}

/** 빠진 필수 권한 하나당 한 줄 배너: 경고 아이콘, 문구, '설정' 버튼. */
@Composable
private fun PermissionBanner(permission: AppPermission, onClick: () -> Unit) {
    val colors = MaterialTheme.colorScheme
    val message = when (permission) {
        AppPermission.OVERLAY -> R.string.banner_overlay
        AppPermission.NOTIFICATION -> R.string.banner_notification
        AppPermission.BATTERY -> R.string.banner_battery
    }
    Surface(
        shape = MaterialTheme.shapes.medium,
        color = colors.errorContainer,
        contentColor = colors.onErrorContainer,
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = Spacing.s3, end = Spacing.s1),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(Icons.Rounded.Warning, contentDescription = null, modifier = Modifier.size(20.dp))
            Text(
                text = stringResource(message),
                style = MaterialTheme.typography.bodyMedium,
                modifier = Modifier
                    .weight(1f)
                    .padding(horizontal = Spacing.s2),
            )
            TextButton(onClick = onClick) {
                Text(
                    text = stringResource(R.string.permission_open_settings),
                    color = colors.onErrorContainer,
                )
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

@Preview(showBackground = true)
@Composable
private fun HomeOffPreview() {
    MoaTabTheme { HomeScreen(
            overlayEnabled = false,
            permissions = PermissionState(overlay = false, notification = false, batteryExempt = true),
            onPowerClick = {},
            onPermissionAction = {},
            quick = QuickState(),
            onPickQuickTask = {},
        ) }
}

@Preview(showBackground = true)
@Composable
private fun HomeOnDarkPreview() {
    MoaTabTheme(darkTheme = true) { HomeScreen(
            overlayEnabled = true,
            permissions = PermissionState(overlay = true, notification = true, batteryExempt = true),
            onPowerClick = {},
            onPermissionAction = {},
            quick = QuickState(),
            onPickQuickTask = {},
        ) }
}

/** 오버레이를 켠 뒤 지난 시간. 1초마다 갱신한다. */
@Composable
private fun ElapsedTime(startedAtMillis: Long) {
    val now by produceState(initialValue = System.currentTimeMillis(), startedAtMillis) {
        while (true) {
            value = System.currentTimeMillis()
            delay(1_000)
        }
    }
    Text(
        text = formatElapsed(now - startedAtMillis),
        style = MaterialTheme.typography.bodyMedium,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
    )
}
