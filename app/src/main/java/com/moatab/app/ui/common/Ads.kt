package com.moatab.app.ui.common

import android.app.Activity
import android.content.Context
import android.os.SystemClock
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import com.google.android.gms.ads.AdListener
import com.google.android.gms.ads.AdLoader
import com.google.android.gms.ads.AdError
import com.google.android.gms.ads.AdRequest
import com.google.android.gms.ads.FullScreenContentCallback
import com.google.android.gms.ads.LoadAdError
import com.google.android.gms.ads.interstitial.InterstitialAd
import com.google.android.gms.ads.interstitial.InterstitialAdLoadCallback
import com.google.android.gms.ads.nativead.NativeAd
import com.moatab.app.BuildConfig
import com.moatab.app.overlay.OverlayWindow

/** 광고는 만든 지 한 시간이 지나면 쓸 수 없다. */
private const val AD_LIFETIME_MS = 55 * 60 * 1000L

/** 광고 자리 하나의 네이티브 광고. 스크롤하거나 화면을 오갈 때 다시 불러오지 않게 자리마다 갖고 있는다. */
internal class NativeSlot {
    var ad by mutableStateOf<NativeAd?>(null)
        private set
    var failed by mutableStateOf(false)
        private set
    private var requestedAt = 0L

    fun load(context: Context) {
        val now = SystemClock.elapsedRealtime()
        if (!failed && requestedAt != 0L && now - requestedAt < AD_LIFETIME_MS) return
        requestedAt = now
        failed = false
        AdLoader.Builder(context.applicationContext, BuildConfig.NATIVE_AD_UNIT)
            .forNativeAd { loaded ->
                ad?.destroy()
                ad = loaded
            }
            .withAdListener(object : AdListener() {
                override fun onAdFailedToLoad(error: LoadAdError) {
                    failed = ad == null
                }
            })
            .build()
            .loadAd(AdRequest.Builder().build())
    }
}

internal object NativeAds {
    private val slots = mutableMapOf<String, NativeSlot>()

    fun slot(key: String) = slots.getOrPut(key) { NativeSlot() }
}

/** 전면 광고. 미리 불러 두고, 준비가 안 됐으면 그냥 넘어간다. */
internal object Interstitial {
    private var ad: InterstitialAd? = null
    private var loadedAt = 0L
    private var loading = false

    fun preload(context: Context) {
        if (BuildConfig.INTERSTITIAL_AD_UNIT.isEmpty() || loading || fresh() != null) return
        loading = true
        InterstitialAd.load(
            context.applicationContext,
            BuildConfig.INTERSTITIAL_AD_UNIT,
            AdRequest.Builder().build(),
            object : InterstitialAdLoadCallback() {
                override fun onAdLoaded(loaded: InterstitialAd) {
                    ad = loaded
                    loadedAt = SystemClock.elapsedRealtime()
                    loading = false
                }

                override fun onAdFailedToLoad(error: LoadAdError) {
                    loading = false
                }
            },
        )
    }

    private fun fresh() = ad?.takeIf { SystemClock.elapsedRealtime() - loadedAt < AD_LIFETIME_MS }

    /** 광고를 띄우고 닫히면 [onClose]. 띄울 광고가 없으면 바로 [onClose]. */
    fun show(activity: Activity?, onClose: () -> Unit) {
        val ready = fresh()
        if (activity == null || ready == null) {
            onClose()
            return
        }
        ad = null
        // 퀵 바와 웹 창은 광고를 가리므로 광고가 앞에 있는 동안만 감춘다.
        OverlayWindow.setAllHidden(true)
        fun done() {
            OverlayWindow.setAllHidden(false)
            onClose()
        }
        ready.fullScreenContentCallback = object : FullScreenContentCallback() {
            override fun onAdDismissedFullScreenContent() = done()
            override fun onAdFailedToShowFullScreenContent(error: AdError) = done()
        }
        ready.show(activity)
    }
}
