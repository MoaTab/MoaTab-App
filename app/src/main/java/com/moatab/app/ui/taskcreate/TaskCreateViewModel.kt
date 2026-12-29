package com.moatab.app.ui.taskcreate

import com.moatab.app.data.settings.SettingsRepository
import kotlinx.coroutines.flow.first
import com.moatab.app.data.local.TaskEntity
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import android.graphics.Bitmap
import android.net.Uri
import com.moatab.app.apps.InstalledApp
import com.moatab.app.apps.InstalledAppsRepository
import com.moatab.app.billing.PremiumRepository
import com.moatab.app.data.TaskRepository
import com.moatab.app.data.local.IconKind
import com.moatab.app.data.local.OverlayDisplay
import com.moatab.app.data.local.TaskGlyph
import com.moatab.app.ui.theme.TaskIconColors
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
    private val settings: SettingsRepository,
    premiumRepository: PremiumRepository,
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

    /** 고치는 작업의 원래 값. 새로 만들 때는 null. */
    private var original: TaskEntity? = null
    private var loadingId: Long? = null

    init {
        viewModelScope.launch { premiumRepository.premium.collect { value -> _draft.update { it.copy(premium = value) } } }
    }

    /** 저장된 작업을 불러와 고치기 시작한다. 작업이 없으면 [onMissing]. */
    fun edit(taskId: Long, onMissing: () -> Unit) {
        if (loadingId == taskId) return
        loadingId = taskId
        viewModelScope.launch {
            val item = repository.observeTasks().first().firstOrNull { it.task.id == taskId }
            if (item == null) {
                onMissing()
                return@launch
            }
            original = item.task
            _draft.value = item.toDraft().copy(premium = _draft.value.premium)
        }
    }

    /** 1단계: 유형을 고른다(카드를 누르면 표시만 바뀌고, '다음'을 눌러야 넘어간다). */
    fun selectType(type: TaskType) = _draft.update { it.copy(type = type) }

    /** 1단계 → 2단계. 유형을 고르지 않았으면 가지 않는다. */
    fun confirmType() = _draft.update { if (it.type == null) it else it.copy(step = 2) }

    // 2단계(화면 분할): 앱 두 개
    fun setActiveSlot(slot: SplitSlot) = _draft.update { it.copy(splitActive = slot) }

    fun pickApp(app: InstalledApp) = _draft.update { it.withSplitApp(it.splitActive, app) }

    /** 앱 격자: 누르면 고르고, 고른 앱을 다시 누르면 뺀다. */
    fun toggleApp(app: InstalledApp) = _draft.update { it.withToggledSplitApp(app) }

    fun swapSplitApps() = _draft.update { it.withSwappedSplitApps() }

    fun resetSplitRatio() = _draft.update { it.copy(splitRatio = DEFAULT_SPLIT_RATIO) }

    /** 3단계로. 이름이 비어 있으면 두 앱 이름으로 기본 이름을 채운다. */
    fun confirmApps() = _draft.update { draft ->
        val top = draft.splitTop
        val bottom = draft.splitBottom
        if (top == null || bottom == null) return@update draft
        val title = draft.title.ifBlank { "${top.label} · ${bottom.label}".take(TITLE_MAX_LENGTH).trimEnd() }
        // 화면 분할의 기본 아이콘은 청록 바탕의 두 칸 그림(목록 디자인과 같다).
        val default = draft.editingId == null && draft.iconKind == IconKind.COLOR && draft.iconGlyph == null && draft.iconColor == 0
        draft.copy(
            title = title,
            step = 3,
            iconKind = if (default) IconKind.GLYPH else draft.iconKind,
            iconGlyph = if (default) TaskGlyph.COLUMNS else draft.iconGlyph,
            iconColor = if (default) TaskIconColors.SPLIT_DEFAULT else draft.iconColor,
        )
    }

    fun setSplitRatio(ratio: Float) = _draft.update {
        it.copy(splitRatio = ratio.coerceIn(MIN_SPLIT_RATIO, MAX_SPLIT_RATIO))
    }

    // 2단계: 웹뷰 목록
    /** '웹뷰 추가': 웹 화면을 고르는 브라우저를 연다. 2개가 차 있으면 열지 않는다. */
    fun openWebPicker() = _draft.update { if (it.canAddWebView) it.copy(pickingWeb = true) else it }

    fun closeWebPicker() = _draft.update { it.copy(pickingWeb = false) }

    /** 브라우저에서 '이 화면 선택': 지금 보는 주소와 페이지 제목으로 웹뷰를 하나 더한다. */
    fun addWebView(url: String, title: String) = _draft.update { draft ->
        val normalized = normalizeUrl(url) ?: return@update draft.copy(pickingWeb = false)
        if (!draft.canAddWebView) return@update draft.copy(pickingWeb = false)
        draft.copy(
            webViews = draft.webViews + WebViewDraft(url = normalized, title = title.trim()),
            pickingWeb = false,
        )
    }

    fun removeWebView(index: Int) = _draft.update {
        it.copy(webViews = it.webViews.filterIndexed { i, _ -> i != index })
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
    /** 표시 방식을 바꾸면 끌어 정한 배치는 버리고 그 방식의 기본 배치로 돌아간다. */
    fun setDisplay(index: Int, display: OverlayDisplay) = updateWebView(index) { it.copy(display = display, placement = null, folded = false) }

    /** 3단계: 웹뷰 창을 끌거나 키운 위치·크기(화면 비율). */
    fun setPlacement(index: Int, placement: Placement) = updateWebView(index) { it.copy(placement = placement) }

    fun resetPlacement(index: Int) = updateWebView(index) { it.copy(placement = null, folded = false) }

    /** 3단계: 고른 창을 앞으로. 실행할 때도 이 순서로 뜬다. */
    fun bringToFront(index: Int) = _draft.update { it.copy(webViews = it.webViews.broughtToFront(index)) }

    fun setFolded(index: Int, folded: Boolean) = updateWebView(index) { it.copy(folded = folded) }

    fun nextStep() = _draft.update { it.copy(step = (it.step + 1).coerceAtMost(LAST_STEP)) }

    // 4단계: 이름·아이콘
    fun setTitle(title: String) = _draft.update { it.copy(title = title.take(TITLE_MAX_LENGTH)) }

    fun setIconColor(index: Int) = _draft.update { it.copy(iconColor = index) }

    /** 첫 글자 아이콘으로 되돌린다. */
    fun selectIconLetter() = _draft.update { it.copy(iconKind = IconKind.COLOR, iconGlyph = null) }

    /** 고른 그림을 아이콘으로 쓴다. */
    fun selectIconGlyph(glyph: TaskGlyph) = _draft.update { it.copy(iconKind = IconKind.GLYPH, iconGlyph = glyph) }

    /** 이미 올려 둔 이미지를 다시 아이콘으로 쓴다. */
    fun selectIconImage() = _draft.update { if (it.iconImageFile == null) it else it.copy(iconKind = IconKind.IMAGE) }

    /** 고른 이미지를 내부 저장소에 복사해 아이콘으로 쓴다. 이전에 올린 이미지는 지운다. 읽지 못하면 그대로 둔다. */
    fun setIconImage(uri: Uri) {
        viewModelScope.launch {
            val name = iconStore.saveFromUri(uri) ?: return@launch
            val previous = _draft.value.iconImageFile
            _draft.update { it.copy(iconImageFile = name, iconKind = IconKind.IMAGE) }
            deleteUnsaved(previous)
        }
    }

    /** 올린 이미지를 빼고 색 아이콘으로 돌아간다. */
    fun clearIconImage() {
        val previous = _draft.value.iconImageFile
        _draft.update { it.copy(iconImageFile = null, iconKind = IconKind.COLOR) }
        deleteUnsaved(previous)
    }

    /** 저장하지 않고 나가면 올려 둔 이미지 파일을 지운다. */
    override fun onCleared() {
        if (!savedIcon) deleteUnsaved(_draft.value.iconImageFile)
        super.onCleared()
    }

    private var savedIcon = false

    /** 이미지 파일을 지운다. 고치는 작업이 아직 쓰고 있는 것은 저장할 때까지 둔다. */
    private fun deleteUnsaved(name: String?) {
        if (name != original?.iconImageFile) iconStore.delete(name)
    }

    /** 한 단계 뒤로. 첫 단계면 false 를 돌려줘서 마법사를 닫게 한다. */
    fun back(): Boolean {
        if (_draft.value.pickingWeb) {
            _draft.update { it.copy(pickingWeb = false) }
            return true
        }
        if (_draft.value.step <= 1) return false
        _draft.update { it.copy(step = it.step - 1) }
        return true
    }

    /** [onSaved] 의 값은 저장한 뒤 전면 광고를 띄울 차례인지. 수정은 세지 않는다. */
    fun save(onSaved: (showAd: Boolean) -> Unit) {
        val current = _draft.value
        if (!current.canSave) return
        _draft.update { it.copy(saving = true) }
        viewModelScope.launch {
            val (task, views) = current.toEntities(now = System.currentTimeMillis())
            val before = original
            if (before == null) {
                repository.save(task, views)
            } else {
                // 목록에서의 자리(만든 때·퀵 작업·그룹)는 그대로 둔다.
                repository.update(
                    task.copy(id = before.id, createdAt = before.createdAt, quickSlot = before.quickSlot, groupId = before.groupId),
                    views,
                )
                if (before.iconImageFile != task.iconImageFile) iconStore.delete(before.iconImageFile)
            }
            // 이미지를 올렸다가 다른 아이콘을 골랐다면 안 쓰는 파일은 지운다.
            if (task.iconImageFile == null) deleteUnsaved(current.iconImageFile)
            savedIcon = true
            onSaved(before == null && showsAdAfterSave(settings.countNewTaskSave()))
        }
    }

    private fun updateWebView(index: Int, transform: (WebViewDraft) -> WebViewDraft) = _draft.update { draft ->
        if (index !in draft.webViews.indices) return@update draft
        draft.copy(webViews = draft.webViews.mapIndexed { i, view -> if (i == index) transform(view) else view })
    }
}
