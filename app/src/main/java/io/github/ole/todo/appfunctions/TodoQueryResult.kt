package io.github.ole.todo.appfunctions

import androidx.appfunctions.AppFunctionInstruction
import androidx.appfunctions.AppFunctionSerializable
import io.github.ole.todo.domain.Todo

@AppFunctionSerializable
@AppFunctionInstruction(TodoFunctionContract.QUERY_RESULT_TYPE_DESCRIPTION)
data class TodoQueryResult(
    @param:AppFunctionInstruction(TodoFunctionContract.TODOS_FIELD_DESCRIPTION)
    val todos: List<TodoFunctionResult>,
    @param:AppFunctionInstruction(TodoFunctionContract.COUNT_FIELD_DESCRIPTION)
    val count: Int,
)

internal fun List<Todo>.toQueryResult(): TodoQueryResult {
    val snapshots = map(Todo::toFunctionResult)
    return TodoQueryResult(todos = snapshots, count = snapshots.size)
}
