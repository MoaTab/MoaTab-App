package com.moatab.app.ui.settings

import androidx.compose.foundation.selection.toggleable
import com.moatab.app.data.settings.MAX_BAR_TRANSPARENCY
import androidx.compose.ui.semantics.Role
import com.moatab.app.overlay.OverlayService
import com.moatab.app.MainActivity
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.compose.rememberLauncherForActivityResult
import android.content.Intent
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.IntrinsicSize
import com.moatab.app.ui.common.SplitAccessibilityGuide
import androidx.compose.material3.SliderState
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.foundation.Canvas
import androidx.compose.ui.graphics.luminance
import androidx.compose.material3.ExperimentalMaterial3Api
import kotlin.math.roundToInt
import androidx.compose.material3.Slider
import android.webkit.CookieManager
import android.webkit.WebStorage
import android.widget.Toast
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
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.LifecycleResumeEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.moatab.app.R
import com.moatab.app.ui.common.LocalPremium
import com.moatab.app.ui.common.MenuRow
import com.moatab.app.ui.common.AppDropdownMenu
import com.moatab.app.ui.theme.Radii
import com.moatab.app.ui.theme.TightSpacing
import com.moatab.app.ui.theme.CssLineHeight
import com.moatab.app.data.settings.ThemeMode
import com.moatab.app.permission.AppPermission
import com.moatab.app.permission.PermissionState
import com.moatab.app.permission.rememberPermissionRequester
import com.moatab.app.split.SplitScreenService
import com.moatab.app.ui.theme.MoaTabTheme

private fun type(size: Int, line: Int, weight: FontWeight) =
    TextStyle(fontSize = size.sp, lineHeight = line.sp, lineHeightStyle = CssLineHeight, fontWeight = weight)

/**
 * 설정 탭. 디자인(Settings)의 5개 묶음: 오버레이 & 레일 / 웹뷰 & 브라우저 / 권한 및 시스템 상태 /
 * 데이터 & 백업 / 앱 정보. 아직 동작이 없는 항목은 눌렀을 때 "준비 중이에요"를 띄운다.
 */
@Composable
fun SettingsScreen(
    onOpenLicenses: () -> Unit,
    onOpenPremium: () -> Unit,
    onOpenPremiumBlock: () -> Unit,
    modifier: Modifier = Modifier,
    viewModel: SettingsViewModel = hiltViewModel(),
) {
    val scale by viewModel.quickBarScale.collectAsStateWithLifecycle()
    val transparency by viewModel.quickBarTransparency.collectAsStateWithLifecycle()
    val theme by viewModel.themeMode.collectAsStateWithLifecycle()
    val bootStart by viewModel.bootStart.collectAsStateWithLifecycle()
    val keepMedia by viewModel.keepMedia.collectAsStateWithLifecycle()
    val desktop by viewModel.desktopMode.collectAsStateWithLifecycle()
    val adBlock by viewModel.adBlock.collectAsStateWithLifecycle()
    val permissions by viewModel.permissions.collectAsStateWithLifecycle()
    val requestPermission = rememberPermissionRequester()

    val context = LocalContext.current
    fun toast(text: String) = Toast.makeText(context, text, Toast.LENGTH_LONG).show()
    val exportLauncher = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("application/json")) { uri ->
        if (uri != null) {
            viewModel.export(uri) { count ->
                toast(
                    if (count == null) context.getString(R.string.backup_export_failed)
                    else context.getString(R.string.backup_exported, count),
                )
            }
        }
    }
    val importLauncher = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) {
            viewModel.import(uri) { result ->
                toast(
                    when {
                        result == null -> context.getString(R.string.backup_import_failed)
                        result.skipped > 0 -> context.getString(R.string.backup_imported_partly, result.added, result.skipped)
                        else -> context.getString(R.string.backup_imported, result.added)
                    },
                )
            }
        }
    }

    // 설정 앱에 다녀오면 권한 상태를 다시 읽는다.
    LifecycleResumeEffect(Unit) {
        viewModel.refreshPermissions()
        onPauseOrDispose { }
    }

    SettingsContent(
        scale = scale,
        onScaleChange = viewModel::setQuickBarScale,
        transparency = transparency,
        onTransparencyChange = viewModel::setQuickBarTransparency,
        theme = theme,
        onThemeChange = viewModel::setThemeMode,
        bootStart = bootStart,
        onBootStart = viewModel::setBootStart,
        keepMedia = keepMedia,
        onKeepMedia = viewModel::setKeepMedia,
        desktopMode = desktop,
        adBlock = adBlock,
        onAdBlock = viewModel::setAdBlock,
        onOpenPremiumBlock = onOpenPremiumBlock,
        onDesktopMode = viewModel::setDesktopMode,
        permissions = permissions,
        onRequestPermission = requestPermission,
        onResetOverlay = viewModel::resetOverlayDefaults,
        onExport = {
            exportLauncher.launch("moatab-backup.json")
        },
        onImport = {
            // 파일 앱마다 JSON 의 형식을 다르게 알려 주므로 모두 고를 수 있게 둔다.
            importLauncher.launch(arrayOf("*/*"))
        },
        onWipe = {
            OverlayService.stop(context)
            viewModel.wipe {
                // 처음 실행한 상태(온보딩)로 다시 연다.
                context.startActivity(
                    Intent(context, MainActivity::class.java)
                        .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK),
                )
            }
        },
        onOpenLicenses = onOpenLicenses,
        onOpenPremium = onOpenPremium,
        modifier = modifier,
    )
}

