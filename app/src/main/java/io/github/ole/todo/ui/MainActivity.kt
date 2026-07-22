package io.github.ole.todo.ui

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewmodel.compose.viewModel
import io.github.ole.todo.TodoApplication
import io.github.ole.todo.ui.theme.TodoTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            val application = application as TodoApplication
            val todoViewModel: TodoViewModel = viewModel(
                factory = TodoViewModelFactory(application),
            )
            val diagnosticsViewModel: DiagnosticsViewModel = viewModel(
                factory = DiagnosticsViewModelFactory(application),
            )
            TodoTheme {
                TodoApp(
                    todoViewModel = todoViewModel,
                    diagnosticsViewModel = diagnosticsViewModel,
                )
            }
        }
    }
}

private class DiagnosticsViewModelFactory(
    private val application: TodoApplication,
) : ViewModelProvider.Factory {
    @Suppress("UNCHECKED_CAST")
    override fun <T : ViewModel> create(modelClass: Class<T>): T {
        require(modelClass.isAssignableFrom(DiagnosticsViewModel::class.java))
        return DiagnosticsViewModel(application.invocationHistoryRepository) as T
    }
}

private class TodoViewModelFactory(
    private val application: TodoApplication,
) : ViewModelProvider.Factory {
    @Suppress("UNCHECKED_CAST")
    override fun <T : ViewModel> create(modelClass: Class<T>): T {
        require(modelClass.isAssignableFrom(TodoViewModel::class.java))
        return TodoViewModel(application.todoRepository) as T
    }
}
