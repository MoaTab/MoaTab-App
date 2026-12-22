package com.moatab.app.overlay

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
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import com.moatab.app.R
import com.moatab.app.data.local.OverlayDisplay
import com.moatab.app.ui.tasks.displayUrl
import com.moatab.app.ui.theme.OverlayColors
import com.moatab.app.ui.theme.Radii
import com.moatab.app.web.MIN_PAGE_WIDTH_DP
import com.moatab.app.web.ScaledPageLayout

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
    onResize: ((dx: Int, dy: Int) -> Unit)?,
    modifier: Modifier = Modifier,
    /** 드로어가 오른쪽 가장자리에 붙었는지. 모서리 곡률과 크기 조절 모서리가 거울상이 된다. */
    drawerOnRight: Boolean = false,
) {
    var webView by remember { mutableStateOf<WebView?>(null) }
    var menuOpen by remember { mutableStateOf(false) }
    // 디자인: 셋 다 같은 어두운 면(94%), 위쪽 모서리 12dp.
    val shape = when (display) {
        OverlayDisplay.BOTTOM_SHEET -> RoundedCornerShape(topStart = Radii.sheet, topEnd = Radii.sheet)
        OverlayDisplay.DRAWER ->
            if (drawerOnRight) RoundedCornerShape(topStart = Radii.sheet) else RoundedCornerShape(topEnd = Radii.sheet)
        OverlayDisplay.POPUP -> RoundedCornerShape(topStart = Radii.sheet, topEnd = Radii.sheet)
    }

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
            ),
    ) {
        Column(Modifier.fillMaxSize()) {
            Row(
                Modifier.fillMaxWidth().height(40.dp).padding(start = 16.dp, end = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Icon(
                    painterResource(R.drawable.ic_link_line),
                    contentDescription = null,
                    tint = LinkIconColor,
                    modifier = Modifier.size(14.dp),
                )
                Spacer(Modifier.width(6.dp))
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
                    val view = WebView(context).apply {
                        settings.javaScriptEnabled = true
                        settings.domStorageEnabled = true
                        webViewClient = WebViewClient()
                        loadUrl(url)
                        webView = this
                    }
                    // 창이 좁아도 페이지는 휴대폰 너비로 그려서 줄여 보여준다.
                    ScaledPageLayout(context).apply {
                        pageWidthPx = (MIN_PAGE_WIDTH_DP * resources.displayMetrics.density).toInt()
                        addView(view)
                    }
                },
                onRelease = {
                    webView?.run {
                        stopLoading()
                        destroy()
                    }
                    webView = null
                },
            )
        }

        // 안쪽 아래 모서리: 14dp ㄱ자 표시. 끌어서 창 크기를 바꾼다(저장하지 않음, 기본 크기는 작업 편집에서 정한다).
        if (onResize != null) {
            val flip = drawerOnRight && display == OverlayDisplay.DRAWER
            Box(
                Modifier
                    .align(if (flip) Alignment.BottomStart else Alignment.BottomEnd)
                    .size(28.dp)
                    .pointerInput(Unit) {
                        detectDragGestures { change, drag ->
                            change.consume()
                            onResize(drag.x.toInt(), drag.y.toInt())
                        }
                    },
                contentAlignment = if (flip) Alignment.BottomStart else Alignment.BottomEnd,
            ) {
                ResizeCorner(flip, Modifier.padding(4.dp).size(14.dp))
            }
        }

        if (menuOpen) {
            val menuShape = RoundedCornerShape(Radii.overlay)
            Column(
                Modifier
                    .align(Alignment.TopEnd)
                    .padding(top = 42.dp, end = 12.dp)
                    .width(208.dp)
                    .clip(menuShape)
                    .background(OverlayColors.glass)
                    .border(1.dp, OverlayColors.glassBorder, menuShape)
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
private val LinkIconColor = Color(0xFF8E8E93)

/** 크기 조절 모서리: 흰색 70% 2dp 선의 ㄱ자(바깥 모서리 6dp 둥글게). [flip] 이면 왼쪽 아래 모서리. */
@Composable
private fun ResizeCorner(flip: Boolean, modifier: Modifier) {
    Canvas(modifier) {
        val w = 2.dp.toPx()
        val r = 6.dp.toPx()
        val half = w / 2
        val path = Path().apply {
            if (flip) {
                moveTo(half, 0f)
                lineTo(half, size.height - half - r)
                arcTo(
                    androidx.compose.ui.geometry.Rect(half, size.height - half - 2 * r, half + 2 * r, size.height - half),
                    180f, -90f, false,
                )
                lineTo(size.width, size.height - half)
            } else {
                moveTo(size.width - half, 0f)
                lineTo(size.width - half, size.height - half - r)
                arcTo(
                    androidx.compose.ui.geometry.Rect(size.width - half - 2 * r, size.height - half - 2 * r, size.width - half, size.height - half),
                    0f, 90f, false,
                )
                lineTo(0f, size.height - half)
            }
        }
        drawPath(path, Color.Black.copy(alpha = 0.4f), style = Stroke(w + 1.dp.toPx(), cap = StrokeCap.Round))
        drawPath(path, Color.White.copy(alpha = 0.7f), style = Stroke(w, cap = StrokeCap.Round))
    }
}

@Composable
private fun HeaderIcon(onClick: () -> Unit, content: @Composable () -> Unit) {
    Box(
        Modifier.size(36.dp).clip(CircleShape).clickable(onClick = onClick),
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
