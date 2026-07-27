package io.github.ole.funcexplorer.invocation

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Card
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp

const val INVOCATION_OUTCOME_TAG = "invocation_outcome"
const val INVOCATION_NO_RETRY_TAG = "invocation_no_retry"

@Composable
fun InvocationOutcomeScreen(
    result: InvocationResultNode?,
    failure: InvocationFailureCategory?,
) {
    Surface(modifier = Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
        Card(modifier = Modifier.fillMaxWidth().testTag(INVOCATION_OUTCOME_TAG)) {
            Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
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
                    ResultNode(result)
                }
            }
            }
        }
    }
}

@Composable
private fun ResultNode(node: InvocationResultNode) {
    when (node) {
        is InvocationResultNode.Scalar -> Text("${node.type}: ${node.value}")
        is InvocationResultNode.Unsupported -> Text("Unsupported ${node.path}: ${node.reason}")
        is InvocationResultNode.Truncated -> Text("Truncated ${node.path}: ${node.reason}")
        is InvocationResultNode.Object -> node.fields.forEach { entry ->
            Text(entry.path, style = MaterialTheme.typography.labelLarge)
            ResultNode(entry.value)
        }
        is InvocationResultNode.List -> {
            Text(node.path, style = MaterialTheme.typography.labelLarge)
            node.items.forEach { item -> ResultNode(item) }
        }
    }
}
