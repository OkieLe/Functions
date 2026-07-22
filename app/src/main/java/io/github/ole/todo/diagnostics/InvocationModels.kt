package io.github.ole.todo.diagnostics

enum class InvocationFunction(val functionName: String) {
    CREATE_TODO("createTodo"),
    COMPLETE_TODO("completeTodo"),
    DELETE_TODO("deleteTodo"),
    CHANGE_TODO_DUE_DATE("changeTodoDueDate"),
    LIST_TODOS_BEFORE("listTodosBefore"),
    SEARCH_TODOS("searchTodos"),
    ;

    companion object {
        fun fromFunctionName(functionName: String): InvocationFunction =
            entries.single { it.functionName == functionName }
    }
}

enum class InvocationStatus {
    SUCCESS,
    FAILURE,
}

enum class InvocationErrorCategory {
    INVALID_ARGUMENT,
    ELEMENT_NOT_FOUND,
}

data class InvocationInput(
    val name: String,
    val value: String,
)

data class InvocationTodo(
    val todoId: String,
    val description: String,
    val dueDate: String,
    val completed: Boolean,
)

data class InvocationDraft(
    val invocationId: String,
    val function: InvocationFunction,
    val capturedAtMillis: Long,
    val inputs: List<InvocationInput>,
)

data class InvocationRecord(
    val invocationId: String,
    val function: InvocationFunction,
    val status: InvocationStatus,
    val capturedAtMillis: Long,
    val inputs: List<InvocationInput>,
    val resultTodos: List<InvocationTodo>,
    val resultCount: Int?,
    val errorCategory: InvocationErrorCategory?,
    val errorMessage: String?,
) {
    val functionName: String
        get() = function.functionName
}
