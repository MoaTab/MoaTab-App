package com.moatab.app.ui.navigation

import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.navigation3.rememberViewModelStoreNavEntryDecorator
import androidx.navigation3.runtime.NavKey
import androidx.navigation3.runtime.entryProvider
import androidx.navigation3.runtime.rememberNavBackStack
import androidx.navigation3.runtime.rememberSaveableStateHolderNavEntryDecorator
import androidx.navigation3.ui.NavDisplay
import com.moatab.app.ui.common.LocalPremium
import com.moatab.app.ui.main.MainScreen
import com.moatab.app.ui.premium.PremiumSheet
import com.moatab.app.ui.onboarding.OnboardingRoute
import com.moatab.app.ui.settings.LicensesScreen
import com.moatab.app.ui.taskcreate.TaskCreateRoute

@Composable
fun MoaTabNavHost(appViewModel: AppViewModel = hiltViewModel()) {
    val onboardingDone by appViewModel.onboardingDone.collectAsStateWithLifecycle()

    // 저장된 값을 읽은 첫 순간에만 시작 화면을 정한다. 온보딩을 마쳐 값이 바뀌어도 다시 정하지 않는다.
    val start: NavKey? = remember(onboardingDone != null) {
        onboardingDone?.let { done -> if (done) Main else Onboarding }
    }

    val premium by appViewModel.premium.collectAsStateWithLifecycle()
    CompositionLocalProvider(LocalPremium provides premium) {
        start?.let { MoaTabNavDisplay(it, appViewModel) }
    }
}

@Composable
private fun MoaTabNavDisplay(start: NavKey, appViewModel: AppViewModel) {
    val backStack = rememberNavBackStack(start)
    // 떠 있는 프리미엄 시트. 값은 작업 수 제한 때문에 열었는지.
    var premiumFromLimit by rememberSaveable { mutableStateOf<Boolean?>(null) }
    // 광고 차단 줄에서 열면 그 기능을 소개한다.
    var premiumFromBlock by rememberSaveable { mutableStateOf(false) }

    NavDisplay(
        backStack = backStack,
        onBack = { backStack.removeLastOrNull() },
        entryDecorators = listOf(
            rememberSaveableStateHolderNavEntryDecorator(),
            rememberViewModelStoreNavEntryDecorator(),
        ),
        entryProvider = entryProvider {
            entry<Main> {
                MainScreen(
                    onCreateTask = {
                        appViewModel.createTask(
                            onAllowed = { backStack.add(TaskCreate) },
                            onBlocked = { premiumFromLimit = true },
                        )
                    },
                    onOpenPremium = { premiumFromLimit = false },
                    onOpenPremiumBlock = {
                        premiumFromBlock = true
                        premiumFromLimit = false
                    },
                    onOpenLicenses = { backStack.add(Licenses) },
                    onEditTask = { backStack.add(TaskEdit(it)) },
                )
            }
            entry<Licenses> { LicensesScreen(onBack = { backStack.removeLastOrNull() }) }
            entry<TaskCreate> { TaskCreateRoute(onClose = { backStack.removeLastOrNull() }) }
            entry<TaskEdit> { key ->
                TaskCreateRoute(onClose = { backStack.removeLastOrNull() }, editTaskId = key.taskId)
            }
            entry<Onboarding> {
                OnboardingRoute(
                    onFinished = {
                        backStack.add(Main)
                        backStack.remove(Onboarding)
                    },
                )
            }
        },
    )

    premiumFromLimit?.let { fromLimit ->
        PremiumSheet(
            fromLimit = fromLimit,
            fromBlock = premiumFromBlock,
            onDismiss = {
                premiumFromLimit = null
                premiumFromBlock = false
            },
            onCreateTask = {
                premiumFromLimit = null
                backStack.add(TaskCreate)
            },
        )
    }
}
