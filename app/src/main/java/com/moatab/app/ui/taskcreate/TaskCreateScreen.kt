package com.moatab.app.ui.taskcreate

import android.content.ContextWrapper
import android.content.Context
import android.app.Activity
import androidx.compose.runtime.setValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import com.moatab.app.ui.common.showsAdTile
import com.moatab.app.ui.common.Interstitial
import android.graphics.Bitmap
import android.net.Uri
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.moatab.app.R
import com.moatab.app.apps.InstalledApp
import com.moatab.app.data.local.OverlayDisplay
import com.moatab.app.data.local.TaskGlyph
import com.moatab.app.data.local.TaskType
import com.moatab.app.ui.tasks.rememberTaskIconBitmap
import com.moatab.app.ui.theme.Sizes
import com.moatab.app.ui.theme.Spacing
import com.moatab.app.ui.theme.TaskIconColors
import com.moatab.app.web.WebPicker

internal const val STEP_COUNT = 4

@Composable
fun TaskCreateRoute(
    onClose: () -> Unit,
    editTaskId: Long? = null,
    viewModel: TaskCreateViewModel = hiltViewModel(),
) {
    val adsShown = showsAdTile()
    val adContext = LocalContext.current
    // 저장할 때 바로 띄울 수 있게 화면에 들어올 때 불러 둔다.
    LaunchedEffect(adsShown) { if (adsShown) Interstitial.preload(adContext) }
    val draft by viewModel.draft.collectAsStateWithLifecycle()
    val apps by viewModel.apps.collectAsStateWithLifecycle()

    // 단계 사이에서는 한 단계 뒤로, 첫 단계에서는 마법사를 닫는다.
    BackHandler { if (!viewModel.back()) onClose() }

    // 기본 브라우저에서 '이 화면 선택'을 누르면 고른 주소가 온다.
    LaunchedEffect(viewModel) { WebPicker.picks.collect { viewModel.addWebView(it.url, it.title) } }
    if (editTaskId != null) {
        LaunchedEffect(editTaskId) { viewModel.edit(editTaskId, onMissing = onClose) }
        // 저장된 값을 읽기 전에는 빈 마법사를 보여 주지 않는다.
        if (draft.editingId == null) return
    }
    val context = LocalContext.current
    val dark = MaterialTheme.colorScheme.background.luminance() < 0.5f

    TaskCreateScreen(
        draft = draft,
        onBack = { if (!viewModel.back()) onClose() },
        apps = apps,
        loadIcon = viewModel::loadIcon,
        onToggleApp = viewModel::toggleApp,
        onConfirmApps = viewModel::confirmApps,
        onRatioChange = viewModel::setSplitRatio,
        onSwapApps = viewModel::swapSplitApps,
        onResetRatio = viewModel::resetSplitRatio,
        onSelectType = viewModel::selectType,
        onConfirmType = viewModel::confirmType,
        // 띄울 브라우저가 없는 기기에서만 앱 안의 웹뷰로 고른다.
        onOpenWebPicker = {
            if (draft.canAddWebView && !WebPicker.open(context, WEB_START_URL, dark)) viewModel.openWebPicker()
        },
        onCloseWebPicker = viewModel::closeWebPicker,
        onPickWeb = viewModel::addWebView,
        onRemoveWebView = viewModel::removeWebView,
        onConfirmUrls = viewModel::confirmUrls,
        onDisplayChange = viewModel::setDisplay,
        onPlacementChange = viewModel::setPlacement,
        onResetPlacement = viewModel::resetPlacement,
        onFoldChange = viewModel::setFolded,
        onBringToFront = viewModel::bringToFront,
        onNextFromLayout = viewModel::nextStep,
        onTitleChange = viewModel::setTitle,
        onIconColorChange = viewModel::setIconColor,
        onSelectIconLetter = viewModel::selectIconLetter,
        onSelectIconGlyph = viewModel::selectIconGlyph,
        onSelectIconImage = viewModel::selectIconImage,
        onPickIconImage = viewModel::setIconImage,
        onSave = {
            viewModel.save { showAd ->
                if (showAd && adsShown) Interstitial.show(adContext.findActivity(), onClose) else onClose()
            }
        },
    )
}

