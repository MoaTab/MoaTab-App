package com.moatab.app.ui.taskcreate

import android.annotation.SuppressLint
import android.graphics.Bitmap
import android.view.ViewGroup
import android.webkit.WebChromeClient
import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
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
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import com.moatab.app.R
import com.moatab.app.data.local.OverlayDisplay
import kotlin.math.roundToInt

private val RowLabel = TextStyle(fontSize = 16.sp, fontWeight = FontWeight.Bold)
private val AddButtonText = TextStyle(fontSize = 14.sp, fontWeight = FontWeight.Bold)
private val EmptyTitle = TextStyle(fontSize = 15.sp, fontWeight = FontWeight.SemiBold)
private val EmptyBody = TextStyle(fontSize = 13.sp, lineHeight = 19.sp)
private val CardName = TextStyle(fontSize = 15.sp, lineHeight = 20.sp, fontWeight = FontWeight.Bold)
private val CardUrl = TextStyle(fontSize = 12.sp, lineHeight = 16.sp)
private val CardLetter = TextStyle(fontSize = 17.sp, fontWeight = FontWeight.Bold)
private val SegmentText = TextStyle(fontSize = 13.sp, fontWeight = FontWeight.Bold)
private val BarUrl = TextStyle(fontSize = 11.sp)
private val GlobeLabel = TextStyle(fontSize = 12.sp)
private val UrlFieldText = TextStyle(fontSize = 14.sp)
private val ChipText = TextStyle(fontSize = 14.sp, fontWeight = FontWeight.Bold)
private val ChipLetter = TextStyle(fontSize = 13.sp, fontWeight = FontWeight.Bold)
private val MoveHintText = TextStyle(fontSize = 11.sp, fontWeight = FontWeight.SemiBold)
private val PickButtonText = TextStyle(fontSize = 16.sp, fontWeight = FontWeight.Bold)

private val DisplayOrder = listOf(OverlayDisplay.BOTTOM_SHEET, OverlayDisplay.DRAWER, OverlayDisplay.POPUP)

private fun OverlayDisplay.segmentLabel(): Int = when (this) {
    OverlayDisplay.BOTTOM_SHEET -> R.string.overlay_display_bottom_sheet
    OverlayDisplay.DRAWER -> R.string.overlay_display_drawer_edge
    OverlayDisplay.POPUP -> R.string.overlay_display_popup
}

// ---- 2단계: 웹뷰 목록 ----

