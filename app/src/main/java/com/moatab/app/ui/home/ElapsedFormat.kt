package com.moatab.app.ui.home

import java.util.Locale

/** 경과 시간을 `m:ss`, 한 시간 이상이면 `h:mm:ss` 로. 음수는 0 으로 본다. */
fun formatElapsed(elapsedMillis: Long): String {
    val total = (elapsedMillis / 1000).coerceAtLeast(0)
    val hours = total / 3600
    val minutes = (total % 3600) / 60
    val seconds = total % 60
    return if (hours > 0) {
        String.format(Locale.ROOT, "%d:%02d:%02d", hours, minutes, seconds)
    } else {
        String.format(Locale.ROOT, "%d:%02d", minutes, seconds)
    }
}

/** 머리줄·히어로에 쓰는 `hh:mm:ss`(항상 두 자리). 음수는 0 으로 본다. */
fun formatElapsedClock(elapsedMillis: Long): String {
    val total = (elapsedMillis / 1000).coerceAtLeast(0)
    return String.format(Locale.ROOT, "%02d:%02d:%02d", total / 3600, (total % 3600) / 60, total % 60)
}
