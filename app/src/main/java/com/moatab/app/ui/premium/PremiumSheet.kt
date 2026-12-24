package com.moatab.app.ui.premium

import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.foundation.layout.Spacer
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.draw.drawWithContent
import android.widget.Toast
import androidx.activity.compose.LocalActivity
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.moatab.app.R
import com.moatab.app.billing.FREE_TASK_LIMIT
import com.moatab.app.ui.home.QUICK_MAX
import com.moatab.app.ui.taskcreate.MAX_WEBVIEWS
import com.moatab.app.ui.theme.Radii

/** 시트를 연 까닭. 제목과 설명, 산 뒤의 버튼이 달라진다. */
enum class PremiumReason(val title: Int, val body: Int) {
    TILE(R.string.premium_title, R.string.premium_body),
    TASK_LIMIT(R.string.premium_limit_title, R.string.premium_limit_body),
    QUICK_LIMIT(R.string.premium_quick_limit_title, R.string.premium_quick_limit_body),
    WEBVIEW_LIMIT(R.string.premium_webview_limit_title, R.string.premium_webview_limit_body),
    AD_BLOCK(R.string.premium_block_title, R.string.premium_block_body),
}

/** 어느 화면에서든 프리미엄 시트를 연다. */
val LocalShowPremium = staticCompositionLocalOf<(PremiumReason) -> Unit> { {} }

/**
 * 프리미엄 안내와 구매 시트. 보던 화면 위에 뜬다.
 * [PremiumReason.TASK_LIMIT] 이면 무료 작업 수를 다 써서 연 것이고, 그때 프리미엄이 되면 [onCreateTask] 로 이어진다.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PremiumSheet(
    reason: PremiumReason,
    onDismiss: () -> Unit,
    onCreateTask: () -> Unit,
    viewModel: PremiumViewModel = hiltViewModel(),
) {
    val premium by viewModel.premium.collectAsStateWithLifecycle()
    val price by viewModel.price.collectAsStateWithLifecycle()
    val loading by viewModel.loading.collectAsStateWithLifecycle()
    val pending by viewModel.pending.collectAsStateWithLifecycle()
    val test by viewModel.testSwitch.collectAsStateWithLifecycle()
    val activity = LocalActivity.current
    val context = LocalContext.current
    val colors = MaterialTheme.colorScheme
    LaunchedEffect(Unit) { viewModel.refresh() }

    val look = premiumLook()
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        containerColor = look.body,
        // 손잡이는 머리 부분 안에 그린다.
        dragHandle = null,
        shape = RoundedCornerShape(topStart = 12.dp, topEnd = 12.dp),
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
    ) {
        Column(Modifier.fillMaxWidth().navigationBarsPadding().padding(bottom = 12.dp)) {
            // 화면보다 길면 내용만 스크롤하고 아래 버튼은 그대로 둔다.
            Column(Modifier.weight(1f, fill = false).verticalScroll(rememberScrollState())) {
                if (premium) Owned(look) else Offer(look, reason)
            }
            Column(Modifier.padding(horizontal = 20.dp)) {
            if (premium) {
                MainButton(
                    text = stringResource(
                        when (reason) {
                            PremiumReason.TASK_LIMIT -> R.string.premium_create
                            PremiumReason.QUICK_LIMIT, PremiumReason.WEBVIEW_LIMIT -> R.string.premium_continue
                            else -> R.string.split_guide_close
                        },
                    ),
                    onClick = if (reason == PremiumReason.TASK_LIMIT) onCreateTask else onDismiss,
                )
            } else {
                val label = when {
                    pending -> stringResource(R.string.premium_pending)
                    price != null -> stringResource(R.string.premium_buy, price!!)
                    loading -> stringResource(R.string.premium_loading)
                    else -> stringResource(R.string.premium_unavailable)
                }
                MainButton(label, enabled = !pending && price != null) { activity?.let { viewModel.buy(it) } }
                if (pending || (price == null && !loading)) {
                    Text(
                        stringResource(if (pending) R.string.premium_pending_note else R.string.premium_price_failed),
                        fontSize = 12.sp,
                        color = colors.onSurfaceVariant,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.fillMaxWidth().padding(top = 8.dp),
                    )
                }
                TextButton(
                    onClick = {
                        viewModel.restore {
                            Toast.makeText(context, R.string.premium_nothing_to_restore, Toast.LENGTH_SHORT).show()
                        }
                    },
                    modifier = Modifier.padding(top = 4.dp).fillMaxWidth().height(44.dp),
                ) {
                    Text(
                        stringResource(R.string.premium_restore),
                        fontSize = 14.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = colors.onSurfaceVariant,
                    )
                }
            }
            if (viewModel.debuggable) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        stringResource(R.string.premium_test),
                        fontSize = 12.sp,
                        color = colors.onSurfaceVariant,
                        modifier = Modifier.weight(1f),
                    )
                    Switch(checked = test, onCheckedChange = viewModel::setTest)
                }
            }
            }
        }
    }
}

/** 시트의 색. 머리 부분은 설정의 프리미엄 타일처럼 라이트와 다크 모두 어둡다. */
private class PremiumLook(dark: Boolean) {
    val accent = if (dark) Color(0xFFFFB68A) else Color(0xFFDB6420)
    val onAccent = if (dark) Color(0xFF522000) else Color.White
    val head = if (dark) Color(0xFF1D2024) else Color(0xFF16181D)
    val headLine = if (dark) Color(0xFF2C3037) else Color(0xFF16181D)
    val topLine = if (dark) accent else head
    val body = if (dark) Color(0xFF141619) else Color(0xFFFCFCFD)
    val card = if (dark) Color(0xFF141619) else Color.White
    val line = if (dark) Color(0xFF2C3037) else Color(0xFFE3E5EA)
    val paidColumn = if (dark) Color(0xFF1D2024) else Color(0xFFF4F5F7)
    val paidText = if (dark) Color(0xFFFFB68A) else Color(0xFFB8501A)
}

