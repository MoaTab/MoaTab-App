package com.moatab.app.ui.taskcreate

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.moatab.app.R
import com.moatab.app.ui.theme.MoaTabTheme
import com.moatab.app.ui.theme.Radii
import com.moatab.app.ui.theme.TightSpacing
import com.moatab.app.ui.theme.CssLineHeight
import com.moatab.app.data.local.IconKind
import com.moatab.app.data.local.OverlayDisplay
import com.moatab.app.data.local.TaskEntity
import com.moatab.app.data.local.TaskGlyph
import com.moatab.app.data.local.TaskType
import com.moatab.app.data.local.TaskWithWebViews
import com.moatab.app.ui.tasks.TaskRow
import com.moatab.app.ui.tasks.displayUrl
import com.moatab.app.ui.tasks.drawableRes
import com.moatab.app.ui.tasks.rememberTaskIconBitmap
import com.moatab.app.ui.theme.TaskIconColors

// 캔버스 "작업 만들기" 디자인(390x844)의 글자 수치.
private val HeaderLabel = TextStyle(fontSize = 14.sp, fontWeight = FontWeight.SemiBold)
private val StepHeading = TextStyle(fontSize = 24.sp, letterSpacing = TightSpacing, lineHeight = 32.sp, lineHeightStyle = CssLineHeight, fontWeight = FontWeight.SemiBold)
private val StepSub = TextStyle(fontSize = 14.sp, lineHeight = 20.sp, lineHeightStyle = CssLineHeight, fontWeight = FontWeight.Normal)
private val SectionLabel = TextStyle(fontSize = 16.sp, fontWeight = FontWeight.SemiBold)
private val CardTitle = TextStyle(fontSize = 17.sp, lineHeight = 24.sp, lineHeightStyle = CssLineHeight, fontWeight = FontWeight.SemiBold)
private val CardBody = TextStyle(fontSize = 13.sp, lineHeight = 19.sp, lineHeightStyle = CssLineHeight, fontWeight = FontWeight.Normal)
private val InputText = TextStyle(fontSize = 16.sp)
private val InputCount = TextStyle(fontSize = 12.sp)
private val ButtonText = TextStyle(fontSize = 16.sp, fontWeight = FontWeight.SemiBold)
private val TileLetter = TextStyle(fontSize = 20.sp, fontWeight = FontWeight.SemiBold)

/** 위: ← 또는 ✕ 와 '작업 만들기 · N/4', 그 아래 4칸 진행 막대(채워진 칸 = 지금 단계까지). */
@Composable
internal fun Header(step: Int, onBack: () -> Unit, editing: Boolean = false) {
    val colors = MaterialTheme.colorScheme
    Column(modifier = Modifier.statusBarsPadding()) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 12.dp, end = 12.dp, top = 8.dp),
        ) {
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .size(44.dp)
                    .clickable(onClick = onBack),
            ) {
                Icon(
                    painter = painterResource(if (step <= 1) R.drawable.ic_close_line else R.drawable.ic_back_line),
                    contentDescription = stringResource(if (step <= 1) R.string.action_close else R.string.action_back),
                    tint = colors.onSurface,
                    modifier = Modifier.size(24.dp),
                )
            }
            Text(
                text = stringResource(
                    if (editing) R.string.task_edit_header else R.string.task_create_header,
                    step,
                    STEP_COUNT,
                ),
                style = HeaderLabel,
                color = colors.onSurfaceVariant,
            )
        }
        Row(
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 20.dp, end = 20.dp, top = 4.dp),
        ) {
            repeat(STEP_COUNT) { index ->
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .height(4.dp)
                        .background(
                            if (index < step) colors.primary else colors.surfaceVariant,
                            RoundedCornerShape(2.dp),
                        ),
                )
            }
        }
    }
}

/** 단계 제목(24/32 굵게)과 설명(14/20). 아래 내용은 제목에서 24dp 떨어져 시작한다. */
@Composable
internal fun StepTitle(title: Int, subtitle: Int? = null, bottom: Dp = 24.dp) {
    Column(modifier = Modifier.padding(top = 12.dp, bottom = bottom)) {
        Text(text = stringResource(title), style = StepHeading, color = MaterialTheme.colorScheme.onSurface)
        if (subtitle != null) {
            Text(
                text = stringResource(subtitle),
                style = StepSub,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(top = 6.dp),
            )
        }
    }
}

