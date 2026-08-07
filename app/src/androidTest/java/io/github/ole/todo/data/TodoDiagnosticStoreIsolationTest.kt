package io.github.ole.todo.data

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import io.github.ole.agentsdk.android.AppFunctionSdk
import io.github.ole.agentsdk.api.diagnostics.DiagnosticsConfiguration
import io.github.ole.todo.data.local.TodoDatabase
import io.github.ole.todo.domain.Todo
import io.github.ole.todo.domain.TodoRepository
import java.util.UUID
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class TodoDiagnosticStoreIsolationTest {
    private val context: Context = ApplicationProvider.getApplicationContext()
    private val todoDatabaseName = "todo-diagnostic-isolation-${UUID.randomUUID()}.db"
    private val obsoleteDiagnosticFiles = listOf(
        "agent-sdk-diagnostic-history-v1.db",
        "explorer-history.db",
    )

    @Test
    fun obsoleteDiagnosticFilesAndSdkLifecycleLeavePersistedTodoUnchanged() = runBlocking {
        val expected = Todo(
            id = "diagnostic-isolation-todo",
            description = "Keep this persisted Todo unchanged",
            dueDate = io.github.ole.todo.domain.TodoDate.parse("2026-08-17"),
            completed = true,
        )

        try {
            val initialDatabase = TodoDatabase.open(context, todoDatabaseName)
            try {
                val repository = TodoRepository(initialDatabase.todoDao()) { expected.id }
                repository.createTodo(expected.description, expected.dueDate.toString())
                repository.completeTodo(expected.id)
            } finally {
                initialDatabase.close()
            }

            obsoleteDiagnosticFiles.forEach { name ->
                context.getDatabasePath(name).apply {
                    parentFile?.mkdirs()
                    createNewFile()
                }
            }

            AppFunctionSdk.create(
                context,
                DiagnosticsConfiguration("todo-diagnostic-store-isolation"),
            ).close()

            val reopenedDatabase = TodoDatabase.open(context, todoDatabaseName)
            try {
                val restored = TodoRepository(reopenedDatabase.todoDao()).observeTodos().first().single()
                assertEquals(expected, restored)
            } finally {
                reopenedDatabase.close()
            }
        } finally {
            context.deleteDatabase(todoDatabaseName)
            obsoleteDiagnosticFiles.forEach(context::deleteDatabase)
        }
    }
}
