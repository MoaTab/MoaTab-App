package com.moatab.app.web

import android.app.PendingIntent
import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.widget.RemoteViews
import androidx.browser.customtabs.CustomTabColorSchemeParams
import androidx.browser.customtabs.CustomTabsClient
import androidx.browser.customtabs.CustomTabsIntent
import com.moatab.app.R
import kotlinx.coroutines.channels.BufferOverflow
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.receiveAsFlow

/** 브라우저에서 고른 웹 화면. */
data class PickedPage(val url: String, val title: String)

/**
 * 웹 화면 고르기: 브라우저를 주소창째로 앱 위에 띄우고(Custom Tabs), 아래 막대만 '이전'·'이 화면 선택'으로 바꾼다.
 * 아래 막대를 보여주지 않는 삼성 인터넷은 기본 브라우저여도 쓰지 않는다.
 * 버튼을 누르면 브라우저가 지금 보는 주소를 [WebPickActivity] 로 보낸다.
 */
object WebPicker {
    private val channel = Channel<PickedPage>(capacity = 1, onBufferOverflow = BufferOverflow.DROP_OLDEST)

    /** 고른 화면. 작업 만들기 화면이 받는다. */
    val picks: Flow<PickedPage> = channel.receiveAsFlow()

    internal fun deliver(page: PickedPage) {
        channel.trySend(page)
    }

    /** 브라우저를 연다. 아래 막대를 띄울 수 있는 브라우저가 없으면 false. */
    fun open(context: Context, url: String, dark: Boolean): Boolean {
        val browser = browserFor(context) ?: return false
        val barColor = if (dark) 0xFF141619.toInt() else 0xFFF4F5F7.toInt()
        val tab = CustomTabsIntent.Builder()
            .setColorScheme(if (dark) CustomTabsIntent.COLOR_SCHEME_DARK else CustomTabsIntent.COLOR_SCHEME_LIGHT)
            .setDefaultColorSchemeParams(CustomTabColorSchemeParams.Builder().setNavigationBarColor(barColor).build())
            .setShareState(CustomTabsIntent.SHARE_STATE_OFF)
            .setSecondaryToolbarViews(
                bar(context, dark, barColor),
                intArrayOf(R.id.web_pick_previous, R.id.web_pick_select),
                clickIntent(context),
            )
            .build()
        tab.intent.setPackage(browser)
        return try {
            tab.launchUrl(context, Uri.parse(url))
            true
        } catch (_: ActivityNotFoundException) {
            false
        }
    }

    /** 기본 브라우저, 안 되면 Chrome, 그다음 설치된 다른 브라우저. */
    private fun browserFor(context: Context): String? {
        val supported = context.packageManager
            .queryIntentServices(Intent(CUSTOM_TABS_SERVICE), 0)
            .map { it.serviceInfo.packageName }
            .filter { it != SAMSUNG_INTERNET }
        val preferred = CustomTabsClient.getPackageName(context, emptyList())
        return listOfNotNull(preferred, CHROME).firstOrNull { it in supported } ?: supported.firstOrNull()
    }

    private fun bar(context: Context, dark: Boolean, barColor: Int) =
        RemoteViews(context.packageName, R.layout.web_pick_bar).apply {
            setInt(R.id.web_pick_bar, "setBackgroundColor", barColor)
            setInt(
                R.id.web_pick_previous, "setBackgroundResource",
                if (dark) R.drawable.web_pick_previous_dark else R.drawable.web_pick_previous_light,
            )
            setTextColor(R.id.web_pick_previous, if (dark) 0xFFECEEF1.toInt() else 0xFF16181D.toInt())
            setInt(
                R.id.web_pick_select, "setBackgroundResource",
                if (dark) R.drawable.web_pick_select_dark else R.drawable.web_pick_select_light,
            )
            setTextColor(R.id.web_pick_select, if (dark) 0xFF522000.toInt() else 0xFFFFFFFF.toInt())
        }

    /** 브라우저가 지금 주소와 누른 버튼을 채워 넣어야 하므로 바꿀 수 있는(mutable) 인텐트여야 한다. */
    private fun clickIntent(context: Context): PendingIntent {
        val mutable = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) PendingIntent.FLAG_MUTABLE else 0
        return PendingIntent.getActivity(
            context,
            0,
            Intent(context, WebPickActivity::class.java),
            PendingIntent.FLAG_UPDATE_CURRENT or mutable,
        )
    }

    private const val CUSTOM_TABS_SERVICE = "android.support.customtabs.action.CustomTabsService"
    private const val SAMSUNG_INTERNET = "com.sec.android.app.sbrowser"
    private const val CHROME = "com.android.chrome"
}
