package io.github.ole.todo.appfunctions

import androidx.test.core.app.ApplicationProvider
import io.github.ole.todo.TodoApplication
import io.github.ole.todo.domain.TodoCreationOrigin
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.async
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.Robolectric
import org.robolectric.RobolectricTestRunner
import org.robolectric.android.controller.ServiceController
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36], application = TodoApplication::class)
@OptIn(ExperimentalCoroutinesApi::class)
class CreateTodoReactiveTest {
    private val application: TodoApplication = ApplicationProvider.getApplicationContext()
    private lateinit var serviceController: ServiceController<TodoAppFunctionService>

    @Before
    fun setUp() = runTest {
        withContext(Dispatchers.IO) {
            application.database.clearAllTables()
        }
        serviceController = Robolectric.buildService(TodoAppFunctionService::class.java).create()
    }

    @After
    fun tearDown() {
        serviceController.destroy()
        application.database.close()
    }

    @Test
    fun `app function creation reaches ordered rows and one live origin event`() = runTest {
        val collectorDispatcher = UnconfinedTestDispatcher(testScheduler)
        val createdEvent = async(collectorDispatcher) {
            application.todoRepository.createdEvents.first()
        }
        val persistedRow = async(collectorDispatcher) {
            application.todoRepository.observeTodos().first { it.isNotEmpty() }.single()
        }

        val result = serviceController.get().createTodo(
            description = "Live Agent insertion",
            dueDate = "2026-08-04",
        )

        val row = persistedRow.await()
        val event = createdEvent.await()
        assertEquals(result.todoId, row.id)
        assertEquals(result.todoId, event.todoId)
        assertEquals(TodoCreationOrigin.APP_FUNCTION, event.origin)
        assertEquals("Live Agent insertion", row.description)
        assertEquals("2026-08-04", row.dueDate.toString())
        assertFalse(row.completed)
    }

    @Test
    fun `new collector sees durable row without historical origin event`() = runTest {
        val result = serviceController.get().createTodo(
            description = "Restored without highlight",
            dueDate = "2026-08-05",
        )

        val restored = application.todoRepository.observeTodos().first().single()
        val replayed = withTimeoutOrNull(1) {
            application.todoRepository.createdEvents.first()
        }

        assertEquals(result.todoId, restored.id)
        assertNull(replayed)
    }
}
