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
import com.moatab.app.data.local.TaskType
import com.moatab.app.ui.tasks.rememberTaskIconBitmap
import com.moatab.app.ui.theme.Sizes
import com.moatab.app.ui.theme.Spacing
import com.moatab.app.ui.theme.TaskIconColors

private const val STEP_COUNT = 4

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
        onActiveSlot = viewModel::setActiveSlot,
        onPickApp = viewModel::pickApp,
        onConfirmApps = viewModel::confirmApps,
        onRatioChange = viewModel::setSplitRatio,
        onSelectType = viewModel::selectType,
        onUrlChange = viewModel::setUrl,
        onAddUrl = viewModel::addUrl,
        onRemoveUrl = viewModel::removeUrl,
        onConfirmUrls = viewModel::confirmUrls,
        onDisplayChange = viewModel::setDisplay,
        onSizeChange = viewModel::setSize,
        onNextFromLayout = viewModel::nextStep,
        onTitleChange = viewModel::setTitle,
        onIconColorChange = viewModel::setIconColor,
        onPickIconImage = viewModel::setIconImage,
        onClearIconImage = viewModel::clearIconImage,
        onSave = { viewModel.save(onSaved = onClose) },
    )
}

/** 작업 만들기 4단계. 웹뷰: 유형 → 웹 주소 → 배치 → 이름·아이콘. 화면 분할: 유형 → 앱 두 개 → 비율 → 이름·아이콘. */
@Composable
fun TaskCreateScreen(
    draft: TaskDraft,
    apps: List<InstalledApp>,
    loadIcon: suspend (String) -> Bitmap?,
    onActiveSlot: (SplitSlot) -> Unit,
    onPickApp: (InstalledApp) -> Unit,
    onConfirmApps: () -> Unit,
    onRatioChange: (Float) -> Unit,
    onBack: () -> Unit,
    onSelectType: (TaskType) -> Unit,
    onUrlChange: (Int, String) -> Unit,
    onAddUrl: () -> Unit,
    onRemoveUrl: (Int) -> Unit,
    onConfirmUrls: () -> Unit,
    onDisplayChange: (Int, OverlayDisplay) -> Unit,
    onSizeChange: (Int, Float) -> Unit,
    onNextFromLayout: () -> Unit,
    onTitleChange: (String) -> Unit,
    onIconColorChange: (Int) -> Unit,
    onPickIconImage: (Uri) -> Unit,
    onClearIconImage: () -> Unit,
    onSave: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Scaffold(
        modifier = modifier,
        topBar = { Header(step = draft.step, onBack = onBack) },
    ) { padding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .padding(horizontal = Spacing.s4),
        ) {
            when (draft.step) {
                1 -> TypeStep(onSelectType)
                2 -> if (draft.type == TaskType.SPLIT) {
                    SplitAppStep(draft, apps, loadIcon, onActiveSlot, onPickApp, onConfirmApps)
                } else {
                    UrlStep(draft, onUrlChange, onAddUrl, onRemoveUrl, onConfirmUrls)
                }
                3 -> if (draft.type == TaskType.SPLIT) {
                    SplitRatioStep(draft, onRatioChange, onNextFromLayout)
                } else {
                    LayoutStep(draft, onDisplayChange, onSizeChange, onNextFromLayout)
                }
                else -> NameStep(draft, onTitleChange, onIconColorChange, onPickIconImage, onClearIconImage, onSave)
            }
        }
    }
}

/** '← 작업 만들기 · N/4' 와 진행 막대. */
@Composable
private fun Header(step: Int, onBack: () -> Unit) {
    Column(modifier = Modifier.padding(top = Spacing.s2)) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = Spacing.s2),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            IconButton(onClick = onBack) {
                Icon(
                    Icons.AutoMirrored.Rounded.ArrowBack,
                    contentDescription = stringResource(R.string.action_back),
                )
            }
            Text(
                text = stringResource(R.string.task_create_header, step, STEP_COUNT),
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onSurface,
            )
        }
        LinearProgressIndicator(
            progress = { step / STEP_COUNT.toFloat() },
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = Spacing.s4, vertical = Spacing.s2),
            trackColor = MaterialTheme.colorScheme.outlineVariant,
        )
    }
}

@Composable
internal fun StepTitle(title: Int, subtitle: Int? = null) {
    Column(modifier = Modifier.padding(top = Spacing.s4, bottom = Spacing.s4)) {
        Text(
            text = stringResource(title),
            style = MaterialTheme.typography.headlineSmall,
            color = MaterialTheme.colorScheme.onSurface,
        )
        if (subtitle != null) {
            Text(
                text = stringResource(subtitle),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(top = Spacing.s1),
            )
        }
    }
}

// ---- 1단계: 유형 ----

@Composable
private fun TypeStep(onSelect: (TaskType) -> Unit) {
    Column {
        StepTitle(R.string.task_create_type_title, R.string.task_create_type_subtitle)
        Column(verticalArrangement = Arrangement.spacedBy(Spacing.s3)) {
            TypeCard(
                title = R.string.task_type_webview,
                body = R.string.task_create_type_webview_body,
                onClick = { onSelect(TaskType.WEBVIEW) },
            )
            TypeCard(
                title = R.string.task_type_split,
                body = R.string.task_create_type_split_body,
                onClick = { onSelect(TaskType.SPLIT) },
            )
        }
    }
}

