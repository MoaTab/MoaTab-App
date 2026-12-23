package com.moatab.app.ui.taskcreate

import com.moatab.app.overlay.FOLD_FLING_DP
import com.moatab.app.overlay.FoldTracker
import android.os.SystemClock
import com.moatab.app.overlay.PopupIconSize
import com.moatab.app.overlay.foldScale
import com.moatab.app.overlay.foldAlpha
import kotlinx.coroutines.launch
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.animate
import androidx.compose.animation.core.Animatable
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.contentDescription
import com.moatab.app.overlay.PopupIconMargin
import com.moatab.app.overlay.PopupIcon
import com.moatab.app.overlay.FOLD_REACH_DP
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.BiasAlignment
import com.moatab.app.ui.theme.Sizes
import androidx.compose.ui.unit.DpSize
import android.annotation.SuppressLint
import android.graphics.Bitmap
import android.view.MotionEvent
import android.view.View
import android.view.ViewGroup
import android.webkit.WebChromeClient
import android.webkit.WebResourceRequest
import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.systemBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.scale
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.drawOutline
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.compose.ui.zIndex
import com.moatab.app.R
import com.moatab.app.data.local.OverlayDisplay
import com.moatab.app.ui.theme.CssLineHeight
import com.moatab.app.ui.theme.MoaTabTheme
import com.moatab.app.ui.theme.Radii
import com.moatab.app.ui.theme.openBorder
import com.moatab.app.web.MIN_PAGE_WIDTH_DP
import com.moatab.app.web.ScaledPageLayout
import kotlin.math.roundToInt
import kotlinx.coroutines.delay

private val RowLabel = TextStyle(fontSize = 16.sp, fontWeight = FontWeight.SemiBold)
private val AddButtonText = TextStyle(fontSize = 14.sp, fontWeight = FontWeight.SemiBold)
private val EmptyTitle = TextStyle(fontSize = 15.sp, fontWeight = FontWeight.SemiBold)
private val EmptyBody = TextStyle(fontSize = 13.sp, lineHeight = 19.sp, lineHeightStyle = CssLineHeight)
private val CardName = TextStyle(fontSize = 15.sp, lineHeight = 20.sp, lineHeightStyle = CssLineHeight, fontWeight = FontWeight.SemiBold)
private val CardUrl = TextStyle(fontSize = 12.sp, lineHeight = 16.sp, lineHeightStyle = CssLineHeight)
private val CardLetter = TextStyle(fontSize = 17.sp, fontWeight = FontWeight.SemiBold)
private val SegmentText = TextStyle(fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
private val BarUrl = TextStyle(fontSize = 11.sp)
private val CanvasUrl = TextStyle(fontSize = 12.sp, fontFamily = FontFamily.Monospace)
private val UrlFieldText = TextStyle(fontSize = 14.sp)
private val ChipText = TextStyle(fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
private val ChipLetter = TextStyle(fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
private val MoveHintText = TextStyle(fontSize = 11.sp, fontWeight = FontWeight.SemiBold)

private val DisplayOrder = listOf(OverlayDisplay.BOTTOM_SHEET, OverlayDisplay.DRAWER, OverlayDisplay.POPUP)

private fun OverlayDisplay.segmentLabel(): Int = when (this) {
    OverlayDisplay.BOTTOM_SHEET -> R.string.overlay_display_bottom_sheet
    OverlayDisplay.DRAWER -> R.string.overlay_display_drawer_edge
    OverlayDisplay.POPUP -> R.string.overlay_display_popup
}

// ---- 2단계: 웹뷰 목록 ----

/**
 * 웹 작업 2단계: 웹뷰를 최대 3개 더하고 각각의 표시 방식(바텀시트 / 에지 드로어 / 팝업)을 고른다.
 * 옆으로 넘기는 카드(이름·주소·지우기, 실제 웹 페이지를 넣은 표시 방식 미리보기, 방식 고르기).
 * 3개가 차기 전에는 맨 끝에 점선 추가 칸이 있고, 그 칸을 눌러도 주소를 고른다.
 */
@Composable
internal fun WebSettingsStep(
    draft: TaskDraft,
    onAdd: () -> Unit,
    onRemove: (Int) -> Unit,
    onDisplayChange: (Int, OverlayDisplay) -> Unit,
    onNext: () -> Unit,
    onPrevious: () -> Unit,
) {
    val colors = MaterialTheme.colorScheme
    val views = draft.webViews
    val pageCount = views.size + if (draft.canAddWebView) 1 else 0
    val pagerState = rememberPagerState(pageCount = { pageCount })
    var lastSize by rememberSaveable { mutableIntStateOf(0) }
    // 더하면 새 카드로, 지워서 보던 카드가 없어지면 마지막 카드로 넘긴다.
    LaunchedEffect(views.size) {
        if (views.isNotEmpty() && (views.size > lastSize || pagerState.currentPage >= views.size)) {
            pagerState.scrollToPage(views.size - 1)
        }
        lastSize = views.size
    }
    Column(modifier = Modifier.fillMaxSize()) {
        StepTitle(R.string.task_web_title, R.string.task_web_subtitle, bottom = 20.dp)
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
            modifier = Modifier
                .fillMaxWidth()
                .height(36.dp),
        ) {
            Text(
                text = if (pagerState.currentPage >= views.size) {
                    stringResource(R.string.task_web_label)
                } else {
                    stringResource(R.string.task_web_label_count, pagerState.currentPage + 1, views.size)
                },
                style = RowLabel,
                color = colors.onSurface,
            )
            Surface(
                onClick = onAdd,
                enabled = draft.canAddWebView,
                shape = RoundedCornerShape(Radii.chip),
                color = Color.Transparent,
                border = BorderStroke(1.dp, MoaTabTheme.extraColors.outlineStrong),
                modifier = Modifier
                    .height(36.dp)
                    .alpha(if (draft.canAddWebView) 1f else 0.4f),
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                    modifier = Modifier.padding(start = 10.dp, end = 14.dp),
                ) {
                    Icon(
                        painter = painterResource(R.drawable.ic_plus_line),
                        contentDescription = null,
                        tint = colors.onSurface,
                        modifier = Modifier.size(18.dp),
                    )
                    Text(
                        text = stringResource(R.string.task_web_add),
                        style = AddButtonText,
                        color = colors.onSurface,
                    )
                }
            }
        }
        Spacer(Modifier.height(9.dp))
        Box(modifier = Modifier.weight(1f)) {
            HorizontalPager(state = pagerState, pageSpacing = 12.dp, modifier = Modifier.fillMaxSize()) { page ->
                val view = views.getOrNull(page)
                if (view == null) {
                    EmptyWebCard(
                        modifier = Modifier
                            .fillMaxSize()
                            .clip(RoundedCornerShape(Radii.card))
                            .clickable(onClickLabel = stringResource(R.string.task_web_add), onClick = onAdd),
                    )
                } else {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(MoaTabTheme.extraColors.panel, RoundedCornerShape(Radii.card))
                            .clip(RoundedCornerShape(Radii.card)),
                    ) {
                        WebCard(
                            view = view,
                            onRemove = { onRemove(page) },
                            onDisplayChange = { onDisplayChange(page, it) },
                        )
                    }
                }
            }
            if (pageCount > 1) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .padding(bottom = 18.dp),
                ) {
                    repeat(pageCount) { index ->
                        val active = index == pagerState.currentPage
                        Box(
                            modifier = Modifier
                                .size(width = if (active) 18.dp else 6.dp, height = 6.dp)
                                .background(
                                    if (active) colors.primary else colors.outline,
                                    RoundedCornerShape(3.dp),
                                ),
                        )
                    }
                }
            }
        }
        Spacer(Modifier.height(29.dp))
        BottomButton(
            text = R.string.onboarding_next,
            enabled = draft.urlsReady,
            onClick = onNext,
            onPrevious = onPrevious,
        )
    }
}

