package com.moatab.app.ui.navigation

import com.moatab.app.ui.premium.PremiumReason
import com.moatab.app.ui.premium.LocalShowPremium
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
    // 떠 있는 프리미엄 시트. 값은 연 까닭.
    var premiumReason by rememberSaveable { mutableStateOf<PremiumReason?>(null) }

    CompositionLocalProvider(LocalShowPremium provides { premiumReason = it }) {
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
                            onBlocked = { premiumReason = PremiumReason.TASK_LIMIT },
                        )
                    },
                    onOpenPremium = { premiumReason = PremiumReason.TILE },
                    onOpenPremiumBlock = { premiumReason = PremiumReason.AD_BLOCK },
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
                        appViewModel.offerPremium { premiumReason = PremiumReason.TILE }
                    },
                )
            }
        },
    )
    }

    premiumReason?.let { reason ->
        PremiumSheet(
            reason = reason,
            onDismiss = { premiumReason = null },
            onCreateTask = {
                premiumReason = null
                backStack.add(TaskCreate)
            },
        )
    }
}
