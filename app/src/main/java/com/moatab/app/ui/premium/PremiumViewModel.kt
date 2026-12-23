package com.moatab.app.ui.premium

import android.app.Activity
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.moatab.app.billing.PremiumRepository
import com.moatab.app.data.settings.SettingsRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class PremiumViewModel @Inject constructor(
    private val repository: PremiumRepository,
    private val settings: SettingsRepository,
) : ViewModel() {

    val premium: StateFlow<Boolean> = repository.premium
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), false)

    val price: StateFlow<String?> = repository.price

    val testSwitch: StateFlow<Boolean> = settings.premiumTest
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), false)

    val debuggable = repository.debuggable

    fun refresh() {
        viewModelScope.launch { repository.refresh() }
    }

    fun buy(activity: Activity) = repository.buy(activity)

    fun setTest(value: Boolean) {
        viewModelScope.launch { settings.setPremiumTest(value) }
    }
}
