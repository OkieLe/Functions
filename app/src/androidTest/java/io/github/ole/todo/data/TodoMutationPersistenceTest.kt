package io.github.ole.todo.data

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import io.github.ole.todo.data.local.TodoDatabase
import io.github.ole.todo.domain.Todo
import io.github.ole.todo.domain.TodoRepository
import io.github.ole.todo.domain.TodoMutationOrigin
import java.util.UUID
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Assert.fail
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class TodoMutationPersistenceTest {
    private lateinit var context: Context
    private val databaseNames = mutableSetOf<String>()

    @Before
    fun setUp() {
        context = ApplicationProvider.getApplicationContext()
    }

    @After
    fun tearDown() {
        databaseNames.forEach(context::deleteDatabase)
    }

    @Test
    fun completionMutatesOnlyTheSuppliedStableIdAndSurvivesReopen() = runBlocking {
        val databaseName = newDatabaseName()
        val firstDatabase = TodoDatabase.open(context, databaseName)
        val target: Todo
        val untouched: Todo
        try {
            val ids = listOf("target-id", "untouched-id").iterator()
            val repository = TodoRepository(firstDatabase.todoDao()) { ids.next() }
            target = repository.createTodo("Duplicate", "2026-07-21")
            untouched = repository.createTodo("Duplicate", "2026-07-21")

            val completed = repository.completeTodo(target.id)

            assertEquals(target.copy(completed = true), completed)
            assertEquals(
                listOf(target.copy(completed = true), untouched),
                repository.observeTodos().first(),
            )
        } finally {
            firstDatabase.close()
        }

        val reopenedDatabase = TodoDatabase.open(context, databaseName)
        try {
            assertEquals(
                listOf(target.copy(completed = true), untouched),
                TodoRepository(reopenedDatabase.todoDao()).observeTodos().first(),
            )
        } finally {
            reopenedDatabase.close()
        }
    }

    @Test
    fun repeatedCompletionReturnsUnchangedSnapshotAndUnknownIdChangesNothing() = withDatabase { database ->
        val ids = listOf("first-id", "second-id").iterator()
        val repository = TodoRepository(database.todoDao()) { ids.next() }
        val first = repository.createTodo("First", "2026-07-21")
        val second = repository.createTodo("Second", "2026-07-22")
        val completed = repository.completeTodo(first.id)

        assertEquals(completed, repository.completeTodo(first.id))
        assertEquals(listOf(completed, second), repository.observeTodos().first())

        val failure = expectFailure {
            repository.completeTodo("missing-id")
        }
        assertEquals("TodoNotFound", failure::class.java.simpleName)
        assertTrue(failure.message.orEmpty().contains("missing-id"))
        assertEquals(listOf(completed, second), repository.observeTodos().first())
    }

    @Test
    fun rescheduleMutatesOnlyTheSuppliedStableIdAndSurvivesReopen() = runBlocking {
        val databaseName = newDatabaseName()
        val firstDatabase = TodoDatabase.open(context, databaseName)
        val pending: Todo
        val completed: Todo
        val untouched: Todo
        try {
            val ids = listOf("pending-id", "completed-id", "untouched-id").iterator()
            val repository = TodoRepository(firstDatabase.todoDao()) { ids.next() }
            pending = repository.createTodo("Duplicate", "2026-07-21")
            completed = repository.completeTodo(
                repository.createTodo("Duplicate", "2026-07-22").id,
            )
            untouched = repository.createTodo("Duplicate", "2026-07-23")

            assertEquals(
                pending.copy(dueDate = io.github.ole.todo.domain.TodoDate.parse("2026-08-01")),
                repository.changeTodoDueDate(pending.id, "2026-08-01"),
            )
            val movedCompleted = repository.changeTodoDueDate(completed.id, "2026-07-20")
            assertEquals(
                completed.copy(dueDate = io.github.ole.todo.domain.TodoDate.parse("2026-07-20")),
                movedCompleted,
            )
            assertEquals(movedCompleted, repository.changeTodoDueDate(completed.id, "2026-07-20"))
            assertEquals(
                listOf(movedCompleted, untouched, pending.copy(dueDate = io.github.ole.todo.domain.TodoDate.parse("2026-08-01"))),
                repository.observeTodos().first(),
            )
        } finally {
            firstDatabase.close()
        }

        val reopenedDatabase = TodoDatabase.open(context, databaseName)
        try {
            assertEquals(
                listOf("completed-id", "untouched-id", "pending-id"),
                TodoRepository(reopenedDatabase.todoDao()).observeTodos().first().map(Todo::id),
            )
        } finally {
            reopenedDatabase.close()
        }
    }

    @Test
    fun invalidDateAndUnknownReschedulePreserveEveryRow() = withDatabase { database ->
        val repository = TodoRepository(database.todoDao()) { "target-id" }
        val target = repository.createTodo("Target", "2026-07-21")
        val before = repository.observeTodos().first()

        assertEquals("InvalidDueDate", expectFailure {
            repository.changeTodoDueDate(target.id, "2026-02-30")
        }::class.java.simpleName)
        assertEquals(before, repository.observeTodos().first())

        assertEquals("TodoNotFound", expectFailure {
            repository.changeTodoDueDate("missing-id", "2026-08-01")
        }::class.java.simpleName)
        assertEquals(before, repository.observeTodos().first())
    }

    @Test
    fun deleteReturnsPreDeleteSnapshotAndRemovesOnlyTheSuppliedStableId() = withDatabase { database ->
        val ids = listOf("target-id", "untouched-id").iterator()
        val repository = TodoRepository(database.todoDao()) { ids.next() }
        val target = repository.createTodo("Duplicate", "2026-07-21")
        val untouched = repository.createTodo("Duplicate", "2026-07-21")

        assertEquals(target, repository.deleteTodo(target.id))
        assertEquals(listOf(untouched), repository.observeTodos().first())
        assertEquals("TodoNotFound", expectFailure {
            repository.deleteTodo("missing-id")
        }::class.java.simpleName)
        assertEquals(listOf(untouched), repository.observeTodos().first())
    }

    private fun withDatabase(block: suspend (TodoDatabase) -> Unit) = runBlocking {
        val database = TodoDatabase.open(context, newDatabaseName())
        try {
            block(database)
        } finally {
            database.close()
        }
    }

    private fun newDatabaseName(): String = "todo-mutation-${UUID.randomUUID()}.db".also {
        databaseNames += it
    }

    private suspend fun expectFailure(block: suspend () -> Unit): Throwable = try {
        block()
        fail("Expected completion to fail")
        error("unreachable")
    } catch (error: Throwable) {
        error
    }
}

// Compile-safe RED seams: production member functions shadow these extensions as soon as
// the lifecycle mutations are implemented in Task 02-02-02.
private suspend fun TodoRepository.changeTodoDueDate(
    todoId: String,
    dueDate: String,
    origin: TodoMutationOrigin = TodoMutationOrigin.USER,
): Todo = error("changeTodoDueDate is not implemented: $todoId $dueDate $origin")

private suspend fun TodoRepository.deleteTodo(
    todoId: String,
    origin: TodoMutationOrigin = TodoMutationOrigin.USER,
): Todo = error("deleteTodo is not implemented: $todoId $origin")
