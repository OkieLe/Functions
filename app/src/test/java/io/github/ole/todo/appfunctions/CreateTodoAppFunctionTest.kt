package io.github.ole.todo.appfunctions

import android.os.CancellationSignal
import android.os.Looper
import androidx.appfunctions.AppFunctionData
import androidx.appfunctions.AppFunctionInvalidArgumentException
import androidx.appfunctions.ExecuteAppFunctionRequest
import androidx.appfunctions.ExecuteAppFunctionResponse
import androidx.appfunctions.metadata.AppFunctionObjectTypeMetadata
import androidx.appfunctions.metadata.AppFunctionReferenceTypeMetadata
import androidx.test.core.app.ApplicationProvider
import io.github.ole.todo.TodoApplication
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withContext
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.Robolectric
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows.shadowOf
import org.robolectric.android.controller.ServiceController
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36], application = TodoApplication::class)
class CreateTodoAppFunctionTest {
    private val application: TodoApplication = ApplicationProvider.getApplicationContext()
    private val inventory = `$BaseTodoAppFunctionService_AppFunctionInventory`()
    private lateinit var serviceController: ServiceController<TodoAppFunctionService>

    @Before
    fun setUp() = runBlocking {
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
    fun `metadata exposes the exact Phase 2 function inventory and shared result`() {
        assertEquals(DEADLINE_SLICE_FUNCTION_IDS, inventory.functionIdToMetadataMap.keys)
        val createTodo = inventory.functionIdToMetadataMap.getValue(FUNCTION_ID)
        assertEquals(listOf("description", "dueDate"), createTodo.parameters.map { it.name })
        assertTrue(createTodo.parameters.all { it.isRequired })

        val resultReference = createTodo.response.valueType as AppFunctionReferenceTypeMetadata
        val resultType = inventory.componentsMetadata.dataTypes.getValue(
            resultReference.referenceDataType,
        ) as AppFunctionObjectTypeMetadata
        assertEquals(
            setOf("todoId", "description", "dueDate", "completed"),
            resultType.properties.keys,
        )
        assertEquals(
            listOf("todoId", "description", "dueDate", "completed"),
            resultType.required,
        )
    }

    @Test
    fun `generated dispatch returns and persists the structured Todo`() = runBlocking {
        val response = executeCreateTodo(
            description = "  Verify Agent creation  ",
            dueDate = "2026-08-04",
        )

        assertTrue(response is ExecuteAppFunctionResponse.Success)
        val result = checkNotNull(
            (response as ExecuteAppFunctionResponse.Success)
                .returnValue
                .getAppFunctionData(ExecuteAppFunctionResponse.Success.PROPERTY_RETURN_VALUE),
        )
        val todoId = checkNotNull(result.getStringOrNull("todoId"))
        val description = checkNotNull(result.getStringOrNull("description"))
        val dueDate = checkNotNull(result.getStringOrNull("dueDate"))
        val completed = result.getBoolean("completed")
        assertTrue(todoId.isNotBlank())
        assertEquals("Verify Agent creation", description)
        assertEquals("2026-08-04", dueDate)
        assertFalse(completed)

        val persisted = application.todoRepository.observeTodos().first().single()
        assertEquals(todoId, persisted.id)
        assertEquals(description, persisted.description)
        assertEquals(dueDate, persisted.dueDate.toString())
        assertEquals(completed, persisted.completed)
    }

    @Test
    fun `generated dispatch returns typed errors without inserts`() = runBlocking {
        val invalidInputs = listOf(
            "   " to "2026-08-04",
            "Malformed date" to "2026-8-4",
            "Impossible date" to "2026-02-30",
        )

        invalidInputs.forEach { (description, dueDate) ->
            val before = application.database.todoDao().count()
            val response = executeCreateTodo(description, dueDate)

            assertTrue(response is ExecuteAppFunctionResponse.Error)
            val error = (response as ExecuteAppFunctionResponse.Error).error
            assertTrue(error is AppFunctionInvalidArgumentException)
            assertEquals(before, application.database.todoDao().count())
        }
    }

    private fun executeCreateTodo(
        description: String,
        dueDate: String,
    ): ExecuteAppFunctionResponse {
        val metadata = inventory.functionIdToMetadataMap.getValue(FUNCTION_ID)
        val parameters = AppFunctionData.Builder(
            metadata.parameters,
            inventory.componentsMetadata,
        )
            .setString("description", description)
            .setString("dueDate", dueDate)
            .build()
        var response: ExecuteAppFunctionResponse? = null

        serviceController.get().onExecuteFunction(
            ExecuteAppFunctionRequest(
                targetPackageName = application.packageName,
                functionIdentifier = FUNCTION_ID,
                functionParameters = parameters,
            ),
            CancellationSignal(),
        ) { result -> response = result }

        repeat(200) {
            shadowOf(Looper.getMainLooper()).idle()
            response?.let { return it }
            Thread.sleep(5)
        }
        assertNotNull("Generated service did not complete createTodo", response)
        return checkNotNull(response)
    }

    private companion object {
        const val FUNCTION_ID =
            "io.github.ole.todo.appfunctions.BaseTodoAppFunctionService#createTodo"
        val DEADLINE_SLICE_FUNCTION_IDS = setOf(
            FUNCTION_ID,
            "io.github.ole.todo.appfunctions.BaseTodoAppFunctionService#completeTodo",
            "io.github.ole.todo.appfunctions.BaseTodoAppFunctionService#changeTodoDueDate",
            "io.github.ole.todo.appfunctions.BaseTodoAppFunctionService#deleteTodo",
            "io.github.ole.todo.appfunctions.BaseTodoAppFunctionService#listTodosBefore",
            "io.github.ole.todo.appfunctions.BaseTodoAppFunctionService#searchTodos",
        )
    }
}
