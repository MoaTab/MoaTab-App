package com.moatab.app.ui.onboarding

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.border
import androidx.compose.ui.unit.Dp
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.painter.Painter
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.LifecycleResumeEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.moatab.app.R
import com.moatab.app.ui.theme.Radii
import com.moatab.app.ui.theme.TightSpacing
import com.moatab.app.ui.theme.keepAll
import com.moatab.app.ui.theme.CssLineHeight
import com.moatab.app.permission.AppPermission
import com.moatab.app.permission.PermissionState
import com.moatab.app.permission.rememberPermissionRequester
import com.moatab.app.ui.theme.MoaTabTheme

private enum class OnboardingStep { INTRO_1, INTRO_2, INTRO_3, PERMISSIONS, NOTES }

// 캔버스 "온보딩" 디자인(390x844)의 글자 수치를 그대로 옮긴 스타일.
private fun type(size: Int, line: Int, weight: FontWeight) =
    TextStyle(fontSize = size.sp, lineHeight = line.sp, lineHeightStyle = CssLineHeight, fontWeight = weight)

private val PageTitle = type(24, 32, FontWeight.SemiBold).copy(letterSpacing = TightSpacing)
private val PageSubtitle = type(14, 20, FontWeight.Normal)
private val IntroBody = type(15, 22, FontWeight.Normal)
private val HeaderLabel = type(14, 20, FontWeight.SemiBold)
private val CtaLabel = type(16, 24, FontWeight.SemiBold)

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
    val colors = MaterialTheme.colorScheme

    BackHandler(enabled = stepIndex > 0) { stepIndex -= 1 }

    Scaffold(modifier = modifier) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding),
        ) {
            // 머리줄: 위 8dp, 좌우 12dp, 44dp 이전 버튼 + 라벨
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                // 첫 장은 이전 버튼이 없어 글자를 본문과 같은 선(20dp)에서 시작한다.
                modifier = Modifier
                    .padding(start = if (stepIndex > 0) 12.dp else 20.dp, end = 12.dp, top = 8.dp)
                    .height(44.dp),
            ) {
                if (stepIndex > 0) Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .size(44.dp)
                        .clip(RoundedCornerShape(Radii.card))
                        .clickable { stepIndex -= 1 },
                ) {
                    Icon(
                        painterResource(R.drawable.ic_ob_back),
                        contentDescription = stringResource(R.string.onboarding_back),
                        tint = colors.onSurface,
                        modifier = Modifier.size(24.dp),
                    )
                }
                Text(
                    text = stringResource(R.string.onboarding_progress, stepIndex + 1, steps.size),
                    style = HeaderLabel,
                    color = colors.onSurfaceVariant,
                )
            }
            Spacer(Modifier.height(2.dp))
            ProgressBar(current = stepIndex, total = steps.size, modifier = Modifier.padding(horizontal = 20.dp))
            Spacer(Modifier.height(28.dp))

            Column(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 20.dp),
            ) {
                when (step) {
                    OnboardingStep.INTRO_1 -> IntroPage(
                        art = IntroArt.OVERLAY,
                        title = stringResource(R.string.onboarding_intro1_title),
                        body = stringResource(R.string.onboarding_intro1_body),
                    )
                    OnboardingStep.INTRO_2 -> IntroPage(
                        art = IntroArt.STYLES,
                        title = stringResource(R.string.onboarding_intro2_title),
                        body = stringResource(R.string.onboarding_intro2_body),
                    )
                    OnboardingStep.INTRO_3 -> IntroPage(
                        art = IntroArt.SPLIT,
                        title = stringResource(R.string.onboarding_intro3_title),
                        body = stringResource(R.string.onboarding_intro3_body),
                    )
                    OnboardingStep.PERMISSIONS -> PermissionsPage(permissions, onRequestPermission)
                    OnboardingStep.NOTES -> NotesPage()
                }
            }

            if (step == OnboardingStep.PERMISSIONS) {
                Text(
                    text = keepAll(
                        stringResource(
                            if (permissions.requiredGranted) {
                                R.string.onboarding_permissions_done
                            } else {
                                R.string.onboarding_permissions_hint
                            },
                        ),
                    ),
                    style = type(13, 19, FontWeight.Normal),
                    color = colors.onSurfaceVariant,
                    textAlign = TextAlign.Center,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 24.dp, vertical = 8.dp),
                )
                Spacer(Modifier.height(12.dp))
            }
            Button(
                onClick = { if (isLast) onStart() else stepIndex += 1 },
                enabled = nextEnabled,
                shape = RoundedCornerShape(Radii.card),
                colors = ButtonDefaults.buttonColors(
                    disabledContainerColor = colors.surfaceVariant,
                    disabledContentColor = colors.onSurfaceVariant,
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp)
                    .height(52.dp),
            ) {
                Text(
                    text = stringResource(if (isLast) R.string.onboarding_start else R.string.onboarding_next),
                    style = CtaLabel,
                )
            }
            Spacer(Modifier.height(24.dp))
        }
    }
}

