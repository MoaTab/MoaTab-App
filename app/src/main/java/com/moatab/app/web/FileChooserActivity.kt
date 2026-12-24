package com.moatab.app.web

import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.webkit.ValueCallback
import android.webkit.WebChromeClient
import androidx.activity.ComponentActivity
import androidx.activity.result.contract.ActivityResultContracts
import com.moatab.app.overlay.OverlayWindow

/**
 * 오버레이 웹뷰의 파일 올리기. 서비스는 고른 결과를 받을 수 없어 투명한 화면이 대신 연다.
 * 고르는 동안에는 오버레이 창이 선택기를 가리지 않게 감춘다.
 */
class FileChooserActivity : ComponentActivity() {
    private val launcher = registerForActivityResult(ActivityResultContracts.StartActivityForResult()) { result ->
        finishWith(WebChromeClient.FileChooserParams.parseResult(result.resultCode, result.data))
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        OverlayWindow.setAllHidden(true)
        if (savedInstanceState != null) return
        val intent = chooser
        if (intent == null) {
            finishWith(null)
            return
        }
        try {
            launcher.launch(intent)
        } catch (_: ActivityNotFoundException) {
            finishWith(null)
        }
    }

    override fun onDestroy() {
        // 결과 없이 닫혀도 웹 페이지와 오버레이 창은 돌려놓는다.
        if (isFinishing) {
            answer(null)
            OverlayWindow.setAllHidden(false)
        }
        super.onDestroy()
    }

    private fun finishWith(files: Array<Uri>?) {
        answer(files)
        finish()
    }

    companion object {
        private var chooser: Intent? = null
        private var callback: ValueCallback<Array<Uri>>? = null

        private fun answer(files: Array<Uri>?) {
            callback?.onReceiveValue(files)
            callback = null
            chooser = null
        }

        fun open(context: Context, params: WebChromeClient.FileChooserParams, onChosen: ValueCallback<Array<Uri>>) {
            answer(null)
            callback = onChosen
            chooser = params.createIntent().apply {
                if (params.mode == WebChromeClient.FileChooserParams.MODE_OPEN_MULTIPLE) {
                    putExtra(Intent.EXTRA_ALLOW_MULTIPLE, true)
                }
            }
            context.startActivity(Intent(context, FileChooserActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
        }
    }
}
