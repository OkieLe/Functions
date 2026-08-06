package io.github.ole.funcexplorer.workflow

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Button
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp

@Composable
fun ExplorerWorkflowScreen(viewModel: ExplorerWorkflowViewModel) {
    val state by viewModel.state.collectAsState()
    Column(
        modifier = Modifier.fillMaxSize().padding(24.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        when (val current = state) {
            is ExplorerWorkflowState.Entry -> {
                Text("Discover a package")
                OutlinedTextField(
                    value = current.packageName,
                    onValueChange = viewModel::updatePackageName,
                    label = { Text("Exact package name") },
                    isError = current.error != null,
                    modifier = Modifier.fillMaxWidth(),
                )
                current.error?.let { Text(it) }
                Button(onClick = viewModel::discover) { Text("Discover") }
            }
            is ExplorerWorkflowState.Discovering -> Text("Discovering ${current.packageName}")
            is ExplorerWorkflowState.Discovered -> {
                Text("Functions in ${current.packageName}")
                if (current.functions.isEmpty()) Text("No discoverable functions")
                current.functions.forEach { descriptor ->
                    Button(onClick = { viewModel.select(descriptor) }) { Text(descriptor.functionId) }
                }
            }
            is ExplorerWorkflowState.Editing -> {
                Text("Prepare ${current.descriptor.functionId}")
                OutlinedTextField(
                    value = current.tracerValue,
                    onValueChange = viewModel::updateTracerValue,
                    label = { Text("Tracer value") },
                    isError = current.error != null,
                    modifier = Modifier.fillMaxWidth(),
                )
                current.error?.let { Text(it) }
                Button(onClick = viewModel::prepare, enabled = viewModel.canPrepare) { Text("Prepare") }
            }
            is ExplorerWorkflowState.Review -> {
                Text("Review ${current.confirmation.descriptor.packageName}")
                Text(current.confirmation.descriptor.functionId)
                Text(current.confirmation.arguments.toString())
                Button(onClick = viewModel::confirm, enabled = !current.confirming) {
                    Text(if (current.confirming) "Invoking" else "Approve once")
                }
                Button(onClick = viewModel::backFromReview, enabled = !current.confirming) { Text("Back") }
            }
            is ExplorerWorkflowState.Terminal -> {
                Text("Terminal outcome: ${current.outcome.code}")
                Button(onClick = viewModel::returnToEntry) { Text("Start a fresh flow") }
            }
            is ExplorerWorkflowState.Failure -> {
                Text("Discovery failed for ${current.packageName}")
                Text(current.message)
                Button(onClick = viewModel::discover) { Text("Retry") }
                Button(onClick = viewModel::returnToEntry) { Text("Edit package") }
            }
        }
    }
}
