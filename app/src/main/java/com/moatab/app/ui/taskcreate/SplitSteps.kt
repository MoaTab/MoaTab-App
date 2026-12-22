package com.moatab.app.ui.taskcreate

import android.graphics.Bitmap
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.moatab.app.R
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.asComposePath
import androidx.compose.ui.graphics.StrokeJoin
import android.graphics.Matrix as AndroidMatrix
import android.graphics.drawable.AdaptiveIconDrawable
import com.moatab.app.ui.theme.MoaTabTheme
import com.moatab.app.ui.theme.Radii
import com.moatab.app.ui.theme.TightSpacing
import com.moatab.app.ui.theme.CssLineHeight
import com.moatab.app.apps.InstalledApp
import com.moatab.app.apps.filterByQuery
import kotlin.math.roundToInt

private const val PAGE_COLUMNS = 4
private const val PAGE_ROWS = 4
private const val PAGE_SIZE = PAGE_COLUMNS * PAGE_ROWS

private val SearchText = TextStyle(fontSize = 15.sp, fontWeight = FontWeight.SemiBold)
private val AppLabel = TextStyle(fontSize = 12.sp, lineHeight = 16.sp, lineHeightStyle = CssLineHeight, fontWeight = FontWeight.Normal)
private val BadgeText = TextStyle(fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
private val RatioLabel = TextStyle(fontSize = 14.sp, fontWeight = FontWeight.SemiBold)
private val PaneName = TextStyle(fontSize = 15.sp, fontWeight = FontWeight.SemiBold)
private val PanePercent = TextStyle(fontSize = 12.sp)

/** 앱 아이콘·이름·비율을 세로로 쌓을 수 있는 칸 높이. */
private val PANE_STACKED_MIN = 140.dp

/**
 * 화면 분할 2단계: 설치된 앱 격자에서 최대 2개를 고른다. 먼저 누른 앱이 위(1), 다음이 아래(2).
 * 고른 앱을 다시 누르면 빠진다. 격자는 한 면에 4x4 이고 옆으로 넘긴다.
 */
@Composable
internal fun SplitAppStep(
    draft: TaskDraft,
    apps: List<InstalledApp>,
    loadIcon: suspend (String) -> Bitmap?,
    onToggleApp: (InstalledApp) -> Unit,
    onConfirm: () -> Unit,
    onPrevious: () -> Unit,
) {
    val colors = MaterialTheme.colorScheme
    var query by remember { mutableStateOf("") }
    val shown = remember(apps, query) { apps.filterByQuery(query) }
    val pages = remember(shown) { shown.chunked(PAGE_SIZE).ifEmpty { listOf(emptyList()) } }
    val pagerState = rememberPagerState(pageCount = { pages.size })
    val selectedCount = listOfNotNull(draft.splitTop, draft.splitBottom).size
    Column(modifier = Modifier.fillMaxSize()) {
        StepTitleRich(
            title = R.string.task_split_apps_title,
            subtitle = buildAnnotatedString {
                append(stringResource(R.string.task_split_apps_subtitle))
                append(" · ")
                withStyle(SpanStyle(color = colors.onSurface, fontWeight = FontWeight.SemiBold)) {
                    append("$selectedCount/2")
                }
            },
        )
        Box(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .background(MoaTabTheme.extraColors.panel, RoundedCornerShape(Radii.card))
                .clip(RoundedCornerShape(Radii.card)),
        ) {
            BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
                // 검색창(12+44)과 아래 점(16+6) 사이에 4줄이 들어가게 한다. 좁으면 줄 간격을 줄인다. 마지막 줄은 칸과 이름 높이(76)만 차지한다.
                val rowHeight = minOf(100.dp, (maxHeight - 78.dp - 28.dp - 76.dp) / (PAGE_ROWS - 1))
                HorizontalPager(
                    state = pagerState,
                    verticalAlignment = Alignment.Top,
                    modifier = Modifier.fillMaxSize(),
                ) { page ->
                    Column(modifier = Modifier.padding(start = 8.dp, end = 8.dp, top = 78.dp)) {
                        pages[page].chunked(PAGE_COLUMNS).forEach { row ->
                            Row(modifier = Modifier.height(rowHeight)) {
                                row.forEach { app ->
                                    Box(modifier = Modifier.weight(1f), contentAlignment = Alignment.TopCenter) {
                                        AppCell(
                                            app = app,
                                            order = when (app.packageName) {
                                                draft.splitTop?.packageName -> 1
                                                draft.splitBottom?.packageName -> 2
                                                else -> 0
                                            },
                                            loadIcon = loadIcon,
                                            onClick = { onToggleApp(app) },
                                        )
                                    }
                                }
                                repeat(PAGE_COLUMNS - row.size) { Spacer(Modifier.weight(1f)) }
                            }
                        }
                    }
                }
            }
            // 검색창(위에 떠 있다)
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier
                    .padding(start = 12.dp, end = 12.dp, top = 12.dp)
                    .fillMaxWidth()
                    .height(44.dp)
                    .background(colors.surfaceContainerLowest, RoundedCornerShape(22.dp))
                    .padding(horizontal = 20.dp),
            ) {
                Box(modifier = Modifier.weight(1f)) {
                    if (query.isEmpty()) {
                        Text(
                            text = stringResource(R.string.task_split_search),
                            style = SearchText,
                            color = colors.onSurfaceVariant,
                        )
                    }
                    BasicTextField(
                        value = query,
                        onValueChange = { query = it },
                        singleLine = true,
                        textStyle = SearchText.copy(color = colors.onSurface),
                        cursorBrush = SolidColor(colors.primary),
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
                Icon(
                    painter = painterResource(R.drawable.ic_search_line),
                    contentDescription = null,
                    tint = colors.onSurfaceVariant,
                    modifier = Modifier.size(20.dp),
                )
            }
            // 페이지 표시
            Row(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .padding(bottom = 16.dp),
            ) {
                repeat(pages.size) { index ->
                    val active = index == pagerState.currentPage
                    Box(
                        modifier = Modifier
                            .size(width = if (active) 18.dp else 6.dp, height = 6.dp)
                            .background(if (active) colors.primary else colors.outline, RoundedCornerShape(3.dp)),
                    )
                }
            }
        }
        Spacer(Modifier.height(29.dp))
        BottomButton(
            text = R.string.onboarding_next,
            enabled = draft.appsReady,
            onClick = onConfirm,
            onPrevious = onPrevious,
        )
    }
}

/** 앱 하나: 54dp 아이콘(모양은 기기가 정한 그대로), 고르면 그 모양을 따라 주색 3dp 고리와 순서 배지(1, 2), 아래에 이름. */
@Composable
private fun AppCell(app: InstalledApp, order: Int, loadIcon: suspend (String) -> Bitmap?, onClick: () -> Unit) {
    val colors = MaterialTheme.colorScheme
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(0.dp),
        modifier = Modifier
            .offset(y = (-6).dp)
            .clickable(onClick = onClick),
    ) {
        // 순서 배지가 칸 위로 6dp 튀어나오므로 둘레에 6dp 여유를 둔다(칸 자체의 위치는 그대로).
        Box(modifier = Modifier.padding(6.dp)) {
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .size(54.dp)
                    .drawBehind {
                        // 고른 앱 고리: 칸 바깥으로 3dp.
                        if (order > 0) {
                            val mask = AndroidMatrix().run {
                                setScale(size.width / MASK_SIZE, size.height / MASK_SIZE)
                                android.graphics.Path(iconMask).also { it.transform(this) }
                            }
                            // 모양 둘레를 6dp 로 그리면 바깥쪽 3dp 만 아이콘 밖으로 보인다.
                            drawPath(
                                mask.asComposePath(),
                                colors.primary,
                                style = Stroke(6.dp.toPx(), join = StrokeJoin.Round),
                            )
                        }
                    },
            ) {
                AppIcon(app.packageName, loadIcon)
            }
            if (order > 0) {
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .size(22.dp)
                        .background(colors.background, CircleShape)
                        .padding(2.dp)
                        .background(colors.primary, CircleShape),
                ) {
                    Text(text = order.toString(), style = BadgeText, color = colors.onPrimary)
                }
            }
        }
        Text(
            text = app.label,
            style = AppLabel,
            color = colors.onSurface,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            textAlign = TextAlign.Center,
            modifier = Modifier.width(78.dp),
        )
    }
}

