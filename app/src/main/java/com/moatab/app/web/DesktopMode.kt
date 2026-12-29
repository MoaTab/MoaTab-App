package com.moatab.app.web

/** 데스크톱 모드에서 페이지를 배치하는 너비(dp). 반응형 페이지가 PC 배치를 고르는 폭이다. */
const val DESKTOP_PAGE_WIDTH_DP = 1024

/** 웹뷰의 기본 [userAgent] 를 PC 크롬의 것으로 바꾼다. 크롬 버전은 그대로 둔다. */
internal fun desktopUserAgent(userAgent: String): String {
    val chrome = Regex("Chrome/[\\d.]+").find(userAgent)?.value ?: "Chrome/120.0.0.0"
    return "Mozilla/5.0 (X11; Linux x86_64) AppleWebKit/537.36 (KHTML, like Gecko) $chrome Safari/537.36"
}
