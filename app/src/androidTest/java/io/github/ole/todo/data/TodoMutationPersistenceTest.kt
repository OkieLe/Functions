package io.github.ole.todo.data

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import io.github.ole.todo.data.local.TodoDatabase
import io.github.ole.todo.domain.Todo
import io.github.ole.todo.domain.TodoRepository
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
