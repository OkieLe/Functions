package io.github.ole.funcexplorer.invocation

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Card
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp

const val INVOCATION_OUTCOME_TAG = "invocation_outcome"
const val INVOCATION_OUTCOME_SCROLL_TAG = "invocation_outcome_scroll"
const val INVOCATION_NO_RETRY_TAG = "invocation_no_retry"

@Composable
fun InvocationOutcomeScreen(
    result: InvocationResultNode?,
    failure: InvocationFailureCategory?,
) {
    Surface(
        modifier = Modifier.fillMaxSize().safeDrawingPadding(),
        color = MaterialTheme.colorScheme.background,
    ) {
        Card(modifier = Modifier.fillMaxSize().testTag(INVOCATION_OUTCOME_TAG)) {
            Column(
                Modifier
                    .fillMaxSize()
                    .verticalScroll(rememberScrollState())
                    .testTag(INVOCATION_OUTCOME_SCROLL_TAG)
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                when {
                    failure != null -> {
                        Text("Invocation failed", style = MaterialTheme.typography.titleLarge)
                        Text("Category: ${failure.name}")
                        Text(
                            "Start a new review to try again.",
                            modifier = Modifier.testTag(INVOCATION_NO_RETRY_TAG),
                        )
                    }
                    result != null -> {
                        Text("Invocation result", style = MaterialTheme.typography.titleLarge)
                        ResultNode(result, path = "result")
                    }
                }
            }
        }
    }
}

@Composable
private fun ResultNode(node: InvocationResultNode, path: String) {
    when (node) {
        is InvocationResultNode.Scalar -> {
            Text("${readableName(path)}: ${node.value}")
        }
        is InvocationResultNode.Unsupported -> {
            Text("${readableName(path)}: Unsupported — ${node.reason}")
        }
        is InvocationResultNode.Truncated -> {
            Text("${readableName(path)}: Truncated — ${node.reason}")
        }
        is InvocationResultNode.Object -> node.fields.forEach { entry ->
            ResultNode(entry.value, entry.path)
        }
        is InvocationResultNode.List -> {
            Text(readableName(node.path), style = MaterialTheme.typography.titleMedium)
            node.items.forEachIndexed { index, item ->
                val itemNumber = index + 1
                val itemPath = "${node.path}[$index]"
                if (item is InvocationResultNode.Object) {
                    val description = item.fields.firstOrNull { it.path.endsWith(".description") }?.value
                    val summary = description?.let(::descriptionSummary)
                    if (summary != null) {
                        Text("Item $itemNumber — $summary", style = MaterialTheme.typography.labelLarge)
                    }
                    item.fields
                        .filterNot { it.path.endsWith(".description") }
                        .forEach { entry -> ResultNode(entry.value, entry.path) }
                } else {
                    ResultNode(item, itemPath)
                }
            }
        }
    }
}

private fun descriptionSummary(node: InvocationResultNode): String? = when (node) {
    is InvocationResultNode.Scalar -> node.value
    is InvocationResultNode.List -> node.items.singleOrNull()?.let(::descriptionSummary)
    else -> null
}

private fun readableName(path: String): String {
    val segment = path.substringAfterLast('.').substringBefore('[')
    if (segment.isBlank() || segment == "result") return "Result"
    return segment.replace(Regex("([a-z])([A-Z])"), "$1 $2")
        .replaceFirstChar { it.uppercase() }
}
