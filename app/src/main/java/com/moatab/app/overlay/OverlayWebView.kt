package com.moatab.app.overlay

import android.content.Context
import android.view.View
import android.webkit.WebView

/**
 * 오버레이 창의 웹뷰. 창이 접히거나 가려지면 웹뷰는 페이지를 멈추는데, [keepPlaying] 이면 보이는 것처럼 알려
 * 영상·음성이 이어지게 하고, 아니면 재생 중인 것을 멈춘다.
 */
internal class OverlayWebView(context: Context) : WebView(context) {
    var keepPlaying = true

    override fun onWindowVisibilityChanged(visibility: Int) {
        if (visibility != View.VISIBLE && !keepPlaying) evaluateJavascript(PAUSE_MEDIA, null)
        super.onWindowVisibilityChanged(if (keepPlaying) View.VISIBLE else visibility)
    }

    private companion object {
        const val PAUSE_MEDIA = "document.querySelectorAll('video,audio').forEach(function(m){m.pause()})"
    }
}