/**
 * 웹 작업 2단계: 웹뷰를 최대 3개 더하고 각각의 표시 방식(바텀시트 / 에지 드로어 / 팝업)을 고른다.
 * 비어 있으면 점선 안내, 있으면 옆으로 넘기는 카드(이름·주소·지우기, 표시 방식 미리보기, 방식 고르기).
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
    val pagerState = rememberPagerState(pageCount = { views.size.coerceAtLeast(1) })
    // 지우면 마지막 쪽이 사라질 수 있다. 그때는 마지막 쪽으로.
    LaunchedEffect(views.size) {
        if (views.isNotEmpty() && pagerState.currentPage >= views.size) pagerState.scrollToPage(views.size - 1)
    }
    Column(modifier = Modifier.fillMaxSize()) {
        StepTitle(R.string.task_web_title, R.string.task_web_subtitle)
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
            modifier = Modifier
                .fillMaxWidth()
                .height(36.dp),
        ) {
            Text(
                text = if (views.isEmpty()) {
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
                shape = RoundedCornerShape(18.dp),
                color = Color.Transparent,
                border = BorderStroke(1.5.dp, colors.outline),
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
            if (views.isEmpty()) {
                EmptyWebCard(modifier = Modifier.fillMaxSize())
            } else {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(colors.surfaceContainer, RoundedCornerShape(24.dp))
                        .clip(RoundedCornerShape(24.dp)),
                ) {
                    HorizontalPager(state = pagerState, modifier = Modifier.fillMaxSize()) { page ->
                        val view = views.getOrNull(page)
                        if (view != null) {
                            WebCard(
                                view = view,
                                onRemove = { onRemove(page) },
                                onDisplayChange = { onDisplayChange(page, it) },
                            )
                        }
                    }
                    if (views.size > 1) {
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            modifier = Modifier
                                .align(Alignment.BottomCenter)
                                .padding(bottom = 16.dp),
                        ) {
                            repeat(views.size) { index ->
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
            }
        }
        Spacer(Modifier.height(5.dp))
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
            val stroke = 1.5.dp.toPx()
            drawRoundRect(
                color = dash,
                topLeft = Offset(stroke / 2, stroke / 2),
                size = Size(size.width - stroke, size.height - stroke),
                cornerRadius = androidx.compose.ui.geometry.CornerRadius(24.dp.toPx()),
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
                .background(colors.surfaceContainer, CircleShape),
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
                    .background(colors.primary, CircleShape),
            ) {
                Text(
                    text = view.label.firstOrNull { it.isLetterOrDigit() }?.uppercase().orEmpty(),
                    style = CardLetter,
                    color = Color.White,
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
                .fillMaxWidth(),
        ) {
            // 미리보기는 330dp 높이를 기준으로 그리고, 칸이 낮으면 비례해서 줄인다.
            val scale = (maxHeight.value / 330f).coerceIn(0.5f, 1f)
            DisplayPreview(display = view.display, url = displayUrl(view.url), scale = scale)
        }
        SegmentedDisplay(
            selected = view.display,
            onSelect = onDisplayChange,
            modifier = Modifier
                .padding(horizontal = 12.dp)
                .padding(bottom = 44.dp),
        )
    }
}

/** 표시 방식 고르기: 바텀시트 / 에지 드로어 / 팝업. 고른 쪽이 밝은 알약. */
@Composable
private fun SegmentedDisplay(selected: OverlayDisplay, onSelect: (OverlayDisplay) -> Unit, modifier: Modifier = Modifier) {
    val colors = MaterialTheme.colorScheme
    Row(
        modifier = modifier
            .fillMaxWidth()
            .height(44.dp)
            .background(colors.surfaceVariant, RoundedCornerShape(22.dp))
            .padding(3.dp),
    ) {
        DisplayOrder.forEach { display ->
            val active = display == selected
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .weight(1f)
                    .fillMaxHeight()
                    .background(if (active) colors.background else Color.Transparent, RoundedCornerShape(19.dp))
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

/** 브라우저 창 모양 미리보기: 위에 주소줄(34dp), 가운데 지구본과 '웹뷰'. */
@Composable
private fun BrowserFrame(
    url: String,
    shape: RoundedCornerShape,
    modifier: Modifier = Modifier,
    borderLeft: Boolean = true,
) {
    val colors = MaterialTheme.colorScheme
    val line = colors.outline
    Column(
        modifier = modifier
            .background(Color.White, shape)
            .clip(shape)
            .drawBehind {
                val w = 1.5.dp.toPx()
                // 바깥 테두리. 드로어는 화면 가장자리에 붙어 있어 왼쪽 선이 없다.
                drawLine(line, Offset(0f, w / 2), Offset(size.width, w / 2), w)
                drawLine(line, Offset(size.width - w / 2, 0f), Offset(size.width - w / 2, size.height), w)
                drawLine(line, Offset(0f, size.height - w / 2), Offset(size.width, size.height - w / 2), w)
                if (borderLeft) drawLine(line, Offset(w / 2, 0f), Offset(w / 2, size.height), w)
            },
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            modifier = Modifier
                .fillMaxWidth()
                .height(34.dp)
                .drawBehind {
                    drawLine(line, Offset(0f, size.height - 0.5.dp.toPx()), Offset(size.width, size.height - 0.5.dp.toPx()), 1.dp.toPx())
                }
                .padding(horizontal = 10.dp),
        ) {
            Icon(
                painter = painterResource(R.drawable.ic_link),
                contentDescription = null,
                tint = colors.onSurfaceVariant,
                modifier = Modifier.size(14.dp),
            )
            Text(
                text = url,
                style = BarUrl,
                color = colors.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f),
            )
            Icon(
                painter = painterResource(R.drawable.ic_more_dots),
                contentDescription = null,
                tint = colors.onSurfaceVariant,
                modifier = Modifier.size(14.dp),
            )
            Icon(
                painter = painterResource(R.drawable.ic_close_line),
                contentDescription = null,
                tint = colors.onSurfaceVariant,
                modifier = Modifier.size(14.dp),
            )
        }
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(4.dp, Alignment.CenterVertically),
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f),
        ) {
            Icon(
                painter = painterResource(R.drawable.ic_glyph_globe),
                contentDescription = null,
                tint = colors.onSurfaceVariant,
                modifier = Modifier.size(34.dp),
            )
            Text(text = stringResource(R.string.task_web_frame_label), style = GlobeLabel, color = colors.onSurfaceVariant)
        }
    }
}

