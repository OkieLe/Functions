package io.github.ole.todo.ui

import android.content.ClipData
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.sizeIn
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.ClipEntry
import androidx.compose.ui.platform.LocalClipboard
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.unit.dp
import io.github.ole.todo.R
import io.github.ole.todo.diagnostics.InvocationInput
import io.github.ole.todo.diagnostics.InvocationStatus
import io.github.ole.todo.diagnostics.InvocationTodo
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun InvocationDetailSheet(
    invocation: InvocationPresentation,
    onCopy: suspend () -> Unit,
    onDismiss: () -> Unit,
) {
    ModalBottomSheet(onDismissRequest = onDismiss) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .testTag("invocation_detail_sheet"),
            contentAlignment = Alignment.TopCenter,
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 600.dp)
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 24.dp, vertical = 8.dp),
                verticalArrangement = Arrangement.spacedBy(20.dp),
            ) {
                Text(invocation.functionName, style = MaterialTheme.typography.titleLarge)
                LabeledValue(
                    label = androidx.compose.ui.res.stringResource(R.string.status),
                    value = invocation.status.label,
                )
                LabeledValue(
                    label = androidx.compose.ui.res.stringResource(R.string.invoked_at),
                    value = invocation.exactTime,
                )
                DetailSection(androidx.compose.ui.res.stringResource(R.string.inputs)) {
                    invocation.inputs.forEachIndexed { index, input ->
                        InvocationInputValue(input, index, onCopy)
                    }
                }
                if (invocation.status.role == InvocationStatusRole.SUCCESS) {
                    SuccessResult(invocation, onCopy)
                } else {
                    FailureResult(invocation)
                }
            }
        }
    }
}

@Composable
private fun InvocationInputValue(
    input: InvocationInput,
    index: Int,
    onCopy: suspend () -> Unit,
) {
    if (input.name == "todoId") {
        TodoIdValue(
            id = input.value,
            tagSuffix = "input_$index",
            onCopy = onCopy,
        )
    } else {
        LabeledValue(label = input.name, value = input.value)
    }
}

@Composable
private fun SuccessResult(
    invocation: InvocationPresentation,
    onCopy: suspend () -> Unit,
) {
    DetailSection(androidx.compose.ui.res.stringResource(R.string.result)) {
        invocation.resultCount?.let { count ->
            LabeledValue(
                label = androidx.compose.ui.res.stringResource(R.string.result_count),
                value = count.toString(),
            )
        }
        invocation.resultTodos.forEachIndexed { index, todo ->
            ResultTodo(todo, index, onCopy)
        }
    }
}

@Composable
private fun ResultTodo(
    todo: InvocationTodo,
    index: Int,
    onCopy: suspend () -> Unit,
) {
    Card(modifier = Modifier.fillMaxWidth().testTag("result_todo_$index")) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            TodoIdValue(todo.todoId, "result_$index", onCopy)
            LabeledValue(
                label = androidx.compose.ui.res.stringResource(R.string.description),
                value = todo.description,
            )
            LabeledValue(
                label = androidx.compose.ui.res.stringResource(R.string.due_date),
                value = todo.dueDate,
            )
            LabeledValue(
                label = androidx.compose.ui.res.stringResource(R.string.completed),
                value = if (todo.completed) {
                    androidx.compose.ui.res.stringResource(R.string.yes)
                } else {
                    androidx.compose.ui.res.stringResource(R.string.no)
                },
            )
        }
    }
}

@Composable
private fun FailureResult(invocation: InvocationPresentation) {
    DetailSection(androidx.compose.ui.res.stringResource(R.string.error)) {
        LabeledValue(
            label = androidx.compose.ui.res.stringResource(R.string.error_category),
            value = checkNotNull(invocation.errorCategory).name,
        )
        LabeledValue(
            label = androidx.compose.ui.res.stringResource(R.string.error_message),
            value = checkNotNull(invocation.errorMessage),
        )
    }
}

@Composable
private fun TodoIdValue(
    id: String,
    tagSuffix: String,
    onCopy: suspend () -> Unit,
) {
    val clipboard = LocalClipboard.current
    val scope = rememberCoroutineScope()
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(
            text = androidx.compose.ui.res.stringResource(R.string.todo_id),
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            style = MaterialTheme.typography.labelMedium,
        )
        Text(
            text = id,
            fontFamily = FontFamily.Monospace,
            softWrap = true,
            style = MaterialTheme.typography.bodyLarge,
            modifier = Modifier.testTag("full_todo_id_$tagSuffix"),
        )
        Button(
            onClick = {
                scope.launch {
                    clipboard.setClipEntry(ClipEntry(ClipData.newPlainText("Todo ID", id)))
                    onCopy()
                }
            },
            modifier = Modifier
                .fillMaxWidth()
                .sizeIn(minHeight = 48.dp)
                .testTag("copy_todo_id_$tagSuffix"),
        ) {
            Text(androidx.compose.ui.res.stringResource(R.string.copy_todo_id))
        }
    }
}

@Composable
private fun DetailSection(
    title: String,
    content: @Composable () -> Unit,
) {
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Text(title, style = MaterialTheme.typography.titleMedium)
        content()
    }
}

@Composable
private fun LabeledValue(label: String, value: String) {
    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Text(
            text = label,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            style = MaterialTheme.typography.labelMedium,
        )
        Text(text = value, style = MaterialTheme.typography.bodyLarge)
    }
}
