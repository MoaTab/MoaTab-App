package com.moatab.app.ui.settings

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
    modifier: Modifier = Modifier,
    viewModel: SettingsViewModel = hiltViewModel(),
) {
    val scale by viewModel.quickBarScale.collectAsStateWithLifecycle()
    val transparency by viewModel.quickBarTransparency.collectAsStateWithLifecycle()
    val theme by viewModel.themeMode.collectAsStateWithLifecycle()
    val bootStart by viewModel.bootStart.collectAsStateWithLifecycle()
    val keepMedia by viewModel.keepMedia.collectAsStateWithLifecycle()
    val desktop by viewModel.desktopMode.collectAsStateWithLifecycle()
    val permissions by viewModel.permissions.collectAsStateWithLifecycle()
    val requestPermission = rememberPermissionRequester()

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
        onDesktopMode = viewModel::setDesktopMode,
        permissions = permissions,
        onRequestPermission = requestPermission,
        onResetOverlay = viewModel::resetOverlayDefaults,
        onOpenLicenses = onOpenLicenses,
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
    permissions: PermissionState,
    onRequestPermission: (AppPermission) -> Unit,
    onResetOverlay: () -> Unit,
    onOpenLicenses: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = MaterialTheme.colorScheme
    val context = LocalContext.current
    var confirmOverlayReset by remember { mutableStateOf(false) }
    var confirmClearWeb by remember { mutableStateOf(false) }
    val soon = stringResource(R.string.settings_placeholder)
    val toastSoon = { Toast.makeText(context, soon, Toast.LENGTH_SHORT).show() }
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

        SectionTitle(R.string.settings_section_overlay)
        SettingsGroup {
            SliderRow(R.string.settings_bar_size_title, scale, 0.7f..1.3f, onScaleChange, first = true)
            SliderRow(R.string.settings_bar_transparency_title, transparency, 0f..0.6f, onTransparencyChange)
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
            SettingsRow(R.string.settings_media_title, R.string.settings_media_desc, first = true) {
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
                onClick = { SplitScreenService.openAccessibilitySettings(context) },
            ) { Chevron() }
        }

        SectionTitle(R.string.settings_section_data)
        SettingsGroup {
            SettingsRow(
                R.string.settings_backup_title,
                R.string.settings_backup_desc,
                first = true,
                onClick = toastSoon,
            ) { Chevron() }
            SettingsRow(
                R.string.settings_wipe_title,
                R.string.settings_wipe_desc,
                titleColor = colors.error,
                titleWeight = FontWeight.SemiBold,
                onClick = toastSoon,
            ) {}
        }

        SectionTitle(R.string.settings_section_about)
        SettingsGroup {
            SettingsRow(R.string.settings_theme_title, null, first = true) {
                ThemeDropdown(theme, onThemeChange)
            }
            SettingsRow(R.string.settings_version_title, null) {
                Text(text = versionName, style = type(13, 18, FontWeight.Normal), color = colors.onSurfaceVariant)
            }
            SettingsRow(R.string.settings_licenses, null, onClick = onOpenLicenses) { Chevron() }
        }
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

/** 묶음 카드: 좌우 12, 반경 8, 1dp 선, 안쪽 줄 사이에 1dp 구분선. */
@Composable
private fun SettingsGroup(content: @Composable () -> Unit) {
    Column(
        modifier = Modifier
            .padding(horizontal = 12.dp)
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

/** 제목과 지금 값(%), 그 아래 10% 단위 막대. 움직이는 대로 저장해 떠 있는 퀵 바에 바로 보인다. */
@Composable
private fun SliderRow(
    title: Int,
    value: Float,
    range: ClosedFloatingPointRange<Float>,
    onChange: (Float) -> Unit,
    first: Boolean = false,
) {
    val colors = MaterialTheme.colorScheme
    if (!first) Box(Modifier.fillMaxWidth().height(1.dp).background(colors.outlineVariant))
    Column(modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
                text = stringResource(title),
                style = type(15, 22, FontWeight.SemiBold),
                color = colors.onSurface,
                modifier = Modifier.weight(1f),
            )
            Text(
                text = "${(value * 100).roundToInt()}%",
                style = type(13, 18, FontWeight.Normal),
                color = colors.onSurfaceVariant,
            )
        }
        Slider(
            value = value,
            onValueChange = {
                // 0.1 단위로 맞춰, 값이 바뀔 때만 저장한다.
                val next = (it * 10).roundToInt() / 10f
                if (next != value) onChange(next)
            },
            valueRange = range,
        )
    }
}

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
            .clickable { onChange(!checked) }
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
    val container = if (granted) status.successContainer else status.warningContainer
    val content = if (granted) status.onSuccessContainer else status.onWarningContainer
    Box(
        contentAlignment = Alignment.Center,
        modifier = Modifier
            .height(24.dp)
            .clip(RoundedCornerShape(Radii.chip))
            .background(container)
            .padding(horizontal = 10.dp),
    ) {
        Text(
            text = stringResource(if (granted) R.string.permission_granted else R.string.settings_perm_needed),
            style = type(12, 16, FontWeight.SemiBold),
            color = content,
        )
    }
}

@Composable
private fun ThemeDropdown(theme: ThemeMode, onChange: (ThemeMode) -> Unit) {
    val colors = MaterialTheme.colorScheme
    var open by remember { mutableStateOf(false) }
    fun label(mode: ThemeMode) = when (mode) {
        ThemeMode.SYSTEM -> R.string.settings_theme_system
        ThemeMode.LIGHT -> R.string.settings_theme_light
        ThemeMode.DARK -> R.string.settings_theme_dark
    }
    Box {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.clip(RoundedCornerShape(8.dp)).clickable { open = true },
        ) {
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
        AppDropdownMenu(expanded = open, onDismiss = { open = false }) {
            ThemeMode.entries.forEach { mode ->
                MenuRow(
                    label = stringResource(label(mode)),
                    onClick = {
                        open = false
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
