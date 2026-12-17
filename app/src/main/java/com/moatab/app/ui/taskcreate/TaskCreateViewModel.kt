package com.moatab.app.ui.taskcreate

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import android.graphics.Bitmap
import android.net.Uri
import com.moatab.app.apps.InstalledApp
import com.moatab.app.apps.InstalledAppsRepository
import com.moatab.app.data.TaskRepository
import com.moatab.app.data.local.OverlayDisplay
import com.moatab.app.icon.TaskIconStore
import com.moatab.app.data.local.TaskType
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

private const val LAST_STEP = 4
private const val ICON_PX = 144

@HiltViewModel
class TaskCreateViewModel @Inject constructor(
    private val repository: TaskRepository,
    private val installedApps: InstalledAppsRepository,
    private val iconStore: TaskIconStore,
) : ViewModel() {

    private val _apps = MutableStateFlow<List<InstalledApp>>(emptyList())
    val apps: StateFlow<List<InstalledApp>> = _apps.asStateFlow()

    init {
        viewModelScope.launch { _apps.value = installedApps.load() }
    }

    /** 앱 선택 격자에서 쓰는 아이콘. */
    suspend fun loadIcon(packageName: String): Bitmap? = installedApps.icon(packageName, ICON_PX)

    private val _draft = MutableStateFlow(TaskDraft())
    val draft: StateFlow<TaskDraft> = _draft.asStateFlow()

    /** 1단계: 유형을 고르면 바로 다음 단계로 간다. */
    fun selectType(type: TaskType) = _draft.update { it.copy(type = type, step = 2) }

    // 2단계(화면 분할): 앱 두 개
    fun setActiveSlot(slot: SplitSlot) = _draft.update { it.copy(splitActive = slot) }

    fun pickApp(app: InstalledApp) = _draft.update { it.withSplitApp(it.splitActive, app) }

    /** 3단계로. 이름이 비어 있으면 두 앱 이름으로 기본 이름을 채운다. */
    fun confirmApps() = _draft.update { draft ->
        val top = draft.splitTop
        val bottom = draft.splitBottom
        if (top == null || bottom == null) return@update draft
        val title = draft.title.ifBlank { "${top.label} · ${bottom.label}".take(TITLE_MAX_LENGTH).trimEnd() }
        draft.copy(title = title, step = 3)
    }

    fun setSplitRatio(ratio: Float) = _draft.update {
        it.copy(splitRatio = ratio.coerceIn(MIN_SPLIT_RATIO, MAX_SPLIT_RATIO))
    }

    // 2단계: 웹 주소
    fun setUrl(index: Int, url: String) = updateWebView(index) { it.copy(url = url) }

    fun addUrl() = _draft.update {
        if (it.webViews.size >= MAX_WEBVIEWS) it else it.copy(webViews = it.webViews + WebViewDraft())
    }

    fun removeUrl(index: Int) = _draft.update {
        if (it.webViews.size <= 1) it else it.copy(webViews = it.webViews.filterIndexed { i, _ -> i != index })
    }

    /** 3단계로: 빈 칸은 버리고 주소를 정리해서 넘긴다. */
    fun confirmUrls() = _draft.update { draft ->
        if (!draft.urlsReady) return@update draft
        val cleaned = draft.webViews
            .filter { it.url.isNotBlank() }
            .map { it.copy(url = requireNotNull(normalizeUrl(it.url))) }
        draft.copy(webViews = cleaned, step = 3)
    }

    // 3단계: 배치
    fun setDisplay(index: Int, display: OverlayDisplay) = updateWebView(index) { it.copy(display = display) }

    fun setSize(index: Int, size: Float) = updateWebView(index) {
        it.copy(size = size.coerceIn(WebViewDraft.MIN_SIZE, WebViewDraft.MAX_SIZE))
    }

    fun nextStep() = _draft.update { it.copy(step = (it.step + 1).coerceAtMost(LAST_STEP)) }

    // 4단계: 이름·아이콘
    fun setTitle(title: String) = _draft.update { it.copy(title = title.take(TITLE_MAX_LENGTH)) }

    fun setIconColor(index: Int) = _draft.update { it.copy(iconColor = index) }

    /** 고른 이미지를 내부 저장소에 복사해 아이콘으로 쓴다. 이전에 올린 이미지는 지운다. 읽지 못하면 그대로 둔다. */
    fun setIconImage(uri: Uri) {
        viewModelScope.launch {
            val name = iconStore.saveFromUri(uri) ?: return@launch
            val previous = _draft.value.iconImageFile
            _draft.update { it.copy(iconImageFile = name) }
            iconStore.delete(previous)
        }
    }

    /** 올린 이미지를 빼고 색 아이콘으로 돌아간다. */
    fun clearIconImage() {
        val previous = _draft.value.iconImageFile
        _draft.update { it.copy(iconImageFile = null) }
        iconStore.delete(previous)
    }

    /** 저장하지 않고 나가면 올려 둔 이미지 파일을 지운다. */
    override fun onCleared() {
        if (!savedIcon) iconStore.delete(_draft.value.iconImageFile)
        super.onCleared()
    }

    private var savedIcon = false

    /** 한 단계 뒤로. 첫 단계면 false 를 돌려줘서 마법사를 닫게 한다. */
    fun back(): Boolean {
        if (_draft.value.step <= 1) return false
        _draft.update { it.copy(step = it.step - 1) }
        return true
    }

    fun save(onSaved: () -> Unit) {
        val current = _draft.value
        if (!current.canSave) return
        _draft.update { it.copy(saving = true) }
        viewModelScope.launch {
            val (task, views) = current.toEntities(now = System.currentTimeMillis())
            repository.save(task, views)
            savedIcon = true
            onSaved()
        }
    }

    private fun updateWebView(index: Int, transform: (WebViewDraft) -> WebViewDraft) = _draft.update { draft ->
        if (index !in draft.webViews.indices) return@update draft
        draft.copy(webViews = draft.webViews.mapIndexed { i, view -> if (i == index) transform(view) else view })
    }
}