/** 아래 큰 버튼(56dp). 쓸 수 없을 때는 회색. [onPrevious] 가 있으면 왼쪽에 112dp '이전' 버튼. */
@Composable
internal fun BottomButton(text: Int, enabled: Boolean, onClick: () -> Unit, onPrevious: (() -> Unit)? = null) {
    val colors = MaterialTheme.colorScheme
    Row(
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        modifier = Modifier
            .fillMaxWidth()
            .padding(bottom = 24.dp),
    ) {
        if (onPrevious != null) {
            Surface(
                onClick = onPrevious,
                shape = RoundedCornerShape(Radii.card),
                color = MoaTabTheme.extraColors.panel,
                contentColor = colors.onSurface,
                border = BorderStroke(1.dp, MoaTabTheme.extraColors.outlineStrong),
                modifier = Modifier
                    .width(112.dp)
                    .height(56.dp),
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Text(text = stringResource(R.string.task_create_previous), style = ButtonText)
                }
            }
        }
        Surface(
            onClick = onClick,
            enabled = enabled,
            shape = RoundedCornerShape(Radii.card),
            color = if (enabled) colors.primary else colors.surfaceVariant,
            contentColor = if (enabled) colors.onPrimary else colors.onSurfaceVariant,
            modifier = Modifier
                .weight(1f)
                .height(56.dp),
        ) {
            Box(contentAlignment = Alignment.Center) {
                Text(text = stringResource(text), style = ButtonText)
            }
        }
    }
}

// ---- 1단계: 유형 ----

@Composable
internal fun TypeStep(selected: TaskType?, onSelect: (TaskType) -> Unit, onNext: () -> Unit) {
    Column(modifier = Modifier.fillMaxSize()) {
        Column(
            modifier = Modifier
                .weight(1f)
                .verticalScroll(rememberScrollState()),
        ) {
            StepTitle(R.string.task_create_type_title, R.string.task_create_type_subtitle)
            Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
                TypeCard(
                    title = R.string.task_type_webview_overlay,
                    body = R.string.task_create_type_webview_body,
                    type = TaskType.WEBVIEW,
                    selected = selected == TaskType.WEBVIEW,
                    onClick = { onSelect(TaskType.WEBVIEW) },
                )
                TypeCard(
                    title = R.string.task_type_split,
                    body = R.string.task_create_type_split_body,
                    type = TaskType.SPLIT,
                    selected = selected == TaskType.SPLIT,
                    onClick = { onSelect(TaskType.SPLIT) },
                )
            }
        }
        BottomButton(text = R.string.onboarding_next, enabled = selected != null, onClick = onNext)
    }
}

/** 224dp 카드: 위 그림 판(100dp), 제목, 설명. 고르면 주색 1.5dp 테두리와 ✓ 배지. */
@Composable
private fun TypeCard(title: Int, body: Int, type: TaskType, selected: Boolean, onClick: () -> Unit) {
    val colors = MaterialTheme.colorScheme
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(Radii.card),
        color = colors.surfaceContainerLow,
        border = if (selected) BorderStroke(1.5.dp, colors.primary) else BorderStroke(1.dp, colors.outlineVariant),
        modifier = Modifier
            .fillMaxWidth()
            .height(224.dp),
    ) {
        Box {
            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(100.dp)
                        .background(colors.surfaceContainerLowest, RoundedCornerShape(Radii.card)),
                ) {
                    TypeIllustration(type = type, selected = selected)
                }
                Column {
                    Text(text = stringResource(title), style = CardTitle, color = colors.onSurface)
                    Text(
                        text = stringResource(body),
                        style = CardBody,
                        color = colors.onSurfaceVariant,
                        modifier = Modifier.padding(top = 2.dp),
                    )
                }
            }
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(top = 26.dp, end = 26.dp)
                    .size(26.dp)
                    .then(
                        if (selected) {
                            Modifier.background(colors.primary, CircleShape)
                        } else {
                            Modifier.border(1.5.dp, colors.outline, CircleShape)
                        },
                    ),
            ) {
                if (selected) {
                    Icon(
                        painter = painterResource(R.drawable.ic_check_line),
                        contentDescription = null,
                        tint = colors.onPrimary,
                        modifier = Modifier.size(16.dp),
                    )
                }
            }
        }
    }
}

