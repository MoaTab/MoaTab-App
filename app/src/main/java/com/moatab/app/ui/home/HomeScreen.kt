package com.moatab.app.ui.home

import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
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
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.em
import androidx.compose.ui.unit.sp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.LifecycleResumeEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.moatab.app.R
import com.moatab.app.data.local.TaskType
import com.moatab.app.data.local.TaskWithWebViews
import com.moatab.app.overlay.OverlayService
import com.moatab.app.permission.AppPermission
import com.moatab.app.permission.PermissionState
import com.moatab.app.permission.rememberPermissionRequester
import com.moatab.app.ui.tasks.TaskIcon
import com.moatab.app.ui.tasks.describeShort
import com.moatab.app.ui.theme.MoaTabTheme
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

// 캔버스 "홈" 디자인(390x844)의 글자 수치를 그대로 옮긴 스타일.
private fun type(size: Int, line: Int, weight: FontWeight) =
    TextStyle(fontSize = size.sp, lineHeight = line.sp, fontWeight = weight)

private val BannerText = type(15, 20, FontWeight.SemiBold)
private val BannerAction = type(14, 20, FontWeight.Bold)
private val PowerLabel = type(16, 20, FontWeight.ExtraBold)
private val HeroTitle = type(22, 28, FontWeight.Bold)
private val HeroSub = type(14, 20, FontWeight.Normal)
private val HintText = type(12, 16, FontWeight.Normal)
private val HeaderTitle = type(17, 22, FontWeight.Bold)
private val HeaderSub = type(13, 18, FontWeight.Normal)
private val SectionTitle = type(18, 24, FontWeight.Bold)
private val SectionCount = type(13, 18, FontWeight.Normal)
private val QuickLabel = type(13, 16, FontWeight.Bold)
private val RowTitle = type(15, 22, FontWeight.SemiBold)
private val RowSub = type(12, 16, FontWeight.Normal)
private val RowChip = type(10, 16, FontWeight.Bold)

private val HeaderHeight = 88.dp
private val PowerHeroSize = 200.dp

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
        onRemoveQuickTask = viewModel::removeQuickTask,
        startedAtMillis = startedAt,
    )
}

