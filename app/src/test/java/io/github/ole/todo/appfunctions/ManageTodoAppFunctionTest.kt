package io.github.ole.todo.appfunctions

import android.os.CancellationSignal
import android.os.Looper
import androidx.appfunctions.AppFunctionData
import androidx.appfunctions.AppFunctionElementNotFoundException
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
class ManageTodoAppFunctionTest {
    private val application: TodoApplication = ApplicationProvider.getApplicationContext()
    private val inventory = `$BaseTodoAppFunctionService_AppFunctionInventory`()
    private lateinit var serviceController: ServiceController<TodoAppFunctionService>

    @Before
    fun setUp() = runBlocking {
        withContext(Dispatchers.IO) { application.database.clearAllTables() }
        serviceController = Robolectric.buildService(TodoAppFunctionService::class.java).create()
    }

    @After
    fun tearDown() {
        serviceController.destroy()
        application.database.close()
    }

    @Test
    fun `metadata documents exact mutation parameters and shared response`() {
        assertMutationMetadata(COMPLETE_ID, listOf("todoId"))
        assertMutationMetadata(RESCHEDULE_ID, listOf("todoId", "dueDate"))
        assertMutationMetadata(DELETE_ID, listOf("todoId"))
    }

    @Test
    fun `generated dispatch completes exactly the supplied stable ID idempotently`() = runBlocking {
        val target = create("Duplicate", "2026-08-10")
        val untouched = create("Duplicate", "2026-08-11")

        val first = success(execute(COMPLETE_ID, mapOf("todoId" to target.todoId)))
        val second = success(execute(COMPLETE_ID, mapOf("todoId" to target.todoId)))

        assertResult(first, target.todoId, "Duplicate", "2026-08-10", completed = true)
        assertResult(second, target.todoId, "Duplicate", "2026-08-10", completed = true)
        val rows = application.todoRepository.observeTodos().first()
        assertTrue(rows.single { it.id == target.todoId }.completed)
        assertFalse(rows.single { it.id == untouched.todoId }.completed)
    }

    @Test
    fun `generated dispatch reschedules completed Todo and same date is idempotent`() = runBlocking {
        val target = create("Move this", "2026-08-10")
        success(execute(COMPLETE_ID, mapOf("todoId" to target.todoId)))

        val moved = success(
            execute(
                RESCHEDULE_ID,
                mapOf("todoId" to target.todoId, "dueDate" to "2026-09-02"),
            ),
        )
        val unchanged = success(
            execute(
                RESCHEDULE_ID,
                mapOf("todoId" to target.todoId, "dueDate" to "2026-09-02"),
            ),
        )

        assertResult(moved, target.todoId, "Move this", "2026-09-02", completed = true)
        assertResult(unchanged, target.todoId, "Move this", "2026-09-02", completed = true)
        assertEquals("2026-09-02", application.todoRepository.observeTodos().first().single().dueDate.toString())
    }

    @Test
    fun `generated dispatch deletes directly and returns the pre-delete snapshot`() = runBlocking {
        val target = create("Delete directly", "2026-08-12")
        val untouched = create("Keep", "2026-08-13")

        val deleted = success(execute(DELETE_ID, mapOf("todoId" to target.todoId)))

        assertResult(deleted, target.todoId, "Delete directly", "2026-08-12", completed = false)
        assertEquals(listOf(untouched.todoId), application.todoRepository.observeTodos().first().map { it.id })
    }

    @Test
    fun `missing IDs return element not found without changing existing rows`() = runBlocking {
        val existing = create("Untouched", "2026-08-14")
        val calls = listOf(
            COMPLETE_ID to mapOf("todoId" to "missing-complete"),
            RESCHEDULE_ID to mapOf("todoId" to "missing-reschedule", "dueDate" to "2026-09-04"),
            DELETE_ID to mapOf("todoId" to "missing-delete"),
        )

        calls.forEach { (functionId, parameters) ->
            val response = execute(functionId, parameters)
            assertTrue(response is ExecuteAppFunctionResponse.Error)
            assertTrue((response as ExecuteAppFunctionResponse.Error).error is AppFunctionElementNotFoundException)
            val row = application.todoRepository.observeTodos().first().single()
            assertEquals(existing.todoId, row.id)
            assertEquals("2026-08-14", row.dueDate.toString())
            assertFalse(row.completed)
        }
    }

