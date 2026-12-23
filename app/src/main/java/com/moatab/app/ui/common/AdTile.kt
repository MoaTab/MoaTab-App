package com.moatab.app.ui.common

import android.content.pm.ApplicationInfo
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.moatab.app.R
import com.moatab.app.ui.theme.MoaTabTheme

/**
 * 광고 타일 자리를 보여 줄지. 프리미엄이면 보이지 않는다. 아직 광고 SDK 가 없어 개발용 빌드에서만 예시를 보여 주고
 * 배포용 빌드에서는 자리와 간격을 함께 없앤다.
 */
@Composable
internal fun showsAdTile(): Boolean {
    val context = LocalContext.current
    val debug = remember { context.applicationInfo.flags and ApplicationInfo.FLAG_DEBUGGABLE != 0 }
    return debug && !LocalPremium.current
}

/** 프리미엄을 산 사용자인지. 앱 화면 전체의 광고를 감추는 데 쓴다. */
internal val LocalPremium = compositionLocalOf { false }

/**
 * 목록 타일 모양의 네이티브 광고(88dp). 지금은 예시 글자만 채운다.
 * 오른쪽 위 24x24 는 광고 SDK 가 넣을 광고 정보 아이콘 자리라 비워 둔다.
 */
@Composable
internal fun AdTile(modifier: Modifier = Modifier) {
    val colors = MaterialTheme.colorScheme
    // 작업 타일(흰색)과 구분되는 옅은 면.
    val dark = colors.surface.luminance() < 0.5f
    val face = if (dark) Color(0xFF1D2024) else Color(0xFFF4F5F7)
    val iconFace = colors.surfaceContainerLow
    val strong = MoaTabTheme.extraColors.outlineStrong
    val shape = RoundedCornerShape(8.dp)
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(14.dp),
        modifier = modifier
            .fillMaxWidth()
            .height(88.dp)
            .background(face, shape)
            .border(1.dp, colors.outlineVariant, shape)
            .padding(start = 16.dp, end = 12.dp),
    ) {
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .size(40.dp)
                .background(iconFace, shape)
                .border(1.dp, colors.outlineVariant, shape),
        ) {
            Icon(
                painter = painterResource(R.drawable.ic_image_line),
                contentDescription = null,
                tint = colors.onSurfaceVariant,
                modifier = Modifier.size(22.dp),
            )
        }
        Column(modifier = Modifier.weight(1f)) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .height(18.dp)
                        .border(1.dp, strong, RoundedCornerShape(4.dp))
                        .padding(horizontal = 5.dp),
                ) {
                    Text(stringResource(R.string.ad_badge), style = style(11, 16, FontWeight.SemiBold), color = colors.onSurfaceVariant)
                }
                OneLine(stringResource(R.string.ad_sample_advertiser), style(12, 16, FontWeight.Normal), colors.onSurfaceVariant)
            }
            OneLine(
                stringResource(R.string.ad_sample_title),
                style(15, 20, FontWeight.SemiBold),
                colors.onSurface,
                Modifier.padding(top = 3.dp),
            )
            OneLine(
                stringResource(R.string.ad_sample_body),
                style(12, 16, FontWeight.Normal),
                colors.onSurfaceVariant,
                Modifier.padding(top = 1.dp),
            )
        }
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .padding(top = 14.dp)
                .height(36.dp)
                .background(iconFace, shape)
                .border(1.dp, strong, shape)
                .padding(horizontal = 12.dp),
        ) {
            Text(stringResource(R.string.ad_sample_action), style = style(13, 18, FontWeight.SemiBold), color = colors.onSurface)
        }
    }
}

@Composable
private fun OneLine(text: String, style: TextStyle, color: Color, modifier: Modifier = Modifier) {
    Text(text, style = style, color = color, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = modifier)
}

private fun style(size: Int, line: Int, weight: FontWeight) =
    TextStyle(fontSize = size.sp, lineHeight = line.sp, fontWeight = weight)
