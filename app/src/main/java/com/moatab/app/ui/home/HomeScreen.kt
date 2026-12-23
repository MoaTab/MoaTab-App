package com.moatab.app.ui.home

import com.moatab.app.ui.common.showsAdTile
import com.moatab.app.ui.common.AdTile
import com.moatab.app.ui.tasks.TaskListViewModel
import com.moatab.app.ui.tasks.TaskActions
import androidx.compose.ui.layout.boundsInWindow
import androidx.compose.ui.geometry.Rect
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.ui.util.lerp
import androidx.compose.ui.unit.toOffset
import androidx.compose.ui.unit.center
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.layout
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.geometry.Offset
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.ui.draw.clip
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
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.requiredSize
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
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
import androidx.compose.ui.graphics.Color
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
import com.moatab.app.data.settings.QuickBarSide
import com.moatab.app.ui.theme.Radii
import com.moatab.app.ui.theme.TightSpacing
import com.moatab.app.ui.theme.CssLineHeight
import com.moatab.app.data.local.TaskType
import com.moatab.app.data.local.TaskWithWebViews
import com.moatab.app.overlay.OverlayService
import com.moatab.app.permission.AppPermission
import com.moatab.app.permission.PermissionState
import com.moatab.app.permission.rememberPermissionRequester
import com.moatab.app.ui.tasks.TaskIcon
import com.moatab.app.ui.tasks.TaskRow
import com.moatab.app.ui.tasks.describeShort
import com.moatab.app.ui.theme.MoaTabTheme
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

// 캔버스 "홈" 디자인(390x844)의 글자 수치를 그대로 옮긴 스타일.
private fun type(size: Int, line: Int, weight: FontWeight) =
    TextStyle(fontSize = size.sp, lineHeight = line.sp, lineHeightStyle = CssLineHeight, fontWeight = weight)

private val BannerText = type(15, 20, FontWeight.SemiBold)
private val BannerAction = type(14, 20, FontWeight.SemiBold)
private val PowerLabel = type(16, 20, FontWeight.SemiBold)
private val HeroTitle = type(22, 28, FontWeight.SemiBold).copy(letterSpacing = TightSpacing)
private val HeroSub = type(14, 20, FontWeight.Normal)
private val HintText = type(12, 16, FontWeight.Normal)
private val HeaderTitle = type(17, 22, FontWeight.SemiBold)
private val HeaderSub = type(13, 18, FontWeight.Normal)
private val SectionTitle = type(16, 24, FontWeight.SemiBold)
private val SectionCount = type(13, 18, FontWeight.Normal)
private val QuickLabel = type(13, 16, FontWeight.SemiBold)

private val HeaderHeight = 88.dp
/** 큰 버튼 200dp 둘레의 움푹한 테두리까지. */
private val PowerRim = 236.dp

