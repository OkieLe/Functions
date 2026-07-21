package io.github.ole.todo.domain

data class Todo(
    val id: String,
    val description: String,
    val dueDate: TodoDate,
    val completed: Boolean,
)

enum class TodoCreationOrigin {
    USER,
    APP_FUNCTION,
}

data class TodoCreatedEvent(
    val todoId: String,
    val origin: TodoCreationOrigin,
)

class InvalidDescription : TodoValidationException("Description must not be blank")
