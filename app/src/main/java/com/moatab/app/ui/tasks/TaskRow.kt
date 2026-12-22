package com.moatab.app.ui.tasks

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.moatab.app.R
import androidx.compose.ui.draw.clip
import androidx.compose.foundation.border
import com.moatab.app.ui.theme.Radii
import com.moatab.app.ui.theme.CssLineHeight
import com.moatab.app.data.local.TaskType
import com.moatab.app.data.local.TaskWithWebViews

private val RowTitle = TextStyle(fontSize = 16.sp, lineHeight = 22.sp, lineHeightStyle = CssLineHeight, fontWeight = FontWeight.SemiBold)
private val RowSub = TextStyle(fontSize = 12.sp, lineHeight = 16.sp, lineHeightStyle = CssLineHeight, fontWeight = FontWeight.Normal)
private val RowType = RowSub.copy(fontWeight = FontWeight.SemiBold)

/**
 * 작업 타일(디자인): 높이 72dp 카드. 48dp 아이콘, 제목, `유형 · 설명` 한 줄, 오른쪽에 더보기(40dp).
 * [menu] 는 더보기 버튼 위에 붙는 메뉴(드롭다운 등), [moreModifier] 는 더보기 버튼의 위치를 알아낼 때 쓴다.
 */
@Composable
internal fun TaskRow(
    item: TaskWithWebViews,
    subtitle: String,
    onMore: () -> Unit,
    modifier: Modifier = Modifier,
    onClick: (() -> Unit)? = null,
    /** 작업 만들기 미리보기처럼 이름이 아직 없을 때 대신 보여 줄 글자와 색. */
    title: String = item.task.title,
    titleColor: Color = MaterialTheme.colorScheme.onSurface,
    iconLetter: String? = null,
    moreModifier: Modifier = Modifier,
    menu: @Composable () -> Unit = {},
) {
    val colors = MaterialTheme.colorScheme
    val shape = RoundedCornerShape(Radii.card)
    val type = if (item.task.type == TaskType.SPLIT) R.string.task_type_split else R.string.task_type_webview
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(14.dp),
        modifier = modifier
            .fillMaxWidth()
            .height(72.dp)
            .clip(shape)
            .background(colors.surfaceContainerLow)
            .border(1.dp, colors.outlineVariant, shape)
            .then(if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier)
            // 선 1dp 안쪽에서 왼쪽 12, 오른쪽 4.
            .padding(start = 13.dp, end = 5.dp),
    ) {
        TaskIcon(item.task, letter = iconLetter)
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                style = RowTitle,
                color = titleColor,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Row(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                modifier = Modifier.padding(top = 4.dp),
            ) {
                Text(text = stringResource(type), style = RowType, color = colors.onSurface, maxLines = 1)
                if (subtitle.isNotEmpty()) {
                    Text(text = "·", style = RowSub, color = colors.onSurfaceVariant)
                    Text(
                        text = subtitle,
                        style = RowSub,
                        color = colors.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
        }
        Box {
            Box(
                contentAlignment = Alignment.Center,
                modifier = moreModifier
                    .size(40.dp)
                    .clip(RoundedCornerShape(Radii.chip))
                    .clickable(onClick = onMore),
            ) {
                Icon(
                    painter = painterResource(R.drawable.ic_more_dots),
                    contentDescription = stringResource(R.string.home_task_more, item.task.title),
                    tint = colors.onSurfaceVariant,
                    modifier = Modifier.size(20.dp),
                )
            }
            menu()
        }
    }
}
