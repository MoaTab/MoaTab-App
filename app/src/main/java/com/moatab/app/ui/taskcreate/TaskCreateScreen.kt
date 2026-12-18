package com.moatab.app.ui.taskcreate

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
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.ContentScale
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

internal const val STEP_COUNT = 4

@Composable
fun TaskCreateRoute(
    onClose: () -> Unit,
    viewModel: TaskCreateViewModel = hiltViewModel(),
) {
    val draft by viewModel.draft.collectAsStateWithLifecycle()
    val apps by viewModel.apps.collectAsStateWithLifecycle()

    // 단계 사이에서는 한 단계 뒤로, 첫 단계에서는 마법사를 닫는다.
    BackHandler { if (!viewModel.back()) onClose() }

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
        onUrlChange = viewModel::setUrl,
        onAddUrl = viewModel::addUrl,
        onRemoveUrl = viewModel::removeUrl,
        onConfirmUrls = viewModel::confirmUrls,
        onDisplayChange = viewModel::setDisplay,
        onSizeChange = viewModel::setSize,
        onNextFromLayout = viewModel::nextStep,
        onTitleChange = viewModel::setTitle,
        onIconColorChange = viewModel::setIconColor,
        onSelectIconLetter = viewModel::selectIconLetter,
        onSelectIconGlyph = viewModel::selectIconGlyph,
        onSelectIconImage = viewModel::selectIconImage,
        onPickIconImage = viewModel::setIconImage,
        onSave = { viewModel.save(onSaved = onClose) },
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
    onUrlChange: (Int, String) -> Unit,
    onAddUrl: () -> Unit,
    onRemoveUrl: (Int) -> Unit,
    onConfirmUrls: () -> Unit,
    onDisplayChange: (Int, OverlayDisplay) -> Unit,
    onSizeChange: (Int, Float) -> Unit,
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
    Scaffold(
        modifier = modifier,
        containerColor = MaterialTheme.colorScheme.background,
        topBar = { Header(step = draft.step, onBack = onBack) },
    ) { padding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .padding(horizontal = if (draft.step == 3 && draft.type == TaskType.SPLIT) 0.dp else 20.dp),
        ) {
            when (draft.step) {
                1 -> TypeStep(draft.type, onSelectType, onConfirmType)
                2 -> if (draft.type == TaskType.SPLIT) {
                    SplitAppStep(draft, apps, loadIcon, onToggleApp, onConfirmApps, onBack)
                } else {
                    UrlStep(draft, onUrlChange, onAddUrl, onRemoveUrl, onConfirmUrls)
                }
                3 -> if (draft.type == TaskType.SPLIT) {
                    SplitRatioStep(draft, onRatioChange, onSwapApps, onResetRatio, onNextFromLayout, onBack)
                } else {
                    LayoutStep(draft, onDisplayChange, onSizeChange, onNextFromLayout)
                }
                else -> NameStep(
                    draft, onTitleChange, onIconColorChange, onSelectIconLetter, onSelectIconGlyph,
                    onSelectIconImage, onPickIconImage, onSave, onBack,
                )
            }
        }
    }
}

// ---- 2단계: 웹 주소 ----