@Composable
private fun EmptyWebCard(modifier: Modifier = Modifier) {
    val colors = MaterialTheme.colorScheme
    val dash = colors.outline
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(12.dp, Alignment.CenterVertically),
        modifier = modifier.drawBehind {
            val stroke = 1.dp.toPx()
            drawRoundRect(
                color = dash,
                topLeft = Offset(stroke / 2, stroke / 2),
                size = Size(size.width - stroke, size.height - stroke),
                cornerRadius = androidx.compose.ui.geometry.CornerRadius(8.dp.toPx()),
                style = Stroke(
                    width = stroke,
                    pathEffect = PathEffect.dashPathEffect(floatArrayOf(4.dp.toPx(), 3.dp.toPx())),
                ),
            )
        },
    ) {
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .size(64.dp)
                .background(MoaTabTheme.extraColors.panel, RoundedCornerShape(10.dp)),
        ) {
            Icon(
                painter = painterResource(R.drawable.ic_plus_line),
                contentDescription = null,
                tint = colors.onSurfaceVariant,
                modifier = Modifier.size(30.dp),
            )
        }
        Text(text = stringResource(R.string.task_web_empty_title), style = EmptyTitle, color = colors.onSurface)
        Text(
            text = stringResource(R.string.task_web_empty_body),
            style = EmptyBody,
            color = colors.onSurfaceVariant,
            textAlign = androidx.compose.ui.text.style.TextAlign.Center,
        )
    }
}

/** 웹뷰 카드 한 장: 위에 이름·주소·지우기, 가운데 표시 방식 미리보기, 아래에 방식 고르기. */
@Composable
private fun WebCard(view: WebViewDraft, onRemove: () -> Unit, onDisplayChange: (OverlayDisplay) -> Unit) {
    val colors = MaterialTheme.colorScheme
    Column(modifier = Modifier.fillMaxSize()) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 12.dp, end = 4.dp, top = 14.dp)
                .height(56.dp),
        ) {
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .size(44.dp)
                    .background(colors.primary, RoundedCornerShape(Radii.card)),
            ) {
                Text(
                    text = view.label.firstOrNull { it.isLetterOrDigit() }?.uppercase().orEmpty(),
                    style = CardLetter,
                    color = colors.onPrimary,
                )
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = view.label,
                    style = CardName,
                    color = colors.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    text = displayUrl(view.url),
                    style = CardUrl,
                    color = colors.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .size(40.dp)
                    .clickable(onClick = onRemove),
            ) {
                Icon(
                    painter = painterResource(R.drawable.ic_close_line),
                    contentDescription = stringResource(R.string.task_web_remove),
                    tint = colors.onSurfaceVariant,
                    modifier = Modifier.size(20.dp),
                )
            }
        }
        BoxWithConstraints(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .padding(top = 12.dp, bottom = 24.dp),
        ) {
            DisplayPreview(view = view, maxWidth = maxWidth, maxHeight = maxHeight - 24.dp)
        }
        SegmentedDisplay(
            selected = view.display,
            onSelect = onDisplayChange,
            modifier = Modifier
                .padding(horizontal = 12.dp)
                .padding(bottom = 60.dp),
        )
    }
}

/** 표시 방식 고르기: 바텀시트 / 에지 드로어 / 팝업. 고른 쪽이 밝은 칸. */
@Composable
private fun SegmentedDisplay(selected: OverlayDisplay, onSelect: (OverlayDisplay) -> Unit, modifier: Modifier = Modifier) {
    val colors = MaterialTheme.colorScheme
    Row(
        modifier = modifier
            .fillMaxWidth()
            .height(44.dp)
            .background(colors.surfaceVariant, RoundedCornerShape(Radii.card))
            .padding(3.dp),
    ) {
        DisplayOrder.forEach { display ->
            val active = display == selected
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .weight(1f)
                    .fillMaxHeight()
                    .background(
                        if (active) MoaTabTheme.extraColors.segmentSelected else Color.Transparent,
                        RoundedCornerShape(Radii.chip),
                    )
                    .clickable { onSelect(display) },
            ) {
                Text(
                    text = stringResource(display.segmentLabel()),
                    style = SegmentText,
                    color = if (active) colors.onSurface else colors.onSurfaceVariant,
                )
            }
        }
    }
}

/** 브라우저 창 그림의 치수. 2단계 미리보기([PreviewFrame])와 3단계 배치 판([CanvasFrame])이 조금 다르다. */
private class FrameSpec(
    val radius: Dp,
    val barHeight: Dp,
    val barStart: Dp,
    val barEnd: Dp,
    val urlStyle: TextStyle,
    val barIcon: Dp,
)

private val PreviewFrame = FrameSpec(12.dp, 34.dp, 10.dp, 10.dp, BarUrl, 14.dp)
private val CanvasFrame = FrameSpec(10.dp, 26.dp, 12.dp, 6.dp, CanvasUrl, 16.dp)

