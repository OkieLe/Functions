package io.github.ole.funcexplorer.history

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Card
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.DeleteSweep

const val HISTORY_LIST_TAG = "history_list"
const val HISTORY_CLEAR_TAG = "history_clear"
const val HISTORY_EMPTY_TAG = "history_empty"
const val HISTORY_ROW_TAG = "history_row"

@Composable
fun HistoryScreen(
    state: HistoryUiState,
    onQueryChange: (String) -> Unit,
    onClear: () -> Unit,
) {
    Surface(
        modifier = Modifier.fillMaxSize().safeDrawingPadding(),
        color = androidx.compose.material3.MaterialTheme.colorScheme.background,
    ) {
        LazyColumn(
            modifier = Modifier.fillMaxSize().testTag(HISTORY_LIST_TAG),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
        item("filter") {
            OutlinedTextField(
                value = state.filter.query,
                onValueChange = onQueryChange,
                label = { Text("Filter package or function") },
                modifier = Modifier.fillMaxWidth(),
            )
            IconButton(
                onClick = onClear,
                modifier = Modifier
                    .testTag(HISTORY_CLEAR_TAG)
                    .semantics { contentDescription = "Clear invocation history" },
            ) {
                Icon(Icons.Default.DeleteSweep, contentDescription = null)
            }
        }
        if (state.visibleRecords.isEmpty()) {
            item("empty") { Text("No history yet", modifier = Modifier.testTag(HISTORY_EMPTY_TAG)) }
        } else {
            items(state.visibleRecords, key = HistoryRecordEntity::recordId) { record ->
                Card(Modifier.fillMaxWidth().testTag(HISTORY_ROW_TAG)) {
                    Text(
                        "${record.packageName}/${record.functionId} · ${record.status}",
                        modifier = Modifier.padding(16.dp),
                    )
                }
            }
        }
        }
    }
}