/** 5칸 진행 막대: 높이 2dp, 칸 간격 4dp. 지나온 단계는 본문색, 남은 단계는 회색. */
@Composable
private fun ProgressBar(current: Int, total: Int, modifier: Modifier = Modifier) {
    val colors = MaterialTheme.colorScheme
    Row(modifier = modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
        repeat(total) { index ->
            Box(
                modifier = Modifier
                    .weight(1f)
                    .height(2.dp)
                    .background(
                        color = if (index <= current) colors.onSurface else MoaTabTheme.extraColors.stepTrack,
                        shape = RoundedCornerShape(1.dp),
                    ),
            )
        }
    }
}

/** 소개 슬라이드: 높이 440dp 둥근 카드 안에 폰 일러스트, 24dp 아래 제목, 8dp 아래 설명. */
@Composable
private fun IntroPage(art: IntroArt, title: String, body: String) {
    val colors = MaterialTheme.colorScheme
    Surface(
        shape = RoundedCornerShape(Radii.card),
        color = MoaTabTheme.extraColors.panel,
        modifier = Modifier
            .fillMaxWidth()
            .height(440.dp),
    ) {
        Box(contentAlignment = Alignment.Center) {
            IntroIllustration(art, modifier = Modifier.size(width = 188.dp, height = 338.dp))
        }
    }
    Spacer(Modifier.height(24.dp))
    Text(text = title, style = PageTitle, color = colors.onSurface)
    Spacer(Modifier.height(8.dp))
    Text(text = keepAll(body), style = IntroBody, color = colors.onSurfaceVariant)
    Spacer(Modifier.height(16.dp))
}

@Composable
private fun PermissionsPage(
    permissions: PermissionState,
    onRequestPermission: (AppPermission) -> Unit,
) {
    val colors = MaterialTheme.colorScheme
    Text(
        text = stringResource(R.string.onboarding_permissions_title),
        style = PageTitle,
        color = colors.onSurface,
    )
    Spacer(Modifier.height(6.dp))
    Text(
        text = stringResource(R.string.onboarding_permissions_body),
        style = PageSubtitle,
        color = colors.onSurfaceVariant,
    )
    Spacer(Modifier.height(22.dp))
    GroupedCard {
        AppPermission.entries.forEachIndexed { index, permission ->
            PermissionTile(
                permission = permission,
                granted = permissions.isGranted(permission),
                divider = index > 0,
                onClick = { onRequestPermission(permission) },
            )
        }
    }
    Spacer(Modifier.height(16.dp))
}

/** 권한·안내 줄을 하나로 묶는 카드. 줄 사이는 1dp 선. */
@Composable
private fun GroupedCard(content: @Composable () -> Unit) {
    val colors = MaterialTheme.colorScheme
    val shape = RoundedCornerShape(Radii.card)
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(shape)
            .background(colors.surfaceContainerLow)
            .border(1.dp, colors.outlineVariant, shape),
    ) { content() }
}

/** 카드 안 줄의 윗선. [start] 에서 오른쪽 끝까지. */
@Composable
private fun BoxScope.CardDivider(start: Dp) {
    Box(
        modifier = Modifier
            .align(Alignment.TopStart)
            .padding(start = start)
            .fillMaxWidth()
            .height(1.dp)
            .background(MaterialTheme.colorScheme.outlineVariant),
    )
}

@Composable
private fun IconCircle(icon: Painter, circle: Int, glyph: Int, line: Boolean) {
    val colors = MaterialTheme.colorScheme
    Surface(
        shape = CircleShape,
        color = colors.surfaceContainer,
        border = if (line) BorderStroke(1.dp, colors.outlineVariant) else null,
        modifier = Modifier.size(circle.dp),
    ) {
        Box(contentAlignment = Alignment.Center) {
            Icon(icon, contentDescription = null, tint = colors.onSurface, modifier = Modifier.size(glyph.dp))
        }
    }
}

