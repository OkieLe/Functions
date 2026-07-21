package io.github.ole.todo.appfunctions

import androidx.appfunctions.AppFunctionInstruction
import androidx.appfunctions.AppFunctionSerializable
import io.github.ole.todo.domain.Todo

@AppFunctionSerializable
@AppFunctionInstruction("A persisted Todo snapshot returned after creation or mutation.")
data class TodoFunctionResult(
    @param:AppFunctionInstruction("Opaque stable ID used to address this Todo.")
    val todoId: String,
    @param:AppFunctionInstruction("The persisted Todo description.")
    val description: String,
    @param:AppFunctionInstruction("Calendar due date in ISO YYYY-MM-DD format.")
    val dueDate: String,
    @param:AppFunctionInstruction("Whether the Todo is completed.")
    val completed: Boolean,
)

internal fun Todo.toFunctionResult(): TodoFunctionResult = TodoFunctionResult(
    todoId = id,
    description = description,
    dueDate = dueDate.toString(),
    completed = completed,
)
