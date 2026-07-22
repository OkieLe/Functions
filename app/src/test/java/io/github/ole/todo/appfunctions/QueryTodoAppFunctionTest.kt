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
class QueryTodoAppFunctionTest {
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
    fun `metadata exposes required date and shared full query wrapper`() {
        val metadata = requiredMetadata(LIST_BEFORE_ID)
        assertEquals(listOf("date"), metadata.parameters.map { it.name })
        assertTrue(metadata.parameters.single().isRequired)
        assertTrue(metadata.parameters.single().description.contains("YYYY-MM-DD"))
        val packagedMetadata = checkNotNull(
            javaClass.classLoader?.getResourceAsStream("assets/todo_app_functions.xml"),
        ).bufferedReader().use { it.readText() }
        assertTrue(packagedMetadata.contains("Lists pending Todos due strictly before"))
        assertTrue(packagedMetadata.contains("full Todo details including stable IDs"))
        assertTrue(packagedMetadata.contains("due date then ID order"))
        val response = metadata.response.valueType as AppFunctionReferenceTypeMetadata
        val wrapper = inventory.componentsMetadata.dataTypes.getValue(response.referenceDataType)
            as AppFunctionObjectTypeMetadata
        assertEquals(setOf("todos", "count"), wrapper.properties.keys)
        assertEquals(listOf("todos", "count"), wrapper.required)
        assertTrue(wrapper.properties.getValue("todos").description.contains("full", ignoreCase = true))
        assertTrue(wrapper.properties.getValue("count").description.contains("todos.size"))
    }

    @Test
    fun `generated dispatch returns only pending rows strictly before in canonical full snapshots`() = runBlocking {
        val second = create("Second tie", "2026-07-20")
        val boundary = create("Boundary", "2026-07-22")
        create("After", "2026-07-23")
        val completed = create("Completed", "2026-07-19")
        success(execute(COMPLETE_ID, mapOf("todoId" to completed.todoId)))
        val first = create("First tie", "2026-07-20")

        val result = success(execute(LIST_BEFORE_ID, mapOf("date" to "2026-07-22")))

        val todos = checkNotNull(result.getAppFunctionDataList("todos")).map { it.toResult() }
        assertEquals(listOf(first.todoId, second.todoId).sorted(), todos.map(TodoFunctionResult::todoId))
        assertEquals(2, result.getInt("count"))
        assertEquals(result.getInt("count"), todos.size)
        assertTrue(todos.all { !it.completed && it.dueDate == "2026-07-20" })
        assertEquals(setOf("First tie", "Second tie"), todos.map(TodoFunctionResult::description).toSet())
        assertFalse(todos.any { it.todoId == boundary.todoId || it.todoId == completed.todoId })
    }

    @Test
    fun `generated dispatch returns required empty list and zero count`() = runBlocking {
        create("Boundary", "2026-07-22")

        val result = success(execute(LIST_BEFORE_ID, mapOf("date" to "2026-07-22")))

        assertEquals(emptyList<AppFunctionData>(), checkNotNull(result.getAppFunctionDataList("todos")))
        assertEquals(0, result.getInt("count"))
    }

    @Test
    fun `invalid date returns invalid argument without changing rows`() = runBlocking {
        val existing = create("Untouched", "2026-07-21")

        val response = execute(LIST_BEFORE_ID, mapOf("date" to "2026-02-30"))

        assertTrue(response is ExecuteAppFunctionResponse.Error)
        assertTrue((response as ExecuteAppFunctionResponse.Error).error is AppFunctionInvalidArgumentException)
        val rows = application.todoRepository.observeTodos().first()
        assertEquals(listOf(existing.todoId), rows.map { it.id })
        assertEquals("2026-07-21", rows.single().dueDate.toString())
        assertFalse(rows.single().completed)
    }

    private suspend fun create(description: String, dueDate: String): TodoFunctionResult =
        success(execute(CREATE_ID, mapOf("description" to description, "dueDate" to dueDate))).toResult()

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

    private companion object {
        const val PREFIX = "io.github.ole.todo.appfunctions.BaseTodoAppFunctionService#"
        const val CREATE_ID = "${PREFIX}createTodo"
        const val COMPLETE_ID = "${PREFIX}completeTodo"
        const val LIST_BEFORE_ID = "${PREFIX}listTodosBefore"
    }
}
