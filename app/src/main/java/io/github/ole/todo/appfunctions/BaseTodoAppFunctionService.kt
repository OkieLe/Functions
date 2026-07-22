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

@AppFunctionServiceEntryPoint(
    serviceName = "TodoAppFunctionService",
    appFunctionXmlFileName = "todo_app_functions",
)
abstract class BaseTodoAppFunctionService : AppFunctionService() {
    private val repository: TodoRepository
        get() = (application as TodoApplication).todoRepository

    @AppFunction
    @AppFunctionInstruction(TodoFunctionContract.CREATE_INSTRUCTION)
    suspend fun createTodo(
        @AppFunctionInstruction(TodoFunctionContract.DESCRIPTION_PARAMETER_DESCRIPTION)
        description: String,
        @AppFunctionInstruction(TodoFunctionContract.DUE_DATE_PARAMETER_DESCRIPTION)
        dueDate: String,
    ): @AppFunctionInstruction(TodoFunctionContract.CREATE_RESULT_DESCRIPTION)
    TodoFunctionResult = try {
        repository.createTodo(
            description = description,
            dueDate = dueDate,
            origin = TodoCreationOrigin.APP_FUNCTION,
        ).toFunctionResult()
    } catch (error: TodoValidationException) {
        throw AppFunctionInvalidArgumentException(
            error.message ?: "Invalid Todo input",
        )
    }

    /** Completes the Todo addressed by [todoId]. */
    @AppFunction
    @AppFunctionInstruction(TodoFunctionContract.COMPLETE_INSTRUCTION)
    suspend fun completeTodo(
        @AppFunctionInstruction(TodoFunctionContract.TODO_ID_PARAMETER_DESCRIPTION)
        todoId: String,
    ): @AppFunctionInstruction(TodoFunctionContract.COMPLETE_RESULT_DESCRIPTION)
    TodoFunctionResult = try {
        repository.completeTodo(
            todoId = todoId,
            origin = TodoMutationOrigin.APP_FUNCTION,
        ).toFunctionResult()
    } catch (error: TodoNotFound) {
        throw AppFunctionElementNotFoundException(error.message ?: "Todo not found: $todoId")
    }

    /** Permanently deletes the Todo addressed by [todoId] without confirmation. */
    @AppFunction
    @AppFunctionInstruction(TodoFunctionContract.DELETE_INSTRUCTION)
    suspend fun deleteTodo(
        @AppFunctionInstruction(TodoFunctionContract.TODO_ID_PARAMETER_DESCRIPTION)
        todoId: String,
    ): @AppFunctionInstruction(TodoFunctionContract.DELETE_RESULT_DESCRIPTION)
    TodoFunctionResult = try {
        repository.deleteTodo(
            todoId = todoId,
            origin = TodoMutationOrigin.APP_FUNCTION,
        ).toFunctionResult()
    } catch (error: TodoNotFound) {
        throw AppFunctionElementNotFoundException(error.message ?: "Todo not found: $todoId")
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
    TodoFunctionResult = try {
        repository.changeTodoDueDate(
            todoId = todoId,
            dueDate = dueDate,
            origin = TodoMutationOrigin.APP_FUNCTION,
        ).toFunctionResult()
    } catch (error: TodoNotFound) {
        throw AppFunctionElementNotFoundException(error.message ?: "Todo not found: $todoId")
    } catch (error: TodoValidationException) {
        throw AppFunctionInvalidArgumentException(
            error.message ?: "Invalid Todo due date: $dueDate",
        )
    }

    /** Lists pending Todos due strictly before [date]. */
    @AppFunction
    @AppFunctionInstruction(TodoFunctionContract.LIST_BEFORE_INSTRUCTION)
    suspend fun listTodosBefore(
        @AppFunctionInstruction(TodoFunctionContract.DEADLINE_PARAMETER_DESCRIPTION)
        date: String,
    ): @AppFunctionInstruction(TodoFunctionContract.QUERY_RESULT_DESCRIPTION)
    TodoQueryResult = try {
        repository.listTodosBefore(date).toQueryResult()
    } catch (error: TodoValidationException) {
        throw AppFunctionInvalidArgumentException(
            error.message ?: "listTodosBefore requires a valid ISO YYYY-MM-DD calendar date",
        )
    }

    /** Searches Todo descriptions using literal Unicode-aware partial matching. */
    @AppFunction
    @AppFunctionInstruction(TodoFunctionContract.SEARCH_INSTRUCTION)
    suspend fun searchTodos(
        @AppFunctionInstruction(TodoFunctionContract.QUERY_PARAMETER_DESCRIPTION)
        query: String,
    ): @AppFunctionInstruction(TodoFunctionContract.QUERY_RESULT_DESCRIPTION)
    TodoQueryResult = try {
        repository.searchTodos(query).toQueryResult()
    } catch (error: InvalidSearchQuery) {
        throw AppFunctionInvalidArgumentException(
            error.message ?: "searchTodos requires a nonblank query",
        )
    }
}
