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

enum class TodoAppFunctionFailureOperation {
    CREATE,
    COMPLETE,
    RESCHEDULE,
    DELETE,
}

enum class TodoAppFunctionFailureReason {
    INVALID_ARGUMENT,
    ELEMENT_NOT_FOUND,
}

data class TodoAppFunctionFailureEvent(
    val operation: TodoAppFunctionFailureOperation,
    val reason: TodoAppFunctionFailureReason,
)

enum class TodoQueryOperation {
    LIST_TODOS_BEFORE,
    SEARCH_TODOS,
}

sealed interface TodoQueryOutcome {
    data class Success(val count: Int) : TodoQueryOutcome

    data object InvalidDate : TodoQueryOutcome

    data object InvalidQuery : TodoQueryOutcome
}

data class TodoQueryEvent(
    val operation: TodoQueryOperation,
    val outcome: TodoQueryOutcome,
)

class TodoNotFound(val todoId: String) :
    NoSuchElementException("Todo not found for ID: $todoId")

class InvalidDescription : TodoValidationException("Description must not be blank")

class InvalidSearchQuery : TodoValidationException("Search query must not be blank")
