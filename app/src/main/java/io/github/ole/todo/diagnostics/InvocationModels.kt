package io.github.ole.todo.diagnostics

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
    val functionName: String,
    val capturedAtMillis: Long,
    val inputs: List<InvocationInput>,
)

data class InvocationRecord(
    val invocationId: String,
    val functionName: String,
    val status: InvocationStatus,
    val capturedAtMillis: Long,
    val inputs: List<InvocationInput>,
    val resultTodos: List<InvocationTodo>,
    val resultCount: Int?,
    val errorCategory: InvocationErrorCategory?,
    val errorMessage: String?,
)
