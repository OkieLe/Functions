package io.github.ole.todo

import android.app.Application
import io.github.ole.todo.appfunctions.AppFunctionExecutionCoordinator
import io.github.ole.todo.data.local.TodoDatabase
import io.github.ole.todo.diagnostics.AuditWriteFault
import io.github.ole.todo.diagnostics.InvocationHistoryRepository
import io.github.ole.todo.domain.TodoRepository

open class TodoApplication : Application() {
    protected open val auditWriteFault: AuditWriteFault = AuditWriteFault.None

    val database: TodoDatabase by lazy(LazyThreadSafetyMode.SYNCHRONIZED) {
        TodoDatabase.open(this)
    }

    val todoRepository: TodoRepository by lazy(LazyThreadSafetyMode.SYNCHRONIZED) {
        TodoRepository(database.todoDao())
    }

    val invocationHistoryRepository: InvocationHistoryRepository by lazy(LazyThreadSafetyMode.SYNCHRONIZED) {
        InvocationHistoryRepository(
            invocationDao = database.invocationDao(),
            auditWriteFault = auditWriteFault,
        )
    }

    val appFunctionExecutionCoordinator: AppFunctionExecutionCoordinator by lazy(
        LazyThreadSafetyMode.SYNCHRONIZED,
    ) {
        AppFunctionExecutionCoordinator(
            database = database,
            todoRepository = todoRepository,
            invocationHistoryRepository = invocationHistoryRepository,
        )
    }
}
