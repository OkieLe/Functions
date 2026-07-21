package io.github.ole.todo.appfunctions

import androidx.test.core.app.ApplicationProvider
import io.github.ole.todo.TodoApplication
import io.github.ole.todo.domain.TodoMutationOperation
import io.github.ole.todo.domain.TodoMutationOrigin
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
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36], application = TodoApplication::class)
@OptIn(ExperimentalCoroutinesApi::class)
class TodoMutationReactiveTest {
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
    fun `successful mutation events carry committed snapshots including idempotent calls`() = runTest {
        val todo = application.todoRepository.createTodo("Event target", "2026-08-20")
        val dispatcher = UnconfinedTestDispatcher(testScheduler)
        val events = async(dispatcher) { application.todoRepository.mutationEvents.take(3).toList() }

        application.todoRepository.completeTodo(todo.id, TodoMutationOrigin.APP_FUNCTION)
        application.todoRepository.completeTodo(todo.id, TodoMutationOrigin.APP_FUNCTION)
        application.todoRepository.changeTodoDueDate(
            todo.id,
            "2026-09-20",
            TodoMutationOrigin.APP_FUNCTION,
        )

        val delivered = events.await()
        assertEquals(
            listOf(
                TodoMutationOperation.COMPLETE,
                TodoMutationOperation.COMPLETE,
                TodoMutationOperation.RESCHEDULE,
            ),
            delivered.map { it.operation },
        )
        assertTrue(delivered.take(2).all { it.todo.completed })
        assertEquals("2026-09-20", delivered.last().todo.dueDate.toString())
        assertTrue(delivered.all { it.todo.id == todo.id && it.origin == TodoMutationOrigin.APP_FUNCTION })
        val persisted = application.todoRepository.observeTodos().first().single()
        assertTrue(persisted.completed)
        assertEquals("2026-09-20", persisted.dueDate.toString())
    }

    @Test
    fun `back to back complete reschedule delete events remain sequential and post commit`() = runTest {
        val todo = application.todoRepository.createTodo("Sequential", "2026-08-21")
        val dispatcher = UnconfinedTestDispatcher(testScheduler)
        val events = async(dispatcher) { application.todoRepository.mutationEvents.take(3).toList() }

        application.todoRepository.completeTodo(todo.id, TodoMutationOrigin.APP_FUNCTION)
        application.todoRepository.changeTodoDueDate(
            todo.id,
            "2026-09-21",
            TodoMutationOrigin.APP_FUNCTION,
        )
        application.todoRepository.deleteTodo(todo.id, TodoMutationOrigin.APP_FUNCTION)

        val delivered = events.await()
        assertEquals(
            listOf(
                TodoMutationOperation.COMPLETE,
                TodoMutationOperation.RESCHEDULE,
                TodoMutationOperation.DELETE,
            ),
            delivered.map { it.operation },
        )
        assertEquals("2026-09-21", delivered[1].todo.dueDate.toString())
        assertEquals(delivered[1].todo, delivered[2].todo)
        assertTrue(application.todoRepository.observeTodos().first().isEmpty())
    }

    @Test
    fun `new collector sees durable state without historical mutation events`() = runTest {
        val todo = application.todoRepository.createTodo("No replay", "2026-08-22")
        application.todoRepository.completeTodo(todo.id, TodoMutationOrigin.APP_FUNCTION)

        val persisted = application.todoRepository.observeTodos().first().single()
        val replayed = withTimeoutOrNull(1) { application.todoRepository.mutationEvents.first() }

        assertTrue(persisted.completed)
        assertNull(replayed)
    }
}