/** 표시 방식 미리보기. 바텀시트는 아래에서 올라온 창(위에 손잡이), 드로어는 오른쪽 가장자리 창(손잡이 칩), 팝업은 가운데 창. */
@Composable
private fun DisplayPreview(display: OverlayDisplay, url: String, scale: Float) {
    val colors = MaterialTheme.colorScheme
    when (display) {
        OverlayDisplay.BOTTOM_SHEET -> Box {
            BrowserFrame(
                url = url,
                shape = RoundedCornerShape(topStart = 20.dp, topEnd = 20.dp),
                modifier = Modifier.size(width = 272.dp * scale, height = 292.dp * scale),
            )
            Box(
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .offset(y = (-9).dp)
                    .size(width = 36.dp, height = 4.dp)
                    .background(colors.onSurfaceVariant, RoundedCornerShape(2.dp)),
            )
        }
        OverlayDisplay.DRAWER -> Box {
            BrowserFrame(
                url = url,
                shape = RoundedCornerShape(topEnd = 20.dp),
                borderLeft = false,
                modifier = Modifier.size(width = 214.dp * scale, height = 306.dp * scale),
            )
            // 오른쪽 가장자리의 손잡이 칩
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .align(Alignment.CenterEnd)
                    .offset(x = 17.dp)
                    .size(width = 17.dp, height = 52.dp)
                    .background(colors.surfaceVariant, RoundedCornerShape(topEnd = 8.dp, bottomEnd = 8.dp, topStart = 4.dp, bottomStart = 4.dp)),
            ) {
                Icon(
                    painter = painterResource(R.drawable.ic_chevron_left),
                    contentDescription = null,
                    tint = colors.onSurfaceVariant,
                    modifier = Modifier.size(12.dp),
                )
            }
        }
        OverlayDisplay.POPUP -> BrowserFrame(
            url = url,
            shape = RoundedCornerShape(20.dp),
            modifier = Modifier.size(width = 232.dp * scale, height = 260.dp * scale),
        )
    }
}

// ---- 웹 화면 고르기(브라우저) ----

/**
 * 웹 화면 고르기: 위에 ✕ 와 주소창(잠금 아이콘, 새로고침), 가운데 실제 웹 화면, 아래에 '이 화면 선택'.
 * 주소창에 주소를 쓰고 엔터(이동)하면 그 페이지가 열리고, 고르면 지금 보는 주소와 페이지 제목이 웹뷰로 더해진다.
 */
