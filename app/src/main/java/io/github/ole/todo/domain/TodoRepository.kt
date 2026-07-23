package io.github.ole.todo.domain

import io.github.ole.todo.data.local.TodoDao
import io.github.ole.todo.data.local.toDomain
import io.github.ole.todo.data.local.toEntity
import java.util.UUID
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.map

class TodoRepository(
    private val todoDao: TodoDao,
    private val idFactory: () -> String = { UUID.randomUUID().toString() },
) {
    private val mutableCreatedEvents = MutableSharedFlow<TodoCreatedEvent>(
        replay = 0,
        extraBufferCapacity = 1,
    )
    private val mutableMutationEvents = MutableSharedFlow<TodoMutationEvent>(
        replay = 0,
        extraBufferCapacity = 1,
    )
    private val mutableQueryEvents = MutableSharedFlow<TodoQueryEvent>(
        replay = 0,
        extraBufferCapacity = 1,
    )
    private val mutableAppFunctionFailureEvents = MutableSharedFlow<TodoAppFunctionFailureEvent>(
        replay = 0,
        extraBufferCapacity = 1,
    )

    val createdEvents = mutableCreatedEvents.asSharedFlow()
    val mutationEvents = mutableMutationEvents.asSharedFlow()
    val queryEvents = mutableQueryEvents.asSharedFlow()
    val appFunctionFailureEvents = mutableAppFunctionFailureEvents.asSharedFlow()

    fun observeTodos(): Flow<List<Todo>> = todoDao.observeAll().map { entities ->
        entities.map { it.toDomain() }
    }

    suspend fun createTodo(
        description: String,
        dueDate: String,
        origin: TodoCreationOrigin = TodoCreationOrigin.USER,
    ): Todo {
        val todo = createTodoDurably(description, dueDate)
        publishCreated(todo, origin)
        return todo
    }

    suspend fun createTodoDurably(
        description: String,
        dueDate: String,
    ): Todo {
        val canonicalDescription = description.trim()
        if (canonicalDescription.isBlank()) {
            throw InvalidDescription()
        }

        val canonicalDueDate = TodoDate.parse(dueDate)
        val todo = Todo(
            id = idFactory(),
            description = canonicalDescription,
            dueDate = canonicalDueDate,
            completed = false,
        )

        todoDao.create(todo.toEntity())
        return todo
    }

    suspend fun publishCreated(
        todo: Todo,
        origin: TodoCreationOrigin,
    ) {
        mutableCreatedEvents.emit(TodoCreatedEvent(todo.id, origin))
    }

    suspend fun completeTodo(
        todoId: String,
        origin: TodoMutationOrigin = TodoMutationOrigin.USER,
    ): Todo {
        val completed = completeTodoDurably(todoId)
        publishMutation(TodoMutationOperation.COMPLETE, completed, origin)
        return completed
    }

    suspend fun completeTodoDurably(todoId: String): Todo {
        val completed = todoDao.completeById(todoId)?.toDomain() ?: throw TodoNotFound(todoId)
        return completed
    }

    suspend fun changeTodoDueDate(
        todoId: String,
        dueDate: String,
        origin: TodoMutationOrigin = TodoMutationOrigin.USER,
    ): Todo {
        val rescheduled = changeTodoDueDateDurably(todoId, dueDate)
        publishMutation(TodoMutationOperation.RESCHEDULE, rescheduled, origin)
        return rescheduled
    }

    suspend fun changeTodoDueDateDurably(
        todoId: String,
        dueDate: String,
    ): Todo {
        val canonicalDueDate = TodoDate.parse(dueDate)
        val rescheduled = todoDao.rescheduleById(todoId, canonicalDueDate.toString())
            ?.toDomain()
            ?: throw TodoNotFound(todoId)
        return rescheduled
    }

    suspend fun deleteTodo(
        todoId: String,
        origin: TodoMutationOrigin = TodoMutationOrigin.USER,
    ): Todo {
        val deleted = deleteTodoDurably(todoId)
        publishMutation(TodoMutationOperation.DELETE, deleted, origin)
        return deleted
    }

    suspend fun deleteTodoDurably(todoId: String): Todo {
        val deleted = todoDao.deleteById(todoId)?.toDomain() ?: throw TodoNotFound(todoId)
        return deleted
    }

    suspend fun publishMutation(
        operation: TodoMutationOperation,
        todo: Todo,
        origin: TodoMutationOrigin,
    ) {
        mutableMutationEvents.emit(
            TodoMutationEvent(
                operation = operation,
                todo = todo,
                origin = origin,
            ),
        )
    }

    suspend fun publishAppFunctionFailure(event: TodoAppFunctionFailureEvent) {
        mutableAppFunctionFailureEvents.emit(event)
    }

    suspend fun listTodosBefore(date: String): List<Todo> {
        val todos = listTodosBeforeDurably(date)
        publishQuerySuccess(TodoQueryOperation.LIST_TODOS_BEFORE, todos.size)
        return todos
    }

    suspend fun listTodosBeforeDurably(date: String): List<Todo> {
        val exclusiveDate = try {
            TodoDate.parse(date)
        } catch (error: InvalidDueDate) {
            mutableQueryEvents.emit(
                TodoQueryEvent(
                    operation = TodoQueryOperation.LIST_TODOS_BEFORE,
                    outcome = TodoQueryOutcome.InvalidDate,
                ),
            )
            throw error
        }

        return todoDao.listPendingBefore(exclusiveDate.toString()).map { it.toDomain() }
    }

    suspend fun searchTodos(query: String): List<Todo> {
        val todos = searchTodosDurably(query)
        publishQuerySuccess(TodoQueryOperation.SEARCH_TODOS, todos.size)
        return todos
    }

    suspend fun searchTodosDurably(query: String): List<Todo> {
        val canonicalQuery = query.trim()
        if (canonicalQuery.isBlank()) {
            mutableQueryEvents.emit(
                TodoQueryEvent(
                    operation = TodoQueryOperation.SEARCH_TODOS,
                    outcome = TodoQueryOutcome.InvalidQuery,
                ),
            )
            throw InvalidSearchQuery()
        }

        return todoDao.listAllOrdered()
            .map { it.toDomain() }
            .filter { todo -> TodoSearchText.contains(todo.description, canonicalQuery) }
    }

    suspend fun publishQuerySuccess(
        operation: TodoQueryOperation,
        resultCount: Int,
    ) {
        mutableQueryEvents.emit(
            TodoQueryEvent(
                operation = operation,
                outcome = TodoQueryOutcome.Success(resultCount),
            ),
        )
    }
}
