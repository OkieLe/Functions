package io.github.ole.todo.appfunctions

import android.os.CancellationSignal
import android.os.Looper
import androidx.appfunctions.AppFunctionData
import androidx.appfunctions.AppFunctionElementNotFoundException
import androidx.appfunctions.AppFunctionInvalidArgumentException
import androidx.appfunctions.ExecuteAppFunctionRequest
import androidx.appfunctions.ExecuteAppFunctionResponse
import androidx.test.core.app.ApplicationProvider
import io.github.ole.todo.TodoApplication
import io.github.ole.todo.diagnostics.InvocationErrorCategory
import io.github.ole.todo.diagnostics.InvocationStatus
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withContext
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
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
class AppFunctionInvocationAuditTest {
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
    fun `all six successful dispatches persist exact ordered inputs and complete results`() = runBlocking {
        val completeTarget = seed("Complete target", "2026-08-12")
        val deleteTarget = seed("Delete target", "2026-08-13")
        val rescheduleTarget = seed("Move target", "2026-08-14")
        val queryFirst = seed("Alpha audit", "2026-08-15")
        val querySecond = seed("Alpha audit", "2026-08-15")

        val created = success(
            execute(CREATE_ID, "description" to "  Created exactly  ", "dueDate" to "2026-08-11"),
        ).toTodoResult()
        val completed = success(execute(COMPLETE_ID, "todoId" to completeTarget.todoId)).toTodoResult()
        val deleted = success(execute(DELETE_ID, "todoId" to deleteTarget.todoId)).toTodoResult()
        val moved = success(
            execute(
                RESCHEDULE_ID,
                "todoId" to rescheduleTarget.todoId,
                "dueDate" to "2026-09-02",
            ),
        ).toTodoResult()
        val before = success(execute(LIST_BEFORE_ID, "date" to "2026-08-16")).toQueryResult()
        val search = success(execute(SEARCH_ID, "query" to "  alpha  ")).toQueryResult()

        val records = application.invocationHistoryRepository.observeNewestFirst().first()
        assertEquals(6, records.size)
        assertTrue(records.all { it.status == InvocationStatus.SUCCESS && it.capturedAtMillis > 0L })

        records.associateBy { it.functionName }.also { byFunction ->
            byFunction.getValue("createTodo").let { record ->
                assertEquals(
                    listOf("description" to "  Created exactly  ", "dueDate" to "2026-08-11"),
                    record.inputs.map { it.name to it.value },
                )
                assertEquals(listOf(created), record.resultTodos.map { it.toFunctionResult() })
                assertNull(record.resultCount)
            }
            byFunction.getValue("completeTodo").let { record ->
                assertEquals(listOf("todoId" to completeTarget.todoId), record.inputs.map { it.name to it.value })
                assertEquals(listOf(completed), record.resultTodos.map { it.toFunctionResult() })
            }
            byFunction.getValue("deleteTodo").let { record ->
                assertEquals(listOf("todoId" to deleteTarget.todoId), record.inputs.map { it.name to it.value })
                assertEquals(listOf(deleted), record.resultTodos.map { it.toFunctionResult() })
            }
            byFunction.getValue("changeTodoDueDate").let { record ->
                assertEquals(
                    listOf("todoId" to rescheduleTarget.todoId, "dueDate" to "2026-09-02"),
                    record.inputs.map { it.name to it.value },
                )
                assertEquals(listOf(moved), record.resultTodos.map { it.toFunctionResult() })
            }
            byFunction.getValue("listTodosBefore").let { record ->
                assertEquals(listOf("date" to "2026-08-16"), record.inputs.map { it.name to it.value })
                assertEquals(before.count, record.resultCount)
                assertEquals(before.todos, record.resultTodos.map { it.toFunctionResult() })
            }
            byFunction.getValue("searchTodos").let { record ->
                assertEquals(listOf("query" to "  alpha  "), record.inputs.map { it.name to it.value })
                assertEquals(search.count, record.resultCount)
                assertEquals(search.todos, record.resultTodos.map { it.toFunctionResult() })
                assertEquals(listOf(queryFirst.todoId, querySecond.todoId).sorted(), search.todos.map { it.todoId })
            }
        }
        Unit
    }

