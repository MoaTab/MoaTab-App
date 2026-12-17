package com.moatab.app.ui.taskcreate

import android.graphics.Bitmap
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.moatab.app.R
import com.moatab.app.apps.InstalledApp
import com.moatab.app.apps.filterByQuery
import com.moatab.app.ui.theme.Spacing

private const val ICON_SIZE_DP = 48

/** 화면 분할 2단계: 위·아래 앱을 고른다. 칸을 눌러 어느 쪽을 고를지 정하고, 아래 격자에서 앱을 누른다. */
@Composable
internal fun SplitAppStep(
    draft: TaskDraft,
    apps: List<InstalledApp>,
    loadIcon: suspend (String) -> Bitmap?,
    onActiveSlot: (SplitSlot) -> Unit,
    onPickApp: (InstalledApp) -> Unit,
    onConfirm: () -> Unit,
) {
    var query by remember { mutableStateOf("") }
    val shown = remember(apps, query) { apps.filterByQuery(query) }
    Column(modifier = Modifier.fillMaxSize()) {
        StepTitle(R.string.task_split_apps_title, R.string.task_split_apps_subtitle)
        Row(horizontalArrangement = Arrangement.spacedBy(Spacing.s2), modifier = Modifier.fillMaxWidth()) {
            SlotCard(
                title = R.string.task_split_top,
                app = draft.splitTop,
                active = draft.splitActive == SplitSlot.TOP,
                onClick = { onActiveSlot(SplitSlot.TOP) },
                modifier = Modifier.weight(1f),
            )
            SlotCard(
                title = R.string.task_split_bottom,
                app = draft.splitBottom,
                active = draft.splitActive == SplitSlot.BOTTOM,
                onClick = { onActiveSlot(SplitSlot.BOTTOM) },
                modifier = Modifier.weight(1f),
            )
        }
        OutlinedTextField(
            value = query,
            onValueChange = { query = it },
            singleLine = true,
            label = { Text(stringResource(R.string.task_split_search)) },
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = Spacing.s3),
        )
        LazyVerticalGrid(
            columns = GridCells.Fixed(4),
            verticalArrangement = Arrangement.spacedBy(Spacing.s2),
            modifier = Modifier
                .weight(1f)
                .padding(top = Spacing.s3),
        ) {
            items(shown, key = { it.packageName }) { app ->
                AppCell(
                    app = app,
                    selected = app.packageName == draft.splitTop?.packageName ||
                        app.packageName == draft.splitBottom?.packageName,
                    loadIcon = loadIcon,
                    onClick = { onPickApp(app) },
                )
            }
        }
        BottomButton(text = R.string.onboarding_next, enabled = draft.appsReady, onClick = onConfirm)
    }
}

@Composable
private fun SlotCard(title: Int, app: InstalledApp?, active: Boolean, onClick: () -> Unit, modifier: Modifier = Modifier) {
    val colors = MaterialTheme.colorScheme
    Surface(
        onClick = onClick,
        shape = MaterialTheme.shapes.medium,
        color = colors.surfaceContainer,
        border = if (active) BorderStroke(2.dp, colors.primary) else null,
        modifier = modifier,
    ) {
        Column(modifier = Modifier.padding(Spacing.s3)) {
            Text(
                text = stringResource(title),
                style = MaterialTheme.typography.labelMedium,
                color = colors.onSurfaceVariant,
            )
            Text(
                text = app?.label ?: stringResource(R.string.task_split_empty),
                style = MaterialTheme.typography.titleSmall,
                color = if (app == null) colors.outline else colors.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.padding(top = Spacing.s1),
            )
        }
    }
}

@Composable
private fun AppCell(app: InstalledApp, selected: Boolean, loadIcon: suspend (String) -> Bitmap?, onClick: () -> Unit) {
    val colors = MaterialTheme.colorScheme
    Surface(
        onClick = onClick,
        shape = MaterialTheme.shapes.medium,
        color = colors.surface,
        border = if (selected) BorderStroke(2.dp, colors.primary) else null,
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = Spacing.s2, horizontal = Spacing.s1),
        ) {
            AppIcon(app.packageName, loadIcon)
            Text(
                text = app.label,
                style = MaterialTheme.typography.labelSmall,
                color = colors.onSurface,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
                textAlign = TextAlign.Center,
                modifier = Modifier.padding(top = Spacing.s1),
            )
        }
    }
}

/** 설치된 앱의 아이콘. 불러오는 동안은 빈 칸이다. */
@Composable
private fun AppIcon(packageName: String, loadIcon: suspend (String) -> Bitmap?) {
    val image by produceState<ImageBitmap?>(initialValue = null, packageName) {
        value = loadIcon(packageName)?.asImageBitmap()
    }
    val bitmap = image
    if (bitmap != null) {
        Image(bitmap = bitmap, contentDescription = null, modifier = Modifier.size(ICON_SIZE_DP.dp))
    } else {
        Box(Modifier.size(ICON_SIZE_DP.dp))
    }
}

/** 화면 분할 3단계: 위쪽 앱이 차지하는 비율을 정한다. 위·아래 칸이 비율대로 나뉘어 보인다. */
@Composable
internal fun SplitRatioStep(
    draft: TaskDraft,
    onRatioChange: (Float) -> Unit,
    onNext: () -> Unit,
) {
    val colors = MaterialTheme.colorScheme
    val ratio = draft.splitRatio
    Column(modifier = Modifier.fillMaxSize()) {
        StepTitle(R.string.task_split_ratio_title, R.string.task_split_ratio_subtitle)
        Column(
            verticalArrangement = Arrangement.spacedBy(Spacing.s1),
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth(),
        ) {
            RatioPane(draft.splitTop?.label.orEmpty(), Modifier.weight(ratio))
            RatioPane(draft.splitBottom?.label.orEmpty(), Modifier.weight(1f - ratio))
        }
        Text(
            text = stringResource(
                R.string.task_split_ratio_value,
                (ratio * 100).toInt(),
                ((1f - ratio) * 100).toInt(),
            ),
            style = MaterialTheme.typography.bodySmall,
            color = colors.onSurfaceVariant,
            modifier = Modifier.padding(top = Spacing.s3),
        )
        Slider(
            value = ratio,
            onValueChange = onRatioChange,
            valueRange = MIN_SPLIT_RATIO..MAX_SPLIT_RATIO,
        )
        BottomButton(text = R.string.onboarding_next, enabled = true, onClick = onNext)
    }
}

@Composable
private fun RatioPane(label: String, modifier: Modifier) {
    Surface(
        shape = MaterialTheme.shapes.medium,
        color = MaterialTheme.colorScheme.surfaceContainer,
        modifier = modifier.fillMaxWidth(),
    ) {
        Box(contentAlignment = Alignment.Center, modifier = Modifier.fillMaxSize()) {
            Text(
                text = label,
                style = MaterialTheme.typography.titleSmall,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}
