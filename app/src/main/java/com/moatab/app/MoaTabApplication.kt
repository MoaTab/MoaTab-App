package com.moatab.app

import android.app.Application
import com.google.android.gms.ads.MobileAds
import dagger.hilt.android.HiltAndroidApp
import kotlin.concurrent.thread

@HiltAndroidApp
class MoaTabApplication : Application() {
    override fun onCreate() {
        super.onCreate()
        // 초기화는 오래 걸릴 수 있어 화면 스레드 밖에서 부른다.
        if (BuildConfig.NATIVE_AD_UNIT.isNotEmpty()) thread { MobileAds.initialize(this) }
    }
}
