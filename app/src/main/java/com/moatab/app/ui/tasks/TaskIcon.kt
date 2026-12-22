package com.moatab.app.ui.tasks

import androidx.annotation.DrawableRes
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.moatab.app.R
import androidx.compose.ui.graphics.Color
import androidx.compose.material3.MaterialTheme
import androidx.compose.foundation.BorderStroke
import com.moatab.app.data.local.IconKind
import com.moatab.app.data.local.TaskEntity
import com.moatab.app.data.local.TaskGlyph
import com.moatab.app.ui.theme.Sizes
import com.moatab.app.ui.theme.TaskIconColors

@DrawableRes
internal fun TaskGlyph.drawableRes(): Int = when (this) {
    TaskGlyph.STAR -> R.drawable.ic_glyph_star
    TaskGlyph.HEART -> R.drawable.ic_glyph_heart
    TaskGlyph.BOLT -> R.drawable.ic_glyph_bolt
    TaskGlyph.BOOKMARK -> R.drawable.ic_glyph_bookmark
    TaskGlyph.CART -> R.drawable.ic_glyph_cart
    TaskGlyph.MUSIC -> R.drawable.ic_glyph_music
    TaskGlyph.GAMEPAD -> R.drawable.ic_glyph_gamepad
    TaskGlyph.GLOBE -> R.drawable.ic_glyph_globe
    TaskGlyph.PLAY -> R.drawable.ic_glyph_play
    TaskGlyph.LIST -> R.drawable.ic_glyph_list
    TaskGlyph.CHAT -> R.drawable.ic_glyph_chat
    TaskGlyph.GIFT -> R.drawable.ic_glyph_gift
    TaskGlyph.COIN -> R.drawable.ic_glyph_coin
    TaskGlyph.COLUMNS -> R.drawable.ic_glyph_columns
}

/**
 * 작업 아이콘(원형). 연한 회색 원에 1dp 선을 두르고, 안쪽 그림(또는 이름 첫 글자)에만 작업 색을 쓴다.
 * 올린 이미지가 있으면 그 이미지가 원을 채운다.
 */
@Composable
internal fun TaskIcon(
    task: TaskEntity,
    size: Dp = Sizes.touchTarget,
    letter: String? = null,
    background: Color = MaterialTheme.colorScheme.surfaceContainer,
    line: Color = MaterialTheme.colorScheme.outlineVariant,
    /** 그림 색을 직접 정할 때(홈 퀵 작업). 없으면 작업의 아이콘 색. */
    tint: Color? = null,
) {
    val image = rememberTaskIconBitmap(if (task.iconKind == IconKind.IMAGE) task.iconImageFile else null)
    val content = tint ?: TaskIconColors.get(task.iconColor).background
    val glyph = if (task.iconKind == IconKind.GLYPH) TaskGlyph.fromKey(task.iconGlyph) else null
    Surface(
        shape = CircleShape,
        color = background,
        border = BorderStroke(1.dp, line),
        modifier = Modifier.size(size),
    ) {
        when {
            image != null -> Image(
                bitmap = image,
                contentDescription = null,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize(),
            )
            glyph != null -> Box(contentAlignment = Alignment.Center) {
                Icon(
                    painter = painterResource(glyph.drawableRes()),
                    contentDescription = null,
                    tint = content,
                    // 48dp 원에 26dp, 64dp 원에 28dp.
                    modifier = Modifier.size(if (size > 48.dp) 28.dp else 26.dp),
                )
            }
            else -> Box(contentAlignment = Alignment.Center) {
                Text(
                    text = letter ?: task.title.firstOrNull()?.toString().orEmpty(),
                    style = TextStyle(fontSize = if (size > 48.dp) 24.sp else 20.sp, fontWeight = FontWeight.SemiBold),
                    color = content,
                )
            }
        }
    }
}