/** 카드 그림(120x84): 웹뷰는 폰 아래쪽에 창, 화면 분할은 폰을 위아래 두 칸으로. 고르면 창과 위 칸이 주색이 된다. */
@Composable
private fun TypeIllustration(type: TaskType, selected: Boolean) {
    val colors = MaterialTheme.colorScheme
    val line = if (selected) colors.onSurface else colors.onSurfaceVariant
    val accent = if (selected) colors.primary else colors.surfaceVariant
    Box(
        modifier = Modifier
            .size(width = 120.dp, height = 84.dp)
            .drawBehind {
                val u = size.width / 120f
                val stroke = Stroke(width = 1.6f * u)
                fun rect(x: Float, y: Float, w: Float, h: Float, r: Float, fill: Color?) {
                    if (fill != null) {
                        drawRoundRect(fill, Offset(x * u, y * u), Size(w * u, h * u), CornerRadius(r * u))
                    }
                    drawRoundRect(line, Offset(x * u, y * u), Size(w * u, h * u), CornerRadius(r * u), style = stroke)
                }
                rect(38f, 6f, 44f, 72f, 8f, null)
                if (type == TaskType.WEBVIEW) {
                    rect(42f, 46f, 36f, 28f, 4f, accent)
                    drawLine(line, Offset(52f * u, 58f * u), Offset(68f * u, 58f * u), 1.6f * u, cap = StrokeCap.Round)
                    drawLine(line, Offset(52f * u, 64f * u), Offset(62f * u, 64f * u), 1.6f * u, cap = StrokeCap.Round)
                } else {
                    rect(42f, 10f, 36f, 31f, 3f, accent)
                    rect(42f, 43f, 36f, 31f, 3f, null)
                }
            },
    ) {}
}

// ---- 4단계: 이름·아이콘 ----

@Composable
internal fun NameStep(
    draft: TaskDraft,
    onTitleChange: (String) -> Unit,
    onIconColorChange: (Int) -> Unit,
    onSelectLetter: () -> Unit,
    onSelectGlyph: (TaskGlyph) -> Unit,
    onSelectImage: () -> Unit,
    onPickImage: (Uri) -> Unit,
    onSave: () -> Unit,
    onPrevious: () -> Unit,
) {
    val colors = MaterialTheme.colorScheme
    val picker = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
        if (uri != null) onPickImage(uri)
    }
    val image = rememberTaskIconBitmap(draft.iconImageFile)
    var focused by remember { mutableStateOf(false) }
    Column(modifier = Modifier.fillMaxSize()) {
        Column(
            modifier = Modifier
                .weight(1f)
                .verticalScroll(rememberScrollState()),
        ) {
            StepTitle(R.string.task_create_name_title, R.string.task_create_name_subtitle)

            // 목록에 보일 모습 미리보기.
            TaskRow(
                item = previewItem(draft),
                subtitle = previewSubtitle(draft),
                onMore = {},
                title = draft.title.ifBlank { stringResource(R.string.task_create_name_placeholder_row) },
                titleColor = if (draft.title.isBlank()) colors.onSurfaceVariant else colors.onSurface,
                iconLetter = draft.iconLetter,
            )

            Spacer(Modifier.height(34.dp))
            SectionTitle(R.string.task_create_name_label)
            Spacer(Modifier.height(6.dp))
            val active = draft.title.isNotEmpty() || focused
            val borderColor = if (active) colors.primary else MoaTabTheme.extraColors.outlineStrong
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(56.dp)
                    .background(colors.surfaceContainerLowest, RoundedCornerShape(Radii.card))
                    .border(if (active) 2.dp else 1.dp, borderColor, RoundedCornerShape(Radii.card))
                    .padding(horizontal = 16.dp),
            ) {
                Box(modifier = Modifier.weight(1f)) {
                    if (draft.title.isEmpty()) {
                        Text(
                            text = stringResource(R.string.task_create_name_hint),
                            style = InputText,
                            color = colors.onSurfaceVariant,
                        )
                    }
                    BasicTextField(
                        value = draft.title,
                        onValueChange = onTitleChange,
                        singleLine = true,
                        textStyle = InputText.copy(color = colors.onSurface),
                        cursorBrush = SolidColor(colors.primary),
                        modifier = Modifier
                            .fillMaxWidth()
                            .onFocusChanged { focused = it.isFocused },
                    )
                }
                Text(
                    text = "${draft.title.length}/$TITLE_MAX_LENGTH",
                    style = InputCount,
                    color = colors.onSurfaceVariant,
                )
            }

            Spacer(Modifier.height(20.dp))
            SectionTitle(R.string.task_create_icon_title)
            Spacer(Modifier.height(10.dp))
            val tiles: List<@Composable () -> Unit> = buildList {
                add {
                    val letterSelected = draft.iconKind == IconKind.COLOR
                    IconTile(selected = letterSelected, onClick = onSelectLetter) { tint ->
                        Text(text = draft.iconLetter, style = TileLetter, color = if (letterSelected) tint else colors.onSurface)
                    }
                }
                add {
                    ImageTile(
                        selected = draft.iconKind == IconKind.IMAGE,
                        hasImage = draft.iconImageFile != null,
                        image = image,
                        onSelect = onSelectImage,
                        onPick = {
                            picker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                        },
                    )
                }
                TaskGlyph.pickable.forEach { glyph ->
                    add {
                        IconTile(
                            selected = draft.iconKind == IconKind.GLYPH && draft.iconGlyph == glyph,
                            onClick = { onSelectGlyph(glyph) },
                        ) { tint ->
                            Icon(
                                painter = painterResource(glyph.drawableRes()),
                                contentDescription = null,
                                tint = tint,
                                modifier = Modifier.size(26.dp),
                            )
                        }
                    }
                }
            }
            Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
                tiles.chunked(5).forEach { row ->
                    Row(horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
                        row.forEach { it() }
                    }
                }
            }

            Spacer(Modifier.height(16.dp))
            SectionTitle(R.string.task_create_icon_color)
            Spacer(Modifier.height(6.dp))
            Row(
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 4.dp, vertical = 4.dp),
            ) {
                repeat(TaskIconColors.COUNT) { index ->
                    ColorSwatch(index = index, selected = index == draft.iconColor, onClick = { onIconColorChange(index) })
                }
            }
            Spacer(Modifier.height(24.dp))
        }
        BottomButton(
            text = R.string.task_create_save_task,
            enabled = draft.canSave,
            onClick = onSave,
            onPrevious = onPrevious,
        )
    }
}

