package io.github.ole.todo.appfunctions

import androidx.appfunctions.AppFunction
import androidx.appfunctions.AppFunctionAppUnknownException
import androidx.appfunctions.AppFunctionElementNotFoundException
import androidx.appfunctions.AppFunctionInstruction
import androidx.appfunctions.AppFunctionInvalidArgumentException
import androidx.appfunctions.AppFunctionService
import androidx.appfunctions.AppFunctionServiceEntryPoint
import io.github.ole.todo.TodoApplication
import io.github.ole.todo.domain.InvalidSearchQuery
import io.github.ole.todo.domain.TodoNotFound
import io.github.ole.todo.domain.TodoValidationException
import io.github.ole.todo.diagnostics.InvocationErrorCategory
import io.github.ole.todo.diagnostics.InvocationFunction
import io.github.ole.todo.diagnostics.InvocationHistoryRepository
import io.github.ole.todo.diagnostics.InvocationInput

@AppFunctionServiceEntryPoint(
    serviceName = "TodoAppFunctionService",
    appFunctionXmlFileName = "todo_app_functions",
)
abstract class BaseTodoAppFunctionService : AppFunctionService() {
    private val invocationHistoryRepository: InvocationHistoryRepository
        get() = (application as TodoApplication).invocationHistoryRepository

    private val executionCoordinator: AppFunctionExecutionCoordinator
        get() = (application as TodoApplication).appFunctionExecutionCoordinator

    @AppFunction
    @AppFunctionInstruction(TodoFunctionContract.CREATE_INSTRUCTION)
    suspend fun createTodo(
        @AppFunctionInstruction(TodoFunctionContract.DESCRIPTION_PARAMETER_DESCRIPTION)
        description: String,
        @AppFunctionInstruction(TodoFunctionContract.DUE_DATE_PARAMETER_DESCRIPTION)
        dueDate: String,
    ): @AppFunctionInstruction(TodoFunctionContract.CREATE_RESULT_DESCRIPTION)
    TodoFunctionResult {
        val invocation = invocationHistoryRepository.beginInvocation(
            function = InvocationFunction.CREATE_TODO,
            inputs = listOf(
                InvocationInput("description", description),
                InvocationInput("dueDate", dueDate),
            ),
        )
        return try {
            executionCoordinator.createTodo(
                invocation = invocation,
                description = description,
                dueDate = dueDate,
            )
        } catch (error: TodoValidationException) {
            val message = error.message ?: "Invalid Todo input"
            val typedError = AppFunctionInvalidArgumentException(message)
            executionCoordinator.recordFailure(
                invocation,
                InvocationErrorCategory.INVALID_ARGUMENT,
                message,
            )
            throw typedError
        } catch (error: AuditPersistenceException) {
            throw auditUnavailable()
        }
    }

    /** Completes the Todo addressed by [todoId]. */
    @AppFunction
    @AppFunctionInstruction(TodoFunctionContract.COMPLETE_INSTRUCTION)
    suspend fun completeTodo(
        @AppFunctionInstruction(TodoFunctionContract.TODO_ID_PARAMETER_DESCRIPTION)
        todoId: String,
    ): @AppFunctionInstruction(TodoFunctionContract.COMPLETE_RESULT_DESCRIPTION)
    TodoFunctionResult {
        val invocation = invocationHistoryRepository.beginInvocation(
            function = InvocationFunction.COMPLETE_TODO,
            inputs = listOf(InvocationInput("todoId", todoId)),
        )
        return try {
            executionCoordinator.completeTodo(
                invocation = invocation,
                todoId = todoId,
            )
        } catch (error: TodoNotFound) {
            val message = error.message ?: "Todo not found: $todoId"
            val typedError = AppFunctionElementNotFoundException(message)
            executionCoordinator.recordFailure(
                invocation,
                InvocationErrorCategory.ELEMENT_NOT_FOUND,
                message,
            )
            throw typedError
        } catch (error: AuditPersistenceException) {
            throw auditUnavailable()
        }
    }

    /** Permanently deletes the Todo addressed by [todoId] without confirmation. */
    @AppFunction
    @AppFunctionInstruction(TodoFunctionContract.DELETE_INSTRUCTION)
    suspend fun deleteTodo(
        @AppFunctionInstruction(TodoFunctionContract.TODO_ID_PARAMETER_DESCRIPTION)
        todoId: String,
    ): @AppFunctionInstruction(TodoFunctionContract.DELETE_RESULT_DESCRIPTION)
    TodoFunctionResult {
        val invocation = invocationHistoryRepository.beginInvocation(
            function = InvocationFunction.DELETE_TODO,
            inputs = listOf(InvocationInput("todoId", todoId)),
        )
        return try {
            executionCoordinator.deleteTodo(
                invocation = invocation,
                todoId = todoId,
            )
        } catch (error: TodoNotFound) {
            val message = error.message ?: "Todo not found: $todoId"
            val typedError = AppFunctionElementNotFoundException(message)
            executionCoordinator.recordFailure(
                invocation,
                InvocationErrorCategory.ELEMENT_NOT_FOUND,
                message,
            )
            throw typedError
        } catch (error: AuditPersistenceException) {
            throw auditUnavailable()
        }
    }

