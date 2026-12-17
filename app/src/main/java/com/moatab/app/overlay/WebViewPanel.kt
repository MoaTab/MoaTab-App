package com.moatab.app.overlay

import android.annotation.SuppressLint
import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.MoreVert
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
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import com.moatab.app.R
import com.moatab.app.ui.tasks.displayUrl
import com.moatab.app.ui.theme.OverlayColors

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
    onOpenInBrowser: () -> Unit,
    onCopyLink: () -> Unit,
    onClose: () -> Unit,
    onMove: (dx: Int, dy: Int) -> Unit,
    onResize: (dx: Int, dy: Int) -> Unit,
    modifier: Modifier = Modifier,
) {
    var webView by remember { mutableStateOf<WebView?>(null) }
    var menuOpen by remember { mutableStateOf(false) }
    val shape = RoundedCornerShape(12.dp)

    Box(
        modifier
            .fillMaxSize()
            .clip(shape)
            .background(OverlayColors.glassStrong)
            .border(1.dp, OverlayColors.glassBorder, shape),
    ) {
        Column(Modifier.fillMaxSize()) {
            Row(
                Modifier.fillMaxWidth().height(32.dp).padding(start = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = displayUrl(url),
                    color = OverlayColors.onGlassVariant,
                    fontSize = 12.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier
                        .weight(1f)
                        .pointerInput(Unit) {
                            detectDragGestures { change, drag ->
                                change.consume()
                                onMove(drag.x.toInt(), drag.y.toInt())
                            }
                        },
                )
                HeaderIcon(onClick = { menuOpen = !menuOpen }) {
                    Icon(
                        Icons.Rounded.MoreVert,
                        contentDescription = stringResource(R.string.overlay_webview_more),
                        tint = OverlayColors.onGlass,
                        modifier = Modifier.size(18.dp),
                    )
                }
                HeaderIcon(onClick = onClose) {
                    Icon(
                        Icons.Rounded.Close,
                        contentDescription = stringResource(R.string.overlay_webview_close),
                        tint = OverlayColors.onGlass,
                        modifier = Modifier.size(18.dp),
                    )
                }
            }
            AndroidView(
                modifier = Modifier.fillMaxWidth().weight(1f),
                factory = { context ->
                    WebView(context).apply {
                        settings.javaScriptEnabled = true
                        settings.domStorageEnabled = true
                        webViewClient = WebViewClient()
                        loadUrl(url)
                        webView = this
                    }
                },
                onRelease = { view ->
                    view.stopLoading()
                    view.destroy()
                    webView = null
                },
            )
        }

        // 오른쪽 아래 모서리: 끌어서 창 크기를 바꾼다(저장하지 않음, 기본 크기는 작업 편집에서 정한다).
        Box(
            Modifier
                .align(Alignment.BottomEnd)
                .size(28.dp)
                .pointerInput(Unit) {
                    detectDragGestures { change, drag ->
                        change.consume()
                        onResize(drag.x.toInt(), drag.y.toInt())
                    }
                },
            contentAlignment = Alignment.BottomEnd,
        ) {
            Box(
                Modifier
                    .padding(6.dp)
                    .size(width = 14.dp, height = 4.dp)
                    .clip(RoundedCornerShape(2.dp))
                    .background(OverlayColors.handle),
            )
        }

        if (menuOpen) {
            Column(
                Modifier
                    .align(Alignment.TopEnd)
                    .padding(top = 32.dp, end = 8.dp)
                    .width(176.dp)
                    .clip(RoundedCornerShape(8.dp))
                    .background(OverlayColors.glass)
                    .border(1.dp, OverlayColors.glassBorder, RoundedCornerShape(8.dp)),
            ) {
                MenuItem(stringResource(R.string.overlay_webview_reload)) {
                    menuOpen = false
                    webView?.reload()
                }
                MenuItem(stringResource(R.string.overlay_webview_open_browser)) {
                    menuOpen = false
                    onOpenInBrowser()
                }
                MenuItem(stringResource(R.string.overlay_webview_copy_link)) {
                    menuOpen = false
                    onCopyLink()
                }
            }
        }
    }
}

@Composable
private fun HeaderIcon(onClick: () -> Unit, content: @Composable () -> Unit) {
    Box(
        Modifier.size(32.dp).clickable(onClick = onClick),
        contentAlignment = Alignment.Center,
    ) { content() }
}

@Composable
private fun MenuItem(label: String, onClick: () -> Unit) {
    Text(
        text = label,
        color = OverlayColors.onGlass,
        fontSize = 14.sp,
        modifier = Modifier.fillMaxWidth().clickable(onClick = onClick).padding(horizontal = 16.dp, vertical = 12.dp),
    )
}
