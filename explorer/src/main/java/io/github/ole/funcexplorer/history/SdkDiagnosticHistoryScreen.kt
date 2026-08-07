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
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import io.github.ole.agentsdk.api.diagnostics.DiagnosticRecord

@Composable
@OptIn(ExperimentalMaterial3Api::class)
fun SdkDiagnosticHistoryScreen(
    viewModel: SdkDiagnosticHistoryViewModel,
    onNavigateUp: () -> Unit,
) {
    val state by viewModel.state.collectAsState()
    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("SDK diagnostic history") },
                navigationIcon = {
                    IconButton(onClick = onNavigateUp) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Navigate up")
                    }
                }
            )
        },
    ) { contentPadding ->
        when (val current = state) {
            SdkDiagnosticHistoryState.Loading -> HistoryMessage("Loading SDK diagnostic history", contentPadding = contentPadding)
            SdkDiagnosticHistoryState.Empty -> HistoryMessage("No SDK diagnostic history yet", viewModel::refresh, contentPadding)
            SdkDiagnosticHistoryState.Unavailable -> HistoryMessage("SDK diagnostic history is unavailable", viewModel::refresh, contentPadding)
            SdkDiagnosticHistoryState.InvalidCursor -> HistoryMessage("The SDK history cursor is no longer valid", viewModel::refresh, contentPadding)
            is SdkDiagnosticHistoryState.Page -> LazyColumn(
                modifier = Modifier.fillMaxSize().padding(contentPadding).padding(24.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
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
                    }
                }
            }
        }
    }
}

@Composable
private fun HistoryMessage(
    message: String,
    onRefresh: (() -> Unit)? = null,
    contentPadding: androidx.compose.foundation.layout.PaddingValues,
) {
    Column(
        modifier = Modifier.fillMaxSize().padding(contentPadding).padding(24.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Text(message)
        onRefresh?.let { Button(onClick = it) { Text("Refresh") } }
    }
}
