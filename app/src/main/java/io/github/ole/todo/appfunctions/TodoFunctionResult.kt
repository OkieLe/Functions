package io.github.ole.todo.appfunctions

import androidx.appfunctions.AppFunctionInstruction
import androidx.appfunctions.AppFunctionSerializable
import io.github.ole.todo.domain.Todo

@AppFunctionSerializable
@AppFunctionInstruction(TodoFunctionContract.TODO_RESULT_TYPE_DESCRIPTION)
data class TodoFunctionResult(
    @param:AppFunctionInstruction(TodoFunctionContract.TODO_ID_FIELD_DESCRIPTION)
    val todoId: String,
    @param:AppFunctionInstruction(TodoFunctionContract.DESCRIPTION_FIELD_DESCRIPTION)
    val description: String,
    @param:AppFunctionInstruction(TodoFunctionContract.DUE_DATE_FIELD_DESCRIPTION)
    val dueDate: String,
    @param:AppFunctionInstruction(TodoFunctionContract.COMPLETED_FIELD_DESCRIPTION)
    val completed: Boolean,
)

internal fun Todo.toFunctionResult(): TodoFunctionResult = TodoFunctionResult(
    todoId = id,
    description = description,
    dueDate = dueDate.toString(),
    completed = completed,
)
