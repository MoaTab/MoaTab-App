package com.moatab.app.ui.tasks

/** 목록에 보여줄 URL: 스킴·www.·끝 슬래시를 뗀다. (m.youtube.com/shorts) */
internal fun displayUrl(url: String): String =
    url.trim()
        .removePrefix("https://")
        .removePrefix("http://")
        .removePrefix("www.")
        .trimEnd('/')