    /** Changes the calendar due date of the Todo addressed by [todoId]. */
    @AppFunction
    @AppFunctionInstruction(TodoFunctionContract.CHANGE_DUE_DATE_INSTRUCTION)
    suspend fun changeTodoDueDate(
        @AppFunctionInstruction(TodoFunctionContract.TODO_ID_PARAMETER_DESCRIPTION)
        todoId: String,
        @AppFunctionInstruction(TodoFunctionContract.DUE_DATE_PARAMETER_DESCRIPTION)
        dueDate: String,
    ): @AppFunctionInstruction(TodoFunctionContract.CHANGE_DUE_DATE_RESULT_DESCRIPTION)
    TodoFunctionResult {
        val invocation = invocationHistoryRepository.beginInvocation(
            function = InvocationFunction.CHANGE_TODO_DUE_DATE,
            inputs = listOf(
                InvocationInput("todoId", todoId),
                InvocationInput("dueDate", dueDate),
            ),
        )
        return try {
            executionCoordinator.changeTodoDueDate(
                invocation = invocation,
                todoId = todoId,
                dueDate = dueDate,
            )
        } catch (error: TodoNotFound) {
            val message = error.message ?: "Todo not found: $todoId"
            val typedError = AppFunctionElementNotFoundException(message)
            executionCoordinator.recordFailure(
                invocation,
                InvocationErrorCategory.ELEMENT_NOT_FOUND,
                message,
            )
            throw typedError
        } catch (error: TodoValidationException) {
            val message = error.message ?: "Invalid Todo due date: $dueDate"
            val typedError = AppFunctionInvalidArgumentException(message)
            executionCoordinator.recordFailure(
                invocation,
                InvocationErrorCategory.INVALID_ARGUMENT,
                message,
            )
            throw typedError
        } catch (error: AuditPersistenceException) {
            throw auditUnavailable()
        }
    }

    /** Lists pending Todos due strictly before [date]. */
    @AppFunction
    @AppFunctionInstruction(TodoFunctionContract.LIST_BEFORE_INSTRUCTION)
    suspend fun listTodosBefore(
        @AppFunctionInstruction(TodoFunctionContract.DEADLINE_PARAMETER_DESCRIPTION)
        date: String,
    ): @AppFunctionInstruction(TodoFunctionContract.QUERY_RESULT_DESCRIPTION)
    TodoQueryResult {
        val invocation = invocationHistoryRepository.beginInvocation(
            function = InvocationFunction.LIST_TODOS_BEFORE,
            inputs = listOf(InvocationInput("date", date)),
        )
        return try {
            executionCoordinator.listTodosBefore(invocation, date)
        } catch (error: TodoValidationException) {
            val message = error.message
                ?: "listTodosBefore requires a valid ISO YYYY-MM-DD calendar date"
            val typedError = AppFunctionInvalidArgumentException(message)
            executionCoordinator.recordFailure(
                invocation,
                InvocationErrorCategory.INVALID_ARGUMENT,
                message,
            )
            throw typedError
        } catch (error: AuditPersistenceException) {
            throw auditUnavailable()
        }
    }

    /** Searches Todo descriptions using literal Unicode-aware partial matching. */
    @AppFunction
    @AppFunctionInstruction(TodoFunctionContract.SEARCH_INSTRUCTION)
    suspend fun searchTodos(
        @AppFunctionInstruction(TodoFunctionContract.QUERY_PARAMETER_DESCRIPTION)
        query: String,
    ): @AppFunctionInstruction(TodoFunctionContract.QUERY_RESULT_DESCRIPTION)
    TodoQueryResult {
        val invocation = invocationHistoryRepository.beginInvocation(
            function = InvocationFunction.SEARCH_TODOS,
            inputs = listOf(InvocationInput("query", query)),
        )
        return try {
            executionCoordinator.searchTodos(invocation, query)
        } catch (error: InvalidSearchQuery) {
            val message = error.message ?: "searchTodos requires a nonblank query"
            val typedError = AppFunctionInvalidArgumentException(message)
            executionCoordinator.recordFailure(
                invocation,
                InvocationErrorCategory.INVALID_ARGUMENT,
                message,
            )
            throw typedError
        } catch (error: AuditPersistenceException) {
            throw auditUnavailable()
        }
    }
}

private fun auditUnavailable() = AppFunctionAppUnknownException(
    "Todo provider could not persist invocation evidence. Retry the operation.",
)
