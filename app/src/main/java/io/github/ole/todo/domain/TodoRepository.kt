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

    val createdEvents = mutableCreatedEvents.asSharedFlow()
    val mutationEvents = mutableMutationEvents.asSharedFlow()
    val queryEvents = mutableQueryEvents.asSharedFlow()

    fun observeTodos(): Flow<List<Todo>> = todoDao.observeAll().map { entities ->
        entities.map { it.toDomain() }
    }

    suspend fun createTodo(
        description: String,
        dueDate: String,
        origin: TodoCreationOrigin = TodoCreationOrigin.USER,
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
        mutableCreatedEvents.emit(TodoCreatedEvent(todo.id, origin))
        return todo
    }

    suspend fun completeTodo(
        todoId: String,
        origin: TodoMutationOrigin = TodoMutationOrigin.USER,
    ): Todo {
        val completed = todoDao.completeById(todoId)?.toDomain() ?: throw TodoNotFound(todoId)
        mutableMutationEvents.emit(
            TodoMutationEvent(
                operation = TodoMutationOperation.COMPLETE,
                todo = completed,
                origin = origin,
            ),
        )
        return completed
    }

    suspend fun changeTodoDueDate(
        todoId: String,
        dueDate: String,
        origin: TodoMutationOrigin = TodoMutationOrigin.USER,
    ): Todo {
        val canonicalDueDate = TodoDate.parse(dueDate)
        val rescheduled = todoDao.rescheduleById(todoId, canonicalDueDate.toString())
            ?.toDomain()
            ?: throw TodoNotFound(todoId)
        mutableMutationEvents.emit(
            TodoMutationEvent(
                operation = TodoMutationOperation.RESCHEDULE,
                todo = rescheduled,
                origin = origin,
            ),
        )
        return rescheduled
    }

    suspend fun deleteTodo(
        todoId: String,
        origin: TodoMutationOrigin = TodoMutationOrigin.USER,
    ): Todo {
        val deleted = todoDao.deleteById(todoId)?.toDomain() ?: throw TodoNotFound(todoId)
        mutableMutationEvents.emit(
            TodoMutationEvent(
                operation = TodoMutationOperation.DELETE,
                todo = deleted,
                origin = origin,
            ),
        )
        return deleted
    }

    suspend fun listTodosBefore(date: String): List<Todo> {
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

        val todos = todoDao.listPendingBefore(exclusiveDate.toString()).map { it.toDomain() }
        mutableQueryEvents.emit(
            TodoQueryEvent(
                operation = TodoQueryOperation.LIST_TODOS_BEFORE,
                outcome = TodoQueryOutcome.Success(todos.size),
            ),
        )
        return todos
    }

    suspend fun searchTodos(query: String): List<Todo> {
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

        val todos = todoDao.listAllOrdered()
            .map { it.toDomain() }
            .filter { todo -> TodoSearchText.contains(todo.description, canonicalQuery) }
        mutableQueryEvents.emit(
            TodoQueryEvent(
                operation = TodoQueryOperation.SEARCH_TODOS,
                outcome = TodoQueryOutcome.Success(todos.size),
            ),
        )
        return todos
    }
}
