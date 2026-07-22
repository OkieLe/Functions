package io.github.ole.todo.appfunctions

import androidx.appfunctions.AppFunction
import androidx.appfunctions.AppFunctionElementNotFoundException
import androidx.appfunctions.AppFunctionInstruction
import androidx.appfunctions.AppFunctionInvalidArgumentException
import androidx.appfunctions.AppFunctionService
import androidx.appfunctions.AppFunctionServiceEntryPoint
import io.github.ole.todo.TodoApplication
import io.github.ole.todo.domain.TodoCreationOrigin
import io.github.ole.todo.domain.InvalidSearchQuery
import io.github.ole.todo.domain.TodoMutationOrigin
import io.github.ole.todo.domain.TodoNotFound
import io.github.ole.todo.domain.TodoRepository
import io.github.ole.todo.domain.TodoValidationException
import io.github.ole.todo.diagnostics.InvocationErrorCategory
import io.github.ole.todo.diagnostics.InvocationFunction
import io.github.ole.todo.diagnostics.InvocationHistoryRepository
import io.github.ole.todo.diagnostics.InvocationInput
import io.github.ole.todo.diagnostics.InvocationTodo

@AppFunctionServiceEntryPoint(
    serviceName = "TodoAppFunctionService",
    appFunctionXmlFileName = "todo_app_functions",
)
abstract class BaseTodoAppFunctionService : AppFunctionService() {
    private val repository: TodoRepository
        get() = (application as TodoApplication).todoRepository

    private val invocationHistoryRepository: InvocationHistoryRepository
        get() = (application as TodoApplication).invocationHistoryRepository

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
            val result = repository.createTodo(
                description = description,
                dueDate = dueDate,
                origin = TodoCreationOrigin.APP_FUNCTION,
            ).toFunctionResult()
            invocationHistoryRepository.recordSuccess(invocation, listOf(result.toInvocationTodo()))
            result
        } catch (error: TodoValidationException) {
            val message = error.message ?: "Invalid Todo input"
            invocationHistoryRepository.recordFailure(
                invocation,
                InvocationErrorCategory.INVALID_ARGUMENT,
                message,
            )
            throw AppFunctionInvalidArgumentException(message)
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
            val result = repository.completeTodo(
                todoId = todoId,
                origin = TodoMutationOrigin.APP_FUNCTION,
            ).toFunctionResult()
            invocationHistoryRepository.recordSuccess(invocation, listOf(result.toInvocationTodo()))
            result
        } catch (error: TodoNotFound) {
            val message = error.message ?: "Todo not found: $todoId"
            invocationHistoryRepository.recordFailure(
                invocation,
                InvocationErrorCategory.ELEMENT_NOT_FOUND,
                message,
            )
            throw AppFunctionElementNotFoundException(message)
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
            val result = repository.deleteTodo(
                todoId = todoId,
                origin = TodoMutationOrigin.APP_FUNCTION,
            ).toFunctionResult()
            invocationHistoryRepository.recordSuccess(invocation, listOf(result.toInvocationTodo()))
            result
        } catch (error: TodoNotFound) {
            val message = error.message ?: "Todo not found: $todoId"
            invocationHistoryRepository.recordFailure(
                invocation,
                InvocationErrorCategory.ELEMENT_NOT_FOUND,
                message,
            )
            throw AppFunctionElementNotFoundException(message)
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
            val result = repository.changeTodoDueDate(
                todoId = todoId,
                dueDate = dueDate,
                origin = TodoMutationOrigin.APP_FUNCTION,
            ).toFunctionResult()
            invocationHistoryRepository.recordSuccess(invocation, listOf(result.toInvocationTodo()))
            result
        } catch (error: TodoNotFound) {
            val message = error.message ?: "Todo not found: $todoId"
            invocationHistoryRepository.recordFailure(
                invocation,
                InvocationErrorCategory.ELEMENT_NOT_FOUND,
                message,
            )
            throw AppFunctionElementNotFoundException(message)
        } catch (error: TodoValidationException) {
            val message = error.message ?: "Invalid Todo due date: $dueDate"
            invocationHistoryRepository.recordFailure(
                invocation,
                InvocationErrorCategory.INVALID_ARGUMENT,
                message,
            )
            throw AppFunctionInvalidArgumentException(message)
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
            val result = repository.listTodosBefore(date).toQueryResult()
            invocationHistoryRepository.recordSuccess(
                invocation,
                result.todos.map(TodoFunctionResult::toInvocationTodo),
                result.count,
            )
            result
        } catch (error: TodoValidationException) {
            val message = error.message
                ?: "listTodosBefore requires a valid ISO YYYY-MM-DD calendar date"
            invocationHistoryRepository.recordFailure(
                invocation,
                InvocationErrorCategory.INVALID_ARGUMENT,
                message,
            )
            throw AppFunctionInvalidArgumentException(message)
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
            val result = repository.searchTodos(query).toQueryResult()
            invocationHistoryRepository.recordSuccess(
                invocation,
                result.todos.map(TodoFunctionResult::toInvocationTodo),
                result.count,
            )
            result
        } catch (error: InvalidSearchQuery) {
            val message = error.message ?: "searchTodos requires a nonblank query"
            invocationHistoryRepository.recordFailure(
                invocation,
                InvocationErrorCategory.INVALID_ARGUMENT,
                message,
            )
            throw AppFunctionInvalidArgumentException(message)
        }
    }
}

private fun TodoFunctionResult.toInvocationTodo(): InvocationTodo = InvocationTodo(
    todoId = todoId,
    description = description,
    dueDate = dueDate,
    completed = completed,
)
