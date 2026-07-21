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

enum class TodoMutationOrigin {
    USER,
    APP_FUNCTION,
}

enum class TodoMutationOperation {
    COMPLETE,
    RESCHEDULE,
    DELETE,
}

data class TodoMutationEvent(
    val operation: TodoMutationOperation,
    val todo: Todo,
    val origin: TodoMutationOrigin,
)

class TodoNotFound(val todoId: String) :
    NoSuchElementException("Todo not found for ID: $todoId")

class InvalidDescription : TodoValidationException("Description must not be blank")