/**
 * 홈: 맨 위에는 화면 가운데 큰 전원 버튼(권한이 빠지면 위에 배너), 아래로 스크롤하면
 * 위쪽에 작은 전원 버튼 머리줄이 고정되고 퀵 작업 띠와 작업 목록이 이어진다.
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
    onRemoveQuickTask: (Long) -> Unit = {},
    startedAtMillis: Long? = null,
) {
    var showPicker by rememberSaveable { mutableStateOf(false) }
    val scrollState = rememberScrollState()
    val scope = rememberCoroutineScope()
    val density = LocalDensity.current

    BoxWithConstraints(modifier = modifier.fillMaxSize()) {
        val viewport = maxHeight
        // 머리줄이 고정된 상태에서 퀵 작업 제목이 보이는 위치까지가 '스크롤 끝 지점'.
        val snapPx = with(density) { (viewport - HeaderHeight).roundToPx() }.coerceAtLeast(1)

        // 손을 떼면 위(큰 버튼)나 아래(머리줄 고정) 중 가까운 쪽으로 붙는다.
        LaunchedEffect(snapPx) {
            snapshotFlow { scrollState.isScrollInProgress }.collect { moving ->
                val value = scrollState.value
                if (!moving && value in 1 until snapPx) {
                    scrollState.animateScrollTo(if (value > snapPx / 2) snapPx else 0, tween(220))
                }
            }
        }

        Column(modifier = Modifier.fillMaxSize().verticalScroll(scrollState)) {
            HeroSection(
                overlayEnabled = overlayEnabled,
                permissions = permissions,
                onPowerClick = onPowerClick,
                onPermissionAction = onPermissionAction,
                startedAtMillis = startedAtMillis,
                onHintClick = { scope.launch { scrollState.animateScrollTo(snapPx, tween(300)) } },
                modifier = Modifier.fillMaxWidth().height(viewport),
            )
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = viewport - HeaderHeight)
                    .padding(top = 24.dp, bottom = 24.dp),
            ) {
                QuickSection(
                    quick = quick,
                    onAddClick = { showPicker = true },
                )
                Spacer(Modifier.height(28.dp))
                TaskListSection(
                    tasks = quick.all,
                    onToggleQuick = { item ->
                        if (item.task.quickSlot != null) onRemoveQuickTask(item.task.id) else onPickQuickTask(item.task.id)
                    },
                    quickFull = !quick.canAdd,
                )
            }
        }

        // 스크롤이 내려갈수록 나타나는 고정 머리줄.
        val progress = (scrollState.value.toFloat() / snapPx).coerceIn(0f, 1f)
        PinnedHeader(
            overlayEnabled = overlayEnabled,
            startedAtMillis = startedAtMillis,
            onPowerClick = onPowerClick,
            modifier = Modifier
                .fillMaxWidth()
                .alpha(((progress - 0.5f) * 2f).coerceIn(0f, 1f)),
            clickable = progress > 0.75f,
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

@Composable
private fun HeroSection(
    overlayEnabled: Boolean,
    permissions: PermissionState,
    onPowerClick: () -> Unit,
    onPermissionAction: (AppPermission) -> Unit,
    startedAtMillis: Long?,
    onHintClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = MaterialTheme.colorScheme
    Box(modifier = modifier) {
        Column(
            modifier = Modifier
                .align(Alignment.TopCenter)
                .fillMaxWidth()
                .padding(start = 16.dp, end = 16.dp, top = 24.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            permissions.missing.forEach { permission ->
                PermissionBanner(permission = permission, onClick = { onPermissionAction(permission) })
            }
        }

        // 전원 버튼 덩어리는 늘 화면 세로 가운데(켜짐/꺼짐에서 위치 동일).
        Column(
            modifier = Modifier.align(Alignment.Center),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            BigPowerButton(on = overlayEnabled, onClick = onPowerClick)
            Spacer(Modifier.height(58.dp))
            Text(
                text = stringResource(if (overlayEnabled) R.string.home_status_on else R.string.home_status_off),
                style = HeroTitle,
                color = colors.onSurface,
                textAlign = TextAlign.Center,
            )
            Spacer(Modifier.height(6.dp))
            Box(modifier = Modifier.height(20.dp), contentAlignment = Alignment.Center) {
                if (overlayEnabled) {
                    if (startedAtMillis != null) {
                        ElapsedText(startedAtMillis, HeroSub, colors.onSurfaceVariant)
                    }
                } else {
                    Text(
                        text = stringResource(R.string.home_sub_off),
                        style = HeroSub,
                        color = colors.onSurfaceVariant,
                    )
                }
            }
        }

        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .padding(bottom = 16.dp)
                .clickable(onClick = onHintClick)
                .padding(horizontal = 24.dp, vertical = 4.dp),
            verticalArrangement = Arrangement.spacedBy(2.dp),
        ) {
            Text(
                text = stringResource(R.string.home_quick_title),
                style = HintText,
                color = colors.onSurfaceVariant,
            )
            Icon(
                painter = painterResource(R.drawable.ic_chevron_down),
                contentDescription = null,
                tint = colors.onSurfaceVariant,
                modifier = Modifier.size(20.dp),
            )
        }
    }
}

/** 빠진 권한 하나당 한 줄 배너: 빨간 원 속 경고 아이콘, 문구, '설정'. 붉은 그림자. */
@Composable
private fun PermissionBanner(permission: AppPermission, onClick: () -> Unit) {
    val colors = MaterialTheme.colorScheme
    val message = when (permission) {
        AppPermission.OVERLAY -> R.string.banner_overlay
        AppPermission.NOTIFICATION -> R.string.banner_notification
        AppPermission.BATTERY -> R.string.banner_battery
    }
    val shape = RoundedCornerShape(16.dp)
    Surface(
        shape = shape,
        color = colors.surfaceContainerLowest,
        modifier = Modifier
            .fillMaxWidth()
            .height(64.dp)
            .shadow(
                elevation = 12.dp,
                shape = shape,
                ambientColor = colors.error.copy(alpha = 0.16f),
                spotColor = colors.error.copy(alpha = 0.16f),
            ),
    ) {
        Row(
            modifier = Modifier
                .fillMaxSize()
                .padding(start = 12.dp, end = 14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Surface(shape = CircleShape, color = colors.errorContainer, modifier = Modifier.size(40.dp)) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        painter = painterResource(R.drawable.ic_alert_circle),
                        contentDescription = null,
                        tint = colors.error,
                        modifier = Modifier.size(22.dp),
                    )
                }
            }
            Text(
                text = stringResource(message),
                style = BannerText,
                color = colors.onSurface,
                modifier = Modifier.weight(1f),
            )
            Text(
                text = stringResource(R.string.permission_open_settings),
                style = BannerAction,
                color = colors.primary,
                modifier = Modifier
                    .clickable(onClick = onClick)
                    .padding(vertical = 8.dp),
            )
        }
    }
}