/** 설치된 앱의 아이콘. 불러오는 동안은 빈 칸이다. */
@Composable
private fun AppIcon(packageName: String, loadIcon: suspend (String) -> Bitmap?) {
    val image by produceState<ImageBitmap?>(initialValue = null, packageName) {
        value = loadIcon(packageName)?.asImageBitmap()
    }
    val bitmap = image
    if (bitmap != null) {
        Image(bitmap = bitmap, contentDescription = null, modifier = Modifier.fillMaxSize())
    }
}

/** 기기가 앱 아이콘을 자르는 모양(100x100 좌표). 고른 앱의 고리를 이 모양대로 그린다. */
private val iconMask: android.graphics.Path by lazy { AdaptiveIconDrawable(null, null).iconMask }
private const val MASK_SIZE = 100f

/** 설명에 굵은 부분이 있는 단계 제목(2단계 '1/2'). */
@Composable
internal fun StepTitleRich(title: Int, subtitle: AnnotatedString) {
    Column(modifier = Modifier.padding(top = 12.dp, bottom = 45.dp)) {
        Text(
            text = stringResource(title),
            style = TextStyle(fontSize = 24.sp, letterSpacing = TightSpacing, lineHeight = 32.sp, lineHeightStyle = CssLineHeight, fontWeight = FontWeight.SemiBold),
            color = MaterialTheme.colorScheme.onSurface,
        )
        Text(
            text = subtitle,
            style = TextStyle(fontSize = 14.sp, lineHeight = 20.sp, lineHeightStyle = CssLineHeight),
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(top = 6.dp),
        )
    }
}