@Composable
private fun UrlStep(
    draft: TaskDraft,
    onUrlChange: (Int, String) -> Unit,
    onAdd: () -> Unit,
    onRemove: (Int) -> Unit,
    onConfirm: () -> Unit,
) {
    Column(modifier = Modifier.fillMaxSize()) {
        Column(
            modifier = Modifier
                .weight(1f)
                .verticalScroll(rememberScrollState()),
        ) {
            StepTitle(R.string.task_create_url_title, R.string.task_create_url_subtitle)
            Column(verticalArrangement = Arrangement.spacedBy(Spacing.s2)) {
                draft.webViews.forEachIndexed { index, view ->
                    val invalid = view.url.isNotBlank() && normalizeUrl(view.url) == null
                    OutlinedTextField(
                        value = view.url,
                        onValueChange = { onUrlChange(index, it) },
                        singleLine = true,
                        isError = invalid,
                        label = { Text(stringResource(R.string.task_create_url_label, index + 1)) },
                        placeholder = { Text(stringResource(R.string.task_create_url_placeholder)) },
                        supportingText = if (invalid) {
                            { Text(stringResource(R.string.task_create_url_invalid)) }
                        } else {
                            null
                        },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Uri),
                        trailingIcon = if (draft.webViews.size > 1) {
                            {
                                IconButton(onClick = { onRemove(index) }) {
                                    Icon(
                                        Icons.Rounded.Close,
                                        contentDescription = stringResource(R.string.task_create_url_remove),
                                    )
                                }
                            }
                        } else {
                            null
                        },
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
            }
            if (draft.webViews.size < MAX_WEBVIEWS) {
                OutlinedButton(onClick = onAdd, modifier = Modifier.padding(top = Spacing.s3)) {
                    Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.size(Spacing.s1))
                    Text(stringResource(R.string.task_create_url_add))
                }
            }
        }
        BottomButton(text = R.string.onboarding_next, enabled = draft.urlsReady, onClick = onConfirm)
    }
}

// ---- 3단계: 배치 ----

@Composable
private fun LayoutStep(
    draft: TaskDraft,
    onDisplayChange: (Int, OverlayDisplay) -> Unit,
    onSizeChange: (Int, Float) -> Unit,
    onNext: () -> Unit,
) {
    Column(modifier = Modifier.fillMaxSize()) {
        Column(
            modifier = Modifier
                .weight(1f)
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(Spacing.s3),
        ) {
            Spacer(Modifier.height(Spacing.s2))
            draft.webViews.forEachIndexed { index, view ->
                LayoutCard(
                    view = view,
                    onDisplayChange = { onDisplayChange(index, it) },
                    onSizeChange = { onSizeChange(index, it) },
                )
            }
        }
        BottomButton(text = R.string.onboarding_next, enabled = true, onClick = onNext)
    }
}

@Composable
private fun LayoutCard(
    view: WebViewDraft,
    onDisplayChange: (OverlayDisplay) -> Unit,
    onSizeChange: (Float) -> Unit,
) {
    val colors = MaterialTheme.colorScheme
    Surface(shape = MaterialTheme.shapes.medium, color = colors.surfaceContainer, modifier = Modifier.fillMaxWidth()) {
        Column(modifier = Modifier.padding(Spacing.s4)) {
            Text(
                text = displayHost(view.url),
                style = MaterialTheme.typography.titleSmall,
                color = colors.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Row(
                horizontalArrangement = Arrangement.spacedBy(Spacing.s2),
                modifier = Modifier.padding(top = Spacing.s3),
            ) {
                OverlayDisplay.entries.forEach { display ->
                    FilterChip(
                        selected = view.display == display,
                        onClick = { onDisplayChange(display) },
                        label = { Text(stringResource(display.labelRes())) },
                    )
                }
            }
            Text(
                text = stringResource(view.display.sizeLabelRes(), (view.size * 100).toInt()),
                style = MaterialTheme.typography.bodySmall,
                color = colors.onSurfaceVariant,
                modifier = Modifier.padding(top = Spacing.s3),
            )
            Slider(
                value = view.size,
                onValueChange = onSizeChange,
                valueRange = WebViewDraft.MIN_SIZE..WebViewDraft.MAX_SIZE,
            )
        }
    }
}

private fun displayHost(url: String): String =
    url.removePrefix("https://").removePrefix("http://").removePrefix("www.").trimEnd('/')

private fun OverlayDisplay.labelRes(): Int = when (this) {
    OverlayDisplay.BOTTOM_SHEET -> R.string.overlay_display_bottom_sheet
    OverlayDisplay.DRAWER -> R.string.overlay_display_drawer
    OverlayDisplay.POPUP -> R.string.overlay_display_popup
}

private fun OverlayDisplay.sizeLabelRes(): Int = when (this) {
    OverlayDisplay.BOTTOM_SHEET -> R.string.task_create_size_height
    OverlayDisplay.DRAWER -> R.string.task_create_size_width
    OverlayDisplay.POPUP -> R.string.task_create_size_both
}