@SuppressLint("SetJavaScriptEnabled")
@Composable
internal fun WebPickerScreen(onClose: () -> Unit, onPick: (url: String, title: String) -> Unit) {
    val colors = MaterialTheme.colorScheme
    var input by remember { mutableStateOf("") }
    var currentUrl by remember { mutableStateOf("") }
    var currentTitle by remember { mutableStateOf("") }
    var webView by remember { mutableStateOf<WebView?>(null) }
    val focus = remember { FocusRequester() }
    val focusManager = androidx.compose.ui.platform.LocalFocusManager.current
    LaunchedEffect(Unit) { focus.requestFocus() }

    fun go() {
        val url = normalizeUrl(input) ?: return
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
                .background(colors.surfaceContainer)
                .statusBarsPadding(),
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = 8.dp, end = 12.dp, top = 8.dp, bottom = 8.dp),
            ) {
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .size(44.dp)
                        .clickable(onClick = onClose),
                ) {
                    Icon(
                        painter = painterResource(R.drawable.ic_close_line),
                        contentDescription = stringResource(R.string.action_close),
                        tint = colors.onSurface,
                        modifier = Modifier.size(24.dp),
                    )
                }
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier
                        .weight(1f)
                        .height(40.dp)
                        .background(Color.White, RoundedCornerShape(20.dp))
                        .padding(horizontal = 12.dp),
                ) {
                    Icon(
                        painter = painterResource(R.drawable.ic_lock_line),
                        contentDescription = null,
                        tint = colors.onSurfaceVariant,
                        modifier = Modifier.size(16.dp),
                    )
                    Box(modifier = Modifier.weight(1f)) {
                        if (input.isEmpty()) {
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
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Uri, imeAction = ImeAction.Go),
                            keyboardActions = KeyboardActions(onGo = { go() }),
                            modifier = Modifier
                                .fillMaxWidth()
                                .focusRequester(focus),
                        )
                    }
                    Icon(
                        painter = painterResource(R.drawable.ic_refresh),
                        contentDescription = stringResource(R.string.task_web_picker_reload),
                        tint = colors.onSurfaceVariant,
                        modifier = Modifier
                            .size(18.dp)
                            .clickable {
                                if (currentUrl.isEmpty()) go() else webView?.reload()
                            },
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
        // 웹 화면
        Box(modifier = Modifier.weight(1f)) {
            AndroidView(
                modifier = Modifier.fillMaxSize(),
                factory = { context ->
                    WebView(context).apply {
                        layoutParams = ViewGroup.LayoutParams(
                            ViewGroup.LayoutParams.MATCH_PARENT,
                            ViewGroup.LayoutParams.MATCH_PARENT,
                        )
                        settings.javaScriptEnabled = true
                        settings.domStorageEnabled = true
                        webViewClient = object : WebViewClient() {
                            override fun onPageStarted(view: WebView, url: String?, favicon: Bitmap?) {
                                if (!url.isNullOrEmpty()) {
                                    currentUrl = url
                                    input = displayUrl(url)
                                }
                            }
                        }
                        webChromeClient = object : WebChromeClient() {
                            override fun onReceivedTitle(view: WebView, title: String?) {
                                currentTitle = title.orEmpty()
                            }
                        }
                        webView = this
                    }
                },
                onRelease = { it.destroy() },
            )
            if (currentUrl.isEmpty()) {
                Text(
                    text = stringResource(R.string.task_web_picker_empty),
                    style = EmptyBody,
                    color = colors.onSurfaceVariant,
                    textAlign = androidx.compose.ui.text.style.TextAlign.Center,
                    modifier = Modifier
                        .align(Alignment.Center)
                        .padding(horizontal = 32.dp),
                )
            }
        }
        // 아래 막대
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .background(colors.surfaceContainer)
                .navigationBarsPadding(),
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(1.dp)
                    .background(colors.surfaceVariant),
            )
            val enabled = normalizeUrl(currentUrl) != null
            Surface(
                onClick = { onPick(currentUrl, currentTitle) },
                enabled = enabled,
                shape = RoundedCornerShape(28.dp),
                color = if (enabled) colors.primary else colors.surfaceVariant,
                contentColor = if (enabled) colors.onPrimary else colors.onSurfaceVariant,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 14.dp)
                    .height(56.dp),
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Text(text = stringResource(R.string.task_web_picker_select), style = PickButtonText)
                }
            }
        }
    }
}

// ---- 3단계: 웹뷰 배치 ----

private const val MIN_WINDOW = 0.22f

/**
 * 웹 작업 3단계: 위 칩으로 웹뷰를 고르고, 화면을 본뜬 판 위에서 창을 끌어 옮기고 오른쪽 아래 모서리를 끌어 키운다.
 * 오른쪽 위 버튼은 고른 창을 표시 방식의 기본 배치로 되돌린다.
 */
@Composable
internal fun WebPlacementStep(
    draft: TaskDraft,
    onPlacementChange: (Int, Placement) -> Unit,
    onReset: (Int) -> Unit,
    onNext: () -> Unit,
    onPrevious: () -> Unit,
) {
    val colors = MaterialTheme.colorScheme
    val views = draft.webViews
    var selected by remember { mutableIntStateOf(0) }
    val current = selected.coerceIn(0, (views.size - 1).coerceAtLeast(0))
    Column(modifier = Modifier.fillMaxSize()) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 20.dp, end = 20.dp, top = 6.dp)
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
            RoundIconButton(R.drawable.ic_reset_line, stringResource(R.string.task_split_reset)) { onReset(current) }
        }
        Spacer(Modifier.height(8.dp))
        PlacementCanvas(
            views = views,
            selected = current,
            onSelect = { selected = it },
            onPlacementChange = onPlacementChange,
            modifier = Modifier.weight(1f),
        )
        Spacer(Modifier.height(16.dp))
        Box(modifier = Modifier.padding(horizontal = 20.dp)) {
            BottomButton(
                text = R.string.onboarding_next,
                enabled = views.isNotEmpty(),
                onClick = onNext,
                onPrevious = onPrevious,
            )
        }
    }
}