/** 표시 방식별 창 모양. 화면 가장자리에 붙는 쪽은 각지고, 떠 있는 위쪽 모서리만 둥글다. */
private fun OverlayDisplay.frameShape(radius: Dp, onRight: Boolean): RoundedCornerShape = when (this) {
    OverlayDisplay.DRAWER -> if (onRight) RoundedCornerShape(topStart = radius) else RoundedCornerShape(topEnd = radius)
    OverlayDisplay.BOTTOM_SHEET, OverlayDisplay.POPUP -> RoundedCornerShape(topStart = radius, topEnd = radius)
}

/** 브라우저 창 그림: 위에 주소줄, 아래에 [page]. */
@Composable
private fun BrowserFrame(
    url: String,
    display: OverlayDisplay,
    spec: FrameSpec,
    modifier: Modifier = Modifier,
    openBottom: Boolean = false,
    /** 드로어가 오른쪽 가장자리에 붙었는지. 모양이 거울상이 된다. */
    onRight: Boolean = false,
    /** 주소줄 아래를 채우는 내용. */
    page: @Composable BoxScope.() -> Unit,
) {
    val colors = MaterialTheme.colorScheme
    val line = MoaTabTheme.extraColors.outlineStrong
    val shape = display.frameShape(spec.radius, onRight)
    Column(
        modifier = modifier
            .clip(shape)
            .background(colors.surfaceContainerLowest)
            // 드로어는 화면 가장자리에 붙는 쪽 선이 없다.
            .openBorder(
                shape,
                line,
                1.dp,
                openLeft = display == OverlayDisplay.DRAWER && !onRight,
                openRight = display == OverlayDisplay.DRAWER && onRight,
                openBottom = openBottom,
            ),
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            modifier = Modifier
                .fillMaxWidth()
                .height(spec.barHeight)
                .drawBehind {
                    val y = size.height - 0.5.dp.toPx()
                    drawLine(line, Offset(0f, y), Offset(size.width, y), 1.dp.toPx())
                }
                .padding(start = spec.barStart, end = spec.barEnd),
        ) {
            Text(
                text = url,
                style = spec.urlStyle,
                color = colors.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f),
            )
            Icon(
                painter = painterResource(R.drawable.ic_more_dots),
                contentDescription = null,
                tint = colors.onSurfaceVariant,
                modifier = Modifier.size(spec.barIcon),
            )
            Icon(
                painter = painterResource(R.drawable.ic_close_line),
                contentDescription = null,
                tint = colors.onSurfaceVariant,
                modifier = Modifier.size(spec.barIcon),
            )
        }
        Box(Modifier.fillMaxWidth().weight(1f).clipToBounds()) { page() }
    }
}

/**
 * 고른 웹 페이지를 보여주기만 하는 작은 창 속 화면. [windowWidth] 는 실행할 때의 창 너비이고,
 * 그 너비로 그린 페이지를 칸에 맞게 줄인다. 터치는 받지 않아서 넘기기·끌기가 그대로 된다.
 */
@SuppressLint("SetJavaScriptEnabled")
@Composable
private fun PagePreview(url: String, windowWidth: Dp) {
    val pageWidthPx = with(LocalDensity.current) { maxOf(windowWidth, MIN_PAGE_WIDTH_DP.dp).roundToPx() }
    key(url) {
        AndroidView(
            modifier = Modifier.fillMaxSize(),
            factory = { context ->
                val page = WebView(context).apply {
                    isFocusable = false
                    settings.javaScriptEnabled = true
                    settings.domStorageEnabled = true
                    webViewClient = WebViewClient()
                    loadUrl(url)
                }
                object : ScaledPageLayout(context) {
                    override fun dispatchTouchEvent(event: MotionEvent): Boolean = false
                }.apply {
                    importantForAccessibility = View.IMPORTANT_FOR_ACCESSIBILITY_NO_HIDE_DESCENDANTS
                    addView(page)
                }
            },
            update = { it.pageWidthPx = pageWidthPx },
            onRelease = { (it.getChildAt(0) as WebView).destroy() },
        )
    }
}

/** 드로어 바깥쪽 옆의 세로 막대기(5x40dp). 실행할 때의 손잡이와 같은 모양이다. */
@Composable
private fun EdgeHandle(color: Color, modifier: Modifier = Modifier) {
    Box(modifier.size(width = 5.dp, height = 40.dp).background(color, RoundedCornerShape(3.dp)))
}

/**
 * 크기 조절 표시: 막대기를 창 모서리에 맞춰 굽힌 모양. 44x44dp 안에서 창 모서리는 (16,16)이다.
 * [flip] 이면 왼쪽 아래 모서리.
 */
@Composable
private fun CornerMark(color: Color, modifier: Modifier = Modifier, flip: Boolean = false) {
    Box(
        modifier = modifier
            .size(44.dp)
            .scale(scaleX = if (flip) -1f else 1f, scaleY = 1f)
            .drawBehind {
                fun px(value: Float) = value.dp.toPx()
                val k = 10f * 0.5523f
                val path = Path().apply {
                    moveTo(px(25.5f), px(3.5f))
                    lineTo(px(25.5f), px(15.5f))
                    cubicTo(px(25.5f), px(15.5f + k), px(15.5f + k), px(25.5f), px(15.5f), px(25.5f))
                    lineTo(px(3.5f), px(25.5f))
                }
                drawPath(path, color, style = Stroke(px(5f), cap = StrokeCap.Round))
            },
    )
}