@Composable
private fun PermissionTile(permission: AppPermission, granted: Boolean, divider: Boolean, onClick: () -> Unit) {
    val colors = MaterialTheme.colorScheme
    val required = permission != AppPermission.BATTERY
    val (icon, title, desc) = when (permission) {
        AppPermission.OVERLAY -> Triple(
            R.drawable.ic_ob_overlay,
            R.string.permission_overlay_title,
            R.string.permission_overlay_desc,
        )
        AppPermission.NOTIFICATION -> Triple(
            R.drawable.ic_ob_bell,
            R.string.permission_notification_title,
            R.string.permission_notification_desc,
        )
        AppPermission.BATTERY -> Triple(
            R.drawable.ic_ob_battery,
            R.string.permission_battery_title,
            R.string.permission_battery_desc,
        )
    }

    Box {
        if (divider) CardDivider(start = 68.dp)
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 116.dp)
                .padding(16.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            IconCircle(painterResource(icon), circle = 40, glyph = 24, line = false)
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = stringResource(title),
                    style = type(16, 22, FontWeight.SemiBold),
                    color = colors.onSurface,
                )
                Text(
                    text = keepAll(stringResource(desc)),
                    style = type(13, 19, FontWeight.Normal),
                    color = colors.onSurfaceVariant,
                    modifier = Modifier.padding(top = 3.dp),
                )
                RequirementChip(required, modifier = Modifier.padding(top = 8.dp))
            }
            if (granted) {
                GrantedChip()
            } else {
                // 카드색 바탕, 버튼 선, 본문색 글자.
                Button(
                    onClick = onClick,
                    shape = RoundedCornerShape(Radii.card),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = colors.surfaceContainerLow,
                        contentColor = colors.onSurface,
                    ),
                    border = BorderStroke(1.dp, MoaTabTheme.extraColors.outlineStrong),
                    contentPadding = androidx.compose.foundation.layout.PaddingValues(horizontal = 14.dp),
                    modifier = Modifier.height(36.dp),
                ) {
                    Text(stringResource(R.string.permission_allow), style = type(14, 20, FontWeight.SemiBold))
                }
            }
        }
    }
}

/** 필수는 채운 회색 칩, 권장은 테두리만(높이 20dp, 글자 11sp). */
@Composable
private fun RequirementChip(required: Boolean, modifier: Modifier = Modifier) {
    val colors = MaterialTheme.colorScheme
    Surface(
        shape = RoundedCornerShape(4.dp),
        color = if (required) colors.surfaceVariant else androidx.compose.ui.graphics.Color.Transparent,
        border = if (required) null else BorderStroke(1.dp, MoaTabTheme.extraColors.outlineStrong),
        modifier = modifier.height(20.dp),
    ) {
        Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(horizontal = 7.dp)) {
            Text(
                text = stringResource(if (required) R.string.permission_required else R.string.permission_recommended),
                style = type(11, 16, FontWeight.SemiBold),
                color = if (required) colors.onSurface else colors.onSurfaceVariant,
            )
        }
    }
}

@Composable
private fun GrantedChip() {
    val status = MoaTabTheme.statusColors
    Surface(shape = RoundedCornerShape(Radii.chip), color = status.successContainer, modifier = Modifier.height(24.dp)) {
        Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(horizontal = 10.dp)) {
            Text(
                text = stringResource(R.string.permission_granted),
                style = type(12, 16, FontWeight.SemiBold),
                color = status.onSuccessContainer,
            )
        }
    }
}

@Composable
private fun NotesPage() {
    val colors = MaterialTheme.colorScheme
    Text(
        text = stringResource(R.string.onboarding_notes_title),
        style = PageTitle,
        color = colors.onSurface,
    )
    Spacer(Modifier.height(6.dp))
    Text(
        text = stringResource(R.string.onboarding_notes_body),
        style = PageSubtitle,
        color = colors.onSurfaceVariant,
    )
    Spacer(Modifier.height(22.dp))
    GroupedCard {
        NoteCard(
            icon = R.drawable.ic_ob_battery,
            title = R.string.onboarding_note_vendor_title,
            body = R.string.onboarding_note_vendor_body,
            tags = listOf(R.string.onboarding_tag_samsung, R.string.onboarding_tag_xiaomi, R.string.onboarding_tag_other),
        )
        NoteCard(
            icon = R.drawable.ic_ob_chip,
            title = R.string.onboarding_note_memory_title,
            body = R.string.onboarding_note_memory_body,
            tags = emptyList(),
            divider = true,
        )
    }
    Spacer(Modifier.height(16.dp))
}

@Composable
private fun NoteCard(icon: Int, title: Int, body: Int, tags: List<Int>, divider: Boolean = false) {
    val colors = MaterialTheme.colorScheme
    Box {
        if (divider) CardDivider(start = 16.dp)
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 16.dp, top = 16.dp, end = 16.dp, bottom = 18.dp),
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                IconCircle(painterResource(icon), circle = 40, glyph = 22, line = false)
                Text(
                    text = stringResource(title),
                    style = type(17, 24, FontWeight.SemiBold),
                    color = colors.onSurface,
                )
            }
            Text(
                text = keepAll(stringResource(body)),
                style = type(14, 21, FontWeight.Normal),
                color = colors.onSurfaceVariant,
                modifier = Modifier.padding(top = 12.dp),
            )
            if (tags.isNotEmpty()) {
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.padding(top = 12.dp)) {
                    tags.forEach { tag ->
                        Surface(
                            shape = RoundedCornerShape(6.dp),
                            color = colors.surfaceContainer,
                            modifier = Modifier.height(24.dp),
                        ) {
                            Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(horizontal = 10.dp)) {
                                Text(
                                    text = stringResource(tag),
                                    style = type(12, 16, FontWeight.SemiBold),
                                    color = colors.onSurface,
                                )
                            }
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