/** 큰 전원 버튼 200dp. 꺼짐: 흰 원+회색 테두리+OFF, 켜짐: 주색 원+흰 아이콘+ON. */
@Composable
private fun BigPowerButton(on: Boolean, onClick: () -> Unit) {
    val colors = MaterialTheme.colorScheme
    val label = stringResource(if (on) R.string.home_power_off else R.string.home_power_on)
    Surface(
        onClick = onClick,
        shape = CircleShape,
        color = if (on) colors.primary else colors.surfaceContainerLowest,
        contentColor = if (on) colors.onPrimary else colors.onSurfaceVariant,
        border = if (on) null else BorderStroke(2.dp, colors.outline),
        modifier = Modifier
            .size(PowerHeroSize)
            .semantics(mergeDescendants = true) { contentDescription = label },
    ) {
        Box(modifier = Modifier.fillMaxSize()) {
            Icon(
                painter = painterResource(R.drawable.ic_power_line),
                contentDescription = null,
                modifier = Modifier
                    .align(Alignment.Center)
                    .size(88.dp),
            )
            Text(
                text = stringResource(if (on) R.string.home_power_label_on else R.string.home_power_label_off),
                style = PowerLabel.copy(letterSpacing = 0.08.em),
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .padding(bottom = 22.dp),
            )
        }
    }
}

/** 스크롤한 뒤 위에 고정되는 머리줄(88dp): 오른쪽에 상태·실행 시간, 왼쪽에 작은 전원 버튼. */
@Composable
private fun PinnedHeader(
    overlayEnabled: Boolean,
    startedAtMillis: Long?,
    onPowerClick: () -> Unit,
    modifier: Modifier = Modifier,
    clickable: Boolean = true,
) {
    val colors = MaterialTheme.colorScheme
    val dark = colors.background.luminance() < 0.5f
    val ring = if (dark) colors.primary.copy(alpha = 0.28f) else Color(0xFFFFDCC8)
    val label = stringResource(if (overlayEnabled) R.string.home_power_off else R.string.home_power_on)
    Column(modifier = modifier.height(HeaderHeight).background(colors.background)) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f)
                .padding(start = 20.dp, end = 20.dp, top = 20.dp, bottom = 16.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            Surface(
                onClick = onPowerClick,
                enabled = clickable,
                shape = CircleShape,
                color = if (overlayEnabled) colors.primary else colors.surfaceContainerLowest,
                contentColor = if (overlayEnabled) colors.onPrimary else colors.onSurfaceVariant,
                border = if (overlayEnabled) null else BorderStroke(2.dp, colors.outline),
                modifier = Modifier
                    .size(52.dp)
                    .then(if (overlayEnabled) Modifier.border(5.dp, ring, CircleShape) else Modifier)
                    .semantics(mergeDescendants = true) { contentDescription = label },
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        painter = painterResource(R.drawable.ic_power_line),
                        contentDescription = null,
                        modifier = Modifier.size(24.dp),
                    )
                }
            }
            Column(modifier = Modifier.weight(1f), horizontalAlignment = Alignment.End) {
                Text(
                    text = stringResource(if (overlayEnabled) R.string.home_status_on else R.string.home_status_off),
                    style = HeaderTitle,
                    color = colors.onSurface,
                )
                Spacer(Modifier.height(2.dp))
                if (overlayEnabled && startedAtMillis != null) {
                    ElapsedText(startedAtMillis, HeaderSub, colors.onSurfaceVariant)
                } else if (!overlayEnabled) {
                    Text(
                        text = stringResource(R.string.home_sub_off),
                        style = HeaderSub,
                        color = colors.onSurfaceVariant,
                    )
                }
            }
        }
        Box(modifier = Modifier.fillMaxWidth().height(1.dp).background(colors.surfaceVariant))
    }
}

/** 퀵 작업 제목+개수, 그 아래 가로로 넘기는 띠. */
@Composable
private fun QuickSection(quick: QuickState, onAddClick: () -> Unit) {
    Column {
        SectionHeader(
            title = stringResource(R.string.home_quick_title),
            count = "${quick.tasks.size}/$QUICK_MAX",
        )
        Spacer(Modifier.height(12.dp))
        QuickStrip(tasks = quick.tasks, canAdd = quick.canAdd, onAddClick = onAddClick)
    }
}

@Composable
private fun SectionHeader(title: String, count: String) {
    Row(
        verticalAlignment = Alignment.Bottom,
        modifier = Modifier.padding(horizontal = 20.dp),
    ) {
        Text(text = title, style = SectionTitle, color = MaterialTheme.colorScheme.onSurface)
        Spacer(Modifier.width(8.dp))
        Text(
            text = count,
            style = SectionCount,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(bottom = 3.dp),
        )
    }
}

