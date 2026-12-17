package com.moatab.app.ui.onboarding

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Menu
import androidx.compose.material.icons.rounded.Notifications
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material3.Button
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.LifecycleResumeEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.moatab.app.R
import com.moatab.app.permission.AppPermission
import com.moatab.app.permission.PermissionState
import com.moatab.app.permission.rememberPermissionRequester
import com.moatab.app.ui.theme.MoaTabTheme
import com.moatab.app.ui.theme.Sizes
import com.moatab.app.ui.theme.Spacing

private enum class OnboardingStep { INTRO_1, INTRO_2, INTRO_3, PERMISSIONS, NOTES }

@Composable
fun OnboardingRoute(
    onFinished: () -> Unit,
    viewModel: OnboardingViewModel = hiltViewModel(),
) {
    val permissions by viewModel.permissions.collectAsStateWithLifecycle()
    val requestPermission = rememberPermissionRequester()

    // 설정 화면에 다녀오면 타일 상태를 다시 읽는다.
    LifecycleResumeEffect(Unit) {
        viewModel.refreshPermissions()
        onPauseOrDispose { }
    }

    OnboardingScreen(
        permissions = permissions,
        onRequestPermission = requestPermission,
        onStart = { viewModel.complete(onFinished) },
    )
}

/**
 * 소개 슬라이드 3장 → 권한 설정 → 제조사별 주의사항.
 * 권한 단계는 필수 권한 3종이 모두 허용돼야 '다음'이 켜지고, 마지막 '시작하기'로 온보딩을 마친다.
 */
@Composable
fun OnboardingScreen(
    permissions: PermissionState,
    onRequestPermission: (AppPermission) -> Unit,
    onStart: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val steps = OnboardingStep.entries
    var stepIndex by rememberSaveable { mutableIntStateOf(0) }
    val step = steps[stepIndex]
    val isLast = stepIndex == steps.lastIndex
    val nextEnabled = step != OnboardingStep.PERMISSIONS || permissions.allGranted

    BackHandler(enabled = stepIndex > 0) { stepIndex -= 1 }

    Scaffold(modifier = modifier) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .padding(horizontal = Spacing.s4),
        ) {
            StepDots(
                current = stepIndex,
                total = steps.size,
                modifier = Modifier
                    .align(Alignment.CenterHorizontally)
                    .padding(top = Spacing.s4),
            )

            Box(modifier = Modifier.weight(1f)) {
                when (step) {
                    OnboardingStep.INTRO_1 -> IntroPage(
                        icon = Icons.Rounded.Search,
                        title = stringResource(R.string.onboarding_intro1_title),
                        body = stringResource(R.string.onboarding_intro1_body),
                    )
                    OnboardingStep.INTRO_2 -> IntroPage(
                        icon = Icons.Rounded.Menu,
                        title = stringResource(R.string.onboarding_intro2_title),
                        body = stringResource(R.string.onboarding_intro2_body),
                    )
                    OnboardingStep.INTRO_3 -> IntroPage(
                        icon = Icons.Rounded.Home,
                        title = stringResource(R.string.onboarding_intro3_title),
                        body = stringResource(R.string.onboarding_intro3_body),
                    )
                    OnboardingStep.PERMISSIONS -> PermissionsPage(permissions, onRequestPermission)
                    OnboardingStep.NOTES -> NotesPage()
                }
            }

            Button(
                onClick = { if (isLast) onStart() else stepIndex += 1 },
                enabled = nextEnabled,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(Sizes.bottomCtaHeight),
            ) {
                Text(
                    text = stringResource(if (isLast) R.string.onboarding_start else R.string.onboarding_next),
                    style = MaterialTheme.typography.labelLarge,
                )
            }
            Spacer(Modifier.height(Spacing.s4))
        }
    }
}

@Composable
private fun StepDots(current: Int, total: Int, modifier: Modifier = Modifier) {
    val colors = MaterialTheme.colorScheme
    Row(modifier = modifier, horizontalArrangement = Arrangement.spacedBy(Spacing.s2)) {
        repeat(total) { index ->
            Box(
                modifier = Modifier
                    .size(8.dp)
                    .background(
                        color = if (index == current) colors.primary else colors.outlineVariant,
                        shape = CircleShape,
                    ),
            )
        }
    }
}

@Composable
private fun IntroPage(icon: ImageVector, title: String, body: String) {
    val colors = MaterialTheme.colorScheme
    Column(
        modifier = Modifier.fillMaxSize(),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        Surface(shape = CircleShape, color = colors.surfaceContainerHigh, modifier = Modifier.size(120.dp)) {
            Box(contentAlignment = Alignment.Center) {
                Icon(icon, contentDescription = null, tint = colors.onSurfaceVariant, modifier = Modifier.size(56.dp))
            }
        }
        Spacer(Modifier.height(Spacing.s6))
        Text(
            text = title,
            style = MaterialTheme.typography.headlineSmall,
            color = colors.onSurface,
            textAlign = TextAlign.Center,
        )
        Spacer(Modifier.height(Spacing.s3))
        Text(
            text = body,
            style = MaterialTheme.typography.bodyLarge,
            color = colors.onSurfaceVariant,
            textAlign = TextAlign.Center,
        )
    }
}