    @Test
    fun `invalid reschedule date returns invalid argument and preserves prior date`() = runBlocking {
        val existing = create("Keep date", "2026-08-15")

        val response = execute(
            RESCHEDULE_ID,
            mapOf("todoId" to existing.todoId, "dueDate" to "2026-02-30"),
        )

        assertTrue(response is ExecuteAppFunctionResponse.Error)
        assertTrue((response as ExecuteAppFunctionResponse.Error).error is AppFunctionInvalidArgumentException)
        assertEquals("2026-08-15", application.todoRepository.observeTodos().first().single().dueDate.toString())
    }

    private fun assertMutationMetadata(functionId: String, parameterNames: List<String>) {
        val metadata = requiredMetadata(functionId)
        assertEquals(parameterNames, metadata.parameters.map { it.name })
        assertTrue(metadata.parameters.all { it.isRequired && it.description.isNotBlank() })
        assertTrue(metadata.response.description.isNotBlank())
        val response = metadata.response.valueType as AppFunctionReferenceTypeMetadata
        val result = inventory.componentsMetadata.dataTypes.getValue(response.referenceDataType)
            as AppFunctionObjectTypeMetadata
        assertEquals(setOf("todoId", "description", "dueDate", "completed"), result.properties.keys)
        assertEquals(listOf("todoId", "description", "dueDate", "completed"), result.required)
    }

    private suspend fun create(description: String, dueDate: String): TodoFunctionResult {
        val response = execute(
            CREATE_ID,
            mapOf("description" to description, "dueDate" to dueDate),
        )
        return success(response).toResult()
    }

    private fun execute(functionId: String, values: Map<String, String>): ExecuteAppFunctionResponse {
        val metadata = requiredMetadata(functionId)
        val builder = AppFunctionData.Builder(metadata.parameters, inventory.componentsMetadata)
        values.forEach(builder::setString)
        var response: ExecuteAppFunctionResponse? = null
        serviceController.get().onExecuteFunction(
            ExecuteAppFunctionRequest(application.packageName, functionId, builder.build()),
            CancellationSignal(),
        ) { response = it }
        repeat(200) {
            shadowOf(Looper.getMainLooper()).idle()
            response?.let { return it }
            Thread.sleep(5)
        }
        assertNotNull("Generated service did not complete $functionId", response)
        return checkNotNull(response)
    }

    private fun requiredMetadata(functionId: String) =
        inventory.functionIdToMetadataMap[functionId].also {
            assertNotNull("Generated inventory is missing $functionId", it)
        }!!

    private fun success(response: ExecuteAppFunctionResponse): AppFunctionData {
        assertTrue(response is ExecuteAppFunctionResponse.Success)
        return checkNotNull(
            (response as ExecuteAppFunctionResponse.Success).returnValue
                .getAppFunctionData(ExecuteAppFunctionResponse.Success.PROPERTY_RETURN_VALUE),
        )
    }

    private fun AppFunctionData.toResult() = TodoFunctionResult(
        todoId = checkNotNull(getStringOrNull("todoId")),
        description = checkNotNull(getStringOrNull("description")),
        dueDate = checkNotNull(getStringOrNull("dueDate")),
        completed = getBoolean("completed"),
    )

    private fun assertResult(
        data: AppFunctionData,
        todoId: String,
        description: String,
        dueDate: String,
        completed: Boolean,
    ) {
        assertEquals(TodoFunctionResult(todoId, description, dueDate, completed), data.toResult())
    }

    private companion object {
        const val PREFIX = "io.github.ole.todo.appfunctions.BaseTodoAppFunctionService#"
        const val CREATE_ID = "${PREFIX}createTodo"
        const val COMPLETE_ID = "${PREFIX}completeTodo"
        const val RESCHEDULE_ID = "${PREFIX}changeTodoDueDate"
        const val DELETE_ID = "${PREFIX}deleteTodo"
    }
}
