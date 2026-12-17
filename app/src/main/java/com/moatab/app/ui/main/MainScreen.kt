package com.moatab.app.ui.main

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.List
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import com.moatab.app.R
import com.moatab.app.ui.home.HomeRoute
import com.moatab.app.ui.settings.SettingsScreen
import com.moatab.app.ui.tasks.TaskListRoute

private enum class MainTab(val labelRes: Int, val icon: ImageVector) {
    HOME(R.string.tab_home, Icons.Rounded.Home),
    TASKS(R.string.tab_tasks, Icons.AutoMirrored.Rounded.List),
    SETTINGS(R.string.tab_settings, Icons.Rounded.Settings),
}

/** 하단 탭 3개: 홈 · 작업 목록 · 설정. */
@Composable
fun MainScreen(onCreateTask: () -> Unit, onOpenLicenses: () -> Unit) {
    var tab by rememberSaveable { mutableStateOf(MainTab.HOME) }
    val colors = MaterialTheme.colorScheme

    // 다른 탭에서 뒤로 가면 앱을 닫지 않고 홈으로 돌아간다.
    BackHandler(enabled = tab != MainTab.HOME) { tab = MainTab.HOME }

    Scaffold(
        bottomBar = {
            NavigationBar {
                MainTab.entries.forEach { entry ->
                    NavigationBarItem(
                        selected = tab == entry,
                        onClick = { tab = entry },
                        icon = { Icon(entry.icon, contentDescription = null) },
                        label = { Text(stringResource(entry.labelRes)) },
                        colors = NavigationBarItemDefaults.colors(
                            indicatorColor = colors.primaryContainer,
                            selectedIconColor = colors.onPrimaryContainer,
                        ),
                    )
                }
            }
        },
    ) { padding ->
        Box(modifier = Modifier.padding(padding)) {
            when (tab) {
                MainTab.HOME -> HomeRoute()
                MainTab.TASKS -> TaskListRoute(onCreateTask = onCreateTask)
                MainTab.SETTINGS -> SettingsScreen(onOpenLicenses = onOpenLicenses)
            }
        }
    }
}
