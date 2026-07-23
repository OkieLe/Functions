package io.github.ole.todo.appfunctions

import android.util.Log
import androidx.room.withTransaction
import io.github.ole.todo.data.local.TodoDatabase
import io.github.ole.todo.diagnostics.InvocationDraft
import io.github.ole.todo.diagnostics.InvocationErrorCategory
import io.github.ole.todo.diagnostics.InvocationFunction
import io.github.ole.todo.diagnostics.InvocationHistoryRepository
import io.github.ole.todo.diagnostics.InvocationTodo
import io.github.ole.todo.domain.TodoAppFunctionFailureEvent
import io.github.ole.todo.domain.TodoAppFunctionFailureOperation
import io.github.ole.todo.domain.TodoAppFunctionFailureReason
import io.github.ole.todo.domain.TodoCreationOrigin
import io.github.ole.todo.domain.TodoMutationOperation
import io.github.ole.todo.domain.TodoMutationOrigin
import io.github.ole.todo.domain.TodoQueryOperation
import io.github.ole.todo.domain.TodoRepository
import kotlinx.coroutines.CancellationException

class AuditPersistenceException(cause: Exception) :
    RuntimeException("Invocation evidence could not be persisted", cause)

class AppFunctionExecutionCoordinator(
    private val database: TodoDatabase,
    private val todoRepository: TodoRepository,
    private val invocationHistoryRepository: InvocationHistoryRepository,
) {
    suspend fun createTodo(
        invocation: InvocationDraft,
        description: String,
        dueDate: String,
    ): TodoFunctionResult {
        val result = auditedSuccess(invocation) {
            todoRepository.createTodoDurably(description, dueDate).toFunctionResult()
        }
        todoRepository.publishCreated(result.toDomainTodo(), TodoCreationOrigin.APP_FUNCTION)
        return result
    }

    suspend fun completeTodo(
        invocation: InvocationDraft,
        todoId: String,
    ): TodoFunctionResult {
        val result = auditedSuccess(invocation) {
            todoRepository.completeTodoDurably(todoId).toFunctionResult()
        }
        todoRepository.publishMutation(
            TodoMutationOperation.COMPLETE,
            result.toDomainTodo(),
            TodoMutationOrigin.APP_FUNCTION,
        )
        return result
    }

    suspend fun deleteTodo(
        invocation: InvocationDraft,
        todoId: String,
    ): TodoFunctionResult {
        val result = auditedSuccess(invocation) {
            todoRepository.deleteTodoDurably(todoId).toFunctionResult()
        }
        todoRepository.publishMutation(
            TodoMutationOperation.DELETE,
            result.toDomainTodo(),
            TodoMutationOrigin.APP_FUNCTION,
        )
        return result
    }

    suspend fun changeTodoDueDate(
        invocation: InvocationDraft,
        todoId: String,
        dueDate: String,
    ): TodoFunctionResult {
        val result = auditedSuccess(invocation) {
            todoRepository.changeTodoDueDateDurably(todoId, dueDate).toFunctionResult()
        }
        todoRepository.publishMutation(
            TodoMutationOperation.RESCHEDULE,
            result.toDomainTodo(),
            TodoMutationOrigin.APP_FUNCTION,
        )
        return result
    }

    suspend fun listTodosBefore(
        invocation: InvocationDraft,
        date: String,
    ): TodoQueryResult {
        val result = auditedQuerySuccess(invocation) {
            todoRepository.listTodosBeforeDurably(date).toQueryResult()
        }
        todoRepository.publishQuerySuccess(TodoQueryOperation.LIST_TODOS_BEFORE, result.count)
        return result
    }

    suspend fun searchTodos(
        invocation: InvocationDraft,
        query: String,
    ): TodoQueryResult {
        val result = auditedQuerySuccess(invocation) {
            todoRepository.searchTodosDurably(query).toQueryResult()
        }
        todoRepository.publishQuerySuccess(TodoQueryOperation.SEARCH_TODOS, result.count)
        return result
    }

    suspend fun recordFailure(
        invocation: InvocationDraft,
        category: InvocationErrorCategory,
        message: String,
    ) {
        try {
            invocationHistoryRepository.recordFailure(invocation, category, message)
        } catch (error: Exception) {
            if (error is CancellationException) throw error
            Log.e(
                TAG,
                "Failed to persist failure audit for ${invocation.function.functionName}",
                error,
            )
        }
        invocation.toFailureEvent(category)?.let {
            todoRepository.publishAppFunctionFailure(it)
        }
    }

    private suspend fun auditedSuccess(
        invocation: InvocationDraft,
        operation: suspend () -> TodoFunctionResult,
    ): TodoFunctionResult = database.withTransaction {
        val result = operation()
        recordSuccessOrThrow(invocation, listOf(result.toInvocationTodo()))
        result
    }

    private suspend fun auditedQuerySuccess(
        invocation: InvocationDraft,
        operation: suspend () -> TodoQueryResult,
    ): TodoQueryResult = database.withTransaction {
        val result = operation()
        recordSuccessOrThrow(
            invocation = invocation,
            resultTodos = result.todos.map(TodoFunctionResult::toInvocationTodo),
            resultCount = result.count,
        )
        result
    }

    private suspend fun recordSuccessOrThrow(
        invocation: InvocationDraft,
        resultTodos: List<InvocationTodo>,
        resultCount: Int? = null,
    ) {
        try {
            invocationHistoryRepository.recordSuccess(invocation, resultTodos, resultCount)
        } catch (error: Exception) {
            if (error is CancellationException) throw error
            throw AuditPersistenceException(error)
        }
    }

    private companion object {
        const val TAG = "TodoAppFunctions"
    }
}

private fun InvocationDraft.toFailureEvent(
    category: InvocationErrorCategory,
): TodoAppFunctionFailureEvent? {
    val operation = when (function) {
        InvocationFunction.CREATE_TODO -> TodoAppFunctionFailureOperation.CREATE
        InvocationFunction.COMPLETE_TODO -> TodoAppFunctionFailureOperation.COMPLETE
        InvocationFunction.DELETE_TODO -> TodoAppFunctionFailureOperation.DELETE
        InvocationFunction.CHANGE_TODO_DUE_DATE -> TodoAppFunctionFailureOperation.RESCHEDULE
        InvocationFunction.LIST_TODOS_BEFORE,
        InvocationFunction.SEARCH_TODOS,
        -> return null
    }
    val reason = when (category) {
        InvocationErrorCategory.INVALID_ARGUMENT -> TodoAppFunctionFailureReason.INVALID_ARGUMENT
        InvocationErrorCategory.ELEMENT_NOT_FOUND -> TodoAppFunctionFailureReason.ELEMENT_NOT_FOUND
    }
    return TodoAppFunctionFailureEvent(operation, reason)
}

private fun TodoFunctionResult.toInvocationTodo(): InvocationTodo = InvocationTodo(
    todoId = todoId,
    description = description,
    dueDate = dueDate,
    completed = completed,
)

private fun TodoFunctionResult.toDomainTodo() = io.github.ole.todo.domain.Todo(
    id = todoId,
    description = description,
    dueDate = io.github.ole.todo.domain.TodoDate.parse(dueDate),
    completed = completed,
)
