package io.github.ole.funcexplorer.workflow

import android.content.Intent
import io.github.ole.functions.api.value.PortableValue
import io.github.ole.functions.api.invocation.ResultEnvelope
import io.github.ole.functions.api.invocation.ResultValue
import io.github.ole.funcexplorer.invocation.PublicInvocationOutcome
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.AssistChip
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalContext
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack

@Composable
@OptIn(ExperimentalMaterial3Api::class)
fun WorkflowScreen(
    viewModel: WorkflowViewModel,
    onOpenHistory: () -> Unit = {},
) {
    val context = LocalContext.current
    val servicePackages = remember(context) {
        context.packageManager.queryIntentServices(
            Intent("android.app.appfunctions.AppFunctionService"),
            0,
        ).mapNotNull { it.serviceInfo?.packageName }.distinct().sorted()
    }
    val state by viewModel.state.collectAsState()
    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(if (state is WorkflowState.Entry) "App Functions Explorer" else "Functions workflow") },
                navigationIcon = {
                    if (state !is WorkflowState.Entry) {
                        IconButton(
                            onClick = viewModel::navigateUp,
                            enabled = (state as? WorkflowState.Review)?.confirming != true,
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
                is WorkflowState.Entry -> {
                    Text("Discover a package")
                    OutlinedTextField(
                        value = current.packageName,
                        onValueChange = viewModel::updatePackageName,
                        label = { Text("Exact package name") },
                        isError = current.error != null,
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth(),
                    )
                    current.error?.let { Text(it) }
                    Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        Button(onClick = viewModel::discover) { Text("Discover") }
                        Button(onClick = onOpenHistory) { Text("SDK diagnostic history") }
                    }
                    if (servicePackages.isNotEmpty()) {
                        Text("Packages providing App Function Service")
                        servicePackages.forEach { packageName ->
                            AssistChip(onClick = { viewModel.updatePackageName(packageName) }, label = {
                                Text(packageName)
                            })
                        }
                    }
                }
                is WorkflowState.Discovering -> Text("Discovering ${current.packageName}")
                is WorkflowState.Discovered -> {
                    Text("Functions in ${current.packageName}")
                    current.functions.forEach { descriptor ->
                        Button(onClick = { viewModel.select(descriptor) }) { Text(descriptor.functionId) }
                    }
                }
                is WorkflowState.Empty -> {
                    Text("No discoverable functions in ${current.packageName}")
                }
                is WorkflowState.Editing -> {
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
                is WorkflowState.UnavailableForm -> {
                    Text("Arguments unavailable")
                    Text(current.reason)
                }
                is WorkflowState.Review -> {
                    Text("Review ${current.confirmation.descriptor.packageName}")
                    Text(current.confirmation.descriptor.functionId)
                    Text(current.confirmation.arguments.toString())
                    Button(onClick = viewModel::confirm, enabled = !current.confirming) {
                        Text(if (current.confirming) "Invoking" else "Approve once")
                    }
                }
                is WorkflowState.Terminal -> {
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
                is WorkflowState.Failure -> {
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
} ?: when (val payload = envelope.payload) {
    is ResultValue.Object -> payload.fields.entries.flatMap { (name, field) ->
        renderResultValue(name, field)
    }
    else -> renderResultValue("result", payload)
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
