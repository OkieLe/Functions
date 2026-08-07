package io.github.ole.funcexplorer.workflow

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import io.github.ole.agentsdk.api.model.PortableValue
import io.github.ole.agentsdk.api.invocation.ResultEnvelope
import io.github.ole.agentsdk.api.invocation.ResultValue
import io.github.ole.funcexplorer.invocation.PublicInvocationOutcome

@Composable
@OptIn(ExperimentalMaterial3Api::class)
fun ExplorerWorkflowScreen(
    viewModel: ExplorerWorkflowViewModel,
    onOpenHistory: () -> Unit = {},
) {
    val state by viewModel.state.collectAsState()
    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(if (state is ExplorerWorkflowState.Entry) "App Functions Explorer" else "Explorer workflow") },
                navigationIcon = {
                    if (state !is ExplorerWorkflowState.Entry) {
                        IconButton(
                            onClick = viewModel::navigateUp,
                            enabled = (state as? ExplorerWorkflowState.Review)?.confirming != true,
                        ) {
                            Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Navigate up")
                        }
                    }
                },
            )
        },
    ) { contentPadding ->
        Column(
            modifier = Modifier.fillMaxSize().padding(contentPadding).padding(24.dp).verticalScroll(rememberScrollState()),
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
                Button(onClick = onOpenHistory) { Text("SDK diagnostic history") }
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
            }
            is ExplorerWorkflowState.Review -> {
                Text("Review ${current.confirmation.descriptor.packageName}")
                Text(current.confirmation.descriptor.functionId)
                Text(current.confirmation.arguments.toString())
                Button(onClick = viewModel::confirm, enabled = !current.confirming) {
                    Text(if (current.confirming) "Invoking" else "Approve once")
                }
            }
            is ExplorerWorkflowState.Terminal -> {
                Text(current.presentation.heading)
                Text(current.presentation.guidance)
                current.presentation.correlationId?.let { Text("Correlation: $it") }
                current.presentation.approvedArguments?.let {
                    Text("Approved arguments")
                    Text(renderPortableObject(it), modifier = Modifier.fillMaxWidth())
                }
                current.presentation.result?.let {
                    Text("Returned result")
                    Text(renderResult(it), modifier = Modifier.fillMaxWidth())
                }
                if (current.presentation.recovery == PublicInvocationOutcome.Recovery.EDIT_ARGUMENTS) {
                    Button(onClick = viewModel::editArguments) { Text("Edit arguments") }
                }
                if (current.presentation.recovery == PublicInvocationOutcome.Recovery.HISTORY_OR_ENTRY) {
                    Button(onClick = onOpenHistory) { Text("SDK diagnostic history") }
                }
            }
            is ExplorerWorkflowState.Failure -> {
                Text("Discovery ${current.code.name.lowercase().replace('_', ' ')} for ${current.packageName}")
                Text(current.message)
                Button(onClick = viewModel::retryDiscovery) { Text("Retry ${current.packageName}") }
            }
        }
    }
    }
}

private fun renderPortableObject(value: PortableValue.Object): String =
    value.fields.entries.flatMap { (name, field) -> renderPortableValue(name, field) }.joinToString("\n")

private fun renderPortableValue(path: String, value: PortableValue): List<String> = when (value) {
    PortableValue.Null -> listOf("$path: null")
    is PortableValue.StringValue -> listOf("$path: ${value.value}")
    is PortableValue.IntValue -> listOf("$path: ${value.value}")
    is PortableValue.LongValue -> listOf("$path: ${value.value}")
    is PortableValue.FloatValue -> listOf("$path: ${value.value}")
    is PortableValue.DoubleValue -> listOf("$path: ${value.value}")
    is PortableValue.BooleanValue -> listOf("$path: ${value.value}")
    is PortableValue.BytesValue -> listOf("$path: <${value.value.size} bytes>")
    is PortableValue.ListValue -> value.values.flatMapIndexed { index, item ->
        renderPortableValue("$path[$index]", item)
    }.ifEmpty { listOf("$path: []") }
    is PortableValue.Object -> value.fields.entries.flatMap { (name, field) ->
        renderPortableValue("$path.$name", field)
    }.ifEmpty { listOf("$path: {}") }
}

private fun renderResult(envelope: ResultEnvelope): String = envelope.rootLoss?.let { loss ->
    "Result unavailable: ${loss.reason} at ${loss.pointer.value}"
} ?: envelope.payload.fields.entries.flatMap { (name, field) ->
    renderResultValue(name, field)
}.joinToString("\n").ifBlank { "No result fields returned" }

private fun renderResultValue(path: String, value: ResultValue): List<String> = when (value) {
    ResultValue.Null -> listOf("$path: null")
    is ResultValue.StringValue -> listOf("$path: ${value.value}")
    is ResultValue.IntValue -> listOf("$path: ${value.value}")
    is ResultValue.LongValue -> listOf("$path: ${value.value}")
    is ResultValue.FloatValue -> listOf("$path: ${value.value}")
    is ResultValue.DoubleValue -> listOf("$path: ${value.value}")
    is ResultValue.BooleanValue -> listOf("$path: ${value.value}")
    is ResultValue.BytesValue -> listOf("$path: <${value.value.size} bytes>")
    is ResultValue.ListValue -> value.values.flatMapIndexed { index, item ->
        renderResultValue("$path[$index]", item)
    }.ifEmpty { listOf("$path: []") }
    is ResultValue.Object -> value.fields.entries.flatMap { (name, field) ->
        renderResultValue("$path.$name", field)
    }.ifEmpty { listOf("$path: {}") }
    is ResultValue.Loss -> listOf("$path: unavailable (${value.reason})")
}
