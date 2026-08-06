package io.github.ole.funcexplorer.history

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import io.github.ole.agentsdk.api.DiagnosticRecord

@Composable
fun SdkDiagnosticHistoryScreen(
    viewModel: SdkDiagnosticHistoryViewModel,
    onPackageEntry: () -> Unit,
) {
    val state by viewModel.state.collectAsState()
    when (val current = state) {
        SdkDiagnosticHistoryState.Loading -> HistoryMessage("Loading SDK diagnostic history")
        SdkDiagnosticHistoryState.Empty -> HistoryMessage("No SDK diagnostic history yet", viewModel::refresh, onPackageEntry)
        SdkDiagnosticHistoryState.Unavailable -> HistoryMessage("SDK diagnostic history is unavailable", viewModel::refresh, onPackageEntry)
        SdkDiagnosticHistoryState.InvalidCursor -> HistoryMessage("The SDK history cursor is no longer valid", viewModel::refresh, onPackageEntry)
        is SdkDiagnosticHistoryState.Page -> LazyColumn(
            modifier = Modifier.fillMaxSize().padding(24.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            item { Text("SDK diagnostic history") }
            items(current.records, key = DiagnosticRecord::correlationId) { record ->
                Card(Modifier.fillMaxWidth()) {
                    Column(Modifier.padding(16.dp)) {
                        Text("${record.packageName}/${record.functionId}")
                        Text("${record.outcomeCategory} · ${record.diagnosticCode}")
                        Text("Diagnostic: ${record.diagnosticMessage}")
                        Text("Correlation: ${record.correlationId}")
                    }
                }
            }
            item {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Button(onClick = viewModel::refresh) { Text("Refresh") }
                    current.nextCursor?.let { Button(onClick = viewModel::nextPage) { Text("Next page") } }
                    Button(onClick = onPackageEntry) { Text("Package entry") }
                }
            }
        }
    }
}

@Composable
private fun HistoryMessage(
    message: String,
    onRefresh: (() -> Unit)? = null,
    onPackageEntry: (() -> Unit)? = null,
) {
    Column(
        modifier = Modifier.fillMaxSize().padding(24.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Text(message)
        onRefresh?.let { Button(onClick = it) { Text("Refresh") } }
        onPackageEntry?.let { Button(onClick = it) { Text("Package entry") } }
    }
}