@Composable
internal fun SettingsContent(
    scale: Float,
    onScaleChange: (Float) -> Unit,
    transparency: Float,
    onTransparencyChange: (Float) -> Unit,
    theme: ThemeMode,
    onThemeChange: (ThemeMode) -> Unit,
    bootStart: Boolean,
    onBootStart: (Boolean) -> Unit,
    keepMedia: Boolean,
    onKeepMedia: (Boolean) -> Unit,
    desktopMode: Boolean,
    onDesktopMode: (Boolean) -> Unit,
    adBlock: Boolean,
    onAdBlock: (Boolean) -> Unit,
    onOpenPremiumBlock: () -> Unit,
    permissions: PermissionState,
    onRequestPermission: (AppPermission) -> Unit,
    onResetOverlay: () -> Unit,
    onExport: () -> Unit,
    onImport: () -> Unit,
    onWipe: () -> Unit,
    onOpenLicenses: () -> Unit,
    onOpenPremium: () -> Unit,
    modifier: Modifier = Modifier,
) {
    var showSplitGuide by remember { mutableStateOf(false) }
    if (showSplitGuide) SplitAccessibilityGuide(onDismiss = { showSplitGuide = false })
    val colors = MaterialTheme.colorScheme
    val context = LocalContext.current
    var confirmOverlayReset by remember { mutableStateOf(false) }
    var confirmClearWeb by remember { mutableStateOf(false) }
    var confirmWipe by remember { mutableStateOf(false) }
    var chooseBackup by remember { mutableStateOf(false) }
    val versionName = remember(context) {
        runCatching { context.packageManager.getPackageInfo(context.packageName, 0).versionName }.getOrNull() ?: "1.0.0"
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(top = 24.dp, bottom = 24.dp),
    ) {
        Text(
            text = stringResource(R.string.tab_settings),
            style = type(26, 32, FontWeight.SemiBold).copy(letterSpacing = TightSpacing),
            color = colors.onSurface,
            modifier = Modifier.padding(horizontal = 20.dp),
        )

        val premium = LocalPremium.current
        PremiumTile(premium, onClick = onOpenPremium, modifier = Modifier.padding(start = 16.dp, end = 16.dp, top = 20.dp))

        SectionTitle(R.string.settings_section_overlay)
        SettingsGroup {
            SliderRow(
                R.string.settings_bar_size_title,
                R.string.settings_bar_size_desc,
                scale,
                0.7f..1.3f,
                onScaleChange,
                first = true,
            )
            SliderRow(
                R.string.settings_bar_transparency_title,
                R.string.settings_bar_transparency_desc,
                transparency,
                0f..MAX_BAR_TRANSPARENCY,
                onTransparencyChange,
            )
            SettingsRow(
                R.string.settings_overlay_reset_title,
                R.string.settings_overlay_reset_desc,
                onClick = { confirmOverlayReset = true },
            ) { Chevron() }
            SettingsRow(R.string.settings_boot_title, R.string.settings_boot_desc) {
                SwitchPill(bootStart, onBootStart)
            }
        }

        SectionTitle(R.string.settings_section_web)
        SettingsGroup {
            SettingsRow(
                R.string.settings_adblock_title,
                R.string.settings_adblock_desc,
                first = true,
                onClick = if (premium) null else onOpenPremiumBlock,
            ) {
                if (premium) SwitchPill(adBlock, onAdBlock) else PremiumChip()
            }
            SettingsRow(R.string.settings_media_title, R.string.settings_media_desc) {
                SwitchPill(keepMedia, onKeepMedia)
            }
            SettingsRow(R.string.settings_desktop_title, R.string.settings_desktop_desc) {
                SwitchPill(desktopMode, onDesktopMode)
            }
            SettingsRow(
                R.string.settings_clear_web_title,
                R.string.settings_clear_web_desc,
                onClick = { confirmClearWeb = true },
            ) { Chevron() }
        }

        SectionTitle(R.string.settings_section_status)
        SettingsGroup {
            SettingsRow(
                R.string.permission_overlay_title,
                R.string.settings_perm_overlay_desc,
                first = true,
                onClick = { onRequestPermission(AppPermission.OVERLAY) },
            ) { PermissionChip(permissions.overlay) }
            SettingsRow(
                R.string.permission_notification_title,
                R.string.settings_perm_notification_desc,
                onClick = { onRequestPermission(AppPermission.NOTIFICATION) },
            ) { PermissionChip(permissions.notification) }
            SettingsRow(
                R.string.permission_battery_title,
                R.string.settings_perm_battery_desc,
                onClick = { onRequestPermission(AppPermission.BATTERY) },
            ) { PermissionChip(permissions.batteryExempt) }
            SettingsRow(
                if (SplitScreenService.isRequired) R.string.settings_split_title else R.string.settings_split_ratio_title,
                R.string.settings_split_row_desc,
                onClick = { showSplitGuide = true },
            ) { Chevron() }
        }

        SectionTitle(R.string.settings_section_data)
        SettingsGroup {
            SettingsRow(
                R.string.settings_backup_title,
                R.string.settings_backup_desc,
                first = true,
                onClick = { chooseBackup = true },
            ) { Chevron() }
            SettingsRow(
                R.string.settings_wipe_title,
                R.string.settings_wipe_desc,
                titleColor = colors.error,
                titleWeight = FontWeight.SemiBold,
                onClick = { confirmWipe = true },
            ) {}
        }

        SectionTitle(R.string.settings_section_about)
        SettingsGroup {
            var themeMenuOpen by remember { mutableStateOf(false) }
            SettingsRow(R.string.settings_theme_title, null, first = true, onClick = { themeMenuOpen = true }) {
                ThemeDropdown(theme, onThemeChange, open = themeMenuOpen, onDismiss = { themeMenuOpen = false })
            }
            SettingsRow(R.string.settings_version_title, null) {
                Text(text = versionName, style = type(13, 18, FontWeight.Normal), color = colors.onSurfaceVariant)
            }
            SettingsRow(R.string.settings_licenses, null, onClick = onOpenLicenses) { Chevron() }
        }
    }

    if (chooseBackup) {
        AlertDialog(
            onDismissRequest = { chooseBackup = false },
            title = { Text(stringResource(R.string.settings_backup_title)) },
            text = { Text(stringResource(R.string.backup_body)) },
            confirmButton = {
                TextButton(onClick = {
                    chooseBackup = false
                    onExport()
                }) { Text(stringResource(R.string.backup_export)) }
            },
            dismissButton = {
                TextButton(onClick = {
                    chooseBackup = false
                    onImport()
                }) { Text(stringResource(R.string.backup_import)) }
            },
        )
    }
    if (confirmWipe) {
        ConfirmDialog(
            title = R.string.settings_wipe_title,
            body = R.string.settings_wipe_confirm,
            confirm = R.string.settings_reset_action,
            onDismiss = { confirmWipe = false },
            onConfirm = {
                confirmWipe = false
                onWipe()
            },
        )
    }
    if (confirmOverlayReset) {
        ConfirmDialog(
            title = R.string.settings_overlay_reset_title,
            body = R.string.settings_overlay_reset_confirm,
            confirm = R.string.settings_reset_action,
            onDismiss = { confirmOverlayReset = false },
            onConfirm = {
                confirmOverlayReset = false
                onResetOverlay()
            },
        )
    }
    if (confirmClearWeb) {
        ConfirmDialog(
            title = R.string.settings_clear_web_title,
            body = R.string.settings_clear_web_confirm,
            confirm = R.string.settings_clear_action,
            onDismiss = { confirmClearWeb = false },
            onConfirm = {
                confirmClearWeb = false
                WebStorage.getInstance().deleteAllData()
                CookieManager.getInstance().removeAllCookies(null)
                CookieManager.getInstance().flush()
                Toast.makeText(context, R.string.settings_clear_done, Toast.LENGTH_SHORT).show()
            },
        )
    }
}