@Composable
private fun SectionTitle(text: Int) {
    Box(modifier = Modifier.height(36.dp), contentAlignment = Alignment.CenterStart) {
        Text(text = stringResource(text), style = SectionLabel, color = MaterialTheme.colorScheme.onSurface)
    }
}

private val TileShape = RoundedCornerShape(10.dp)

/** 56dp 둥근 네모 칸 하나. 고르면 주색 바탕, 아니면 연한 회색 바탕. */
@Composable
private fun IconTile(selected: Boolean, onClick: () -> Unit, content: @Composable (tint: Color) -> Unit) {
    val colors = MaterialTheme.colorScheme
    Box(
        contentAlignment = Alignment.Center,
        modifier = Modifier
            .size(56.dp)
            .clip(TileShape)
            .background(if (selected) colors.primary else MoaTabTheme.extraColors.panel)
            .clickable(onClick = onClick),
    ) {
        content(if (selected) colors.onPrimary else colors.onSurfaceVariant)
    }
}

/** 이미지 칸: 점선 칸 + 그림 아이콘. 올린 이미지가 있으면 그 이미지를 담는다. 이미지가 없거나 이미 골랐으면 누르면 사진을 고른다. */
@Composable
private fun ImageTile(
    selected: Boolean,
    hasImage: Boolean,
    image: ImageBitmap?,
    onSelect: () -> Unit,
    onPick: () -> Unit,
) {
    val colors = MaterialTheme.colorScheme
    val dash = colors.onSurfaceVariant
    val label = stringResource(R.string.task_create_icon_image_pick)
    val base = Modifier
        .size(56.dp)
        .semantics { contentDescription = label }
    val styled = when {
        selected -> base
            .background(Color(0xFFC4C9D2), TileShape)
            .border(2.dp, colors.primary, TileShape)
        hasImage -> base.background(MoaTabTheme.extraColors.panel, TileShape)
        else -> base.drawBehind {
            val w = 1.dp.toPx()
            drawRoundRect(
                color = dash,
                topLeft = Offset(w / 2, w / 2),
                size = Size(size.width - w, size.height - w),
                cornerRadius = CornerRadius(10.dp.toPx() - w / 2),
                style = Stroke(
                    width = w,
                    pathEffect = PathEffect.dashPathEffect(floatArrayOf(4.dp.toPx(), 3.dp.toPx())),
                ),
            )
        }
    }
    Box(
        contentAlignment = Alignment.Center,
        modifier = styled.clickable(onClick = if (hasImage && !selected) onSelect else onPick),
    ) {
        if (image != null) {
            Image(
                bitmap = image,
                contentDescription = null,
                contentScale = ContentScale.Crop,
                modifier = Modifier
                    .size(52.dp)
                    .clip(RoundedCornerShape(8.dp)),
            )
        } else {
            Icon(
                painter = painterResource(R.drawable.ic_image_line),
                contentDescription = null,
                tint = colors.onSurfaceVariant,
                modifier = Modifier.size(24.dp),
            )
        }
    }
}