@Composable
private fun premiumLook() = PremiumLook(MaterialTheme.colorScheme.surface.luminance() < 0.5f)

/** 손잡이, 왕관, 제목, 설명이 들어가는 머리 부분. */
@Composable
private fun Head(look: PremiumLook, title: String, body: String, owned: Boolean = false) {
    Column(
        Modifier
            .fillMaxWidth()
            .background(look.head)
            .drawWithContent {
                drawContent()
                val stroke = 1.dp.toPx()
                val radius = 12.dp.toPx()
                // 둥근 위 모서리를 따라가는 선만 남긴다.
                clipRect(bottom = radius) {
                    drawRoundRect(
                        look.topLine,
                        topLeft = Offset(stroke / 2, stroke / 2),
                        size = Size(size.width - stroke, size.height),
                        cornerRadius = CornerRadius(radius),
                        style = Stroke(stroke),
                    )
                }
                drawRect(look.headLine, Offset(0f, size.height - stroke), Size(size.width, stroke))
            }
            .padding(start = 20.dp, end = 20.dp, top = 8.dp, bottom = 20.dp),
    ) {
        Box(
            Modifier
                .align(Alignment.CenterHorizontally)
                .size(width = 36.dp, height = 4.dp)
                .background(Color(0xFF4A505B), CircleShape),
        )
        Row(Modifier.fillMaxWidth().padding(top = 16.dp), verticalAlignment = Alignment.CenterVertically) {
            Box(Modifier.size(48.dp).background(look.accent, CircleShape), contentAlignment = Alignment.Center) {
                Icon(painterResource(R.drawable.ic_crown_line), null, tint = look.onAccent, modifier = Modifier.size(26.dp))
            }
            Spacer(Modifier.weight(1f))
            if (owned) {
                Box(
                    Modifier.height(24.dp).background(look.accent, RoundedCornerShape(Radii.chip)).padding(horizontal = 10.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        stringResource(R.string.premium_settings_on),
                        fontSize = 12.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = look.onAccent,
                    )
                }
            }
        }
        Text(
            title,
            fontSize = 22.sp,
            lineHeight = 28.sp,
            fontWeight = FontWeight.SemiBold,
            color = Color.White,
            modifier = Modifier.padding(top = 14.dp),
        )
        Text(body, fontSize = 14.sp, lineHeight = 20.sp, color = Color(0xFFA3A9B4), modifier = Modifier.padding(top = 6.dp))
    }
}