/** 묶음 제목: 13/18 굵게, 위 20 아래 8, 좌우 20. */
@Composable
private fun SectionTitle(title: Int) {
    Text(
        text = stringResource(title),
        style = type(13, 18, FontWeight.SemiBold),
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        modifier = Modifier.padding(start = 20.dp, end = 20.dp, top = 20.dp, bottom = 8.dp),
    )
}

/** 묶음 카드: 좌우 16, 반경 8, 1dp 선, 안쪽 줄 사이에 1dp 구분선. */
@Composable
private fun SettingsGroup(content: @Composable () -> Unit) {
    Column(
        modifier = Modifier
            .padding(horizontal = 16.dp)
            .fillMaxWidth()
            .clip(RoundedCornerShape(Radii.card))
            .background(MaterialTheme.colorScheme.surfaceContainerLow)
            .border(1.dp, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(Radii.card))
            .padding(1.dp),
    ) { content() }
}

@Composable
private fun SettingsRow(
    title: Int,
    desc: Int?,
    first: Boolean = false,
    titleColor: Color = MaterialTheme.colorScheme.onSurface,
    titleWeight: FontWeight = FontWeight.SemiBold,
    onClick: (() -> Unit)? = null,
    trailing: @Composable () -> Unit,
) {
    val colors = MaterialTheme.colorScheme
    if (!first) Box(Modifier.fillMaxWidth().height(1.dp).background(colors.outlineVariant))
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .then(if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier)
            .heightIn(min = if (first) 60.dp else 59.dp)
            .padding(horizontal = 16.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(text = stringResource(title), style = type(15, 22, titleWeight), color = titleColor)
            if (desc != null) {
                Text(
                    text = stringResource(desc),
                    style = type(12, 16, FontWeight.Normal),
                    color = colors.onSurfaceVariant,
                    modifier = Modifier.padding(top = 1.dp),
                )
            }
        }
        trailing()
    }
}

