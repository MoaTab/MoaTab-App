package com.moatab.app.web

import android.annotation.SuppressLint
import android.app.DownloadManager
import android.content.Context
import android.graphics.Color
import android.graphics.PixelFormat
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.view.Gravity
import android.view.KeyEvent
import android.view.View
import android.view.ViewGroup
import android.view.WindowManager
import android.webkit.CookieManager
import android.webkit.DownloadListener
import android.webkit.URLUtil
import android.webkit.ValueCallback
import android.webkit.WebChromeClient
import android.webkit.WebView
import android.widget.FrameLayout
import android.widget.ImageButton
import android.widget.Toast
import com.moatab.app.R

/** 오버레이 웹뷰의 전체 화면 영상과 파일 올리기. */
class OverlayChromeClient(private val context: Context) : WebChromeClient() {
    private val windowManager = context.getSystemService(WindowManager::class.java)
    private var fullscreen: View? = null
    private var callback: CustomViewCallback? = null

    override fun onShowCustomView(view: View, callback: CustomViewCallback) {
        if (fullscreen != null) {
            callback.onCustomViewHidden()
            return
        }
        this.callback = callback
        val frame = object : FrameLayout(context) {
            override fun dispatchKeyEvent(event: KeyEvent): Boolean {
                if (event.keyCode != KeyEvent.KEYCODE_BACK) return super.dispatchKeyEvent(event)
                if (event.action == KeyEvent.ACTION_UP) exit()
                return true
            }
        }
        frame.setBackgroundColor(Color.BLACK)
        frame.addView(view, ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT)
        val density = context.resources.displayMetrics.density
        val size = (48 * density).toInt()
        val close = ImageButton(context).apply {
            setImageResource(R.drawable.ic_close_line)
            setColorFilter(Color.WHITE)
            setBackgroundColor(Color.TRANSPARENT)
            contentDescription = context.getString(R.string.overlay_fullscreen_close)
            setOnClickListener { exit() }
        }
        frame.addView(
            close,
            FrameLayout.LayoutParams(size, size, Gravity.TOP or Gravity.END).apply { topMargin = (24 * density).toInt() },
        )
        @Suppress("DEPRECATION")
        frame.systemUiVisibility = View.SYSTEM_UI_FLAG_FULLSCREEN or View.SYSTEM_UI_FLAG_HIDE_NAVIGATION or
            View.SYSTEM_UI_FLAG_IMMERSIVE_STICKY
        val params = WindowManager.LayoutParams(
            WindowManager.LayoutParams.MATCH_PARENT,
            WindowManager.LayoutParams.MATCH_PARENT,
            WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY,
            WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN or WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON,
            PixelFormat.OPAQUE,
        )
        if (Build.VERSION.SDK_INT >= 28) {
            params.layoutInDisplayCutoutMode = WindowManager.LayoutParams.LAYOUT_IN_DISPLAY_CUTOUT_MODE_SHORT_EDGES
        }
        windowManager.addView(frame, params)
        fullscreen = frame
    }

    override fun onHideCustomView() {
        val view = fullscreen ?: return
        fullscreen = null
        callback = null
        windowManager.removeViewImmediate(view)
    }

    /** 앱 쪽에서 전체 화면을 끝낸다. 웹뷰를 없앨 때도 부른다. */
    fun exit() {
        val pending = callback
        onHideCustomView()
        pending?.onCustomViewHidden()
    }

    override fun onShowFileChooser(
        webView: WebView,
        filePathCallback: ValueCallback<Array<Uri>>,
        fileChooserParams: FileChooserParams,
    ): Boolean {
        FileChooserActivity.open(context, fileChooserParams, filePathCallback)
        return true
    }
}

/** 웹 페이지의 파일 받기. 기기의 다운로드 관리자에게 맡긴다. */
@SuppressLint("InlinedApi")
fun downloadListener(context: Context) = DownloadListener { url, userAgent, disposition, mimeType, _ ->
    val started = URLUtil.isNetworkUrl(url) && runCatching {
        val name = URLUtil.guessFileName(url, disposition, mimeType)
        val request = DownloadManager.Request(Uri.parse(url))
            .setMimeType(mimeType)
            .setTitle(name)
            .addRequestHeader("User-Agent", userAgent)
            .setNotificationVisibility(DownloadManager.Request.VISIBILITY_VISIBLE_NOTIFY_COMPLETED)
        CookieManager.getInstance().getCookie(url)?.let { request.addRequestHeader("Cookie", it) }
        // 9 이하에서 공용 다운로드 폴더에 쓰려면 저장소 권한이 필요해 앱 폴더에 받는다.
        if (Build.VERSION.SDK_INT >= 29) {
            request.setDestinationInExternalPublicDir(Environment.DIRECTORY_DOWNLOADS, name)
        } else {
            request.setDestinationInExternalFilesDir(context, Environment.DIRECTORY_DOWNLOADS, name)
        }
        context.getSystemService(DownloadManager::class.java).enqueue(request)
    }.isSuccess
    Toast.makeText(
        context,
        if (started) R.string.download_started else R.string.download_unsupported,
        Toast.LENGTH_SHORT,
    ).show()
}
