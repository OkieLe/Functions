package io.github.ole.todo.appfunctions

import androidx.test.core.app.ApplicationProvider
import io.github.ole.todo.TodoApplication
import io.github.ole.todo.domain.InvalidDueDate
import io.github.ole.todo.domain.InvalidSearchQuery
import io.github.ole.todo.domain.TodoQueryEvent
import io.github.ole.todo.domain.TodoQueryOperation
import io.github.ole.todo.domain.TodoQueryOutcome
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.async
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.take
import kotlinx.coroutines.flow.toList
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertThrows
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36], application = TodoApplication::class)
@OptIn(ExperimentalCoroutinesApi::class)
class TodoQueryReactiveTest {
    private val application: TodoApplication = ApplicationProvider.getApplicationContext()

    @Before
    fun setUp() = runTest {
        withContext(Dispatchers.IO) { application.database.clearAllTables() }
    }

    @After
    fun tearDown() {
        application.database.close()
    }

    @Test
    fun `success and invalid deadline events are sequential sanitized and count results`() = runTest {
        application.todoRepository.createTodo("Before", "2026-07-20")
        application.todoRepository.createTodo("Later", "2026-07-23")
        val dispatcher = UnconfinedTestDispatcher(testScheduler)
        val events = async(dispatcher) { application.todoRepository.queryEvents.take(3).toList() }

        application.todoRepository.listTodosBefore("2026-07-22")
        application.todoRepository.listTodosBefore("2026-07-19")
        assertThrows(InvalidDueDate::class.java) {
            kotlinx.coroutines.runBlocking {
                application.todoRepository.listTodosBefore("2026-02-30")
            }
        }

        val delivered = events.await()
        assertEquals(
            listOf(
                TodoQueryEvent(TodoQueryOperation.LIST_TODOS_BEFORE, TodoQueryOutcome.Success(1)),
                TodoQueryEvent(TodoQueryOperation.LIST_TODOS_BEFORE, TodoQueryOutcome.Success(0)),
                TodoQueryEvent(TodoQueryOperation.LIST_TODOS_BEFORE, TodoQueryOutcome.InvalidDate),
            ),
            delivered,
        )
        assertFalse(delivered.toString().contains("2026-02-30"))
        assertEquals(
            setOf("operation", "outcome"),
            TodoQueryEvent::class.java.declaredFields
                .filterNot { it.isSynthetic || it.name.startsWith("$") }
                .map { it.name }
                .toSet(),
        )
    }

    @Test
    fun `new collector receives no historical deadline query event`() = runTest {
        application.todoRepository.listTodosBefore("2026-07-22")

        val replayed = withTimeoutOrNull(1) { application.todoRepository.queryEvents.first() }

        assertNull(replayed)
    }

    @Test
    fun `search success and blank failure events are sequential sanitized and count results`() = runTest {
        application.todoRepository.createTodo("private needle", "2026-07-20")
        val dispatcher = UnconfinedTestDispatcher(testScheduler)
        val events = async(dispatcher) { application.todoRepository.queryEvents.take(3).toList() }

        application.todoRepository.searchTodos("private needle")
        application.todoRepository.searchTodos("missing")
        assertThrows(InvalidSearchQuery::class.java) {
            kotlinx.coroutines.runBlocking { application.todoRepository.searchTodos(" \t\n ") }
        }

        val delivered = events.await()
        assertEquals(
            listOf(
                TodoQueryEvent(TodoQueryOperation.SEARCH_TODOS, TodoQueryOutcome.Success(1)),
                TodoQueryEvent(TodoQueryOperation.SEARCH_TODOS, TodoQueryOutcome.Success(0)),
                TodoQueryEvent(TodoQueryOperation.SEARCH_TODOS, TodoQueryOutcome.InvalidQuery),
            ),
            delivered,
        )
        assertFalse(delivered.toString().contains("private needle"))
    }

    @Test
    fun `new collector receives no historical search event`() = runTest {
        application.todoRepository.searchTodos("missing")

        val replayed = withTimeoutOrNull(1) { application.todoRepository.queryEvents.first() }

        assertNull(replayed)
    }

}