@Composable
private fun Chevron() {
    Icon(
        painterResource(R.drawable.ic_chevron_right),
        contentDescription = null,
        tint = MaterialTheme.colorScheme.onSurfaceVariant,
        modifier = Modifier.size(20.dp),
    )
}

/** 제목·설명과 지금 값(%), 그 아래 5% 단위 막대. 움직이는 대로 저장해 떠 있는 퀵 바에 바로 보인다. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun SliderRow(
    title: Int,
    desc: Int,
    value: Float,
    range: ClosedFloatingPointRange<Float>,
    onChange: (Float) -> Unit,
    first: Boolean = false,
) {
    val colors = MaterialTheme.colorScheme
    // 디자인의 막대 색. 어두운 테마의 빈 부분과 손잡이 안쪽은 색 구성에 없는 값이다.
    val dark = colors.surface.luminance() < 0.5f
    val rest = if (dark) Color(0xFF3A3F48) else Color(0xFFE6E8EC)
    val knob = if (dark) Color(0xFFECEEF1) else Color.White
    val active = colors.onSurface
    val name = stringResource(title)
    val fraction = ((value - range.start) / (range.endInclusive - range.start)).coerceIn(0f, 1f)

    if (!first) Box(Modifier.fillMaxWidth().height(1.dp).background(colors.outlineVariant))
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 118.dp)
            .padding(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 10.dp),
    ) {
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            Column(modifier = Modifier.weight(1f)) {
                Text(text = name, style = type(15, 22, FontWeight.SemiBold), color = colors.onSurface)
                Text(
                    text = stringResource(desc),
                    style = type(12, 16, FontWeight.Normal),
                    color = colors.onSurfaceVariant,
                    modifier = Modifier.padding(top = 1.dp),
                )
            }
            Text(text = percent(value), style = type(15, 22, FontWeight.SemiBold), color = colors.onSurface)
        }
        val state = remember { SliderState(value = value, trackRange = range) }
        state.value = value
        Slider(
            state = state,
            onValueChange = {
                // 5% 단위로 맞춰, 값이 바뀔 때만 저장한다.
                val next = (it * 20).roundToInt() / 20f
                if (next != value) onChange(next)
            },
            modifier = Modifier
                .padding(top = 8.dp)
                .height(28.dp)
                .semantics { contentDescription = name },
            thumb = {
                Box(
                    Modifier
                        .size(22.dp)
                        .background(knob, CircleShape)
                        .border(1.5.dp, active, CircleShape),
                )
            },
            track = {
                Canvas(Modifier.fillMaxWidth().height(4.dp)) {
                    // 트랙은 손잡이 가운데가 움직이는 폭이라, 양끝을 손잡이 반지름만큼 늘려 그린다.
                    val edge = 11.dp.toPx()
                    val round = CornerRadius(size.height / 2f)
                    drawRoundRect(rest, Offset(-edge, 0f), Size(size.width + edge * 2, size.height), round)
                    drawRoundRect(active, Offset(-edge, 0f), Size(size.width * fraction + edge, size.height), round)
                }
            },
        )
        Row(modifier = Modifier.fillMaxWidth().padding(top = 2.dp), horizontalArrangement = Arrangement.SpaceBetween) {
            for (end in listOf(range.start, range.endInclusive)) {
                Text(text = percent(end), style = type(12, 16, FontWeight.Normal), color = colors.onSurfaceVariant)
            }
        }
    }
}

private fun percent(value: Float): String = "${(value * 100).roundToInt()}%"

/** 스위치: 48x28 알약. 켜짐은 주 색 바탕에 흰 원(22), 꺼짐은 회색 바탕에 테두리와 작은 원(16). */
@Composable
private fun SwitchPill(checked: Boolean, onChange: (Boolean) -> Unit) {
    val colors = MaterialTheme.colorScheme
    val extra = MoaTabTheme.extraColors
    Box(
        contentAlignment = if (checked) Alignment.CenterEnd else Alignment.CenterStart,
        modifier = Modifier
            .size(width = 48.dp, height = 28.dp)
            .clip(RoundedCornerShape(14.dp))
            .background(if (checked) colors.primary else extra.switchOff)
            .then(
                if (checked) Modifier else Modifier.border(1.dp, extra.switchOffBorder, RoundedCornerShape(14.dp)),
            )
            .toggleable(value = checked, role = Role.Switch, onValueChange = onChange)
            // 꺼짐은 테두리 1dp 안쪽에서 3dp.
            .padding(if (checked) 3.dp else 4.dp),
    ) {
        Box(
            modifier = Modifier
                .size(if (checked) 22.dp else 16.dp)
                .background(if (checked) colors.onPrimary else colors.outline, CircleShape),
        )
    }
}

