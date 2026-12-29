package com.moatab.app.overlay

import kotlinx.coroutines.launch
import kotlinx.coroutines.CoroutineScope
import androidx.compose.ui.platform.AndroidUiDispatcher
import androidx.compose.runtime.Recomposer
import android.view.View
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleRegistry
import androidx.lifecycle.ViewModelStore
import androidx.lifecycle.ViewModelStoreOwner
import androidx.lifecycle.setViewTreeLifecycleOwner
import androidx.lifecycle.setViewTreeViewModelStoreOwner
import androidx.savedstate.SavedStateRegistry
import androidx.savedstate.SavedStateRegistryController
import androidx.savedstate.SavedStateRegistryOwner
import androidx.savedstate.setViewTreeSavedStateRegistryOwner

/**
 * 액티비티 없이 서비스 창(WindowManager)에 Compose 를 띄우려면 뷰 트리에
 * Lifecycle · SavedState · ViewModelStore 소유자가 있어야 한다. 이 클래스가 그 셋을 대신한다.
 * 서비스의 수명과는 따로 두고, 창을 만들 때 [resume], 지울 때 [destroy] 를 부른다.
 */
internal class OverlayViewOwner : SavedStateRegistryOwner, ViewModelStoreOwner {

    private val lifecycleRegistry = LifecycleRegistry(this)
    private val savedStateController = SavedStateRegistryController.create(this)

    override val viewModelStore: ViewModelStore = ViewModelStore()
    override val lifecycle: Lifecycle get() = lifecycleRegistry
    override val savedStateRegistry: SavedStateRegistry get() = savedStateController.savedStateRegistry

    /**
     * 창의 화면을 다시 그리는 재구성기. 창에 기본으로 붙는 것은 창이 잠깐만 떨어져도(앞뒤를 바꿀 때) 멈춰 버려서,
     * 창을 지울 때까지 사는 것을 따로 둔다.
     */
    val recomposer = Recomposer(AndroidUiDispatcher.CurrentThread)
    private val scope = CoroutineScope(AndroidUiDispatcher.CurrentThread)

    init {
        scope.launch { recomposer.runRecomposeAndApplyChanges() }
        savedStateController.performAttach()
        savedStateController.performRestore(null)
    }

    fun attachTo(view: View) {
        view.setViewTreeLifecycleOwner(this)
        view.setViewTreeViewModelStoreOwner(this)
        view.setViewTreeSavedStateRegistryOwner(this)
    }

    fun resume() {
        lifecycleRegistry.currentState = Lifecycle.State.RESUMED
    }

    fun destroy() {
        lifecycleRegistry.currentState = Lifecycle.State.DESTROYED
        viewModelStore.clear()
        recomposer.cancel()
    }
}