/**
 * 화면 분할 3단계: 화면 전체 폭으로 위·아래 앱이 비율대로 나뉘어 보이고, 가운데 분할선을 끌어 비율을 정한다.
 * 위에 현재 비율(`50 : 50`)과 위아래 바꾸기·초기화 버튼.
 */
@Composable
internal fun SplitRatioStep(
    draft: TaskDraft,
    loadIcon: suspend (String) -> Bitmap?,
    onRatioChange: (Float) -> Unit,
    onSwap: () -> Unit,
    onReset: () -> Unit,
    onNext: () -> Unit,
    onPrevious: () -> Unit,
) {
    val colors = MaterialTheme.colorScheme
    val ratio = draft.splitRatio
    val top = (ratio * 100).roundToInt()
    Column(modifier = Modifier.fillMaxSize()) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 20.dp, end = 20.dp, top = 6.dp)
                .height(44.dp),
        ) {
            Text(
                text = buildAnnotatedString {
                    append(stringResource(R.string.task_split_ratio_current))
                    append(" ")
                    withStyle(SpanStyle(color = colors.onSurface, fontWeight = FontWeight.SemiBold)) {
                        append("$top : ${100 - top}")
                    }
                },
                style = RatioLabel,
                color = colors.onSurfaceVariant,
                modifier = Modifier.weight(1f),
            )
            RoundIconButton(R.drawable.ic_swap_vert, stringResource(R.string.task_split_swap), onSwap)
            RoundIconButton(R.drawable.ic_reset_line, stringResource(R.string.task_split_reset), onReset)
        }
        Spacer(Modifier.height(8.dp))
        SplitPreview(
            top = draft.splitTop,
            bottom = draft.splitBottom,
            loadIcon = loadIcon,
            ratio = ratio,
            onRatioChange = onRatioChange,
            modifier = Modifier.weight(1f),
        )
        Spacer(Modifier.height(16.dp))
        Box(modifier = Modifier.padding(horizontal = 20.dp)) {
            BottomButton(
                text = R.string.onboarding_next,
                enabled = true,
                onClick = onNext,
                onPrevious = onPrevious,
            )
        }
    }
}

@Composable
internal fun RoundIconButton(icon: Int, label: String, onClick: () -> Unit) {
    val colors = MaterialTheme.colorScheme
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(Radii.card),
        color = Color.Transparent,
        border = androidx.compose.foundation.BorderStroke(1.dp, MoaTabTheme.extraColors.outlineStrong),
        modifier = Modifier.size(40.dp),
    ) {
        Box(contentAlignment = Alignment.Center) {
            Icon(
                painter = painterResource(icon),
                contentDescription = label,
                tint = colors.onSurface,
                modifier = Modifier.size(20.dp),
            )
        }
    }
}