/** 권한 상태 칩: 허용됨(초록) / 필요(노랑). 높이 24, 글자 12 굵게. */
@Composable
private fun PermissionChip(granted: Boolean) {
    val status = MoaTabTheme.statusColors
    StatusChip(
        if (granted) R.string.permission_granted else R.string.settings_perm_needed,
        if (granted) status.successContainer else status.warningContainer,
        if (granted) status.onSuccessContainer else status.onWarningContainer,
    )
}

/** 줄 오른쪽의 작은 상태 표시. */
@Composable
private fun StatusChip(label: Int, container: Color, content: Color) {
    Box(
        contentAlignment = Alignment.Center,
        modifier = Modifier
            .height(24.dp)
            .clip(RoundedCornerShape(Radii.chip))
            .background(container)
            .padding(horizontal = 10.dp),
    ) {
        Text(
            text = stringResource(label),
            style = type(12, 16, FontWeight.SemiBold),
            color = content,
        )
    }
}

@Composable
private fun ThemeDropdown(theme: ThemeMode, onChange: (ThemeMode) -> Unit, open: Boolean, onDismiss: () -> Unit) {
    val colors = MaterialTheme.colorScheme
    fun label(mode: ThemeMode) = when (mode) {
        ThemeMode.SYSTEM -> R.string.settings_theme_system
        ThemeMode.LIGHT -> R.string.settings_theme_light
        ThemeMode.DARK -> R.string.settings_theme_dark
    }
    Box {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
                text = stringResource(label(theme)),
                style = type(13, 18, FontWeight.Normal),
                color = colors.onSurfaceVariant,
            )
            Spacer(Modifier.width(2.dp))
            Icon(
                painterResource(R.drawable.ic_chevron_right),
                contentDescription = null,
                tint = colors.onSurfaceVariant,
                modifier = Modifier.size(20.dp),
            )
        }
        AppDropdownMenu(expanded = open, onDismiss = onDismiss) {
            ThemeMode.entries.forEach { mode ->
                MenuRow(
                    label = stringResource(label(mode)),
                    onClick = {
                        onDismiss()
                        onChange(mode)
                    },
                )
            }
        }
    }
}

