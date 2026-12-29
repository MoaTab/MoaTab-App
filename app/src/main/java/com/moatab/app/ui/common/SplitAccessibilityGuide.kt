package com.moatab.app.ui.common

import android.content.Intent
import android.net.Uri
import android.os.Build
import android.provider.Settings
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.LifecycleResumeEffect
import com.moatab.app.R
import com.moatab.app.split.SplitScreenService

/** 접근성에서 화면 분할 서비스를 켜는 방법을 순서대로 알려 주고, 설정 화면으로 보낸다. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SplitAccessibilityGuide(onDismiss: () -> Unit) {
    val context = LocalContext.current
    val colors = MaterialTheme.colorScheme
    // 설정에서 돌아오면 켜졌는지 다시 본다.
    var enabled by remember { mutableStateOf(SplitScreenService.isEnabled) }
    LifecycleResumeEffect(Unit) {
        enabled = SplitScreenService.isEnabled
        onPauseOrDispose {}
    }
    val isSamsung = Build.MANUFACTURER.equals("samsung", ignoreCase = true)

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        containerColor = colors.background,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .navigationBarsPadding()
                .padding(start = 20.dp, end = 20.dp, bottom = 12.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            Text(
                text = stringResource(if (enabled) R.string.split_guide_done_title else R.string.split_guide_title),
                style = MaterialTheme.typography.titleLarge,
                color = colors.onSurface,
            )
            Text(
                text = stringResource(R.string.split_guide_body),
                style = MaterialTheme.typography.bodyMedium,
                color = colors.onSurfaceVariant,
            )
            if (!enabled) {
                Step(1, stringResource(R.string.split_guide_step_open))
                Step(
                    2,
                    stringResource(
                        if (isSamsung) R.string.split_guide_step_list_samsung else R.string.split_guide_step_list,
                    ),
                )
                Step(3, stringResource(R.string.split_guide_step_service))
                Step(4, stringResource(R.string.split_guide_step_allow))
                // Android 13 부터 스토어 밖에서 설치한 앱은 접근성 스위치가 막혀 있을 수 있다.
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                    Column {
                        Text(
                            text = stringResource(R.string.split_guide_restricted),
                            style = MaterialTheme.typography.bodySmall,
                            color = colors.onSurfaceVariant,
                        )
                        TextButton(
                            onClick = {
                                context.startActivity(
                                    Intent(
                                        Settings.ACTION_APPLICATION_DETAILS_SETTINGS,
                                        Uri.fromParts("package", context.packageName, null),
                                    ),
                                )
                            },
                        ) { Text(stringResource(R.string.split_guide_app_info)) }
                    }
                }
            }
            Button(
                onClick = { if (enabled) onDismiss() else SplitScreenService.openAccessibilitySettings(context) },
                modifier = Modifier.fillMaxWidth(),
            ) {
                Text(stringResource(if (enabled) R.string.split_guide_close else R.string.settings_split_open))
            }
        }
    }
}

@Composable
private fun Step(number: Int, text: String) {
    val colors = MaterialTheme.colorScheme
    Row(horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = Alignment.CenterVertically) {
        Box(
            modifier = Modifier.size(28.dp).background(colors.surfaceVariant, CircleShape),
            contentAlignment = Alignment.Center,
        ) {
            Text(text = number.toString(), fontWeight = FontWeight.SemiBold, color = colors.onSurface)
        }
        Text(text = text, style = MaterialTheme.typography.bodyLarge, color = colors.onSurface)
    }
}
