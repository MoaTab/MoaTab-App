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
import com.moatab.app.ui.theme.TaskIconColor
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
 * 작업 아이콘(원형). 올린 이미지가 있으면 그 이미지, 고른 그림이 있으면 색 위에 그림(28dp),
 * 아니면 색 위에 이름 첫 글자.
 */
@Composable
internal fun TaskIcon(
    task: TaskEntity,
    size: Dp = Sizes.railItem,
    letter: String? = null,
    /** 색을 직접 정할 때(홈 퀵 작업의 흰 원). 없으면 작업의 아이콘 색. */
    colors: TaskIconColor? = null,
) {
    val image = rememberTaskIconBitmap(if (task.iconKind == IconKind.IMAGE) task.iconImageFile else null)
    val color = colors ?: TaskIconColors.get(task.iconColor)
    val glyph = if (task.iconKind == IconKind.GLYPH) TaskGlyph.fromKey(task.iconGlyph) else null
    Surface(shape = CircleShape, color = color.background, modifier = Modifier.size(size)) {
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
                    tint = color.content,
                    modifier = Modifier.size(minOf(28.dp, size / 2)),
                )
            }
            else -> Box(contentAlignment = Alignment.Center) {
                Text(
                    text = letter ?: task.title.firstOrNull()?.toString().orEmpty(),
                    style = TextStyle(fontSize = (size.value * 0.39f).sp, fontWeight = FontWeight.Bold),
                    color = color.content,
                )
            }
        }
    }
}
