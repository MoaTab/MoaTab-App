package com.moatab.app.ui.common

import androidx.annotation.DrawableRes
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.moatab.app.ui.theme.MoaTabTheme
import com.moatab.app.ui.theme.Radii

private val MenuShape = RoundedCornerShape(Radii.card)
private val MenuLabel = TextStyle(fontSize = 15.sp, lineHeight = 20.sp, fontWeight = FontWeight.Medium)

/** 메뉴 판: 너비 230dp, 반경 8dp, 1dp 선, 그림자 없음. */
@Composable
internal fun MenuPanel(modifier: Modifier = Modifier, content: @Composable ColumnScope.() -> Unit) {
    Column(
        modifier = modifier
            .width(230.dp)
            .clip(MenuShape)
            .background(MaterialTheme.colorScheme.surfaceContainerHigh)
            .border(1.dp, MoaTabTheme.extraColors.outlineStrong, MenuShape)
            .padding(vertical = 6.dp),
        content = content,
    )
}

/** 메뉴 한 줄: 높이 48dp, 왼쪽에 20dp 아이콘(없을 수 있다). */
@Composable
internal fun MenuRow(
    label: String,
    onClick: () -> Unit,
    @DrawableRes icon: Int? = null,
    enabled: Boolean = true,
    destructive: Boolean = false,
) {
    val colors = MaterialTheme.colorScheme
    val tint = when {
        !enabled -> colors.outline
        destructive -> colors.error
        else -> colors.onSurface
    }
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        modifier = Modifier
            .fillMaxWidth()
            .height(48.dp)
            .clickable(enabled = enabled, role = Role.Button, onClick = onClick)
            .padding(horizontal = 16.dp),
    ) {
        if (icon != null) {
            Icon(painterResource(icon), contentDescription = null, tint = tint, modifier = Modifier.size(20.dp))
        }
        Text(text = label, style = MenuLabel, color = tint, maxLines = 1, overflow = TextOverflow.Ellipsis)
    }
}

/** 버튼 곁에 뜨는 메뉴. [MenuPanel] 과 같은 모양의 M3 드롭다운. */
@Composable
internal fun AppDropdownMenu(expanded: Boolean, onDismiss: () -> Unit, content: @Composable ColumnScope.() -> Unit) {
    DropdownMenu(
        expanded = expanded,
        onDismissRequest = onDismiss,
        shape = MenuShape,
        containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
        tonalElevation = 0.dp,
        shadowElevation = 0.dp,
        border = BorderStroke(1.dp, MoaTabTheme.extraColors.outlineStrong),
        content = content,
    )
}
