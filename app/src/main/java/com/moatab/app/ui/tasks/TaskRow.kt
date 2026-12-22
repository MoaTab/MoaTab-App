package com.moatab.app.ui.tasks

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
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
import com.moatab.app.ui.theme.CssLineHeight
import com.moatab.app.data.local.TaskType
import com.moatab.app.data.local.TaskWithWebViews

private val RowTitle = TextStyle(fontSize = 15.sp, lineHeight = 22.sp, lineHeightStyle = CssLineHeight, fontWeight = FontWeight.SemiBold)
private val RowSub = TextStyle(fontSize = 12.sp, lineHeight = 16.sp, lineHeightStyle = CssLineHeight, fontWeight = FontWeight.Normal)
private val RowChip = TextStyle(fontSize = 10.sp, lineHeight = 16.sp, lineHeightStyle = CssLineHeight, fontWeight = FontWeight.Bold)

/** 여러 작업을 한 면에 이어 붙일 때 쓰는 둥근 바탕(홈·작업 목록 공통). 줄 사이에 1dp 선. */
@Composable
internal fun TaskRowCard(modifier: Modifier = Modifier, content: @Composable () -> Unit) {
    Surface(
        shape = RoundedCornerShape(20.dp),
        color = MaterialTheme.colorScheme.surfaceContainer,
        modifier = modifier.fillMaxWidth(),
    ) { content() }
}

@Composable
internal fun RowDivider() {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(1.dp)
            .background(MaterialTheme.colorScheme.surfaceVariant),
    )
}

/**
 * 작업 한 줄(디자인): 56dp 아이콘, 제목·설명 한 줄씩, 오른쪽 아래 유형 칩, 오른쪽 위 더보기(28dp).
 * [menu] 는 더보기 버튼 위에 붙는 메뉴(드롭다운 등).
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
    menu: @Composable () -> Unit = {},
) {
    val colors = MaterialTheme.colorScheme
    val chipColor = if (item.task.type == TaskType.SPLIT) colors.tertiary else colors.primary
    val chipContent = if (item.task.type == TaskType.SPLIT) colors.onTertiary else colors.onPrimary
    val chipLabel = if (item.task.type == TaskType.SPLIT) R.string.task_type_split else R.string.task_type_webview
    Box(
        modifier = modifier
            .fillMaxWidth()
            .heightIn(min = 64.dp)
            .then(if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 4.dp, top = 4.dp, bottom = 4.dp, end = 84.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            TaskIcon(item.task, size = 56.dp, letter = iconLetter)
            Column(modifier = Modifier.weight(1f).padding(vertical = 10.dp)) {
                Text(
                    text = title,
                    style = RowTitle,
                    color = titleColor,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    text = subtitle,
                    style = RowSub,
                    color = colors.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.padding(top = 1.dp),
                )
            }
        }
        Surface(
            shape = RoundedCornerShape(8.dp),
            color = chipColor,
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .padding(end = 10.dp, bottom = 14.dp)
                .height(16.dp),
        ) {
            Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(horizontal = 7.dp)) {
                Text(text = stringResource(chipLabel), style = RowChip, color = chipContent)
            }
        }
        Box(modifier = Modifier.align(Alignment.TopEnd).padding(top = 6.dp, end = 8.dp)) {
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .size(28.dp)
                    .clickable(onClick = onMore),
            ) {
                Icon(
                    painter = painterResource(R.drawable.ic_more_dots),
                    contentDescription = stringResource(R.string.home_task_more, item.task.title),
                    tint = colors.onSurfaceVariant,
                    modifier = Modifier.size(16.dp),
                )
            }
            menu()
        }
    }
}
