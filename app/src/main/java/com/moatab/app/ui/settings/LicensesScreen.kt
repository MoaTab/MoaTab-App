package com.moatab.app.ui.settings

import androidx.activity.compose.BackHandler
import androidx.compose.runtime.setValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.material3.TextButton
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.HorizontalDivider
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.systemBarsPadding
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import com.mikepenz.aboutlibraries.ui.compose.android.produceLibraries
import com.mikepenz.aboutlibraries.entity.Library
import com.moatab.app.R
import com.moatab.app.ui.theme.Spacing

/** 오픈소스 라이선스 목록(AboutLibraries). 앱바 없이 뒤로 가기 + 제목만 둔다. */
@Composable
fun LicensesScreen(onBack: () -> Unit, modifier: Modifier = Modifier) {
    BackHandler(onBack = onBack)
    Column(modifier = modifier.fillMaxSize().systemBarsPadding()) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.padding(top = Spacing.s2, start = Spacing.s1, end = Spacing.s4),
        ) {
            IconButton(onClick = onBack) {
                Icon(
                    Icons.AutoMirrored.Rounded.ArrowBack,
                    contentDescription = stringResource(R.string.licenses_back),
                )
            }
            Text(
                text = stringResource(R.string.settings_licenses),
                style = MaterialTheme.typography.titleLarge,
                color = MaterialTheme.colorScheme.onSurface,
            )
        }
        val libraries by produceLibraries(R.raw.aboutlibraries)
        // 라이브러리를 하나씩 늘어놓지 않고 만든 곳별로 묶는다. 이름과 라이선스 전문은 눌렀을 때 보여 준다.
        val groups = remember(libraries) { libraries?.libraries.orEmpty().groupBy(::publisherOf).toList()
            .sortedByDescending { it.second.size } }
        var opened by remember { mutableStateOf<String?>(null) }

        LazyColumn(modifier = Modifier.fillMaxSize()) {
            item {
                Text(
                    text = stringResource(R.string.licenses_easylist),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(horizontal = Spacing.s4, vertical = Spacing.s3),
                )
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
            }
            items(groups, key = { it.first }) { (publisher, libs) ->
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { opened = publisher }
                        .padding(horizontal = Spacing.s4, vertical = Spacing.s3),
                ) {
                    Text(
                        text = publisher,
                        style = MaterialTheme.typography.bodyLarge,
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                    Text(
                        text = stringResource(R.string.licenses_group_summary, libs.size, licenseNames(libs)),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
            }
        }

        val selected = groups.firstOrNull { it.first == opened }
        if (selected != null) {
            val (publisher, libs) = selected
            AlertDialog(
                onDismissRequest = { opened = null },
                confirmButton = {
                    TextButton(onClick = { opened = null }) { Text(stringResource(R.string.licenses_close)) }
                },
                title = { Text(publisher) },
                text = {
                    Column(
                        modifier = Modifier.verticalScroll(rememberScrollState()),
                        verticalArrangement = Arrangement.spacedBy(Spacing.s3),
                    ) {
                        Text(libs.map { it.name }.distinct().sorted().joinToString("\n"))
                        libs.flatMap { it.licenses }.distinctBy { it.name }.forEach { license ->
                            Text(license.name, style = MaterialTheme.typography.titleMedium)
                            Text(
                                text = license.licenseContent?.let(::readable) ?: license.url.orEmpty(),
                                style = MaterialTheme.typography.bodySmall,
                            )
                        }
                    }
                },
            )
        }
    }
}

private fun publisherOf(library: Library): String =
    library.organization?.name?.takeIf { it.isNotBlank() }
        ?: library.developers.firstNotNullOfOrNull { it.name?.takeIf(String::isNotBlank) }
        ?: library.name

private fun licenseNames(libs: List<Library>): String =
    libs.flatMap { it.licenses }.map { it.name }.distinct().joinToString(", ")

/** SPDX 원문에 섞인 자리표시(`<<var;…;original=X;match=…>>`)를 원래 글자 X 로 바꾸고 나머지 표시는 지운다. */
private fun readable(text: String): String =
    text.replace(SPDX_VAR, "$1").replace(SPDX_MARK, "")

private val SPDX_VAR = Regex("<<var;.*?original=(.*?);match=.*?>>", RegexOption.DOT_MATCHES_ALL)
private val SPDX_MARK = Regex("<<(beginOptional|endOptional)[^>]*>>")