@Composable
private fun WindowChip(label: String, selected: Boolean, onClick: () -> Unit) {
    val colors = MaterialTheme.colorScheme
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(20.dp),
        color = if (selected) colors.surfaceVariant else Color.Transparent,
        border = BorderStroke(1.5.dp, if (selected) colors.primary else colors.outline),
        modifier = Modifier.height(40.dp),
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier.padding(start = 5.dp, end = 14.dp),
        ) {
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .size(28.dp)
                    .background(Color.White, CircleShape),
            ) {
                Text(
                    text = label.firstOrNull { it.isLetterOrDigit() }?.uppercase().orEmpty(),
                    style = ChipLetter,
                    color = colors.onSurface,
                )
            }
            Text(
                text = label,
                style = ChipText,
                color = colors.onSurface,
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
    onPlacementChange: (Int, Placement) -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = MaterialTheme.colorScheme
    val line = colors.outline
    BoxWithConstraints(
        modifier = modifier
            .fillMaxWidth()
            .background(colors.surfaceContainer)
            .drawBehind {
                drawLine(line, Offset(0f, 0f), Offset(size.width, 0f), 1.dp.toPx())
                drawLine(line, Offset(0f, size.height), Offset(size.width, size.height), 1.dp.toPx())
            }
            .padding(vertical = 1.dp)
            .clip(androidx.compose.ui.graphics.RectangleShape),
    ) {
        val density = LocalDensity.current
        val canvasW = with(density) { maxWidth.toPx() }
        val canvasH = with(density) { maxHeight.toPx() }
        // 고른 창을 맨 위에 그린다.
        val order = views.indices.filter { it != selected } + views.indices.filter { it == selected }
        order.forEach { index ->
            val view = views[index]
            val placement = view.effectivePlacement
            val isSelected = index == selected
            val currentPlacement by rememberUpdatedState(placement)
            val onChange by rememberUpdatedState(onPlacementChange)
            Box(
                modifier = Modifier
                    .offset { IntOffset((placement.x * canvasW).roundToInt(), (placement.y * canvasH).roundToInt()) }
                    .size(
                        width = with(density) { (placement.width * canvasW).toDp() },
                        height = with(density) { (placement.height * canvasH).toDp() },
                    )
                    .pointerInput(index) {
                        detectTapGestures { onSelect(index) }
                    }
                    .pointerInput(index) {
                        detectDragGestures(onDragStart = { onSelect(index) }) { change, drag ->
                            change.consume()
                            val p = currentPlacement
                            val nx = (p.x + drag.x / canvasW).coerceIn(0f, 1f - p.width)
                            val ny = (p.y + drag.y / canvasH).coerceIn(0f, 1f - p.height)
                            onChange(index, p.copy(x = nx, y = ny))
                        }
                    },
            ) {
                WindowBody(view = view, selected = isSelected)
                if (isSelected) {
                    ResizeHandle(
                        modifier = Modifier
                            .align(Alignment.BottomEnd)
                            .offset(x = 18.dp, y = 18.dp)
                            .pointerInput(index) {
                                detectDragGestures { change, drag ->
                                    change.consume()
                                    val p = currentPlacement
                                    val nw = (p.width + drag.x / canvasW).coerceIn(MIN_WINDOW, 1f - p.x)
                                    val nh = (p.height + drag.y / canvasH).coerceIn(MIN_WINDOW, 1f - p.y)
                                    onChange(index, p.copy(width = nw, height = nh))
                                }
                            },
                    )
                }
            }
        }
    }
}