/** 표시 방식 미리보기. 바텀시트는 위에 손잡이 막대, 드로어는 오른쪽에 손잡이와 크기 조절 표시, 팝업은 떠 있는 창. */
@Composable
private fun DisplayPreview(view: WebViewDraft, maxWidth: Dp, maxHeight: Dp) {
    val colors = MaterialTheme.colorScheme
    val display = view.display
    // 실행할 때의 창 크기. 미리보기는 이 비율 그대로 칸에 맞게 줄인다.
    val configuration = LocalConfiguration.current
    val placement = view.effectivePlacement
    val windowWidth = configuration.screenWidthDp.dp * placement.width
    val windowHeight = configuration.screenHeightDp.dp * placement.height
    // 여기서는 배치가 아니라 창의 형태를 보여준다. 바텀시트만 실행할 때의 비율을 따르고,
    // 드로어는 왼쪽 가장자리에 붙은 넓은 판, 팝업은 떠 있는 큰 창으로 그린다.
    val sheetScale = minOf((maxWidth - 72.dp) / windowWidth, maxHeight / windowHeight, 1f)
    val frame = when (display) {
        OverlayDisplay.BOTTOM_SHEET -> DpSize(windowWidth * sheetScale, windowHeight * sheetScale)
        OverlayDisplay.DRAWER -> DpSize(maxWidth * 0.58f, maxHeight + 8.dp)
        OverlayDisplay.POPUP -> (maxWidth * 0.64f).let { DpSize(it, minOf(maxHeight, it * 1.25f)) }
    }
    Box(
        contentAlignment = if (display == OverlayDisplay.DRAWER) Alignment.CenterStart else Alignment.Center,
        modifier = Modifier.fillMaxWidth(),
    ) {
        Box {
        BrowserFrame(
            url = displayUrl(view.url),
            display = display,
            spec = PreviewFrame,
            modifier = Modifier.size(frame),
            page = { PagePreview(view.url, windowWidth) },
        )
        if (display == OverlayDisplay.BOTTOM_SHEET) {
            Box(
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .offset(y = (-7.5).dp)
                    .size(width = 36.dp, height = 4.dp)
                    .background(colors.onSurfaceVariant, RoundedCornerShape(2.dp)),
            )
        }
        if (display == OverlayDisplay.DRAWER) {
            EdgeHandle(colors.onSurfaceVariant, Modifier.align(Alignment.CenterEnd).offset(x = 12.dp))
        }
        if (display != OverlayDisplay.BOTTOM_SHEET) {
            CornerMark(colors.onSurfaceVariant, Modifier.align(Alignment.BottomEnd).offset(x = 28.dp, y = 28.dp))
        }
        }
    }
}

// ---- 웹 화면 고르기(브라우저) ----

/**
 * 띄울 브라우저가 없는 기기의 웹 화면 고르기([com.moatab.app.web.WebPicker] 참고).
 * 위에 이전 페이지와 주소창(잠금 아이콘, 새로고침), 가운데 실제 웹 화면, 아래에 '이전'(앱으로 돌아가기)과 '이 화면 선택'.
 * 검색 첫 화면에서 시작해 브라우저처럼 돌아다니다가, 고르면 지금 보는 주소와 페이지 제목이 웹뷰로 더해진다.
 * 주소창에는 주소와 검색어를 모두 쓸 수 있고, 기기의 뒤로 가기도 이전 페이지로 간다.
 */
@SuppressLint("SetJavaScriptEnabled")
@Composable
internal fun WebPickerScreen(onClose: () -> Unit, onPick: (url: String, title: String) -> Unit) {
    val colors = MaterialTheme.colorScheme
    var input by remember { mutableStateOf(TextFieldValue()) }
    var editing by remember { mutableStateOf(false) }
    var currentUrl by remember { mutableStateOf("") }
    var progress by remember { mutableIntStateOf(0) }
    var canGoBack by remember { mutableStateOf(false) }
    var webView by remember { mutableStateOf<WebView?>(null) }
    val focusManager = androidx.compose.ui.platform.LocalFocusManager.current

    // 주소창을 누르면 바로 새로 쓸 수 있게 전체를 고르고, 쓰다 말면 지금 주소로 되돌린다.
    LaunchedEffect(editing) {
        input = if (editing) input.copy(selection = TextRange(0, input.text.length))
        else TextFieldValue(displayUrl(currentUrl))
    }
    BackHandler { if (canGoBack) webView?.goBack() else onClose() }

    fun showLocation(view: WebView, url: String?) {
        if (url.isNullOrEmpty()) return
        currentUrl = url
        if (!editing) input = TextFieldValue(displayUrl(url))
        canGoBack = view.canGoBack()
    }

    fun go() {
        val url = addressBarUrl(input.text) ?: return
        focusManager.clearFocus()
        webView?.loadUrl(url)
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(colors.background),
    ) {
        // 위 막대
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .background(MoaTabTheme.extraColors.panel)
                .statusBarsPadding(),
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = 8.dp, end = 12.dp, top = 8.dp, bottom = 20.dp),
            ) {
                PageButton(R.drawable.ic_chevron_left, R.string.task_web_picker_back, canGoBack) { webView?.goBack() }
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier
                        .weight(1f)
                        .height(40.dp)
                        .background(colors.surfaceContainerLowest, RoundedCornerShape(Radii.card))
                        .padding(horizontal = 12.dp),
                ) {
                    Icon(
                        painter = painterResource(R.drawable.ic_lock_line),
                        contentDescription = null,
                        tint = colors.onSurfaceVariant,
                        modifier = Modifier.size(16.dp),
                    )
                    Box(modifier = Modifier.weight(1f)) {
                        if (input.text.isEmpty()) {
                            Text(
                                text = stringResource(R.string.task_web_picker_hint),
                                style = UrlFieldText,
                                color = colors.onSurfaceVariant,
                            )
                        }
                        BasicTextField(
                            value = input,
                            onValueChange = { input = it },
                            singleLine = true,
                            textStyle = UrlFieldText.copy(color = colors.onSurface),
                            cursorBrush = SolidColor(colors.primary),
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Text, imeAction = ImeAction.Go),
                            keyboardActions = KeyboardActions(onGo = { go() }),
                            modifier = Modifier
                                .fillMaxWidth()
                                .onFocusChanged { editing = it.isFocused },
                        )
                    }
                    Icon(
                        painter = painterResource(R.drawable.ic_refresh_line),
                        contentDescription = stringResource(R.string.task_web_picker_reload),
                        tint = colors.onSurfaceVariant,
                        modifier = Modifier
                            .size(18.dp)
                            .clickable { webView?.reload() },
                    )
                }
            }
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(1.dp)
                    .background(colors.surfaceVariant),
            )
        }
        // 웹 화면과 불러오는 정도. 웹뷰는 바탕을 자기 영역 밖까지 칠하므로 잘라서 위아래 막대를 덮지 않게 한다.
        Box(modifier = Modifier.weight(1f).clipToBounds()) {
            AndroidView(
                modifier = Modifier.fillMaxSize(),
                factory = { context ->
                    WebView(context).apply {
                        layoutParams = ViewGroup.LayoutParams(
                            ViewGroup.LayoutParams.MATCH_PARENT,
                            ViewGroup.LayoutParams.MATCH_PARENT,
                        )
                        // 페이지를 열기 전에는 화면 바탕이 비친다.
                        setBackgroundColor(android.graphics.Color.TRANSPARENT)
                        settings.javaScriptEnabled = true
                        settings.domStorageEnabled = true
                        webViewClient = object : WebViewClient() {
                            override fun onPageStarted(view: WebView, url: String?, favicon: Bitmap?) {
                                // 바탕색을 정하지 않은 페이지는 브라우저처럼 흰 바탕.
                                view.setBackgroundColor(android.graphics.Color.WHITE)
                                showLocation(view, url)
                            }

                            // 유튜브처럼 페이지를 새로 열지 않고 주소만 바꾸는 사이트도 여기로 온다.
                            override fun doUpdateVisitedHistory(view: WebView, url: String?, isReload: Boolean) {
                                showLocation(view, url)
                            }

                            // 앱을 열려는 링크(intent:, market: 등)는 웹뷰가 열 수 없으므로 지금 페이지에 머문다.
                            override fun shouldOverrideUrlLoading(view: WebView, request: WebResourceRequest): Boolean =
                                request.url.scheme?.lowercase() !in setOf("http", "https")
                        }
                        webChromeClient = object : WebChromeClient() {
                            override fun onProgressChanged(view: WebView, newProgress: Int) {
                                progress = newProgress
                            }
                        }
                        webView = this
                        loadUrl(WEB_START_URL)
                    }
                },
                onRelease = { it.destroy() },
            )
            if (progress in 1..99) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth(progress / 100f)
                        .height(2.dp)
                        .background(colors.primary),
                )
            }
        }
        // 아래 막대
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .background(MoaTabTheme.extraColors.panel)
                .navigationBarsPadding(),
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(1.dp)
                    .background(colors.surfaceVariant),
            )
            Box(Modifier.padding(start = 20.dp, end = 20.dp, top = 14.dp)) {
                BottomButton(
                    text = R.string.task_web_picker_select,
                    enabled = normalizeUrl(currentUrl) != null,
                    onClick = { onPick(currentUrl, webView?.title.orEmpty()) },
                    onPrevious = onClose,
                )
            }
        }
    }
}

