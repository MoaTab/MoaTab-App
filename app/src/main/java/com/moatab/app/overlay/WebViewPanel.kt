package com.moatab.app.overlay

import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import com.moatab.app.web.downloadListener
import com.moatab.app.web.OverlayChromeClient
import androidx.compose.ui.graphics.drawscope.translate
import android.annotation.SuppressLint
import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.painter.Painter
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import com.moatab.app.R
import com.moatab.app.data.local.OverlayDisplay
import com.moatab.app.ui.tasks.displayUrl
import com.moatab.app.ui.theme.OverlayColors
import com.moatab.app.ui.theme.Radii
import com.moatab.app.web.MIN_PAGE_WIDTH_DP
import com.moatab.app.web.AdBlockClient
import com.moatab.app.web.DESKTOP_PAGE_WIDTH_DP
import com.moatab.app.web.ScaledPageLayout
import com.moatab.app.web.desktopUserAgent

/** 화면 비율(0..1)로 저장된 창 배치를 픽셀로 바꾼 값. */
internal data class WindowRect(val x: Int, val y: Int, val width: Int, val height: Int)

/** 비율 배치를 화면 안으로 자르고 픽셀로 바꾼다. 너비·높이는 최소 1px. */
internal fun windowRect(
    x: Float,
    y: Float,
    width: Float,
    height: Float,
    screenWidth: Int,
    screenHeight: Int,
): WindowRect {
    val w = (width.coerceIn(0f, 1f) * screenWidth).toInt().coerceAtLeast(1)
    val h = (height.coerceIn(0f, 1f) * screenHeight).toInt().coerceAtLeast(1)
    val left = (x.coerceIn(0f, 1f) * screenWidth).toInt().coerceIn(0, (screenWidth - w).coerceAtLeast(0))
    val top = (y.coerceIn(0f, 1f) * screenHeight).toInt().coerceIn(0, (screenHeight - h).coerceAtLeast(0))
    return WindowRect(left, top, w, h)
}

/** 오른쪽 아래 모서리를 (dx, dy) 만큼 끌어 크기를 바꾼다. 최소 크기 이상, 화면 밖으로는 나가지 않는다. */
internal fun resized(
    rect: WindowRect,
    dx: Int,
    dy: Int,
    minWidth: Int,
    minHeight: Int,
    screenWidth: Int,
    screenHeight: Int,
): WindowRect {
    val maxW = (screenWidth - rect.x).coerceAtLeast(1)
    val maxH = (screenHeight - rect.y).coerceAtLeast(1)
    return rect.copy(
        width = (rect.width + dx).coerceIn(minOf(minWidth, maxW), maxW),
        height = (rect.height + dy).coerceIn(minOf(minHeight, maxH), maxH),
    )
}

/** 창을 (dx, dy) 만큼 옮긴다. 화면 밖으로는 나가지 않는다. */
internal fun moved(rect: WindowRect, dx: Int, dy: Int, screenWidth: Int, screenHeight: Int): WindowRect =
    rect.copy(
        x = (rect.x + dx).coerceIn(0, (screenWidth - rect.width).coerceAtLeast(0)),
        y = (rect.y + dy).coerceIn(0, (screenHeight - rect.height).coerceAtLeast(0)),
    )

/**
 * 웹뷰 오버레이 창 하나. 위에 작은 머리줄(링크 · 더보기 · 닫기)만 두고 나머지는 전부 웹뷰다.
 * 더보기 메뉴는 팝업 창 대신 같은 창 안에 그린다(오버레이 창에서는 팝업 부모 창이 불안정해서).
 */
