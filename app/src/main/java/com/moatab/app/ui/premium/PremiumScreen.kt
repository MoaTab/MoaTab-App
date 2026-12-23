package com.moatab.app.ui.premium

import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.activity.compose.LocalActivity
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.systemBarsPadding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.moatab.app.R
import com.moatab.app.billing.FREE_TASK_LIMIT
import com.moatab.app.ui.theme.Spacing

/** 프리미엄 안내와 구매. 무료 작업 수를 넘기려 할 때와 설정에서 연다. */
@Composable
fun PremiumScreen(onBack: () -> Unit, modifier: Modifier = Modifier, viewModel: PremiumViewModel = hiltViewModel()) {
    BackHandler(onBack = onBack)
    val premium by viewModel.premium.collectAsStateWithLifecycle()
    val price by viewModel.price.collectAsStateWithLifecycle()
    val test by viewModel.testSwitch.collectAsStateWithLifecycle()
    val activity = LocalActivity.current
    val context = LocalContext.current
    val colors = MaterialTheme.colorScheme
    LaunchedEffect(Unit) { viewModel.refresh() }

    Column(modifier = modifier.fillMaxSize().systemBarsPadding()) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.padding(top = Spacing.s2, start = Spacing.s1, end = Spacing.s4),
        ) {
            IconButton(onClick = onBack) {
                Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = stringResource(R.string.licenses_back))
            }
            Text(stringResource(R.string.premium_title), style = MaterialTheme.typography.titleLarge, color = colors.onSurface)
        }
        Column(
            modifier = Modifier.weight(1f).fillMaxWidth().padding(horizontal = 20.dp, vertical = 24.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            Text(
                text = if (premium) {
                    stringResource(R.string.premium_owned)
                } else {
                    stringResource(R.string.premium_free_limit, FREE_TASK_LIMIT)
                },
                style = MaterialTheme.typography.headlineSmall,
                color = colors.onSurface,
            )
            Benefit(R.string.premium_benefit_tasks)
            Benefit(R.string.premium_benefit_ads)
            Spacer(Modifier.weight(1f))
            if (viewModel.debuggable) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        stringResource(R.string.premium_test),
                        style = MaterialTheme.typography.bodyMedium,
                        color = colors.onSurfaceVariant,
                        modifier = Modifier.weight(1f),
                    )
                    Switch(checked = test, onCheckedChange = viewModel::setTest)
                }
            }
            if (!premium) {
                Button(
                    onClick = { activity?.let { viewModel.buy(it) } },
                    enabled = price != null,
                    modifier = Modifier.fillMaxWidth().height(52.dp),
                ) {
                    Text(price?.let { stringResource(R.string.premium_buy, it) } ?: stringResource(R.string.premium_unavailable))
                }
                TextButton(
                    onClick = {
                        viewModel.refresh()
                        Toast.makeText(context, R.string.premium_restoring, Toast.LENGTH_SHORT).show()
                    },
                    modifier = Modifier.fillMaxWidth(),
                ) { Text(stringResource(R.string.premium_restore)) }
            }
        }
    }
}

@Composable
private fun Benefit(text: Int) {
    Row(horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = Alignment.CenterVertically) {
        Icon(Icons.Rounded.Check, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
        Text(stringResource(text), style = MaterialTheme.typography.bodyLarge, color = MaterialTheme.colorScheme.onSurface)
    }
}
