package com.asmr.player.ui.screens.search

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.asmr.player.domain.SearchFilters
import com.asmr.player.domain.SearchOrder
import com.asmr.player.domain.SourceId
import com.asmr.player.ui.theme.Coral
import com.asmr.player.ui.theme.InkLine
import com.asmr.player.ui.theme.InkRaised
import com.asmr.player.ui.theme.TextSecondary

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun SearchFilterSheet(
    filters: SearchFilters,
    sourceLabel: String,
    onApply: (SearchFilters) -> Unit,
    onDismiss: () -> Unit,
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var includeTags by remember(filters) { mutableStateOf(filters.includeTags.joinToString(", ")) }
    var excludeTags by remember(filters) { mutableStateOf(filters.excludeTags.joinToString(", ")) }
    var voiceActors by remember(filters) { mutableStateOf(filters.voiceActors.joinToString(", ")) }
    var circle by remember(filters) { mutableStateOf(filters.circle) }
    var minRating by remember(filters) { mutableStateOf(filters.minRating) }
    var subtitleOnly by remember(filters) { mutableStateOf(filters.subtitleOnly) }
    var order by remember(filters) { mutableStateOf(filters.order) }
    var descending by remember(filters) { mutableStateOf(filters.descending) }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = InkRaised,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
                .padding(bottom = 28.dp),
        ) {
            Text(
                text = "高级搜索",
                style = MaterialTheme.typography.headlineSmall,
                color = MaterialTheme.colorScheme.onBackground,
            )
            Spacer(Modifier.height(4.dp))
            Text(
                text = if (sourceLabel == SourceId.ASMR_ONE.label) {
                    "支持标签、声优、社团、评分、字幕和排序；多个值用逗号分隔"
                } else {
                    "高级筛选仅在 ASMR.one 生效；当前资源站仍按关键词搜索"
                },
                style = MaterialTheme.typography.bodySmall,
                color = TextSecondary,
            )
            Spacer(Modifier.height(14.dp))

            FilterField(
                value = includeTags,
                onValueChange = { includeTags = it },
                label = "包含标签",
                hint = "例：耳语, 舔耳",
            )
            FilterField(
                value = excludeTags,
                onValueChange = { excludeTags = it },
                label = "排除标签",
                hint = "例：男性向, 猎奇",
            )
            FilterField(
                value = voiceActors,
                onValueChange = { voiceActors = it },
                label = "声优",
                hint = "例：小石川うに",
            )
            FilterField(
                value = circle,
                onValueChange = { circle = it },
                label = "社团",
                hint = "例：Crescendo",
            )

            Text(
                text = "最低评分",
                style = MaterialTheme.typography.titleSmall,
                color = MaterialTheme.colorScheme.onBackground,
            )
            Spacer(Modifier.height(6.dp))
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                RatingChip("不限", minRating == null) { minRating = null }
                listOf(3.0f, 3.5f, 4.0f, 4.5f).forEach { value ->
                    RatingChip("${value}+", minRating == value) { minRating = value }
                }
            }
            Spacer(Modifier.height(14.dp))

            Row(verticalAlignment = androidx.compose.ui.Alignment.CenterVertically) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "仅显示有字幕",
                        style = MaterialTheme.typography.titleSmall,
                        color = MaterialTheme.colorScheme.onBackground,
                    )
                    Text(
                        text = "对应上游 subtitle 筛选",
                        style = MaterialTheme.typography.bodySmall,
                        color = TextSecondary,
                    )
                }
                Switch(checked = subtitleOnly, onCheckedChange = { subtitleOnly = it })
            }
            Spacer(Modifier.height(8.dp))

            Text(
                text = "排序",
                style = MaterialTheme.typography.titleSmall,
                color = MaterialTheme.colorScheme.onBackground,
            )
            Spacer(Modifier.height(6.dp))
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                SearchOrder.entries.forEach { item ->
                    FilterChip(
                        selected = order == item,
                        onClick = { order = item },
                        label = { Text(item.label) },
                    )
                }
            }
            Spacer(Modifier.height(8.dp))
            Row(verticalAlignment = androidx.compose.ui.Alignment.CenterVertically) {
                Text(
                    text = "降序（最新/最高在前）",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onBackground,
                    modifier = Modifier.weight(1f),
                )
                Switch(checked = descending, onCheckedChange = { descending = it })
            }
            Spacer(Modifier.height(18.dp))

            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                TextButton(
                    onClick = {
                        includeTags = ""
                        excludeTags = ""
                        voiceActors = ""
                        circle = ""
                        minRating = null
                        subtitleOnly = false
                        order = SearchOrder.RELEASE
                        descending = true
                    },
                    modifier = Modifier.weight(1f),
                ) {
                    Text("重置", color = TextSecondary)
                }
                Button(
                    onClick = {
                        onApply(
                            SearchFilters(
                                includeTags = splitValues(includeTags),
                                excludeTags = splitValues(excludeTags),
                                voiceActors = splitValues(voiceActors),
                                circle = circle.trim(),
                                minRating = minRating,
                                subtitleOnly = subtitleOnly,
                                order = order,
                                descending = descending,
                            ),
                        )
                    },
                    modifier = Modifier.weight(1.5f),
                    colors = ButtonDefaults.buttonColors(containerColor = Coral),
                ) {
                    Text("应用筛选")
                }
            }
        }
    }
}

@Composable
private fun FilterField(
    value: String,
    onValueChange: (String) -> Unit,
    label: String,
    hint: String,
) {
    OutlinedTextField(
        value = value,
        onValueChange = onValueChange,
        modifier = Modifier
            .fillMaxWidth()
            .padding(bottom = 10.dp),
        label = { Text(label) },
        placeholder = { Text(hint, color = TextSecondary) },
        singleLine = true,
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Text),
        colors = androidx.compose.material3.OutlinedTextFieldDefaults.colors(
            focusedBorderColor = Coral,
            unfocusedBorderColor = InkLine,
        ),
    )
}

@Composable
private fun RatingChip(label: String, selected: Boolean, onClick: () -> Unit) {
    FilterChip(
        selected = selected,
        onClick = onClick,
        label = { Text(label) },
    )
}

private fun splitValues(value: String): List<String> =
    value.split(',', '，', '、', '\n')
        .map { it.trim() }
        .filter { it.isNotEmpty() }
        .distinct()