/** 작업 목록 제목+개수, 그 아래 둥근 면 위에 한 줄 한 작업. */
@Composable
private fun TaskListSection(
    tasks: List<TaskWithWebViews>,
    quickFull: Boolean,
    onToggleQuick: (TaskWithWebViews) -> Unit,
) {
    val colors = MaterialTheme.colorScheme
    Column {
        SectionHeader(title = stringResource(R.string.home_tasks_title), count = tasks.size.toString())
        Spacer(Modifier.height(12.dp))
        Surface(
            shape = RoundedCornerShape(20.dp),
            color = colors.surfaceContainer,
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp),
        ) {
            Column {
                tasks.forEachIndexed { index, item ->
                    if (index > 0) {
                        Box(modifier = Modifier.fillMaxWidth().height(1.dp).background(colors.surfaceVariant))
                    }
                    TaskRow(item = item, quickFull = quickFull, onToggleQuick = { onToggleQuick(item) })
                }
            }
        }
    }
}

/** 작업 한 줄: 56dp 아이콘, 제목·설명 한 줄씩, 오른쪽 아래 유형 칩, 오른쪽 위 더보기. */
@Composable
private fun TaskRow(item: TaskWithWebViews, quickFull: Boolean, onToggleQuick: () -> Unit) {
    val colors = MaterialTheme.colorScheme
    var menuOpen by remember { mutableStateOf(false) }
    val isQuick = item.task.quickSlot != null
    val chipColor = if (item.task.type == TaskType.SPLIT) colors.tertiary else colors.primary
    val chipLabel = if (item.task.type == TaskType.SPLIT) R.string.task_type_split else R.string.task_type_webview
    Box(modifier = Modifier.fillMaxWidth().heightIn(min = 64.dp)) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 4.dp, top = 4.dp, bottom = 4.dp, end = 84.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            TaskIcon(item.task, size = 56.dp)
            Column(modifier = Modifier.weight(1f).padding(vertical = 10.dp)) {
                Text(
                    text = item.task.title,
                    style = RowTitle,
                    color = colors.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    text = describeShort(item),
                    style = RowSub,
                    color = colors.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.padding(top = 1.dp),
                )
            }
        }
        Surface(
            shape = RoundedCornerShape(8.dp),
            color = chipColor,
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .padding(end = 10.dp, bottom = 14.dp)
                .height(16.dp),
        ) {
            Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(horizontal = 7.dp)) {
                Text(text = stringResource(chipLabel), style = RowChip, color = Color.White)
            }
        }
        Box(modifier = Modifier.align(Alignment.TopEnd).padding(top = 6.dp, end = 8.dp)) {
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .size(28.dp)
                    .clickable(onClick = { menuOpen = true })
            ) {
                Icon(
                    painter = painterResource(R.drawable.ic_more_dots),
                    contentDescription = stringResource(R.string.home_task_more, item.task.title),
                    tint = colors.onSurfaceVariant,
                    modifier = Modifier.size(16.dp),
                )
            }
            DropdownMenu(expanded = menuOpen, onDismissRequest = { menuOpen = false }) {
                DropdownMenuItem(
                    text = {
                        Text(
                            stringResource(
                                if (isQuick) R.string.task_action_quick_remove else R.string.task_action_quick_add,
                            ),
                        )
                    },
                    enabled = isQuick || !quickFull,
                    onClick = {
                        menuOpen = false
                        onToggleQuick()
                    },
                )
            }
        }
    }
}

/** 오버레이를 켠 뒤 지난 시간. 1초마다 갱신한다. */
@Composable
private fun ElapsedText(startedAtMillis: Long, style: TextStyle, color: Color) {
    val now by produceState(initialValue = System.currentTimeMillis(), startedAtMillis) {
        while (true) {
            value = System.currentTimeMillis()
            delay(1_000)
        }
    }
    Text(
        text = stringResource(R.string.home_sub_on_running, formatElapsedClock(now - startedAtMillis)),
        style = style,
        color = color,
    )
}

@Preview(showBackground = true, heightDp = 760)
@Composable
private fun HomeOffPreview() {
    MoaTabTheme {
        HomeScreen(
            overlayEnabled = false,
            permissions = PermissionState(overlay = false, notification = true, batteryExempt = true),
            onPowerClick = {},
            onPermissionAction = {},
            quick = QuickState(),
            onPickQuickTask = {},
        )
    }
}

@Preview(showBackground = true, heightDp = 760)
@Composable
private fun HomeOnDarkPreview() {
    MoaTabTheme(darkTheme = true) {
        HomeScreen(
            overlayEnabled = true,
            permissions = PermissionState(overlay = true, notification = true, batteryExempt = true),
            onPowerClick = {},
            onPermissionAction = {},
            quick = QuickState(),
            onPickQuickTask = {},
            startedAtMillis = System.currentTimeMillis() - 5_412_000,
        )
    }
}