    @Test
    fun `documented typed failures persist exact raw inputs category and thrown message`() = runBlocking {
        val existing = application.todoRepository.createTodo("Existing", "2026-08-20")
        val invalidCalls = listOf(
            FailureCall(CREATE_ID, listOf("description" to " \t ", "dueDate" to "2026-08-11"), InvocationErrorCategory.INVALID_ARGUMENT),
            FailureCall(CREATE_ID, listOf("description" to "Bad date", "dueDate" to "2026-02-30"), InvocationErrorCategory.INVALID_ARGUMENT),
            FailureCall(COMPLETE_ID, listOf("todoId" to "missing-complete"), InvocationErrorCategory.ELEMENT_NOT_FOUND),
            FailureCall(DELETE_ID, listOf("todoId" to "missing-delete"), InvocationErrorCategory.ELEMENT_NOT_FOUND),
            FailureCall(RESCHEDULE_ID, listOf("todoId" to "missing-move", "dueDate" to "2026-09-02"), InvocationErrorCategory.ELEMENT_NOT_FOUND),
            FailureCall(RESCHEDULE_ID, listOf("todoId" to existing.id, "dueDate" to "2026-02-30"), InvocationErrorCategory.INVALID_ARGUMENT),
            FailureCall(LIST_BEFORE_ID, listOf("date" to "2026-02-30"), InvocationErrorCategory.INVALID_ARGUMENT),
            FailureCall(SEARCH_ID, listOf("query" to " \t\n "), InvocationErrorCategory.INVALID_ARGUMENT),
        )
        invalidCalls.forEachIndexed { index, call ->
            val response = execute(call.functionId, *call.inputs.toTypedArray())
            val error = (response as ExecuteAppFunctionResponse.Error).error
            when (call.category) {
                InvocationErrorCategory.INVALID_ARGUMENT -> assertTrue(error is AppFunctionInvalidArgumentException)
                InvocationErrorCategory.ELEMENT_NOT_FOUND -> assertTrue(error is AppFunctionElementNotFoundException)
            }
            val records = application.invocationHistoryRepository.observeNewestFirst().first()
            assertEquals(index + 1, records.size)
            val record = records.single { candidate ->
                candidate.inputs.map { it.name to it.value } == call.inputs
            }
            assertEquals(call.functionId.substringAfter('#'), record.functionName)
            assertEquals(call.inputs, record.inputs.map { it.name to it.value })
            assertEquals(InvocationStatus.FAILURE, record.status)
            assertEquals(call.category, record.errorCategory)
            assertEquals(error.message, record.errorMessage)
            assertTrue(record.resultTodos.isEmpty())
            assertNull(record.resultCount)
        }
    }

    @Test
    fun `direct repository operations create no invocation records`() = runBlocking {
        val created = application.todoRepository.createTodo("Direct", "2026-08-21")
        application.todoRepository.completeTodo(created.id)
        application.todoRepository.changeTodoDueDate(created.id, "2026-08-22")
        application.todoRepository.listTodosBefore("2026-09-01")
        application.todoRepository.searchTodos("Direct")
        application.todoRepository.deleteTodo(created.id)

        assertTrue(application.invocationHistoryRepository.observeNewestFirst().first().isEmpty())
    }

    private suspend fun seed(description: String, dueDate: String): TodoFunctionResult =
        application.todoRepository.createTodo(description, dueDate).let { todo ->
            TodoFunctionResult(todo.id, todo.description, todo.dueDate.toString(), todo.completed)
        }

    private fun execute(
        functionId: String,
        vararg values: Pair<String, String>,
    ): ExecuteAppFunctionResponse {
        val metadata = inventory.functionIdToMetadataMap.getValue(functionId)
        val builder = AppFunctionData.Builder(metadata.parameters, inventory.componentsMetadata)
        values.forEach { (name, value) -> builder.setString(name, value) }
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

    private fun success(response: ExecuteAppFunctionResponse): AppFunctionData {
        assertTrue(response is ExecuteAppFunctionResponse.Success)
        return checkNotNull(
            (response as ExecuteAppFunctionResponse.Success).returnValue
                .getAppFunctionData(ExecuteAppFunctionResponse.Success.PROPERTY_RETURN_VALUE),
        )
    }

    private fun AppFunctionData.toTodoResult() = TodoFunctionResult(
        todoId = checkNotNull(getStringOrNull("todoId")),
        description = checkNotNull(getStringOrNull("description")),
        dueDate = checkNotNull(getStringOrNull("dueDate")),
        completed = getBoolean("completed"),
    )

    private fun AppFunctionData.toQueryResult() = TodoQueryResult(
        todos = checkNotNull(getAppFunctionDataList("todos")).map { it.toTodoResult() },
        count = getInt("count"),
    )

    private fun io.github.ole.todo.diagnostics.InvocationTodo.toFunctionResult() = TodoFunctionResult(
        todoId = todoId,
        description = description,
        dueDate = dueDate,
        completed = completed,
    )

    private data class FailureCall(
        val functionId: String,
        val inputs: List<Pair<String, String>>,
        val category: InvocationErrorCategory,
    )

    private companion object {
        const val PREFIX = "io.github.ole.todo.appfunctions.BaseTodoAppFunctionService#"
        const val CREATE_ID = "${PREFIX}createTodo"
        const val COMPLETE_ID = "${PREFIX}completeTodo"
        const val DELETE_ID = "${PREFIX}deleteTodo"
        const val RESCHEDULE_ID = "${PREFIX}changeTodoDueDate"
        const val LIST_BEFORE_ID = "${PREFIX}listTodosBefore"
        const val SEARCH_ID = "${PREFIX}searchTodos"
    }
}
