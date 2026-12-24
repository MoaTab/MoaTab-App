package com.moatab.app.ui.common

import com.moatab.app.BuildConfig
import com.google.android.gms.ads.nativead.NativeAdView
import com.google.android.gms.ads.nativead.NativeAd
import androidx.compose.ui.viewinterop.AndroidView
import androidx.compose.ui.graphics.toArgb
import androidx.compose.runtime.key
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.foundation.layout.fillMaxSize
import android.widget.TextView
import android.widget.ImageView
import android.view.View
import android.view.LayoutInflater
import android.graphics.drawable.GradientDrawable
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import com.moatab.app.R
import com.moatab.app.ui.theme.MoaTabTheme

/** 광고 자리를 보여 줄지. 프리미엄이거나 광고 단위 ID 가 없는 빌드에서는 자리와 간격을 함께 없앤다. */
@Composable
internal fun showsAdTile(): Boolean = BuildConfig.NATIVE_AD_UNIT.isNotEmpty() && !LocalPremium.current

/** 프리미엄을 산 사용자인지. 앱 화면 전체의 광고를 감추는 데 쓴다. */
internal val LocalPremium = compositionLocalOf { false }

/**
 * 목록 타일 모양의 네이티브 광고(88dp). 불러오는 동안은 빈 면을 두고, 불러오지 못하면 자리를 접는다.
 * [slot] 은 화면 안의 광고 자리 이름으로, 한 화면에서 겹치면 안 된다.
 */
@Composable
internal fun AdTile(slot: String, modifier: Modifier = Modifier) {
    val context = LocalContext.current
    val state = remember(slot) { NativeAds.slot(slot) }
    LaunchedEffect(state) { state.load(context) }
    if (state.failed) return

    val colors = MaterialTheme.colorScheme
    // 작업 타일(흰색)과 구분되는 옅은 면.
    val dark = colors.surface.luminance() < 0.5f
    val look = AdColors(
        face = if (dark) Color(0xFF1D2024) else Color(0xFFF4F5F7),
        button = colors.surfaceContainerLow.toArgb(),
        line = colors.outlineVariant.toArgb(),
        strong = MoaTabTheme.extraColors.outlineStrong.toArgb(),
        text = colors.onSurface.toArgb(),
        sub = colors.onSurfaceVariant.toArgb(),
    )
    val shape = RoundedCornerShape(8.dp)
    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(88.dp)
            .background(look.face, shape)
            .border(1.dp, colors.outlineVariant, shape),
    ) {
        val ad = state.ad ?: return@Box
        key(ad) {
            AndroidView(
                factory = { LayoutInflater.from(it).inflate(R.layout.ad_native_tile, null) as NativeAdView },
                update = { view -> view.bind(ad, look) },
                onRelease = { it.destroy() },
                modifier = Modifier.fillMaxSize(),
            )
        }
    }
}

private data class AdColors(val face: Color, val button: Int, val line: Int, val strong: Int, val text: Int, val sub: Int)

private fun NativeAdView.bind(ad: NativeAd, colors: AdColors) {
    val density = resources.displayMetrics.density
    fun box(fill: Int, stroke: Int, radius: Int) = GradientDrawable().apply {
        setColor(fill)
        setStroke(density.toInt().coerceAtLeast(1), stroke)
        cornerRadius = radius * density
    }
    val badge = findViewById<TextView>(R.id.ad_badge)
    badge.setTextColor(colors.sub)
    badge.background = box(android.graphics.Color.TRANSPARENT, colors.strong, 4)

    val icon = findViewById<ImageView>(R.id.ad_icon)
    icon.setImageDrawable(ad.icon?.drawable)
    icon.background = box(colors.button, colors.line, 8)
    icon.clipToOutline = true
    iconView = icon

    fun text(id: Int, value: String?, color: Int): TextView = findViewById<TextView>(id).apply {
        setTextColor(color)
        this.text = value.orEmpty()
    }
    advertiserView = text(R.id.ad_advertiser, ad.advertiser, colors.sub)
    headlineView = text(R.id.ad_headline, ad.headline, colors.text)
    bodyView = text(R.id.ad_body, ad.body, colors.sub)
    val action = text(R.id.ad_action, ad.callToAction, colors.text)
    action.background = box(colors.button, colors.strong, 8)
    action.visibility = if (ad.callToAction == null) View.GONE else View.VISIBLE
    callToActionView = action

    // 마지막에 불러야 위에서 정한 자리로 클릭이 기록된다.
    setNativeAd(ad)
}
