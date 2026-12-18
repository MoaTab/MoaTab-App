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
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.draw.clip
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
 * 디자인의 온보딩 5단계: 소개 3장 → 권한 → 안내.
 * 위에 "시작하기 · N/5" 머리줄과 5칸 진행 막대, 아래에 큰 CTA.
 * 권한 단계는 필수 2종(그리기·알림)이 허용돼야 '다음'이 켜지고, 배터리 제외는 권장이다.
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
    val nextEnabled = step != OnboardingStep.PERMISSIONS || permissions.requiredGranted

    BackHandler(enabled = stepIndex > 0) { stepIndex -= 1 }

    Scaffold(modifier = modifier) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding),
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.padding(horizontal = Spacing.s3, vertical = Spacing.s2),
            ) {
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .size(44.dp)
                        .clip(CircleShape)
                        .then(if (stepIndex > 0) Modifier.clickable { stepIndex -= 1 } else Modifier),
                ) {
                    if (stepIndex > 0) {
                        Icon(
                            Icons.AutoMirrored.Rounded.ArrowBack,
                            contentDescription = stringResource(R.string.onboarding_back),
                        )
                    }
                }
                Text(
                    text = stringResource(R.string.onboarding_progress, stepIndex + 1, steps.size),
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(start = Spacing.s2),
                )
            }
            ProgressBar(
                current = stepIndex,
                total = steps.size,
                modifier = Modifier.padding(horizontal = 20.dp),
            )

            Box(
                modifier = Modifier
                    .weight(1f)
                    .padding(horizontal = 20.dp),
            ) {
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

            if (step == OnboardingStep.PERMISSIONS) {
                Text(
                    text = stringResource(
                        if (permissions.requiredGranted) {
                            R.string.onboarding_permissions_done
                        } else {
                            R.string.onboarding_permissions_hint
                        },
                    ),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = Spacing.s6, vertical = Spacing.s2),
                )
            }
            Button(
                onClick = { if (isLast) onStart() else stepIndex += 1 },
                enabled = nextEnabled,
                shape = RoundedCornerShape(28.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp)
                    .height(Sizes.bottomCtaHeight),
            ) {
                Text(
                    text = stringResource(if (isLast) R.string.onboarding_start else R.string.onboarding_next),
                    style = MaterialTheme.typography.labelLarge,
                )
            }
            Spacer(Modifier.height(Spacing.s6))
        }
    }
}

/** 5칸 진행 막대: 지나온 단계는 주 색, 남은 단계는 회색. */
@Composable
private fun ProgressBar(current: Int, total: Int, modifier: Modifier = Modifier) {
    val colors = MaterialTheme.colorScheme
    Row(modifier = modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
        repeat(total) { index ->
            Box(
                modifier = Modifier
                    .weight(1f)
                    .height(4.dp)
                    .background(
                        color = if (index <= current) colors.primary else colors.outlineVariant,
                        shape = RoundedCornerShape(2.dp),
                    ),
            )
        }
    }
}

/** 소개 슬라이드: 큰 둥근 카드(그림 자리) 아래에 제목과 설명. */
@Composable
private fun IntroPage(icon: ImageVector, title: String, body: String) {
    val colors = MaterialTheme.colorScheme
    Column(modifier = Modifier.fillMaxSize().padding(top = Spacing.s4)) {
        Surface(
            shape = RoundedCornerShape(28.dp),
            color = colors.surfaceContainer,
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f),
        ) {
            Box(contentAlignment = Alignment.Center) {
                Icon(icon, contentDescription = null, tint = colors.primary, modifier = Modifier.size(72.dp))
            }
        }
        Spacer(Modifier.height(Spacing.s6))
        Text(
            text = title,
            style = MaterialTheme.typography.headlineSmall,
            color = colors.onSurface,
        )
        Spacer(Modifier.height(Spacing.s2))
        Text(
            text = body,
            style = MaterialTheme.typography.bodyLarge,
            color = colors.onSurfaceVariant,
        )
        Spacer(Modifier.height(Spacing.s4))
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
            .padding(top = 20.dp),
        verticalArrangement = Arrangement.spacedBy(Spacing.s3),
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
        Spacer(Modifier.height(Spacing.s1))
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
    val required = permission != AppPermission.BATTERY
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

    Surface(shape = RoundedCornerShape(24.dp), color = colors.surfaceContainer) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(Spacing.s4),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Surface(shape = CircleShape, color = colors.surface, modifier = Modifier.size(48.dp)) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(icon, contentDescription = null, tint = colors.onSurface)
                }
            }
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
                Spacer(Modifier.height(Spacing.s2))
                RequirementChip(required)
            }
            if (granted) {
                GrantedChip()
            } else {
                Button(onClick = onClick, shape = RoundedCornerShape(18.dp)) {
                    Text(stringResource(R.string.permission_allow))
                }
            }
        }
    }
}

