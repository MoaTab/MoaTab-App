package com.moatab.app.web

import android.app.Activity
import android.content.Intent
import android.os.Bundle
import androidx.browser.customtabs.CustomTabsIntent
import com.moatab.app.MainActivity
import com.moatab.app.R

/** 브라우저 아래 막대를 누르면 열린다. 고른 주소를 넘기고, 브라우저를 닫아 앱 화면으로 돌아간다. */
class WebPickActivity : Activity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val clicked = intent.getIntExtra(CustomTabsIntent.EXTRA_REMOTEVIEWS_CLICKED_ID, 0)
        val url = intent.dataString
        if (clicked == R.id.web_pick_select && url != null) {
            WebPicker.deliver(PickedPage(url, intent.getStringExtra(Intent.EXTRA_SUBJECT).orEmpty()))
        }
        // 브라우저는 앱과 같은 작업에 쌓여 있어서, 앱 화면으로 돌아가면 함께 닫힌다.
        startActivity(
            Intent(this, MainActivity::class.java)
                .addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP),
        )
        finish()
    }
}
