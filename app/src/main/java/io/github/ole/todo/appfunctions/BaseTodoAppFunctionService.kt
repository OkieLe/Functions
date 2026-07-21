package io.github.ole.todo.appfunctions

import androidx.appfunctions.AppFunction
import androidx.appfunctions.AppFunctionInstruction
import androidx.appfunctions.AppFunctionInvalidArgumentException
import androidx.appfunctions.AppFunctionService
import androidx.appfunctions.AppFunctionServiceEntryPoint
import io.github.ole.todo.TodoApplication
import io.github.ole.todo.domain.TodoCreationOrigin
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
}
