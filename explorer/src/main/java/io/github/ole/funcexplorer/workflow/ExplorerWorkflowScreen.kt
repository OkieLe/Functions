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
import io.github.ole.funcexplorer.invocation.PublicInvocationOutcome

@Composable
fun ExplorerWorkflowScreen(
    viewModel: ExplorerWorkflowViewModel,
    onOpenHistory: () -> Unit = {},
) {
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
                current.functions.forEach { descriptor ->
                    Button(onClick = { viewModel.select(descriptor) }) { Text(descriptor.functionId) }
                }
            }
            is ExplorerWorkflowState.Empty -> {
                Text("No discoverable functions in ${current.packageName}")
                Button(onClick = viewModel::returnToEntry) { Text("Edit package") }
            }
            is ExplorerWorkflowState.Editing -> {
                Text("Prepare ${current.descriptor.functionId}")
                current.form.fields.forEach { field ->
                    OutlinedTextField(
                        value = current.form.value(field.path),
                        onValueChange = { viewModel.updateField(field.path, it) },
                        label = { Text(field.label) },
                        isError = current.error != null,
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
                current.error?.let { Text(it) }
                Button(onClick = viewModel::prepare, enabled = viewModel.canPrepare) { Text("Prepare") }
            }
            is ExplorerWorkflowState.UnavailableForm -> {
                Text("Arguments unavailable")
                Text(current.reason)
                Button(onClick = viewModel::returnToEntry) { Text("Start a fresh flow") }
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
                Text(current.presentation.heading)
                Text(current.presentation.guidance)
                current.presentation.correlationId?.let { Text("Correlation: $it") }
                if (current.presentation.recovery == PublicInvocationOutcome.Recovery.EDIT_ARGUMENTS) {
                    Button(onClick = viewModel::editArguments) { Text("Edit arguments") }
                }
                Button(onClick = viewModel::returnToEntry) {
                    Text(if (current.presentation.recovery == PublicInvocationOutcome.Recovery.HISTORY_OR_ENTRY) "Package entry" else "Start a fresh flow")
                }
                if (current.presentation.recovery == PublicInvocationOutcome.Recovery.HISTORY_OR_ENTRY) {
                    Button(onClick = onOpenHistory) { Text("SDK diagnostic history") }
                }
            }
            is ExplorerWorkflowState.Failure -> {
                Text("Discovery ${current.code.name.lowercase().replace('_', ' ')} for ${current.packageName}")
                Text(current.message)
                Button(onClick = viewModel::retryDiscovery) { Text("Retry ${current.packageName}") }
                Button(onClick = viewModel::returnToEntry) { Text("Edit package") }
            }
        }
    }
}