@SuppressLint("SetJavaScriptEnabled")
@Composable
internal fun WebViewPanel(
    url: String,
    display: OverlayDisplay,
    onOpenInBrowser: () -> Unit,
    onCopyLink: () -> Unit,
    onClose: () -> Unit,
    onMove: ((dx: Int, dy: Int) -> Unit)?,
    modifier: Modifier = Modifier,
    /** 드로어가 오른쪽 가장자리에 붙었는지. 모서리 곡률과 크기 조절 모서리가 거울상이 된다. */
    drawerOnRight: Boolean = false,
    /** PC 버전 페이지로 불러올지. */
    desktop: Boolean = false,
    /** 광고 요청을 막을지. */
    adBlock: Boolean = false,
    /** 창이 접히거나 가려져도 영상·음성을 계속 재생할지. */
    keepMedia: Boolean = true,
) {
    var webView by remember { mutableStateOf<WebView?>(null) }
    var chrome by remember { mutableStateOf<OverlayChromeClient?>(null) }
    var menuOpen by remember { mutableStateOf(false) }
    // 디자인: 셋 다 같은 어두운 면(94%), 위쪽 모서리 12dp.
    val shape = when (display) {
        OverlayDisplay.BOTTOM_SHEET -> RoundedCornerShape(topStart = Radii.sheet, topEnd = Radii.sheet)
        OverlayDisplay.DRAWER ->
            if (drawerOnRight) RoundedCornerShape(topStart = Radii.sheet) else RoundedCornerShape(topEnd = Radii.sheet)
        OverlayDisplay.POPUP -> RoundedCornerShape(topStart = Radii.sheet, topEnd = Radii.sheet)
    }

    val focused = LocalOverlayFocused.current()

    Box(
        modifier
            .fillMaxSize()
            .clip(shape)
            .background(OverlayColors.glass)
            .glassBorder(
                shape,
                openLeft = display == OverlayDisplay.BOTTOM_SHEET || (display == OverlayDisplay.DRAWER && !drawerOnRight),
                openRight = display == OverlayDisplay.BOTTOM_SHEET || (display == OverlayDisplay.DRAWER && drawerOnRight),
                openBottom = display == OverlayDisplay.BOTTOM_SHEET,
            )
            // 초점이 있는 창은 강조색으로 두른다. 내용 위에 그려진다.
            .then(if (focused) Modifier.border(2.dp, OverlayColors.railActive, shape) else Modifier),
    ) {
        Column(Modifier.fillMaxSize()) {
            Row(
                Modifier.fillMaxWidth().height(48.dp).padding(start = 16.dp, end = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = displayUrl(url),
                    color = OverlayColors.onGlassVariant,
                    fontFamily = FontFamily.Monospace,
                    fontSize = 12.sp,
                    lineHeight = 16.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier
                        .weight(1f)
                        .then(
                            if (onMove == null) {
                                Modifier
                            } else {
                                Modifier.pointerInput(Unit) {
                                    detectDragGestures { change, drag ->
                                        change.consume()
                                        onMove(drag.x.toInt(), drag.y.toInt())
                                    }
                                }
                            },
                        ),
                )
                Spacer(Modifier.width(2.dp))
                HeaderIcon(onClick = { menuOpen = !menuOpen }) {
                    Icon(
                        painterResource(R.drawable.ic_more_dots),
                        contentDescription = stringResource(R.string.overlay_webview_more),
                        tint = OverlayColors.onGlassVariant,
                        modifier = Modifier.size(18.dp),
                    )
                }
                Spacer(Modifier.width(2.dp))
                HeaderIcon(onClick = onClose) {
                    Icon(
                        painterResource(R.drawable.ic_close_line),
                        contentDescription = stringResource(R.string.overlay_webview_close),
                        tint = OverlayColors.onGlassVariant,
                        modifier = Modifier.size(18.dp),
                    )
                }
            }
            AndroidView(
                // 웹뷰는 바탕을 자기 영역 밖까지 칠하므로 잘라서 머리줄을 덮지 않게 한다.
                modifier = Modifier.fillMaxWidth().weight(1f).clipToBounds(),
                factory = { context ->
                    val view = OverlayWebView(context).apply {
                        chrome = OverlayChromeClient(context).also { webChromeClient = it }
                        setDownloadListener(downloadListener(context))
                        settings.javaScriptEnabled = true
                        settings.domStorageEnabled = true
                        // 일반 브라우저처럼 다른 도메인의 쿠키를 받는다. 캡차 확인 창이 이것을 쓴다.
                        android.webkit.CookieManager.getInstance().setAcceptThirdPartyCookies(this, true)
                        // PC 배치는 글자가 작아지므로 두 손가락으로 확대할 수 있게 한다.
                        settings.builtInZoomControls = true
                        settings.displayZoomControls = false
                        webView = this
                    }
                    // 창이 좁아도 페이지는 휴대폰이나 PC 너비로 그려서 줄여 보여준다. 주소는 update 에서 연다.
                    ScaledPageLayout(context).apply { addView(view) }
                },
                update = { layout ->
                    val view = layout.getChildAt(0) as OverlayWebView
                    view.keepPlaying = keepMedia
                    val width = if (desktop) DESKTOP_PAGE_WIDTH_DP else MIN_PAGE_WIDTH_DP
                    layout.pageWidthPx = (width * layout.resources.displayMetrics.density).toInt()
                    // 처음 열 때와 설정이 바뀔 때만 다시 불러온다.
                    val mode = desktop to adBlock
                    if (view.tag != mode) {
                        val first = view.tag == null
                        view.tag = mode
                        view.webViewClient = if (adBlock) AdBlockClient(view.context) else WebViewClient()
                        view.settings.useWideViewPort = desktop
                        view.settings.loadWithOverviewMode = desktop
                        // null 은 기본 값으로 되돌린다.
                        view.settings.userAgentString = null
                        if (desktop) view.settings.userAgentString = desktopUserAgent(view.settings.userAgentString)
                        if (first) view.loadUrl(url) else view.reload()
                    }
                },
                onRelease = {
                    chrome?.exit()
                    webView?.run {
                        stopLoading()
                        destroy()
                    }
                    webView = null
                },
            )
        }

        if (menuOpen) {
            val menuShape = RoundedCornerShape(Radii.overlay)
            Column(
                Modifier
                    .align(Alignment.TopEnd)
                    .padding(top = 50.dp, end = 12.dp)
                    .width(208.dp)
                    .clip(menuShape)
                    .background(OverlayColors.glass)
                    .border(1.dp, OverlayColors.glassBorder, menuShape)
                    // 창이 낮으면 남은 높이 안에서 넘긴다.
                    .verticalScroll(rememberScrollState())
                    .padding(vertical = 8.dp),
            ) {
                MenuItem(painterResource(R.drawable.ic_refresh_line), stringResource(R.string.overlay_webview_reload)) {
                    menuOpen = false
                    webView?.reload()
                }
                MenuItem(painterResource(R.drawable.ic_open_line), stringResource(R.string.overlay_webview_open_browser)) {
                    menuOpen = false
                    onOpenInBrowser()
                }
                MenuItem(painterResource(R.drawable.ic_copy_line), stringResource(R.string.overlay_webview_copy_link)) {
                    menuOpen = false
                    onCopyLink()
                }
            }
        }
    }
}