@Composable
fun HomeRoute(onEditTask: (Long) -> Unit, viewModel: HomeViewModel = hiltViewModel()) {
    val context = LocalContext.current
    val enabled by viewModel.overlayEnabled.collectAsStateWithLifecycle()
    val permissions by viewModel.permissions.collectAsStateWithLifecycle()
    val quick by viewModel.quickState.collectAsStateWithLifecycle()
    val startedAt by viewModel.overlayStartedAt.collectAsStateWithLifecycle()
    val side by viewModel.quickBarSide.collectAsStateWithLifecycle()
    val requestPermission = rememberPermissionRequester()
    // 작업의 더보기 메뉴는 작업 목록 탭과 같은 동작을 쓴다.
    val tasksViewModel: TaskListViewModel = hiltViewModel()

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
        onRunQuickTask = { item ->
            if (!permissions.overlay) {
                requestPermission(AppPermission.OVERLAY)
            } else {
                viewModel.setOverlayEnabled(true)
                OverlayService.run(context, item.task.id)
            }
        },
        onDeleteTask = tasksViewModel::delete,
        onEditTask = { onEditTask(it.task.id) },
        startedAtMillis = startedAt,
        quickBarSide = side,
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
    onRunQuickTask: (TaskWithWebViews) -> Unit = {},
    onDeleteTask: (TaskWithWebViews) -> Unit = {},
    onEditTask: (TaskWithWebViews) -> Unit = {},
    startedAtMillis: Long? = null,
    quickBarSide: QuickBarSide = QuickBarSide.RIGHT,
) {
    var showPicker by rememberSaveable { mutableStateOf(false) }
    var selectedId by remember { mutableStateOf<Long?>(null) }
    // 더보기 메뉴를 누른 타일 곁에 띄우려고 버튼 위치(창 기준)를 기억한다.
    val moreBounds = remember { mutableMapOf<Long, Rect>() }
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

        // 큰 버튼과 머리줄의 작은 버튼 사이를 스크롤 위치대로 잇는다(0 = 큰 버튼, 1 = 머리줄).
        fun fraction() = (scrollState.value.toFloat() / snapPx).coerceIn(0f, 1f)
        var screenOrigin by remember { mutableStateOf(Offset.Zero) }
        // 스크롤하지 않았을 때 큰 버튼의 가운데.
        var heroCenter by remember { mutableStateOf(Offset.Unspecified) }

        Column(
            modifier = Modifier
                .fillMaxSize()
                .onGloballyPositioned { screenOrigin = it.positionInRoot() }
                .verticalScroll(scrollState),
        ) {
            HeroSection(
                fraction = ::fraction,
                onButtonPlaced = { center -> heroCenter = center - screenOrigin + Offset(0f, scrollState.value.toFloat()) },
                overlayEnabled = overlayEnabled,
                permissions = permissions,
                onPowerClick = onPowerClick,
                onPermissionAction = onPermissionAction,
                startedAtMillis = startedAtMillis,
                quickBarSide = quickBarSide,
                showAd = quick.all.isNotEmpty() && showsAdTile(),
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
                    onRun = onRunQuickTask,
                    onRemove = { onRemoveQuickTask(it.task.id) },
                )
                // 광고는 작업이 있을 때만, 퀵 작업과 작업 목록 사이에 하나.
                if (quick.all.isNotEmpty() && showsAdTile()) {
                    Spacer(Modifier.height(16.dp))
                    AdTile(Modifier.padding(horizontal = 20.dp))
                    Spacer(Modifier.height(24.dp))
                } else {
                    Spacer(Modifier.height(28.dp))
                }
                TaskListSection(
                    tasks = quick.all,
                    onMore = { selectedId = it },
                    onMorePlaced = { id, bounds -> moreBounds[id] = bounds },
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
            buttonAlpha = { if (fraction() >= 1f) 1f else 0f },
        )

        // 옮겨 가는 동안에만 보이는 버튼 그림. 가면서 작아지고 글자는 먼저 사라진다.
        if (heroCenter != Offset.Unspecified) {
            BigPowerButton(
                on = overlayEnabled,
                onClick = onPowerClick,
                interactive = false,
                labelAlpha = { (1f - fraction() * 3f).coerceIn(0f, 1f) },
                modifier = Modifier
                    // 가운데가 화면 왼쪽 위(0, 0)에 오게 놓고, 아래에서 옮긴다.
                    .layout { measurable, constraints ->
                        val placeable = measurable.measure(constraints)
                        layout(0, 0) { placeable.place(-placeable.width / 2, -placeable.height / 2) }
                    }
                    .graphicsLayer {
                        val t = fraction()
                        val eased = FastOutSlowInEasing.transform(t)
                        alpha = if (t > 0f && t < 1f) 1f else 0f
                        translationX = lerp(heroCenter.x, HeaderButtonX.toPx(), eased)
                        translationY = lerp(heroCenter.y, HeaderButtonY.toPx(), t)
                        val scale = lerp(1f, HEADER_BUTTON_SCALE, eased)
                        scaleX = scale
                        scaleY = scale
                    },
            )
        }

        TaskActions(
            tasks = quick.all,
            groups = emptyList(),
            selectedId = selectedId,
            anchor = selectedId?.let { moreBounds[it] } ?: Rect.Zero,
            quickFull = !quick.canAdd,
            onDismiss = { selectedId = null },
            onRun = onRunQuickTask,
            onToggleQuick = { item ->
                if (item.task.quickSlot != null) onRemoveQuickTask(item.task.id) else onPickQuickTask(item.task.id)
            },
            onDelete = onDeleteTask,
            onEdit = onEditTask,
            onMoveTask = null,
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
    quickBarSide: QuickBarSide,
    showAd: Boolean,
    onHintClick: () -> Unit,
    fraction: () -> Float,
    onButtonPlaced: (center: Offset) -> Unit,
    modifier: Modifier = Modifier,
) {
    // 아래 글자들은 버튼보다 빨리 올라와 겹치므로 먼저 흐려진다.
    val fadeOut = Modifier.graphicsLayer { alpha = (1f - fraction() * 3f).coerceIn(0f, 1f) }
    val colors = MaterialTheme.colorScheme
    Box(modifier = modifier) {
        Column(
            modifier = Modifier
                .align(Alignment.TopCenter)
                .fillMaxWidth()
                .padding(start = 16.dp, end = 16.dp, top = 24.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            // 광고는 맨 위. 권한 알림은 그 아래 12dp 에 떠서 광고를 덮지 않는다.
            if (showAd) AdTile(Modifier.padding(bottom = 4.dp))
            permissions.missing.forEach { permission ->
                PermissionBanner(permission = permission, onClick = { onPermissionAction(permission) })
            }
        }

        // 전원 버튼 덩어리는 늘 화면 세로 가운데(켜짐/꺼짐에서 위치 동일).
        Column(
            // 테두리(18dp)는 배치에 넣지 않는다. 가운데는 200dp 버튼 기준.
            modifier = Modifier.align(Alignment.Center).offset(y = (-9).dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            BigPowerButton(
                on = overlayEnabled,
                onClick = onPowerClick,
                modifier = Modifier
                    .onGloballyPositioned { onButtonPlaced(it.positionInRoot() + it.size.center.toOffset()) }
                    // 스크롤이 시작되면 옮겨 가는 그림이 대신한다.
                    .graphicsLayer { alpha = if (fraction() == 0f) 1f else 0f },
            )
            // 버튼과 글자 사이 58dp 에서 테두리 폭 18dp 를 뺀다.
            Spacer(Modifier.height(40.dp))
            Text(
                text = stringResource(if (overlayEnabled) R.string.home_status_on else R.string.home_status_off),
                style = HeroTitle,
                color = colors.onSurface,
                textAlign = TextAlign.Center,
                modifier = fadeOut,
            )
            Spacer(Modifier.height(6.dp))
            Box(modifier = fadeOut.height(20.dp), contentAlignment = Alignment.Center) {
                if (overlayEnabled) {
                    if (startedAtMillis != null) {
                        val side = stringResource(
                            if (quickBarSide == QuickBarSide.LEFT) R.string.home_sub_side_left else R.string.home_sub_side_right,
                        )
                        ElapsedText(startedAtMillis, HeroSub, colors.onSurfaceVariant, suffix = side)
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
                .padding(bottom = 12.dp)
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

/** 빠진 권한 하나당 한 줄 배너: 빨간 원 속 경고 아이콘, 문구, '설정'. */
@Composable
private fun PermissionBanner(permission: AppPermission, onClick: () -> Unit) {
    val colors = MaterialTheme.colorScheme
    val message = when (permission) {
        AppPermission.OVERLAY -> R.string.banner_overlay
        AppPermission.NOTIFICATION -> R.string.banner_notification
        AppPermission.BATTERY -> R.string.banner_battery
    }
    Surface(
        shape = RoundedCornerShape(Radii.card),
        color = colors.surfaceContainerLow,
        border = BorderStroke(1.dp, MoaTabTheme.extraColors.outlineStrong),
        modifier = Modifier
            .fillMaxWidth()
            .height(64.dp),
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

/** 머리줄 작은 버튼의 가운데와, 큰 버튼(200dp)에 대한 크기 비. */
private val HeaderButtonX = 46.dp
private val HeaderButtonY = 45.5.dp
private const val HEADER_BUTTON_SCALE = 52f / 200f

/** 큰 전원 버튼 200dp. 꺼짐은 튀어나온 회색, 켜짐은 눌린 주색. */
@Composable
private fun BigPowerButton(
    on: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    interactive: Boolean = true,
    labelAlpha: () -> Float = { 1f },
) {
    PowerButton(
        modifier = modifier,
        interactive = interactive,
        on = on,
        label = stringResource(if (on) R.string.home_power_off else R.string.home_power_on),
        onClick = onClick,
        rim = PowerRim,
        button = 200.dp,
        innerInset = 14.dp,
        shadowScale = 1f,
    ) { contentColor ->
        Icon(
            painter = painterResource(R.drawable.ic_power_line),
            contentDescription = null,
            tint = contentColor,
            modifier = Modifier.size(88.dp),
        )
        Text(
            text = stringResource(if (on) R.string.home_power_label_on else R.string.home_power_label_off),
            style = PowerLabel.copy(letterSpacing = 0.08.em),
            color = contentColor,
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .padding(bottom = 22.dp)
                .graphicsLayer { alpha = labelAlpha() },
        )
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
    buttonAlpha: () -> Float = { 1f },
) {
    val colors = MaterialTheme.colorScheme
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
            // 52dp 버튼 둘레의 테두리 5dp 는 배치에서 뺀다.
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier.size(52.dp).graphicsLayer { alpha = buttonAlpha() },
            ) {
                PowerButton(
                    on = overlayEnabled,
                    label = label,
                    onClick = onPowerClick,
                    enabled = clickable,
                    rim = 62.dp,
                    button = 52.dp,
                    innerInset = 4.dp,
                    shadowScale = 0.3f,
                    modifier = Modifier.requiredSize(62.dp),
                ) { contentColor ->
                    Icon(
                        painter = painterResource(R.drawable.ic_power_line),
                        contentDescription = null,
                        tint = contentColor,
                        modifier = Modifier.size(24.dp),
                    )
                }
            }
            Column(modifier = Modifier.weight(1f), horizontalAlignment = Alignment.Start) {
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
        Box(modifier = Modifier.fillMaxWidth().height(1.dp).background(colors.outlineVariant))
    }
}

/** 퀵 작업 제목+개수, 그 아래 가로로 넘기는 띠. */
@Composable
private fun QuickSection(
    quick: QuickState,
    onAddClick: () -> Unit,
    onRun: (TaskWithWebViews) -> Unit,
    onRemove: (TaskWithWebViews) -> Unit,
) {
    Column {
        SectionHeader(
            title = stringResource(R.string.home_quick_title),
            count = if (quick.premium) "${quick.tasks.size}" else "${quick.tasks.size}/$QUICK_MAX",
        )
        Spacer(Modifier.height(12.dp))
        QuickStrip(
            tasks = quick.tasks,
            canAdd = quick.canAdd,
            onAddClick = onAddClick,
            onRun = onRun,
            onRemove = onRemove,
        )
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

/** 작업 목록 제목+개수, 그 아래 카드 하나에 줄마다 1dp 선. */
@Composable
private fun TaskListSection(
    tasks: List<TaskWithWebViews>,
    onMore: (Long) -> Unit,
    onMorePlaced: (Long, Rect) -> Unit,
) {
    Column {
        SectionHeader(title = stringResource(R.string.home_tasks_title), count = tasks.size.toString())
        Spacer(Modifier.height(12.dp))
        val cardShape = RoundedCornerShape(Radii.card)
        Column(
            modifier = Modifier
                .padding(horizontal = 20.dp)
                .clip(cardShape)
                .background(MaterialTheme.colorScheme.surfaceContainerLow)
                .border(1.dp, MaterialTheme.colorScheme.outlineVariant, cardShape),
        ) {
            tasks.forEachIndexed { index, item ->
                val id = item.task.id
                TaskRow(
                    item = item,
                    subtitle = describeShort(item),
                    onMore = { onMore(id) },
                    onClick = { onMore(id) },
                    card = false,
                    divider = index > 0,
                    moreModifier = Modifier.onGloballyPositioned { onMorePlaced(id, it.boundsInWindow()) },
                )
            }
        }
    }
}

/** 오버레이를 켠 뒤 지난 시간. 1초마다 갱신한다. */
@Composable
private fun ElapsedText(startedAtMillis: Long, style: TextStyle, color: Color, suffix: String = "") {
    val now by produceState(initialValue = System.currentTimeMillis(), startedAtMillis) {
        while (true) {
            value = System.currentTimeMillis()
            delay(1_000)
        }
    }
    Text(
        text = stringResource(R.string.home_sub_on_running, formatElapsedClock(now - startedAtMillis)) + suffix,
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