@Composable
private fun PermissionsPage(
    permissions: PermissionState,
    onRequestPermission: (AppPermission) -> Unit,
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(top = Spacing.s8),
        verticalArrangement = Arrangement.spacedBy(Spacing.s2),
    ) {
        Text(
            text = stringResource(R.string.onboarding_permissions_title),
            style = MaterialTheme.typography.headlineSmall,
            color = MaterialTheme.colorScheme.onSurface,
        )
        Text(
            text = stringResource(R.string.onboarding_permissions_body),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Spacer(Modifier.height(Spacing.s4))
        AppPermission.entries.forEach { permission ->
            PermissionTile(
                permission = permission,
                granted = permissions.isGranted(permission),
                onClick = { onRequestPermission(permission) },
            )
        }
    }
}

@Composable
private fun PermissionTile(permission: AppPermission, granted: Boolean, onClick: () -> Unit) {
    val colors = MaterialTheme.colorScheme
    val (icon, title, desc) = when (permission) {
        AppPermission.OVERLAY -> Triple(
            Icons.Rounded.Lock,
            R.string.permission_overlay_title,
            R.string.permission_overlay_desc,
        )
        AppPermission.NOTIFICATION -> Triple(
            Icons.Rounded.Notifications,
            R.string.permission_notification_title,
            R.string.permission_notification_desc,
        )
        AppPermission.BATTERY -> Triple(
            Icons.Rounded.Settings,
            R.string.permission_battery_title,
            R.string.permission_battery_desc,
        )
    }

    Surface(shape = MaterialTheme.shapes.medium, color = colors.surfaceContainer) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(Spacing.s4),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(icon, contentDescription = null, tint = colors.onSurfaceVariant)
            Column(
                modifier = Modifier
                    .weight(1f)
                    .padding(horizontal = Spacing.s3),
            ) {
                Text(
                    text = stringResource(title),
                    style = MaterialTheme.typography.titleMedium,
                    color = colors.onSurface,
                )
                Text(
                    text = stringResource(desc),
                    style = MaterialTheme.typography.bodySmall,
                    color = colors.onSurfaceVariant,
                )
            }
            if (granted) {
                GrantedChip()
            } else {
                FilledTonalButton(onClick = onClick) {
                    Text(stringResource(R.string.permission_open_settings))
                }
            }
        }
    }
}

@Composable
private fun GrantedChip() {
    val status = MoaTabTheme.statusColors
    Surface(shape = MaterialTheme.shapes.small, color = status.successContainer) {
        Row(
            modifier = Modifier.padding(horizontal = Spacing.s2, vertical = Spacing.s1),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(
                Icons.Rounded.Check,
                contentDescription = null,
                tint = status.onSuccessContainer,
                modifier = Modifier.size(16.dp),
            )
            Spacer(Modifier.width(Spacing.s1))
            Text(
                text = stringResource(R.string.permission_granted),
                style = MaterialTheme.typography.labelMedium,
                color = status.onSuccessContainer,
            )
        }
    }
}

@Composable
private fun NotesPage() {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(top = Spacing.s8),
        verticalArrangement = Arrangement.spacedBy(Spacing.s2),
    ) {
        Text(
            text = stringResource(R.string.onboarding_notes_title),
            style = MaterialTheme.typography.headlineSmall,
            color = MaterialTheme.colorScheme.onSurface,
        )
        Text(
            text = stringResource(R.string.onboarding_notes_body),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Spacer(Modifier.height(Spacing.s4))
        NoteCard(R.string.onboarding_note_samsung_title, R.string.onboarding_note_samsung_body)
        NoteCard(R.string.onboarding_note_xiaomi_title, R.string.onboarding_note_xiaomi_body)
        NoteCard(R.string.onboarding_note_memory_title, R.string.onboarding_note_memory_body)
    }
}

@Composable
private fun NoteCard(title: Int, body: Int) {
    val status = MoaTabTheme.statusColors
    Surface(shape = MaterialTheme.shapes.medium, color = status.warningContainer) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(Spacing.s4),
        ) {
            Text(
                text = stringResource(title),
                style = MaterialTheme.typography.titleSmall,
                color = status.onWarningContainer,
            )
            Spacer(Modifier.height(Spacing.s1))
            Text(
                text = stringResource(body),
                style = MaterialTheme.typography.bodyMedium,
                color = status.onWarningContainer,
            )
        }
    }
}

@Preview(showBackground = true)
@Composable
private fun OnboardingPreview() {
    MoaTabTheme {
        OnboardingScreen(
            permissions = PermissionState(overlay = true, notification = false, batteryExempt = false),
            onRequestPermission = {},
            onStart = {},
        )
    }
}
