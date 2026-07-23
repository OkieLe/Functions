package io.github.ole.todo.appfunctions

import android.os.CancellationSignal
import android.os.Looper
import androidx.appfunctions.AppFunctionData
import androidx.appfunctions.AppFunctionAppUnknownException
import androidx.appfunctions.AppFunctionException
import androidx.appfunctions.AppFunctionElementNotFoundException
import androidx.appfunctions.AppFunctionInvalidArgumentException
import androidx.appfunctions.ExecuteAppFunctionRequest
import androidx.appfunctions.ExecuteAppFunctionResponse
import androidx.test.core.app.ApplicationProvider
import io.github.ole.todo.TodoApplication
import io.github.ole.todo.diagnostics.AuditWriteFault
import io.github.ole.todo.diagnostics.InvocationErrorCategory
import io.github.ole.todo.diagnostics.InvocationFunction
import io.github.ole.todo.diagnostics.InvocationStatus
import kotlinx.coroutines.CoroutineStart
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull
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
import org.robolectric.shadows.ShadowLog

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36], application = AuditFaultTestApplication::class)
class AppFunctionInvocationAuditTest {
    private val application: AuditFaultTestApplication = ApplicationProvider.getApplicationContext()
    private val inventory = `$BaseTodoAppFunctionService_AppFunctionInventory`()
    private lateinit var serviceController: ServiceController<TodoAppFunctionService>

    @Before
    fun setUp() = runBlocking {
        application.configurableAuditWriteFault.reset()
        ShadowLog.clear()
        withContext(Dispatchers.IO) { application.database.clearAllTables() }
        serviceController = Robolectric.buildService(TodoAppFunctionService::class.java).create()
    }