@Composable
private fun WindowBody(view: WebViewDraft, selected: Boolean) {
    val colors = MaterialTheme.colorScheme
    val shape = when (view.display) {
        OverlayDisplay.BOTTOM_SHEET -> RoundedCornerShape(topStart = 20.dp, topEnd = 20.dp)
        OverlayDisplay.DRAWER -> RoundedCornerShape(topEnd = 20.dp)
        OverlayDisplay.POPUP -> RoundedCornerShape(20.dp)
    }
    val accent = colors.primary
    Box(modifier = Modifier.fillMaxSize()) {
        BrowserFrame(
            url = displayUrl(view.url),
            shape = shape,
            borderLeft = view.display != OverlayDisplay.DRAWER,
            modifier = Modifier.fillMaxSize(),
        )
        if (view.display == OverlayDisplay.DRAWER) {
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .align(Alignment.CenterEnd)
                    .offset(x = 18.dp)
                    .size(width = 18.dp, height = 52.dp)
                    .background(colors.surfaceVariant, RoundedCornerShape(topEnd = 9.dp, bottomEnd = 9.dp)),
            ) {
                Icon(
                    painter = painterResource(R.drawable.ic_chevron_left),
                    contentDescription = null,
                    tint = colors.onSurfaceVariant,
                    modifier = Modifier.size(12.dp),
                )
            }
        }
        if (selected) {
            // 고른 창: 주색 점선 테두리와 '끌어서 이동' 칩
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .offset(x = (-3).dp, y = (-3).dp)
                    .drawBehind {
                        val stroke = 2.dp.toPx()
                        drawRoundRect(
                            color = accent,
                            topLeft = Offset(-stroke, -stroke),
                            size = Size(size.width + 2 * stroke + 6.dp.toPx(), size.height + 2 * stroke + 6.dp.toPx()),
                            cornerRadius = androidx.compose.ui.geometry.CornerRadius(22.dp.toPx()),
                            style = Stroke(
                                width = stroke,
                                pathEffect = PathEffect.dashPathEffect(floatArrayOf(6.dp.toPx(), 4.dp.toPx())),
                            ),
                        )
                    },
            )
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp),
                modifier = Modifier
                    .align(Alignment.Center)
                    .offset(y = 60.dp)
                    .background(colors.surfaceVariant, RoundedCornerShape(11.dp))
                    .padding(horizontal = 10.dp, vertical = 3.dp),
            ) {
                Icon(
                    painter = painterResource(R.drawable.ic_move_arrows),
                    contentDescription = null,
                    tint = colors.onSurface,
                    modifier = Modifier.size(13.dp),
                )
                Text(
                    text = stringResource(R.string.task_web_drag_hint),
                    style = MoveHintText,
                    color = colors.onSurface,
                )
            }
        }
    }
}

/** 오른쪽 아래 키우기 손잡이: 주색 ㄱ자 모서리(끌 수 있는 영역은 40dp). */
@Composable
private fun ResizeHandle(modifier: Modifier = Modifier) {
    val accent = MaterialTheme.colorScheme.primary
    Box(
        modifier = modifier
            .size(40.dp)
            .offset(x = (-12).dp, y = (-12).dp)
            .drawBehind {
                val stroke = 2.dp.toPx()
                val s = 14.dp.toPx()
                val ox = size.width / 2 - 6.dp.toPx()
                val oy = size.height / 2 - 6.dp.toPx()
                drawLine(accent, Offset(ox + s, oy), Offset(ox + s, oy + s - 6.dp.toPx()), stroke, cap = androidx.compose.ui.graphics.StrokeCap.Round)
                drawLine(accent, Offset(ox + s, oy + s), Offset(ox + 6.dp.toPx(), oy + s), stroke, cap = androidx.compose.ui.graphics.StrokeCap.Round)
                drawArc(
                    color = accent,
                    startAngle = 0f,
                    sweepAngle = 90f,
                    useCenter = false,
                    topLeft = Offset(ox + s - 12.dp.toPx(), oy + s - 12.dp.toPx()),
                    size = Size(12.dp.toPx(), 12.dp.toPx()),
                    style = Stroke(stroke, cap = androidx.compose.ui.graphics.StrokeCap.Round),
                )
            },
    )
}

/** 주소에서 `https://` 와 `www.` 를 떼어 짧게 보여 준다. */
internal fun displayUrl(url: String): String =
    url.trim().removePrefix("https://").removePrefix("http://").removePrefix("www.")
