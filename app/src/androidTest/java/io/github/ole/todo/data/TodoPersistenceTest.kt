package io.github.ole.todo.data

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import io.github.ole.todo.data.local.TodoDatabase
import io.github.ole.todo.domain.InvalidDescription
import io.github.ole.todo.domain.InvalidDueDate
import io.github.ole.todo.domain.TodoRepository
import java.util.UUID
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.fail
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class TodoPersistenceTest {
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
    fun duplicateDescriptionsReceiveDistinctOpaqueIds() = withDatabase { database ->
        val repository = TodoRepository(database.todoDao())

        val first = repository.createTodo("Same description", "2026-07-21")
        val second = repository.createTodo("Same description", "2026-07-21")

        assertNotEquals(first.id, second.id)
        UUID.fromString(first.id)
        UUID.fromString(second.id)
        assertEquals(2, database.todoDao().count())
        assertFalse(first.completed)
        assertFalse(second.completed)
    }

    @Test
    fun invalidInputsLeaveRowCountUnchanged() = withDatabase { database ->
        val repository = TodoRepository(database.todoDao())
        repository.createTodo("Valid", "2026-07-21")

        expectFailure<InvalidDescription> {
            repository.createTodo("   ", "2026-07-22")
        }
        expectFailure<InvalidDueDate> {
            repository.createTodo("Impossible date", "2026-02-30")
        }
        expectFailure<InvalidDueDate> {
            repository.createTodo("Malformed date", "2026-2-03")
        }

        assertEquals(1, database.todoDao().count())
    }

    @Test
    fun closingAndReopeningFilePreservesFieldsAndCanonicalOrder() = runBlocking {
        val databaseName = newDatabaseName()
        val ids = listOf("id-b", "id-c", "id-a").iterator()
        val firstDatabase = TodoDatabase.open(context, databaseName)
        try {
            val repository = TodoRepository(firstDatabase.todoDao()) { ids.next() }
            repository.createTodo("Later", "2026-08-01")
            repository.createTodo("Same date second", "2026-07-21")
            repository.createTodo("Same date first", "2026-07-21")
        } finally {
            firstDatabase.close()
        }

        val reopenedDatabase = TodoDatabase.open(context, databaseName)
        try {
            val restored = TodoRepository(reopenedDatabase.todoDao()).observeTodos().first()

            assertEquals(listOf("id-a", "id-c", "id-b"), restored.map { it.id })
            assertEquals(
                listOf("Same date first", "Same date second", "Later"),
                restored.map { it.description },
            )
            assertEquals(
                listOf("2026-07-21", "2026-07-21", "2026-08-01"),
                restored.map { it.dueDate.toString() },
            )
            assertEquals(listOf(false, false, false), restored.map { it.completed })
        } finally {
            reopenedDatabase.close()
        }
    }

    private fun withDatabase(block: suspend (TodoDatabase) -> Unit) = runBlocking {
        val database = TodoDatabase.open(context, newDatabaseName())
        try {
            block(database)
        } finally {
            database.close()
        }
    }

    private fun newDatabaseName(): String = "todo-persistence-${UUID.randomUUID()}.db".also {
        databaseNames += it
    }

    private suspend inline fun <reified T : Throwable> expectFailure(
        crossinline block: suspend () -> Unit,
    ) {
        try {
            block()
            fail("Expected ${T::class.java.simpleName}")
        } catch (error: Throwable) {
            if (error !is T) throw error
        }
    }
}