/** 주소창 왼쪽의 이전 페이지 버튼. 갈 곳이 없으면 흐리게 보인다. */
@Composable
private fun PageButton(icon: Int, label: Int, enabled: Boolean, onClick: () -> Unit) {
    Box(
        contentAlignment = Alignment.Center,
        modifier = Modifier
            .size(44.dp)
            .clickable(enabled = enabled, onClick = onClick),
    ) {
        Icon(
            painter = painterResource(icon),
            contentDescription = stringResource(label),
            tint = MaterialTheme.colorScheme.onSurface.copy(alpha = if (enabled) 1f else 0.3f),
            modifier = Modifier.size(24.dp),
        )
    }
}

// ---- 3단계: 웹뷰 배치 ----

private const val MIN_WINDOW = 0.22f

/**
 * 웹 작업 3단계: 위 칩으로 웹뷰를 고르고, 화면을 본뜬 판 위에서 창을 끌어 옮기고 오른쪽 아래 모서리(시트는 위쪽 막대)를 끌어 키운다.
 * 오른쪽 위 버튼은 고른 창을 표시 방식의 기본 배치로 되돌린다.
 */
@Composable
internal fun WebPlacementStep(
    draft: TaskDraft,
    onPlacementChange: (Int, Placement) -> Unit,
    onReset: (Int) -> Unit,
    onFoldChange: (Int, Boolean) -> Unit,
    onNext: () -> Unit,
    onPrevious: () -> Unit,
    header: @Composable () -> Unit,
) {
    val colors = MaterialTheme.colorScheme
    val views = draft.webViews
    var selected by remember { mutableIntStateOf(0) }
    val current = selected.coerceIn(0, (views.size - 1).coerceAtLeast(0))
    // 창을 만지는 동안과 창에 초점이 있는 동안에는 상하단 바를 치운다.
    // 창을 한 번 누르면 초점이 생기고(바에 가려 있던 손잡이를 잡을 수 있다), 빈 곳을 누르거나 뒤로 가면 풀린다.
    var touching by remember { mutableStateOf(false) }
    var focused by remember { mutableStateOf(false) }
    var barsVisible by remember { mutableStateOf(true) }
    LaunchedEffect(touching, focused) {
        val hide = touching || focused
        if (hide) delay(BARS_HIDE_DELAY_MS)
        barsVisible = !hide
    }
    BackHandler(enabled = focused) { focused = false }
    Box(modifier = Modifier.fillMaxSize().background(colors.background)) {
        // 판은 실행할 때 창이 놓이는 영역(상태 바와 내비게이션 바 사이)과 같은 크기다.
        PlacementCanvas(
            views = views,
            selected = current,
            onSelect = { selected = it },
            onPlacementChange = onPlacementChange,
            onFoldChange = onFoldChange,
            onTouchingChange = { touching = it },
            onFocusChange = { focused = it },
            modifier = Modifier.fillMaxSize().systemBarsPadding(),
        )
        AnimatedVisibility(
            visible = barsVisible,
            enter = fadeIn() + slideInVertically { -it },
            exit = fadeOut() + slideOutVertically { -it },
            modifier = Modifier.align(Alignment.TopCenter),
        ) {
            Column(modifier = Modifier.background(colors.background).blockTouches()) {
                header()
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(start = 20.dp, end = 20.dp, top = 6.dp, bottom = 8.dp)
                        .height(44.dp),
                ) {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.weight(1f)) {
                        views.forEachIndexed { index, view ->
                            WindowChip(
                                label = view.label,
                                selected = index == current,
                                onClick = { selected = index },
                            )
                        }
                    }
                    RoundIconButton(R.drawable.ic_reset_line, stringResource(R.string.task_split_reset)) {
                        onReset(current)
                    }
                }
                HorizontalDivider(color = MoaTabTheme.extraColors.outlineStrong)
            }
        }
        AnimatedVisibility(
            visible = barsVisible,
            enter = fadeIn() + slideInVertically { it },
            exit = fadeOut() + slideOutVertically { it },
            modifier = Modifier.align(Alignment.BottomCenter),
        ) {
            Column(modifier = Modifier.background(colors.background).blockTouches()) {
                HorizontalDivider(color = MoaTabTheme.extraColors.outlineStrong)
                Box(
                    modifier = Modifier
                        .navigationBarsPadding()
                        .padding(start = 20.dp, end = 20.dp, top = 16.dp),
                ) {
                    BottomButton(
                        text = R.string.onboarding_next,
                        enabled = views.isNotEmpty(),
                        onClick = onNext,
                        onPrevious = onPrevious,
                    )
                }
            }
        }
    }
}

