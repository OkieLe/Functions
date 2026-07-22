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
    @AppFunctionInstruction(
        "Creates one pending Todo. Duplicate descriptions are allowed. " +
            "The due date must be a valid ISO YYYY-MM-DD calendar date.",
    )
    suspend fun createTodo(
        @AppFunctionInstruction("Nonblank Todo description.")
        description: String,
        @AppFunctionInstruction("Valid calendar date in ISO YYYY-MM-DD format.")
        dueDate: String,
    ): @AppFunctionInstruction("The newly persisted Todo, including its stable ID.")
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

    /** Lists pending Todos due strictly before [date]. */
    @AppFunction
    @AppFunctionInstruction(
        "Lists pending Todos due strictly before the supplied exclusive calendar date. " +
            "Returns full Todo details including stable IDs in due date then ID order; " +
            "no matches is a successful empty result.",
    )
    suspend fun listTodosBefore(
        @AppFunctionInstruction("Valid exclusive calendar boundary in ISO YYYY-MM-DD format.")
        date: String,
    ): @AppFunctionInstruction("The ordered full Todo snapshots and their count.")
    TodoQueryResult = try {
        repository.listTodosBefore(date).toQueryResult()
    } catch (error: TodoValidationException) {
        throw AppFunctionInvalidArgumentException(
            error.message ?: "listTodosBefore requires a valid ISO YYYY-MM-DD calendar date",
        )
    }

    /** Searches Todo descriptions using literal Unicode-aware partial matching. */
    @AppFunction
    @AppFunctionInstruction(
        "Searches pending and completed Todos by literal Unicode-aware partial description. " +
            "Matching is case-insensitive, accent-sensitive, and locale-independent. " +
            "Returns full Todo details including stable IDs in due date then ID order; " +
            "no matches is a successful empty result.",
    )
    suspend fun searchTodos(
        @AppFunctionInstruction(
            "Nonblank literal partial-description query; only leading and trailing whitespace is ignored.",
        )
        query: String,
    ): @AppFunctionInstruction("The ordered full Todo snapshots and their count.")
    TodoQueryResult = try {
        repository.searchTodos(query).toQueryResult()
    } catch (error: InvalidSearchQuery) {
        throw AppFunctionInvalidArgumentException(
            error.message ?: "searchTodos requires a nonblank query",
        )
    }

    /** Completes the Todo addressed by [todoId]. */
    @AppFunction
    @AppFunctionInstruction(
        "Marks exactly one Todo as completed using its opaque stable ID. " +
            "Calling this for an already-completed Todo succeeds unchanged.",
    )
    suspend fun completeTodo(
        @AppFunctionInstruction("Opaque stable Todo ID returned by creation or a query.")
        todoId: String,
    ): @AppFunctionInstruction("The committed completed Todo, including its stable ID.")
    TodoFunctionResult = try {
        repository.completeTodo(
            todoId = todoId,
            origin = TodoMutationOrigin.APP_FUNCTION,
        ).toFunctionResult()
    } catch (error: TodoNotFound) {
        throw AppFunctionElementNotFoundException(error.message ?: "Todo not found: $todoId")
    }

    /** Changes the calendar due date of the Todo addressed by [todoId]. */
    @AppFunction
    @AppFunctionInstruction(
        "Changes exactly one Todo due date using its opaque stable ID. " +
            "The date must be valid ISO YYYY-MM-DD; the same date succeeds unchanged.",
    )
    suspend fun changeTodoDueDate(
        @AppFunctionInstruction("Opaque stable Todo ID returned by creation or a query.")
        todoId: String,
        @AppFunctionInstruction("New valid calendar date in ISO YYYY-MM-DD format.")
        dueDate: String,
    ): @AppFunctionInstruction("The committed rescheduled Todo, including its stable ID.")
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

    /** Permanently deletes the Todo addressed by [todoId] without confirmation. */
    @AppFunction
    @AppFunctionInstruction(
        "Immediately deletes exactly one Todo using its opaque stable ID. " +
            "An authorized App Function call does not use the UI confirmation dialog.",
    )
    suspend fun deleteTodo(
        @AppFunctionInstruction("Opaque stable Todo ID returned by creation or a query.")
        todoId: String,
    ): @AppFunctionInstruction("The Todo snapshot captured immediately before deletion.")
    TodoFunctionResult = try {
        repository.deleteTodo(
            todoId = todoId,
            origin = TodoMutationOrigin.APP_FUNCTION,
        ).toFunctionResult()
    } catch (error: TodoNotFound) {
        throw AppFunctionElementNotFoundException(error.message ?: "Todo not found: $todoId")
    }
}