@Composable
private fun ConfirmDialog(
    title: Int,
    body: Int,
    confirm: Int,
    onDismiss: () -> Unit,
    onConfirm: () -> Unit,
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(title)) },
        text = { Text(stringResource(body)) },
        confirmButton = { TextButton(onClick = onConfirm) { Text(stringResource(confirm)) } },
        dismissButton = { TextButton(onClick = onDismiss) { Text(stringResource(R.string.common_cancel)) } },
    )
}

/** 설정 맨 위의 강조한 프리미엄 타일. 구매 전과 사용 중 모두 누르면 프리미엄 시트를 연다. */
@Composable
private fun PremiumTile(premium: Boolean, onClick: () -> Unit, modifier: Modifier = Modifier) {
    val dark = MaterialTheme.colorScheme.surface.luminance() < 0.5f
    val accent = if (dark) Color(0xFFFFB68A) else Color(0xFFDB6420)
    val onAccent = if (dark) Color(0xFF522000) else Color.White
    val sub = Color(0xFFA3A9B4)
    val line = if (dark) Color(0xFF3A3F48) else Color.White.copy(alpha = 0.14f)
    val shape = RoundedCornerShape(Radii.card)
    Column(
        modifier
            .fillMaxWidth()
            .clip(shape)
            .background(if (dark) Color(0xFF1D2024) else Color(0xFF16181D))
            .then(if (dark) Modifier.border(1.dp, accent, shape) else Modifier)
            .clickable(onClick = onClick)
            .padding(16.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            Box(Modifier.size(40.dp).background(accent, CircleShape), contentAlignment = Alignment.Center) {
                Icon(painterResource(R.drawable.ic_crown_line), null, tint = onAccent, modifier = Modifier.size(22.dp))
            }
            Column(Modifier.weight(1f)) {
                Text(
                    stringResource(R.string.premium_title),
                    style = type(17, 22, FontWeight.SemiBold),
                    color = if (dark) Color(0xFFECEEF1) else Color.White,
                )
                Text(
                    stringResource(if (premium) R.string.premium_tile_thanks else R.string.premium_tile_desc),
                    style = type(12, 16, FontWeight.Normal),
                    color = sub,
                )
            }
            if (premium) {
                StatusChip(R.string.premium_settings_on, accent, onAccent)
            } else {
                Icon(painterResource(R.drawable.ic_chevron_right), null, tint = sub, modifier = Modifier.size(20.dp))
            }
        }
        Box(Modifier.padding(vertical = 14.dp).fillMaxWidth().height(1.dp).background(line))
        Row(Modifier.fillMaxWidth().height(IntrinsicSize.Min), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            listOf(
                R.string.premium_tile_count to R.string.premium_tile_count_desc,
                R.string.premium_tile_ads to R.string.premium_tile_ads_desc,
                R.string.premium_tile_block to R.string.premium_tile_block_desc,
            ).forEachIndexed { index, (title, desc) ->
                if (index > 0) Box(Modifier.width(1.dp).fillMaxHeight().background(line))
                Column(Modifier.weight(1f)) {
                    Text(
                        stringResource(title),
                        style = type(14, 20, FontWeight.SemiBold),
                        color = if (dark) Color(0xFFECEEF1) else Color.White,
                    )
                    Text(stringResource(desc), style = type(12, 16, FontWeight.Normal), color = sub)
                }
            }
        }
    }
}

/** 프리미엄에서만 켤 수 있는 줄의 스위치 자리. */
@Composable
private fun PremiumChip() {
    val dark = MaterialTheme.colorScheme.surface.luminance() < 0.5f
    val content = if (dark) Color(0xFFFFB68A) else Color.White
    val shape = RoundedCornerShape(Radii.chip)
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(4.dp),
        modifier = Modifier
            .height(24.dp)
            .then(if (dark) Modifier.border(1.dp, content, shape) else Modifier.background(Color(0xFF16181D), shape))
            .padding(horizontal = 8.dp),
    ) {
        Icon(painterResource(R.drawable.ic_crown_line), null, tint = content, modifier = Modifier.size(14.dp))
        Text(stringResource(R.string.premium_title), style = type(12, 16, FontWeight.SemiBold), color = content)
    }
}