/** 바 위의 터치가 아래 배치 판의 창으로 새지 않게 한다. */
private fun Modifier.blockTouches() = pointerInput(Unit) { detectTapGestures {} }

/** 손가락이 닿아 있는지 알린다. 창과 그 손잡이의 끌기보다 먼저 보고, 이벤트는 소비하지 않는다. */
private fun Modifier.reportTouching(onChange: (Boolean) -> Unit) = pointerInput(Unit) {
    awaitEachGesture {
        awaitFirstDown(requireUnconsumed = false, pass = PointerEventPass.Initial)
        onChange(true)
        try {
            while (awaitPointerEvent(PointerEventPass.Initial).changes.any { it.pressed }) Unit
        } finally {
            onChange(false)
        }
    }
}

private const val BARS_HIDE_DELAY_MS = 100L

@Composable
private fun WindowChip(label: String, selected: Boolean, onClick: () -> Unit) {
    val colors = MaterialTheme.colorScheme
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(Radii.card),
        color = if (selected) colors.surfaceVariant else Color.Transparent,
        border = BorderStroke(1.dp, if (selected) colors.primary else MoaTabTheme.extraColors.outlineStrong),
        modifier = Modifier.height(40.dp),
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier.padding(start = 7.dp, end = 15.dp),
        ) {
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .size(28.dp)
                    .background(colors.surfaceContainerLowest, CircleShape),
            ) {
                Text(
                    text = label.firstOrNull { it.isLetterOrDigit() }?.uppercase().orEmpty(),
                    style = ChipLetter,
                    color = if (selected) colors.onSurface else colors.onSurfaceVariant,
                )
            }
            Text(
                text = label,
                style = ChipText,
                color = if (selected) colors.onSurface else colors.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.widthIn(max = 96.dp),
            )
        }
    }
}