/** 필수는 채운 회색, 권장은 테두리만. */
@Composable
private fun RequirementChip(required: Boolean) {
    val colors = MaterialTheme.colorScheme
    Surface(
        shape = RoundedCornerShape(10.dp),
        color = if (required) colors.outlineVariant else colors.surfaceContainer,
        border = if (required) null else BorderStroke(1.5.dp, colors.outline),
    ) {
        Text(
            text = stringResource(if (required) R.string.permission_required else R.string.permission_recommended),
            style = MaterialTheme.typography.labelSmall,
            color = if (required) colors.onSurface else colors.onSurfaceVariant,
            modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp),
        )
    }
}

@Composable
private fun GrantedChip() {
    val status = MoaTabTheme.statusColors
    Surface(shape = RoundedCornerShape(12.dp), color = status.successContainer) {
        Text(
            text = stringResource(R.string.permission_granted),
            style = MaterialTheme.typography.labelMedium,
            color = status.onSuccessContainer,
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
        )
    }
}

@Composable
private fun NotesPage() {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(top = 20.dp),
        verticalArrangement = Arrangement.spacedBy(Spacing.s3),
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
        Spacer(Modifier.height(Spacing.s1))
        NoteCard(
            icon = Icons.Rounded.Settings,
            title = R.string.onboarding_note_vendor_title,
            body = R.string.onboarding_note_vendor_body,
            tags = listOf(R.string.onboarding_tag_samsung, R.string.onboarding_tag_xiaomi, R.string.onboarding_tag_other),
        )
        NoteCard(
            icon = Icons.Rounded.Notifications,
            title = R.string.onboarding_note_memory_title,
            body = R.string.onboarding_note_memory_body,
            tags = emptyList(),
        )
    }
}

@Composable
private fun NoteCard(icon: ImageVector, title: Int, body: Int, tags: List<Int>) {
    val colors = MaterialTheme.colorScheme
    Surface(shape = RoundedCornerShape(24.dp), color = colors.surfaceContainer) {
        Column(modifier = Modifier.fillMaxWidth().padding(Spacing.s4)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Surface(shape = CircleShape, color = colors.surface, modifier = Modifier.size(44.dp)) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(icon, contentDescription = null, tint = colors.onSurface, modifier = Modifier.size(22.dp))
                    }
                }
                Spacer(Modifier.width(Spacing.s3))
                Text(
                    text = stringResource(title),
                    style = MaterialTheme.typography.titleMedium,
                    color = colors.onSurface,
                )
            }
            Spacer(Modifier.height(Spacing.s3))
            Text(
                text = stringResource(body),
                style = MaterialTheme.typography.bodyMedium,
                color = colors.onSurfaceVariant,
            )
            if (tags.isNotEmpty()) {
                Spacer(Modifier.height(Spacing.s3))
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    tags.forEach { tag ->
                        Surface(shape = RoundedCornerShape(12.dp), color = colors.surface) {
                            Text(
                                text = stringResource(tag),
                                style = MaterialTheme.typography.labelMedium,
                                color = colors.onSurface,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                            )
                        }
                    }
                }
            }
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
