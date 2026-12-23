package com.moatab.app.web

import android.content.Context
import android.graphics.Bitmap
import android.webkit.WebResourceRequest
import android.webkit.WebResourceResponse
import android.webkit.WebView
import android.webkit.WebViewClient
import java.io.ByteArrayInputStream

/**
 * [host] 가 광고 목록의 도메인(또는 그 하위)이고 보고 있는 페이지와 다른 곳이면 막는다.
 * 페이지 자신의 주소는 목록에 있어도 막지 않는다.
 */
internal fun isAdRequest(host: String, pageHost: String?, domains: Set<String>): Boolean {
    if (pageHost != null && siteOf(host) == siteOf(pageHost)) return false
    var rest = host
    while ('.' in rest) {
        if (rest in domains) return true
        rest = rest.substringAfter('.')
    }
    return false
}

/** 같은 사이트인지 견줄 이름: 뒤의 두 마디, co.kr 처럼 두 마디가 공통 접미사면 세 마디. */
private fun siteOf(host: String): String {
    val labels = host.split('.')
    val shared = labels.size > 2 && labels.last().length == 2 && labels[labels.size - 2].length <= 3
    return labels.takeLast(if (shared) 3 else 2).joinToString(".")
}

/** EasyList 의 도메인 규칙. 처음 쓸 때 한 번 읽는다. */
private object AdDomains {
    private var domains: Set<String>? = null

    @Synchronized
    fun get(context: Context): Set<String> = domains ?: context.assets.open("ad_domains.txt").bufferedReader().useLines { lines ->
        lines.filterNot { it.isEmpty() || it.startsWith("#") }.toHashSet()
    }.also { domains = it }
}

/** 목록에 없이도 자주 남는 광고 빈칸을 감춘다. */
private const val HIDE_SCRIPT =
    "(function(){var s=document.createElement('style');" +
        "s.textContent='ins.adsbygoogle,[id^=\"google_ads\"],[id^=\"div-gpt-ad\"],iframe[src*=\"doubleclick.net\"]" +
        "{display:none!important}';document.documentElement.appendChild(s);})()"

/** 광고 서버로 가는 요청에 빈 응답을 주는 웹뷰 클라이언트. */
class AdBlockClient(private val context: Context) : WebViewClient() {
    // 요청 검사는 다른 스레드에서 돈다.
    @Volatile
    private var pageHost: String? = null

    override fun onPageStarted(view: WebView, url: String, favicon: Bitmap?) {
        pageHost = android.net.Uri.parse(url).host
    }

    override fun shouldInterceptRequest(view: WebView, request: WebResourceRequest): WebResourceResponse? {
        val host = request.url.host ?: return null
        if (request.isForMainFrame) {
            pageHost = host
            return null
        }
        if (!isAdRequest(host, pageHost, AdDomains.get(context))) return null
        return WebResourceResponse("text/plain", "utf-8", ByteArrayInputStream(ByteArray(0)))
    }

    override fun onPageFinished(view: WebView, url: String) {
        view.evaluateJavascript(HIDE_SCRIPT, null)
    }
}