/** 색 36dp 둥근 네모. 고르면 ✓ 와 바깥 고리(배경색 2dp 띄우고 주색 2dp). */
@Composable
internal fun ColorSwatch(index: Int, selected: Boolean, onClick: () -> Unit, size: Dp = 36.dp) {
    val color = TaskIconColors.get(index)
    val background = MaterialTheme.colorScheme.background
    val ring = MaterialTheme.colorScheme.primary
    val description = stringResource(R.string.task_create_icon_color_n, index + 1)
    Box(
        contentAlignment = Alignment.Center,
        modifier = Modifier
            .size(size)
            .semantics { contentDescription = description }
            .drawBehind {
                fun square(fill: Color, out: Float) = drawRoundRect(
                    color = fill,
                    topLeft = Offset(-out, -out),
                    size = Size(this.size.width + 2 * out, this.size.height + 2 * out),
                    cornerRadius = CornerRadius(8.dp.toPx() + out),
                )
                if (selected) {
                    square(ring, 4.dp.toPx())
                    square(background, 2.dp.toPx())
                }
                square(color.background, 0f)
            }
            .clickable(onClick = onClick),
    ) {
        if (selected) {
            Icon(
                painter = painterResource(R.drawable.ic_check_line),
                contentDescription = null,
                tint = color.content,
                modifier = Modifier.size(18.dp),
            )
        }
    }
}

/** 미리보기 줄에 쓸 작업(저장하지 않는다). */
private fun previewItem(draft: TaskDraft): TaskWithWebViews {
    val kind = when {
        draft.iconKind == IconKind.IMAGE && draft.iconImageFile != null -> IconKind.IMAGE
        draft.iconKind == IconKind.GLYPH && draft.iconGlyph != null -> IconKind.GLYPH
        else -> IconKind.COLOR
    }
    val task = TaskEntity(
        title = draft.title,
        type = draft.type ?: TaskType.WEBVIEW,
        iconKind = kind,
        iconColor = draft.iconColor,
        iconImageFile = draft.iconImageFile.takeIf { kind == IconKind.IMAGE },
        iconGlyph = draft.iconGlyph?.key.takeIf { kind == IconKind.GLYPH },
        splitTopLabel = draft.splitTop?.label,
        splitBottomLabel = draft.splitBottom?.label,
        createdAt = 0,
    )
    return TaskWithWebViews(task, emptyList())
}

/** 미리보기 줄 설명: 웹뷰는 `주소 · 표시 형태`, 화면 분할은 `앱 A + 앱 B`. */
@Composable
private fun previewSubtitle(draft: TaskDraft): String {
    if (draft.type == TaskType.SPLIT) {
        val unknown = stringResource(R.string.task_desc_unknown_app)
        return stringResource(
            R.string.task_desc_split,
            draft.splitTop?.label ?: unknown,
            draft.splitBottom?.label ?: unknown,
        )
    }
    val first = draft.webViews.firstOrNull { it.url.isNotBlank() } ?: draft.webViews.firstOrNull()
    val url = displayUrl(first?.url.orEmpty())
    val display = when (first?.display ?: OverlayDisplay.BOTTOM_SHEET) {
        OverlayDisplay.BOTTOM_SHEET -> R.string.overlay_display_bottom_sheet
        OverlayDisplay.DRAWER -> R.string.overlay_display_drawer
        OverlayDisplay.POPUP -> R.string.overlay_display_popup
    }
    return stringResource(R.string.task_desc_webview, url, stringResource(display))
}