/** 머리줄 링크 아이콘 색. */

/**
 * 크기 조절 손잡이: 드로어 막대기를 창 모서리에 맞춰 굽힌 모양(두께 5dp, 흰색 75%, 창에서 7dp 바깥).
 * 44x44dp 그림 안에서 창 모서리는 (16,16)이다. [flip] 이면 왼쪽 아래 모서리라 좌우를 뒤집는다.
 * [offsetX]·[offsetY] 는 창이 화면 안으로 당겨진 만큼 그림을 되돌리는 값(px).
 */
@Composable
internal fun ResizeHandle(flip: Boolean, offsetX: Int, offsetY: Int, modifier: Modifier = Modifier) {
    val label = stringResource(R.string.overlay_webview_resize)
    Canvas(
        modifier
            .fillMaxSize()
            .semantics { contentDescription = label }
            .offset { IntOffset(offsetX, offsetY) },
    ) {
        fun px(value: Float) = value.dp.toPx()
        fun x(value: Float) = px(if (flip) RESIZE_BOX_DP - value else value)
        // M25.5 3.5 V15.5 a10 10 0 0 1 -10 10 H3.5. 굽은 곳은 90도 원호와 같은 3차 곡선으로 그린다.
        val k = 10f * 0.5523f
        val path = Path().apply {
            moveTo(x(25.5f), px(3.5f))
            lineTo(x(25.5f), px(15.5f))
            cubicTo(x(25.5f), px(15.5f + k), x(15.5f + k), px(25.5f), x(15.5f), px(25.5f))
            lineTo(x(3.5f), px(25.5f))
        }
        val stroke = Stroke(px(5f), cap = StrokeCap.Round)
        translate(top = px(1f)) { drawPath(path, Color.Black.copy(alpha = 0.35f), style = Stroke(px(7f), cap = StrokeCap.Round)) }
        drawPath(path, Color.White.copy(alpha = 0.75f), style = stroke)
    }
}

/** 크기 조절 손잡이 그림의 한 변(dp)과, 그 안에서 창 모서리의 위치. */
internal const val RESIZE_BOX_DP = 44
internal const val RESIZE_CORNER_DP = 16

@Composable
private fun HeaderIcon(onClick: () -> Unit, content: @Composable () -> Unit) {
    Box(
        Modifier.size(48.dp).clip(CircleShape).clickable(onClick = onClick),
        contentAlignment = Alignment.Center,
    ) { content() }
}

@Composable
private fun MenuItem(icon: Painter, label: String, onClick: () -> Unit) {
    Row(
        Modifier.fillMaxWidth().height(48.dp).clickable(onClick = onClick).padding(horizontal = 16.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(icon, contentDescription = null, tint = OverlayColors.onGlassVariant, modifier = Modifier.size(20.dp))
        Spacer(Modifier.width(12.dp))
        Text(text = label, color = OverlayColors.onGlass, fontSize = 14.sp)
    }
}
