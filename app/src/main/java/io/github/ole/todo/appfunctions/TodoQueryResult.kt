package io.github.ole.todo.appfunctions

import androidx.appfunctions.AppFunctionInstruction
import androidx.appfunctions.AppFunctionSerializable
import io.github.ole.todo.domain.Todo

@AppFunctionSerializable
@AppFunctionInstruction("The deterministic result of a Todo query.")
data class TodoQueryResult(
    @param:AppFunctionInstruction(
        "Full matching Todo snapshots in due-date-then-ID order; empty when nothing matches.",
    )
    val todos: List<TodoFunctionResult>,
    @param:AppFunctionInstruction("Number of matching Todos; always equal to todos.size.")
    val count: Int,
)

internal fun List<Todo>.toQueryResult(): TodoQueryResult {
    val snapshots = map(Todo::toFunctionResult)
    return TodoQueryResult(todos = snapshots, count = snapshots.size)
}