/** 위(흰색)·아래(회색) 칸과 가운데 어두운 분할선. 화면 아무 데나 위아래로 끌면 비율이 바뀐다(10~90%). */
@Composable
private fun SplitPreview(
    top: InstalledApp?,
    bottom: InstalledApp?,
    loadIcon: suspend (String) -> Bitmap?,
    ratio: Float,
    onRatioChange: (Float) -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = MaterialTheme.colorScheme
    val dividerHeight = 14.dp
    var totalPx by remember { mutableFloatStateOf(0f) }
    val dividerPx = with(LocalDensity.current) { dividerHeight.toPx() }
    val lineColor = MoaTabTheme.extraColors.outlineStrong
    val dark = colors.background.luminance() < 0.5f
    val currentRatio by androidx.compose.runtime.rememberUpdatedState(ratio)
    val currentOnChange by androidx.compose.runtime.rememberUpdatedState(onRatioChange)
    Box(
        modifier = modifier
            .fillMaxWidth()
            .background(MoaTabTheme.extraColors.panel)
            .drawBehind {
                drawLine(lineColor, Offset(0f, 0f), Offset(size.width, 0f), 1.dp.toPx())
                drawLine(lineColor, Offset(0f, size.height), Offset(size.width, size.height), 1.dp.toPx())
            }
            .padding(vertical = 1.dp)
            .onSizeChanged { totalPx = it.height.toFloat() }
            .pointerInput(totalPx) {
                var dragged = 0f
                detectVerticalDragGestures(onDragStart = { dragged = currentRatio }) { change, dragAmount ->
                    change.consume()
                    val room = totalPx - dividerPx
                    if (room > 0f) {
                        dragged += dragAmount / room
                        currentOnChange(dragged)
                    }
                }
            },
    ) {
        Column(modifier = Modifier.fillMaxSize()) {
            Pane(
                app = top,
                loadIcon = loadIcon,
                percent = (ratio * 100).roundToInt(),
                color = colors.surfaceContainerLowest,
                shape = RoundedCornerShape(bottomStart = 12.dp, bottomEnd = 12.dp),
                modifier = Modifier.weight(ratio),
            )
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(dividerHeight)
                    .background(if (dark) Color(0xFF1A1A1C) else colors.onSurface),
            ) {
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    repeat(3) {
                        Box(modifier = Modifier.size(4.dp).background(if (dark) colors.outline else Color(0xFF8E8E93), CircleShape))
                    }
                }
            }
            Pane(
                app = bottom,
                loadIcon = loadIcon,
                percent = ((1f - ratio) * 100).roundToInt(),
                color = colors.surfaceVariant,
                shape = RoundedCornerShape(topStart = 12.dp, topEnd = 12.dp),
                modifier = Modifier.weight(1f - ratio),
                handle = true,
            )
        }
    }
}

@Composable
private fun Pane(
    app: InstalledApp?,
    loadIcon: suspend (String) -> Bitmap?,
    percent: Int,
    color: Color,
    shape: RoundedCornerShape,
    modifier: Modifier = Modifier,
    handle: Boolean = false,
) {
    val colors = MaterialTheme.colorScheme
    BoxWithConstraints(
        contentAlignment = Alignment.Center,
        modifier = modifier
            .fillMaxWidth()
            .clip(shape)
            .background(color),
    ) {
        val name = @Composable {
            Text(
                text = app?.label.orEmpty(),
                style = PaneName,
                color = colors.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
        val share = @Composable {
            Text(text = "$percent%", style = PanePercent, color = colors.onSurfaceVariant)
        }
        if (maxHeight >= PANE_STACKED_MIN) {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Box(modifier = Modifier.size(56.dp)) {
                    if (app != null) AppIcon(app.packageName, loadIcon)
                }
                name()
                share()
            }
        } else {
            // 칸이 낮으면 아이콘이 잘리므로 이름과 비율만 한 줄로 둔다.
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.padding(horizontal = 20.dp).padding(top = if (handle) 10.dp else 0.dp),
            ) {
                Box(modifier = Modifier.weight(1f, fill = false)) { name() }
                share()
            }
        }
        if (handle) {
            Box(
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .padding(top = 10.dp)
                    .size(width = 44.dp, height = 4.dp)
                    .background(colors.primary, RoundedCornerShape(3.dp)),
            )
        }
    }
}
