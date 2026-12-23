package com.moatab.app.ui.premium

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
import com.moatab.app.ui.theme.MoaTabTheme
import com.moatab.app.ui.theme.Radii

/**
 * 프리미엄 안내와 구매 시트. 보던 화면 위에 뜬다.
 * [fromLimit] 이면 무료 작업 수를 다 써서 연 것이고, 그때 프리미엄이 되면 [onCreateTask] 로 이어진다.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PremiumSheet(
    fromLimit: Boolean,
    onDismiss: () -> Unit,
    onCreateTask: () -> Unit,
    fromBlock: Boolean = false,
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

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        containerColor = colors.background,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
    ) {
        Column(Modifier.fillMaxWidth().navigationBarsPadding().padding(start = 20.dp, end = 20.dp, bottom = 12.dp)) {
            // 화면보다 길면 내용만 스크롤하고 아래 버튼은 그대로 둔다.
            Column(Modifier.weight(1f, fill = false).verticalScroll(rememberScrollState())) {
                if (premium) Owned() else Offer(fromLimit, fromBlock)
            }
            if (premium) {
                MainButton(
                    text = stringResource(if (fromLimit) R.string.premium_create else R.string.split_guide_close),
                    onClick = if (fromLimit) onCreateTask else onDismiss,
                )
            } else {
                val label = when {
                    pending -> stringResource(R.string.premium_pending)
                    price != null -> stringResource(R.string.premium_buy, price!!)
                    loading -> stringResource(R.string.premium_loading)
                    else -> stringResource(R.string.premium_unavailable)
                }
                MainButton(label, enabled = !pending && price != null) { activity?.let { viewModel.buy(it) } }
                if (price == null && !loading && !pending) {
                    Text(
                        stringResource(R.string.premium_price_failed),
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

@Composable
private fun Title(title: String, body: String) {
    val colors = MaterialTheme.colorScheme
    Text(title, style = MaterialTheme.typography.titleLarge, color = colors.onSurface)
    Text(
        body,
        style = MaterialTheme.typography.bodyMedium,
        color = colors.onSurfaceVariant,
        modifier = Modifier.padding(top = 14.dp),
    )
}

@Composable
private fun Offer(fromLimit: Boolean, fromBlock: Boolean) {
    val colors = MaterialTheme.colorScheme
    Title(
        title = when {
            fromLimit -> stringResource(R.string.premium_limit_title, FREE_TASK_LIMIT)
            fromBlock -> stringResource(R.string.premium_block_title)
            else -> stringResource(R.string.premium_title)
        },
        body = stringResource(
            when {
                fromLimit -> R.string.premium_limit_body
                fromBlock -> R.string.premium_block_body
                else -> R.string.premium_body
            },
        ),
    )
    val dark = colors.surface.luminance() < 0.5f
    val line = if (dark) Color(0xFF2C3037) else Color(0xFFE3E5EA)
    val shape = RoundedCornerShape(Radii.card)
    Column(
        Modifier
            .padding(top = 20.dp)
            .fillMaxWidth()
            .clip(shape)
            .background(if (dark) Color(0xFF141619) else Color.White)
            .border(1.dp, line, shape),
    ) {
        CompareRow(null, stringResource(R.string.premium_free), stringResource(R.string.premium_title), line, header = true)
        Box(Modifier.fillMaxWidth().height(1.dp).background(line))
        CompareRow(
            stringResource(R.string.premium_row_tasks),
            stringResource(R.string.premium_free_tasks, FREE_TASK_LIMIT),
            stringResource(R.string.premium_unlimited),
            line,
        )
        Box(Modifier.fillMaxWidth().height(1.dp).background(line))
        CompareRow(
            stringResource(R.string.premium_row_quick),
            stringResource(R.string.premium_free_tasks, QUICK_MAX),
            stringResource(R.string.premium_unlimited),
            line,
        )
        Box(Modifier.fillMaxWidth().height(1.dp).background(line))
        CompareRow(
            stringResource(R.string.premium_row_webviews),
            stringResource(R.string.premium_free_tasks, MAX_WEBVIEWS),
            stringResource(R.string.premium_unlimited),
            line,
        )
        Box(Modifier.fillMaxWidth().height(1.dp).background(line))
        CompareRow(
            stringResource(R.string.premium_row_ads),
            stringResource(R.string.premium_ads_yes),
            stringResource(R.string.premium_ads_no),
            line,
        )
        Box(Modifier.fillMaxWidth().height(1.dp).background(line))
        CompareRow(
            stringResource(R.string.premium_row_block),
            stringResource(R.string.premium_block_no),
            stringResource(R.string.premium_block_yes),
            line,
        )
    }
    Text(
        stringResource(R.string.premium_web_ads),
        fontSize = 12.sp,
        color = colors.onSurfaceVariant,
        modifier = Modifier.padding(top = 8.dp, bottom = 20.dp),
    )
}

/** 비교표 한 줄. 프리미엄 칸만 바탕을 깔고 굵게 쓴다. */
@Composable
private fun CompareRow(label: String?, free: String, paid: String, line: Color, header: Boolean = false) {
    val colors = MaterialTheme.colorScheme
    val dark = colors.surface.luminance() < 0.5f
    val size = if (header) 13.sp else 14.sp
    Row(Modifier.fillMaxWidth().height(44.dp), verticalAlignment = Alignment.CenterVertically) {
        Text(label.orEmpty(), fontSize = size, color = colors.onSurfaceVariant, modifier = Modifier.weight(1f).padding(start = 14.dp))
        Text(
            free,
            fontSize = size,
            fontWeight = if (header) FontWeight.SemiBold else FontWeight.Normal,
            color = colors.onSurfaceVariant,
            textAlign = TextAlign.Center,
            modifier = Modifier.width(72.dp),
        )
        Box(Modifier.width(1.dp).fillMaxHeight().background(line))
        Box(
            Modifier.width(96.dp).fillMaxHeight().background(if (dark) Color(0xFF1D2024) else Color(0xFFF4F5F7)),
            contentAlignment = Alignment.Center,
        ) {
            Text(paid, fontSize = size, fontWeight = FontWeight.SemiBold, color = colors.onSurface)
        }
    }
}

@Composable
private fun Owned() {
    val status = MoaTabTheme.statusColors
    Box(
        Modifier.size(48.dp).background(status.successContainer, CircleShape),
        contentAlignment = Alignment.Center,
    ) {
        Icon(Icons.Rounded.Check, contentDescription = null, tint = status.onSuccessContainer)
    }
    Column(Modifier.padding(top = 16.dp, bottom = 24.dp), verticalArrangement = Arrangement.Top) {
        Title(stringResource(R.string.premium_owned), stringResource(R.string.premium_owned_body))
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
        modifier = Modifier.fillMaxWidth().height(56.dp),
    ) {
        Text(text, fontSize = 16.sp, fontWeight = FontWeight.SemiBold)
    }
}