    @After
    fun tearDown() {
        application.configurableAuditWriteFault.reset()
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
    fun `success audit failure rolls back mutations and fails queries closed without effects`() = runBlocking {
        assertSuccessAuditFailure(
            function = InvocationFunction.CREATE_TODO,
            functionId = CREATE_ID,
            effect = SuccessEffect.CREATED,
        ) {
            listOf("description" to "Rollback create", "dueDate" to "2026-08-24")
        }
        assertSuccessAuditFailure(
            function = InvocationFunction.COMPLETE_TODO,
            functionId = COMPLETE_ID,
            effect = SuccessEffect.MUTATION,
        ) {
            val todo = application.todoRepository.createTodo("Rollback complete", "2026-08-25")
            listOf("todoId" to todo.id)
        }
        assertSuccessAuditFailure(
            function = InvocationFunction.DELETE_TODO,
            functionId = DELETE_ID,
            effect = SuccessEffect.MUTATION,
        ) {
            val todo = application.todoRepository.createTodo("Rollback delete", "2026-08-26")
            listOf("todoId" to todo.id)
        }
        assertSuccessAuditFailure(
            function = InvocationFunction.CHANGE_TODO_DUE_DATE,
            functionId = RESCHEDULE_ID,
            effect = SuccessEffect.MUTATION,
        ) {
            val todo = application.todoRepository.createTodo("Rollback move", "2026-08-27")
            listOf("todoId" to todo.id, "dueDate" to "2026-09-27")
        }
        assertSuccessAuditFailure(
            function = InvocationFunction.LIST_TODOS_BEFORE,
            functionId = LIST_BEFORE_ID,
            effect = SuccessEffect.QUERY,
        ) {
            application.todoRepository.createTodo("Hidden deadline result", "2026-08-28")
            listOf("date" to "2026-08-29")
        }
        assertSuccessAuditFailure(
            function = InvocationFunction.SEARCH_TODOS,
            functionId = SEARCH_ID,
            effect = SuccessEffect.QUERY,
        ) {
            application.todoRepository.createTodo("Hidden search result", "2026-08-30")
            listOf("query" to "Hidden search")
        }
    }

    @Test
    fun `failure audit fault preserves every typed domain error and logs infrastructure failure`() = runBlocking {
        val existing = application.todoRepository.createTodo("Keep unchanged", "2026-08-31")
        val calls = listOf(
            FaultedFailureCall(
                InvocationFunction.CREATE_TODO,
                CREATE_ID,
                listOf("description" to " \t ", "dueDate" to "2026-08-31"),
            ),
            FaultedFailureCall(
                InvocationFunction.CREATE_TODO,
                CREATE_ID,
                listOf("description" to "Invalid date", "dueDate" to "2026-02-30"),
            ),
            FaultedFailureCall(
                InvocationFunction.COMPLETE_TODO,
                COMPLETE_ID,
                listOf("todoId" to "missing-complete"),
            ),
            FaultedFailureCall(
                InvocationFunction.DELETE_TODO,
                DELETE_ID,
                listOf("todoId" to "missing-delete"),
            ),
            FaultedFailureCall(
                InvocationFunction.CHANGE_TODO_DUE_DATE,
                RESCHEDULE_ID,
                listOf("todoId" to "missing-reschedule", "dueDate" to "2026-09-01"),
            ),
            FaultedFailureCall(
                InvocationFunction.CHANGE_TODO_DUE_DATE,
                RESCHEDULE_ID,
                listOf("todoId" to existing.id, "dueDate" to "2026-02-30"),
            ),
            FaultedFailureCall(
                InvocationFunction.LIST_TODOS_BEFORE,
                LIST_BEFORE_ID,
                listOf("date" to "2026-02-30"),
            ),
            FaultedFailureCall(
                InvocationFunction.SEARCH_TODOS,
                SEARCH_ID,
                listOf("query" to " \t\n "),
            ),
        )

        calls.forEach { call ->
            application.configurableAuditWriteFault.reset()
            val baseline = execute(call.functionId, *call.inputs.toTypedArray()).appFunctionError()
            val todosBefore = application.todoRepository.observeTodos().first()
            val auditsBefore = application.invocationHistoryRepository.observeNewestFirst().first()
            ShadowLog.clear()
            application.configurableAuditWriteFault.failOn(call.function, InvocationStatus.FAILURE)

            val faulted = execute(call.functionId, *call.inputs.toTypedArray()).appFunctionError()

            assertEquals(baseline::class.java, faulted::class.java)
            assertEquals(baseline.message, faulted.message)
            assertEquals(todosBefore, application.todoRepository.observeTodos().first())
            assertEquals(auditsBefore, application.invocationHistoryRepository.observeNewestFirst().first())
            val logs = ShadowLog.getLogsForTag("TodoAppFunctions")
            assertEquals(1, logs.size)
            assertEquals(
                "Failed to persist failure audit for ${call.function.functionName}",
                logs.single().msg,
            )
            assertTrue(logs.single().throwable is InjectedAuditWriteException)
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

    private suspend fun assertSuccessAuditFailure(
        function: InvocationFunction,
        functionId: String,
        effect: SuccessEffect,
        prepare: suspend () -> List<Pair<String, String>>,
    ) {
        withContext(Dispatchers.IO) { application.database.clearAllTables() }
        application.configurableAuditWriteFault.reset()
        val inputs = prepare()
        val todosBefore = application.todoRepository.observeTodos().first()
        val auditsBefore = application.invocationHistoryRepository.observeNewestFirst().first()

        coroutineScope {
            val emitted = async(start = CoroutineStart.UNDISPATCHED) {
                withTimeoutOrNull(100) { effect.flow(application).first() }
            }
            application.configurableAuditWriteFault.failOn(function, InvocationStatus.SUCCESS)

            val error = execute(functionId, *inputs.toTypedArray()).appFunctionError()

            assertTrue(error is AppFunctionAppUnknownException)
            assertEquals(
                "Todo provider could not persist invocation evidence. Retry the operation.",
                error.message,
            )
            assertEquals(todosBefore, application.todoRepository.observeTodos().first())
            assertEquals(auditsBefore, application.invocationHistoryRepository.observeNewestFirst().first())
            assertNull(emitted.await())
        }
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

    private fun ExecuteAppFunctionResponse.appFunctionError(): AppFunctionException {
        assertTrue(this is ExecuteAppFunctionResponse.Error)
        return (this as ExecuteAppFunctionResponse.Error).error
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

    private data class FaultedFailureCall(
        val function: InvocationFunction,
        val functionId: String,
        val inputs: List<Pair<String, String>>,
    )

    private enum class SuccessEffect {
        CREATED,
        MUTATION,
        QUERY;

        fun flow(application: AuditFaultTestApplication): Flow<Unit> = when (this) {
            CREATED -> application.todoRepository.createdEvents.map { }
            MUTATION -> application.todoRepository.mutationEvents.map { }
            QUERY -> application.todoRepository.queryEvents.map { }
        }
    }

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

class AuditFaultTestApplication : TodoApplication() {
    val configurableAuditWriteFault = ConfigurableAuditWriteFault()

    override val auditWriteFault: AuditWriteFault
        get() = configurableAuditWriteFault
}

class ConfigurableAuditWriteFault : AuditWriteFault {
    private var failure: Pair<InvocationFunction, InvocationStatus>? = null

    fun failOn(function: InvocationFunction, status: InvocationStatus) {
        failure = function to status
    }

    fun reset() {
        failure = null
    }

    override fun beforeWrite(function: InvocationFunction, status: InvocationStatus) {
        if (failure == function to status) throw InjectedAuditWriteException(function, status)
    }
}

class InjectedAuditWriteException(
    function: InvocationFunction,
    status: InvocationStatus,
) : IllegalStateException("Injected audit write failure for ${function.functionName}/$status")
