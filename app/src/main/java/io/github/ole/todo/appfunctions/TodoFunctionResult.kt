package io.github.ole.todo.appfunctions

import androidx.appfunctions.AppFunctionInstruction
import androidx.appfunctions.AppFunctionSerializable
import io.github.ole.todo.domain.Todo

@AppFunctionSerializable
@AppFunctionInstruction("A persisted Todo returned after creation.")
data class TodoFunctionResult(
    @AppFunctionInstruction("Opaque stable ID used to address this Todo.")
    val todoId: String,
    @AppFunctionInstruction("The persisted Todo description.")
    val description: String,
    @AppFunctionInstruction("Calendar due date in ISO YYYY-MM-DD format.")
    val dueDate: String,
    @AppFunctionInstruction("Whether the Todo is completed.")
    val completed: Boolean,
)

internal fun Todo.toFunctionResult(): TodoFunctionResult = TodoFunctionResult(
    todoId = id,
    description = description,
    dueDate = dueDate.toString(),
    completed = completed,
)