@Composable
private fun TypeCard(title: Int, body: Int, onClick: () -> Unit, enabled: Boolean = true) {
    val colors = MaterialTheme.colorScheme
    Surface(
        onClick = onClick,
        enabled = enabled,
        shape = MaterialTheme.shapes.medium,
        color = colors.surfaceContainer,
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(modifier = Modifier.padding(Spacing.s4)) {
            Text(
                text = stringResource(title),
                style = MaterialTheme.typography.titleMedium,
                color = if (enabled) colors.onSurface else colors.onSurfaceVariant,
            )
            Text(
                text = stringResource(body),
                style = MaterialTheme.typography.bodyMedium,
                color = colors.onSurfaceVariant,
                modifier = Modifier.padding(top = Spacing.s1),
            )
            if (!enabled) {
                Text(
                    text = stringResource(R.string.task_create_coming_soon),
                    style = MaterialTheme.typography.labelMedium,
                    color = colors.outline,
                    modifier = Modifier.padding(top = Spacing.s2),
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

// ---- 4단계: 이름·아이콘 ----

@Composable
private fun NameStep(
    draft: TaskDraft,
    onTitleChange: (String) -> Unit,
    onIconColorChange: (Int) -> Unit,
    onPickImage: (Uri) -> Unit,
    onClearImage: () -> Unit,
    onSave: () -> Unit,
) {
    val colors = MaterialTheme.colorScheme
    val preview = TaskIconColors.get(draft.iconColor)
    val image = rememberTaskIconBitmap(draft.iconImageFile)
    val picker = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
        if (uri != null) onPickImage(uri)
    }
    Column(modifier = Modifier.fillMaxSize()) {
        Column(
            modifier = Modifier
                .weight(1f)
                .verticalScroll(rememberScrollState()),
        ) {
            StepTitle(R.string.task_create_name_title, R.string.task_create_name_subtitle)
            Surface(
                shape = CircleShape,
                color = preview.background,
                modifier = Modifier
                    .size(72.dp)
                    .align(Alignment.CenterHorizontally),
            ) {
                if (image != null) {
                    Image(
                        bitmap = image,
                        contentDescription = null,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize(),
                    )
                } else {
                    Box(contentAlignment = Alignment.Center) {
                        Text(
                            text = draft.title.trim().firstOrNull()?.toString().orEmpty(),
                            style = MaterialTheme.typography.headlineSmall,
                            color = preview.content,
                        )
                    }
                }
            }
            Row(
                horizontalArrangement = Arrangement.spacedBy(Spacing.s2),
                modifier = Modifier
                    .align(Alignment.CenterHorizontally)
                    .padding(top = Spacing.s2),
            ) {
                OutlinedButton(
                    onClick = { picker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)) },
                ) { Text(stringResource(R.string.task_create_icon_image_pick)) }
                if (draft.iconImageFile != null) {
                    OutlinedButton(onClick = onClearImage) {
                        Text(stringResource(R.string.task_create_icon_image_clear))
                    }
                }
            }
            OutlinedTextField(
                value = draft.title,
                onValueChange = onTitleChange,
                singleLine = true,
                label = { Text(stringResource(R.string.task_create_name_label)) },
                supportingText = { Text("${draft.title.length}/$TITLE_MAX_LENGTH") },
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = Spacing.s6),
            )
            Text(
                text = stringResource(R.string.task_create_icon_color),
                style = MaterialTheme.typography.titleSmall,
                color = colors.onSurface,
                modifier = Modifier.padding(top = Spacing.s4, bottom = Spacing.s2),
            )
            Row(horizontalArrangement = Arrangement.spacedBy(Spacing.s2)) {
                repeat(TaskIconColors.COUNT) { index ->
                    ColorSwatch(index = index, selected = index == draft.iconColor, onClick = { onIconColorChange(index) })
                }
            }
        }
        BottomButton(text = R.string.task_create_save, enabled = draft.canSave, onClick = onSave)
    }
}

@Composable
internal fun ColorSwatch(index: Int, selected: Boolean, onClick: () -> Unit) {
    val color = TaskIconColors.get(index)
    val description = stringResource(R.string.task_create_icon_color_n, index + 1)
    Surface(
        shape = CircleShape,
        color = color.background,
        border = if (selected) BorderStroke(3.dp, MaterialTheme.colorScheme.onSurface) else null,
        modifier = Modifier
            .size(36.dp)
            .semantics { contentDescription = description }
            .clickable(onClick = onClick),
    ) {}
}

// ---- 공통 ----

@Composable
internal fun BottomButton(text: Int, enabled: Boolean, onClick: () -> Unit) {
    Column {
        Button(
            onClick = onClick,
            enabled = enabled,
            modifier = Modifier
                .fillMaxWidth()
                .height(Sizes.bottomCtaHeight),
        ) {
            Text(stringResource(text), style = MaterialTheme.typography.labelLarge)
        }
        Spacer(Modifier.height(Spacing.s4))
    }
}
