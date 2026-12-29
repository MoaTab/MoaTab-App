package com.moatab.app.overlay

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.moatab.app.R

/** 접힌 팝업 아이콘의 지름과, 화면 가장자리에서 띄우는 거리. */
internal val PopupIconSize = 52.dp
internal val PopupIconMargin = 8.dp

/** 접힌 팝업: 주소의 첫 글자를 담은 원. 누르면 [onClick]. */
@Composable
internal fun PopupIcon(url: String, onClick: (() -> Unit)?, modifier: Modifier = Modifier) {
    val label = stringResource(R.string.overlay_unfold)
    val letter = url.substringAfter("://").removePrefix("www.").take(1).uppercase()
    Box(
        contentAlignment = Alignment.Center,
        modifier = modifier
            .size(PopupIconSize)
            .background(Color(0xF0141619), CircleShape)
            .border(1.dp, Color(0x29FFFFFF), CircleShape)
            .then(
                if (onClick == null) Modifier
                else Modifier
                    .semantics { contentDescription = label }
                    .clickable(interactionSource = null, indication = null, onClick = onClick),
            ),
    ) {
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier.size(28.dp).background(Color(0xFFECEEF1), RoundedCornerShape(7.dp)),
        ) {
            Text(letter, color = Color(0xFF16181D), fontSize = 15.sp, fontWeight = FontWeight.SemiBold)
        }
    }
}