/** 작업 만들기 4단계. 웹뷰: 유형 → 웹 주소 → 배치 → 이름·아이콘. 화면 분할: 유형 → 앱 두 개 → 비율 → 이름·아이콘. */
@Composable
fun TaskCreateScreen(
    draft: TaskDraft,
    apps: List<InstalledApp>,
    loadIcon: suspend (String) -> Bitmap?,
    onToggleApp: (InstalledApp) -> Unit,
    onConfirmApps: () -> Unit,
    onRatioChange: (Float) -> Unit,
    onSwapApps: () -> Unit,
    onResetRatio: () -> Unit,
    onBack: () -> Unit,
    onSelectType: (TaskType) -> Unit,
    onConfirmType: () -> Unit,
    onOpenWebPicker: () -> Unit,
    onCloseWebPicker: () -> Unit,
    onPickWeb: (String, String) -> Unit,
    onRemoveWebView: (Int) -> Unit,
    onConfirmUrls: () -> Unit,
    onDisplayChange: (Int, OverlayDisplay) -> Unit,
    onPlacementChange: (Int, Placement) -> Unit,
    onResetPlacement: (Int) -> Unit,
    onFoldChange: (Int, Boolean) -> Unit,
    onBringToFront: (Int) -> Unit,
    onNextFromLayout: () -> Unit,
    onTitleChange: (String) -> Unit,
    onIconColorChange: (Int) -> Unit,
    onSelectIconLetter: () -> Unit,
    onSelectIconGlyph: (TaskGlyph) -> Unit,
    onSelectIconImage: () -> Unit,
    onPickIconImage: (Uri) -> Unit,
    onSave: () -> Unit,
    modifier: Modifier = Modifier,
) {
    if (draft.pickingWeb) {
        WebPickerScreen(onClose = onCloseWebPicker, onPick = onPickWeb)
        return
    }
    // 웹 배치 단계는 판이 화면 전체를 쓰고 상하단 바가 그 위에 뜬다.
    if (draft.step == 3 && draft.type != TaskType.SPLIT) {
        WebPlacementStep(draft, onPlacementChange, onResetPlacement, onFoldChange, onBringToFront, onNextFromLayout, onBack) {
            Header(step = draft.step, onBack = onBack, editing = draft.editingId != null)
        }
        return
    }
    Scaffold(
        modifier = modifier,
        containerColor = MaterialTheme.colorScheme.background,
        topBar = { Header(step = draft.step, onBack = onBack, editing = draft.editingId != null) },
    ) { padding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .padding(horizontal = if (draft.step == 3) 0.dp else 20.dp),
        ) {
            when (draft.step) {
                1 -> TypeStep(draft.type, onSelectType, onConfirmType)
                2 -> if (draft.type == TaskType.SPLIT) {
                    SplitAppStep(draft, apps, loadIcon, onToggleApp, onConfirmApps, onBack)
                } else {
                    WebSettingsStep(draft, onOpenWebPicker, onRemoveWebView, onDisplayChange, onConfirmUrls, onBack)
                }
                3 -> SplitRatioStep(draft, loadIcon, onRatioChange, onSwapApps, onResetRatio, onNextFromLayout, onBack)
                else -> NameStep(
                    draft, onTitleChange, onIconColorChange, onSelectIconLetter, onSelectIconGlyph,
                    onSelectIconImage, onPickIconImage, onSave, onBack,
                )
            }
        }
    }
}

private tailrec fun Context.findActivity(): Activity? = when (this) {
    is Activity -> this
    is ContextWrapper -> baseContext.findActivity()
    else -> null
}
