package io.github.ole.todo.ui

import androidx.activity.compose.BackHandler
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue

@Composable
fun TodoApp(
    todoViewModel: TodoViewModel,
    diagnosticsViewModel: DiagnosticsViewModel,
) {
    var destination by remember { mutableStateOf(TodoDestination.TODOS) }

    when (destination) {
        TodoDestination.TODOS -> TodoScreen(
            viewModel = todoViewModel,
            onOpenDiagnostics = { destination = TodoDestination.DIAGNOSTICS },
        )
        TodoDestination.DIAGNOSTICS -> {
            BackHandler { destination = TodoDestination.TODOS }
            DiagnosticsScreen(
                viewModel = diagnosticsViewModel,
                onBack = { destination = TodoDestination.TODOS },
            )
        }
    }
}

private enum class TodoDestination {
    TODOS,
    DIAGNOSTICS,
}