@Composable
private fun PlacementCanvas(
    views: List<WebViewDraft>,
    selected: Int,
    onSelect: (Int) -> Unit,
    onFoldChange: (Int, Boolean) -> Unit,
    onPlacementChange: (Int, Placement) -> Unit,
    onTouchingChange: (Boolean) -> Unit,
    onFocusChange: (Boolean) -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = MaterialTheme.colorScheme
    val onTouching by rememberUpdatedState(onTouchingChange)
    val onFocus by rememberUpdatedState(onFocusChange)
    val configuration = LocalConfiguration.current
    val screenWidth = configuration.screenWidthDp.dp
    BoxWithConstraints(modifier = modifier.pointerInput(Unit) { detectTapGestures { onFocus(false) } }) {
        val density = LocalDensity.current
        val canvasW = with(density) { maxWidth.toPx() }
        val canvasH = with(density) { maxHeight.toPx() }
        // 세로 최소는 실행할 때의 창과 같은 높이. 내용은 스크롤되므로 납작하게 둘 수 있다.
        val minHeight = Sizes.floatingMinHeight.value / configuration.screenHeightDp
        // 최소 크기 너머로 이만큼 더 끌면 숨기기 준비 상태가 된다(실행할 때와 같다).
        val reach = with(density) { FOLD_REACH_DP.dp.toPx() }
        val haptics = LocalHapticFeedback.current
        val tracker = remember { FoldTracker() }
        var dragStart by remember { mutableStateOf(Placement(0f, 0f, 0f, 0f)) }
        var dragged by remember { mutableStateOf(Offset.Zero) }
        val scope = rememberCoroutineScope()
        fun follow(over: Float, atMs: Long) {
            val was = tracker.over > reach
            tracker.move(over, atMs)
            if (!was && over > reach) haptics.performHapticFeedback(HapticFeedbackType.LongPress)
        }
        val fling = with(density) { FOLD_FLING_DP.dp.toPx() }
        // 고른 창을 맨 위에 그린다. 순서를 바꾸면 웹뷰가 다시 만들어지므로 zIndex 로 올린다.
        views.forEachIndexed { index, view ->
          key(index) {
            val placement = view.effectivePlacement
            val isSelected = index == selected
            val currentPlacement by rememberUpdatedState(placement)
            val currentView by rememberUpdatedState(view)
            val flip = view.display == OverlayDisplay.DRAWER && placement.onRight
            val onChange by rememberUpdatedState(onPlacementChange)
            // 최소 크기를 넘어 끈 거리(px)와, 접히고 펴지는 정도(1 = 접힘).
            var over by remember { mutableFloatStateOf(0f) }
            var morph by remember { mutableFloatStateOf(0f) }
            fun springBack() {
                val from = over
                scope.launch { animate(from, 0f, animationSpec = spring(dampingRatio = 0.72f, stiffness = Spring.StiffnessMediumLow)) { v, _ -> over = v } }
            }
            val onRelease by rememberUpdatedState {
                if (!tracker.shouldFold(reach, fling, SystemClock.uptimeMillis())) {
                    springBack()
                } else {
                    val start = dragStart
                    val from = over
                    val width = start.width * canvasW
                    val height = start.height * canvasH
                    scope.launch {
                        val distance = when (view.display) {
                            OverlayDisplay.BOTTOM_SHEET -> height - from
                            OverlayDisplay.DRAWER -> width - from
                            OverlayDisplay.POPUP -> maxOf(width, height)
                        }.coerceAtLeast(1f)
                        val spec = spring<Float>(stiffness = Spring.StiffnessMediumLow, visibilityThreshold = 0.001f)
                        animate(0f, 1f, initialVelocity = tracker.velocity / distance, animationSpec = spec) { t, _ ->
                            when (view.display) {
                                OverlayDisplay.BOTTOM_SHEET -> over = from + (currentPlacement.height * canvasH - from) * t
                                OverlayDisplay.DRAWER -> over = from + (currentPlacement.width * canvasW - from) * t
                                OverlayDisplay.POPUP -> Unit
                            }
                            morph = t.coerceIn(0f, 1f)
                        }
                        // 펼치면 줄이기 전의 크기로 돌아온다.
                        onChange(index, start)
                        onFoldChange(index, true)
                        over = 0f
                        morph = 0f
                    }
                }
            }
            if (view.folded) {
                FoldedMark(
                    view = view,
                    placement = placement,
                    canvasWidth = canvasW,
                    onUnfold = {
                        onSelect(index)
                        morph = 1f
                        onFoldChange(index, false)
                        scope.launch { animate(1f, 0f, animationSpec = spring(stiffness = Spring.StiffnessMediumLow)) { v, _ -> morph = v } }
                    },
                )
            } else Box(
                modifier = Modifier
                    .zIndex(if (isSelected) 1f else 0f)
                    .offset { IntOffset((placement.x * canvasW).roundToInt(), (placement.y * canvasH).roundToInt()) }
                    .size(
                        width = with(density) { (placement.width * canvasW).toDp() },
                        height = with(density) { (placement.height * canvasH).toDp() },
                    )
                    .reportTouching { onTouching(it) }
                    .pointerInput(index) {
                        detectTapGestures {
                            onSelect(index)
                            onFocus(true)
                        }
                    }
                    .pointerInput(index) {
                        detectDragGestures(
                            onDragStart = { onSelect(index) },
                            onDragEnd = {
                                // 드로어는 실행할 때 가장자리에 붙으므로 놓으면 가까운 쪽에 붙인다.
                                if (currentView.display == OverlayDisplay.DRAWER) {
                                    onChange(index, currentPlacement.snappedToEdge())
                                }
                            },
                        ) { change, drag ->
                            change.consume()
                            val p = currentPlacement
                            val nx = (p.x + drag.x / canvasW).coerceIn(0f, 1f - p.width)
                            val ny = (p.y + drag.y / canvasH).coerceIn(0f, 1f - p.height)
                            onChange(index, p.copy(x = nx, y = ny))
                        }
                    },
            ) {
                // 끌기를 받는 상자는 그대로 두고 그림만 손가락을 따라 움직인다.
                Box(
                    Modifier.fillMaxSize().graphicsLayer {
                        alpha = foldAlpha(over, reach) * (1f - morph).coerceIn(0f, 1f)
                        when (view.display) {
                            OverlayDisplay.BOTTOM_SHEET -> translationY = over + morph * size.height * (if (over > 0f) 0f else 1f)
                            OverlayDisplay.DRAWER -> translationX = (if (flip) 1f else -1f) * (over + morph * size.width * (if (over > 0f) 0f else 1f))
                            OverlayDisplay.POPUP -> {
                                val scale = foldScale(over, maxOf(size.width, size.height)) * (1f - 0.8f * morph)
                                transformOrigin = TransformOrigin(0f, 0f)
                                scaleX = scale
                                scaleY = scale
                                translationX = (1f - scale) * size.width / 2f * morph
                                translationY = (1f - scale) * size.height / 2f * morph
                            }
                        }
                    },
                ) {
                    WindowBody(
                        view = view,
                        selected = isSelected,
                        onRight = flip,
                        windowWidth = screenWidth * placement.width,
                    )
                }
                if (isSelected && view.display == OverlayDisplay.BOTTOM_SHEET) {
                    // 시트는 아래에 붙어 있어 위쪽 막대를 끌어 높이를 바꾼다. 끌 수 있는 영역은 막대보다 넓다.
                    Box(
                        modifier = Modifier
                            .align(Alignment.TopCenter)
                            .offset(y = (-30).dp)
                            .size(width = 120.dp, height = 36.dp)
                            .reportTouching { onTouching(it) }
                            .pointerInput(index) {
                                detectDragGestures(
                                    onDragStart = {
                                        dragStart = currentPlacement
                                        dragged = Offset.Zero
                                        tracker.reset()
                                        tracker.move(0f, SystemClock.uptimeMillis())
                                    },
                                    onDragEnd = { onRelease() },
                                    onDragCancel = {
                                        springBack()
                                    },
                                ) { change, drag ->
                                    change.consume()
                                    dragged += drag
                                    val bottom = dragStart.y + dragStart.height
                                    val top = (bottom - minHeight).coerceAtLeast(0f)
                                    val wanted = dragStart.y + dragged.y / canvasH
                                    val ny = wanted.coerceIn(0f, top)
                                    onChange(index, dragStart.copy(y = ny, height = bottom - ny))
                                    over = ((wanted - top) * canvasH).coerceAtLeast(0f)
                                    follow(over, change.uptimeMillis)
                                }
                            },
                    )
                } else if (isSelected) {
                    // 창이 판 끝에 닿으면 바깥쪽 표시가 잘리므로 안쪽에 그린다. 끄는 영역은 그대로 둔다.
                    val sideGap = if (flip) placement.x else 1f - placement.x - placement.width
                    val insideX = sideGap * canvasW < with(density) { 16.dp.toPx() }
                    val insideY = (1f - placement.y - placement.height) * canvasH < with(density) { 16.dp.toPx() }
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .align(if (flip) Alignment.BottomStart else Alignment.BottomEnd)
                            .offset(x = if (flip) (-28).dp else 28.dp, y = 28.dp)
                            .size(56.dp)
                            .reportTouching { onTouching(it) }
                            .pointerInput(index, flip) {
                                detectDragGestures(
                                    onDragStart = {
                                        dragStart = currentPlacement
                                        dragged = Offset.Zero
                                        tracker.reset()
                                        tracker.move(0f, SystemClock.uptimeMillis())
                                    },
                                    onDragEnd = { onRelease() },
                                    onDragCancel = {
                                        springBack()
                                    },
                                ) { change, drag ->
                                    change.consume()
                                    dragged += drag
                                    val p = dragStart
                                    val right = p.x + p.width
                                    val wantedW = p.width + (if (flip) -dragged.x else dragged.x) / canvasW
                                    val wantedH = p.height + dragged.y / canvasH
                                    val nw = wantedW.coerceIn(MIN_WINDOW, if (flip) right else 1f - p.x)
                                    val nh = wantedH.coerceIn(minHeight, 1f - p.y)
                                    onChange(index, p.copy(x = if (flip) right - nw else p.x, width = nw, height = nh))
                                    over = maxOf((MIN_WINDOW - wantedW) * canvasW, (minHeight - wantedH) * canvasH, 0f)
                                    follow(over, change.uptimeMillis)
                                }
                            },
                    ) {
                        val dx = if (insideX) (-13).dp else 6.dp
                        CornerMark(
                            colors.primary,
                            // 창이 줄어드는 동안 모서리를 따라간다.
                            Modifier
                                .offset(x = if (flip) -dx else dx, y = if (insideY) (-13).dp else 6.dp)
                                .graphicsLayer {
                                    val width = placement.width * canvasW
                                    val height = placement.height * canvasH
                                    when (view.display) {
                                        OverlayDisplay.POPUP -> {
                                            val scale = foldScale(over, maxOf(width, height))
                                            translationX = -(1f - scale) * width
                                            translationY = -(1f - scale) * height
                                        }
                                        else -> translationX = (if (flip) 1f else -1f) * over
                                    }
                                    alpha = 1f - morph
                                },
                            flip = flip,
                        )
                    }
                }
            }
          }
        }
    }
}

