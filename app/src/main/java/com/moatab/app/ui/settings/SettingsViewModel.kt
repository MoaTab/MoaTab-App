package com.moatab.app.ui.settings

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.moatab.app.data.settings.QuickBarSide
import com.moatab.app.data.settings.SettingsRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class SettingsViewModel @Inject constructor(
    private val settings: SettingsRepository,
) : ViewModel() {

    val quickBarSide: StateFlow<QuickBarSide> = settings.quickBarSide
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), QuickBarSide.RIGHT)

    fun setQuickBarSide(side: QuickBarSide) {
        viewModelScope.launch { settings.setQuickBarSide(side) }
    }
}