@Composable
private fun Offer(look: PremiumLook, reason: PremiumReason) {
    val colors = MaterialTheme.colorScheme
    Head(
        look,
        title = when (reason) {
            PremiumReason.TASK_LIMIT -> stringResource(reason.title, FREE_TASK_LIMIT)
            PremiumReason.QUICK_LIMIT -> stringResource(reason.title, QUICK_MAX)
            PremiumReason.WEBVIEW_LIMIT -> stringResource(reason.title, MAX_WEBVIEWS)
            else -> stringResource(reason.title)
        },
        body = stringResource(reason.body),
    )
    val rows = listOf(
        Triple(R.string.premium_row_tasks, stringResource(R.string.premium_free_tasks, FREE_TASK_LIMIT), R.string.premium_unlimited),
        Triple(R.string.premium_row_quick, stringResource(R.string.premium_free_tasks, QUICK_MAX), R.string.premium_unlimited),
        Triple(R.string.premium_row_webviews, stringResource(R.string.premium_free_tasks, MAX_WEBVIEWS), R.string.premium_unlimited),
        Triple(R.string.premium_row_ads, stringResource(R.string.premium_ads_yes), R.string.premium_ads_no),
        Triple(R.string.premium_row_block, stringResource(R.string.premium_block_no), R.string.premium_block_yes),
    )
    val shape = RoundedCornerShape(Radii.card)
    Column(
        Modifier
            .padding(start = 20.dp, end = 20.dp, top = 20.dp)
            .fillMaxWidth()
            .clip(shape)
            .background(look.card)
            .border(1.dp, look.line, shape),
    ) {
        CompareRow(look, null, stringResource(R.string.premium_free), stringResource(R.string.premium_title), header = true)
        rows.forEach { (label, free, paid) ->
            Box(Modifier.fillMaxWidth().height(1.dp).background(look.line))
            CompareRow(look, stringResource(label), free, stringResource(paid))
        }
    }
    Text(
        stringResource(R.string.premium_web_ads),
        fontSize = 12.sp,
        color = colors.onSurfaceVariant,
        modifier = Modifier.padding(start = 20.dp, end = 20.dp, top = 8.dp, bottom = 16.dp),
    )
}

/** 비교표 한 줄. 프리미엄 칸은 바탕을 깔고 주황으로 쓰며, 맨 윗줄에는 왕관을 붙인다. */
@Composable
private fun CompareRow(look: PremiumLook, label: String?, free: String, paid: String, header: Boolean = false) {
    val colors = MaterialTheme.colorScheme
    val size = if (header) 13.sp else 14.sp
    Row(Modifier.fillMaxWidth().height(40.dp), verticalAlignment = Alignment.CenterVertically) {
        Text(label.orEmpty(), fontSize = size, color = colors.onSurface, modifier = Modifier.weight(1f).padding(start = 14.dp))
        Text(
            free,
            fontSize = size,
            fontWeight = if (header) FontWeight.SemiBold else FontWeight.Normal,
            color = colors.onSurfaceVariant,
            textAlign = TextAlign.Center,
            modifier = Modifier.width(64.dp),
        )
        Box(Modifier.width(1.dp).fillMaxHeight().background(look.line))
        Row(
            Modifier.width(104.dp).fillMaxHeight().background(if (header) look.head else look.paidColumn),
            horizontalArrangement = Arrangement.spacedBy(4.dp, Alignment.CenterHorizontally),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            if (header) {
                Icon(painterResource(R.drawable.ic_crown_line), null, tint = Color(0xFFFFB68A), modifier = Modifier.size(15.dp))
            }
            Text(paid, fontSize = size, fontWeight = FontWeight.SemiBold, color = if (header) Color.White else look.paidText)
        }
    }
}

@Composable
private fun Owned(look: PremiumLook) {
    Head(look, stringResource(R.string.premium_owned), stringResource(R.string.premium_owned_body), owned = true)
    Column(Modifier.padding(start = 20.dp, end = 20.dp, top = 12.dp, bottom = 16.dp)) {
        listOf(R.string.premium_benefit_count, R.string.premium_benefit_ads, R.string.premium_benefit_block)
            .forEachIndexed { index, benefit ->
                if (index > 0) Box(Modifier.fillMaxWidth().height(1.dp).background(look.line))
                Row(
                    Modifier.fillMaxWidth().height(44.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    Icon(Icons.Rounded.Check, null, tint = look.paidText, modifier = Modifier.size(20.dp))
                    Text(
                        stringResource(benefit),
                        fontSize = 15.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                }
            }
    }
}

@Composable
private fun MainButton(text: String, enabled: Boolean = true, onClick: () -> Unit) {
    val colors = MaterialTheme.colorScheme
    val dark = colors.surface.luminance() < 0.5f
    Button(
        onClick = onClick,
        enabled = enabled,
        shape = RoundedCornerShape(Radii.card),
        colors = ButtonDefaults.buttonColors(
            disabledContainerColor = if (dark) Color(0xFF1D2024) else Color(0xFFE6E8EC),
            disabledContentColor = if (dark) Color(0xFFA3A9B4) else Color(0xFF5B616E),
        ),
        modifier = Modifier.fillMaxWidth().height(52.dp),
    ) {
        Text(text, fontSize = 16.sp, fontWeight = FontWeight.SemiBold)
    }
}