/** 숨겨 둔 창: 바텀시트는 아래 막대, 드로어는 옆 막대, 팝업은 아이콘. 누르면 다시 펼친다. */
@Composable
private fun BoxScope.FoldedMark(view: WebViewDraft, placement: Placement, canvasWidth: Float, onUnfold: () -> Unit) {
    val colors = MaterialTheme.colorScheme
    val unfold = stringResource(R.string.overlay_unfold)
    val vertical = (placement.y + placement.height / 2f) * 2f - 1f
    val horizontal = if (placement.onRight) 1f else -1f
    // 접힌 자리(창 가운데)에서 가장자리로 옮겨 가며 나타난다.
    val shown = remember { Animatable(0f) }
    LaunchedEffect(Unit) { shown.animateTo(1f, spring(stiffness = Spring.StiffnessMediumLow)) }
    if (view.display == OverlayDisplay.POPUP) {
        val density = LocalDensity.current
        val inset = with(density) { (PopupIconMargin + PopupIconSize / 2).toPx() }
        val from = (placement.x + placement.width / 2f) * canvasWidth - if (placement.onRight) canvasWidth - inset else inset
        PopupIcon(
            view.url,
            onUnfold,
            Modifier
                .align(BiasAlignment(horizontal, vertical))
                .padding(PopupIconMargin)
                .graphicsLayer { translationX = from * (1f - shown.value) },
        )
        return
    }
    val sheet = view.display == OverlayDisplay.BOTTOM_SHEET
    Box(
        contentAlignment = Alignment.Center,
        modifier = Modifier
            .align(if (sheet) Alignment.BottomCenter else BiasAlignment(horizontal, vertical))
            .size(width = if (sheet) 84.dp else 28.dp, height = if (sheet) 28.dp else 84.dp)
            .graphicsLayer { alpha = shown.value.coerceIn(0f, 1f) }
            .semantics { contentDescription = unfold }
            .clickable(onClick = onUnfold),
    ) {
        Box(
            Modifier
                .size(width = if (sheet) 40.dp else 5.dp, height = if (sheet) 5.dp else 40.dp)
                .background(colors.onSurfaceVariant, RoundedCornerShape(3.dp)),
        )
    }
}

/** 배치 판 위의 창 하나. 고른 창에는 주색 점선 테두리와 '끌어서 이동' 안내가 붙는다. */
@Composable
private fun WindowBody(view: WebViewDraft, selected: Boolean, onRight: Boolean, windowWidth: Dp) {
    val colors = MaterialTheme.colorScheme
    val accent = colors.primary
    Box(modifier = Modifier.fillMaxSize()) {
        BrowserFrame(
            url = displayUrl(view.url),
            display = view.display,
            spec = CanvasFrame,
            openBottom = view.display == OverlayDisplay.BOTTOM_SHEET,
            onRight = onRight,
            modifier = Modifier.fillMaxSize(),
            page = {
                PagePreview(view.url, windowWidth)
                if (selected) Box(Modifier.align(Alignment.Center)) { MoveHint() }
            },
        )
        if (view.display == OverlayDisplay.BOTTOM_SHEET) {
            Box(
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .offset(y = (-14.5).dp)
                    .size(width = 40.dp, height = 5.dp)
                    .background(if (selected) accent else colors.onSurfaceVariant, RoundedCornerShape(3.dp)),
            )
        }
        if (view.display == OverlayDisplay.DRAWER) {
            EdgeHandle(
                if (selected) accent else colors.onSurfaceVariant,
                Modifier
                    .align(if (onRight) Alignment.CenterStart else Alignment.CenterEnd)
                    .offset(x = if (onRight) (-12).dp else 12.dp),
            )
            if (!selected) {
                CornerMark(
                    colors.onSurfaceVariant,
                    Modifier
                        .align(if (onRight) Alignment.BottomStart else Alignment.BottomEnd)
                        .offset(x = if (onRight) (-28).dp else 28.dp, y = 28.dp),
                    flip = onRight,
                )
            }
        }
        if (selected) {
            // 창에서 3dp 띄운 2dp 점선. 둥근 모서리는 그만큼 반경이 커진다.
            val outlineShape = view.display.frameShape(CanvasFrame.radius + 4.dp, onRight)
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .drawBehind {
                        val out = 4.dp.toPx()
                        val outer = Size(size.width + 2 * out, size.height + 2 * out)
                        translate(-out, -out) {
                            drawOutline(
                                outlineShape.createOutline(outer, layoutDirection, this),
                                accent,
                                style = Stroke(
                                    width = 2.dp.toPx(),
                                    pathEffect = PathEffect.dashPathEffect(floatArrayOf(6.dp.toPx(), 4.dp.toPx())),
                                ),
                            )
                        }
                    },
            )
        }
    }
}

@Composable
private fun MoveHint() {
    val colors = MaterialTheme.colorScheme
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(4.dp),
        modifier = Modifier
            .padding(top = 4.dp)
            .background(colors.surfaceVariant, RoundedCornerShape(Radii.card))
            .padding(horizontal = 10.dp, vertical = 4.dp),
    ) {
        Icon(
            painter = painterResource(R.drawable.ic_move_arrows),
            contentDescription = null,
            tint = colors.onSurface,
            modifier = Modifier.size(14.dp),
        )
        Text(text = stringResource(R.string.task_web_drag_hint), style = MoveHintText, color = colors.onSurface)
    }
}

/** 주소에서 `https://` 와 `www.` 를 떼어 짧게 보여 준다. */
internal fun displayUrl(url: String): String =
    url.trim().removePrefix("https://").removePrefix("http://").removePrefix("www.")
