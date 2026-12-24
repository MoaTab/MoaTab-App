package com.moatab.app.ui.main

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.moatab.app.R
import com.moatab.app.ui.theme.MoaTabTheme
import com.moatab.app.ui.theme.CssLineHeight
import com.moatab.app.ui.home.HomeRoute
import com.moatab.app.ui.settings.SettingsScreen
import com.moatab.app.ui.tasks.TaskListRoute

private enum class MainTab(val labelRes: Int, val iconRes: Int, val selectedIconRes: Int) {
    HOME(R.string.tab_home, R.drawable.ic_nav_home, R.drawable.ic_nav_home_selected),
    TASKS(R.string.tab_tasks, R.drawable.ic_nav_list, R.drawable.ic_nav_list_selected),
    SETTINGS(R.string.tab_settings, R.drawable.ic_nav_settings, R.drawable.ic_nav_settings_selected),
}

private val NavLabelSelected = TextStyle(fontSize = 11.sp, lineHeight = 16.sp, lineHeightStyle = CssLineHeight, fontWeight = FontWeight.SemiBold)
private val NavLabel = TextStyle(fontSize = 11.sp, lineHeight = 16.sp, lineHeightStyle = CssLineHeight, fontWeight = FontWeight.Medium)

/** 하단 탭 3개: 홈 · 작업 목록 · 설정. */
@Composable
fun MainScreen(
    onCreateTask: () -> Unit,
    onOpenLicenses: () -> Unit,
    onOpenPremium: () -> Unit,
    onOpenPremiumBlock: () -> Unit,
    onEditTask: (Long) -> Unit,
) {
    var tab by rememberSaveable { mutableStateOf(MainTab.HOME) }

    // 다른 탭에서 뒤로 가면 앱을 닫지 않고 홈으로 돌아간다.
    BackHandler(enabled = tab != MainTab.HOME) { tab = MainTab.HOME }

    Scaffold(
        bottomBar = { BottomNav(selected = tab, onSelect = { tab = it }) },
    ) { padding ->
        Box(modifier = Modifier.padding(padding)) {
            when (tab) {
                MainTab.HOME -> HomeRoute(onEditTask = onEditTask)
                MainTab.TASKS -> TaskListRoute(onCreateTask = onCreateTask, onEditTask = onEditTask)
                MainTab.SETTINGS -> SettingsScreen(onOpenLicenses = onOpenLicenses, onOpenPremium = onOpenPremium, onOpenPremiumBlock = onOpenPremiumBlock)
            }
        }
    }
}

/**
 * 디자인의 하단 내비게이션: 높이 80dp, 위에 1dp 선. 선택 배경은 없고 선택 항목은 본문색, 아이콘 선 2, 글자 11/600. 나머지는 탭 보조색, 선 1.5, 11/500.
 */
@Composable
private fun BottomNav(selected: MainTab, onSelect: (MainTab) -> Unit) {
    val colors = MaterialTheme.colorScheme
    Column(modifier = Modifier.fillMaxWidth().background(colors.surface)) {
        Box(modifier = Modifier.fillMaxWidth().height(1.dp).background(colors.outlineVariant))
        Row(
            modifier = Modifier
                .navigationBarsPadding()
                .fillMaxWidth()
                .height(79.dp)
                .padding(start = 8.dp, end = 8.dp, bottom = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            MainTab.entries.forEach { entry ->
                val isSelected = entry == selected
                val tint = if (isSelected) colors.onSurface else MoaTabTheme.extraColors.tabCount
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(3.dp),
                    modifier = Modifier
                        .weight(1f)
                        .clickable(role = Role.Tab, onClick = { onSelect(entry) }),
                ) {
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .width(64.dp)
                            .height(28.dp),
                    ) {
                        Icon(
                            painter = painterResource(if (isSelected) entry.selectedIconRes else entry.iconRes),
                            contentDescription = null,
                            tint = tint,
                            modifier = Modifier.size(22.dp),
                        )
                    }
                    Text(
                        text = stringResource(entry.labelRes),
                        style = if (isSelected) NavLabelSelected else NavLabel,
                        color = tint,
                    )
                }
            }
        }
    }
}
