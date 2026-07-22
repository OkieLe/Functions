package io.github.ole.todo.ui

import io.github.ole.todo.diagnostics.InvocationErrorCategory
import io.github.ole.todo.diagnostics.InvocationFunction
import io.github.ole.todo.diagnostics.InvocationInput
import io.github.ole.todo.diagnostics.InvocationRecord
import io.github.ole.todo.diagnostics.InvocationStatus
import io.github.ole.todo.diagnostics.InvocationTodo
import java.time.Instant
import java.time.ZoneId
import java.util.Locale
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class InvocationPresentationTest {
    private val locale = Locale.US
    private val zoneId = ZoneId.of("America/Los_Angeles")
    private val now = Instant.parse("2026-07-22T12:00:00Z").toEpochMilli()
    private val formatter = InvocationPresentationFormatter(locale, zoneId)

    @Test
    fun allSixFunctionsHaveUnambiguousExactInputSummaries() {
        val cases = listOf(
            record(
                function = InvocationFunction.CREATE_TODO,
                inputs = listOf(input("description", "  Ship release  "), input("dueDate", "2026-08-02")),
            ) to "description:   Ship release   · dueDate: 2026-08-02",
            record(InvocationFunction.COMPLETE_TODO, listOf(input("todoId", "todo-001"))) to
                "todoId: todo-001",
            record(InvocationFunction.DELETE_TODO, listOf(input("todoId", "todo-002"))) to
                "todoId: todo-002",
            record(
                InvocationFunction.CHANGE_TODO_DUE_DATE,
                listOf(input("todoId", "todo-003"), input("dueDate", "2026-09-14")),
            ) to "todoId: todo-003 · dueDate: 2026-09-14",
            record(InvocationFunction.LIST_TODOS_BEFORE, listOf(input("date", "2026-10-01"))) to
                "date: 2026-10-01",
            record(InvocationFunction.SEARCH_TODOS, listOf(input("query", "  CAFÉ  "))) to
                "query:   CAFÉ  ",
        )

        cases.forEach { (record, expected) ->
            assertEquals(expected, formatter.present(record, now).inputSummary)
        }
    }

    @Test
    fun relativeTimeUsesFixedNowAndLocalizedThresholds() {
        assertEquals("30 seconds ago", formatter.relativeTime(now - 30_000L, now))
        assertEquals("2 minutes ago", formatter.relativeTime(now - 120_000L, now))
        assertEquals("3 hours ago", formatter.relativeTime(now - 3 * 60 * 60_000L, now))
        assertEquals("2 days ago", formatter.relativeTime(now - 2 * 24 * 60 * 60_000L, now))
    }

    @Test
    fun exactTimeUsesInjectedLocaleAndTimeZone() {
        assertEquals(
            "Jul 22, 2026, 5:00:00\u202fAM",
            formatter.exactTime(Instant.parse("2026-07-22T12:00:00Z").toEpochMilli()),
        )
    }

    @Test
    fun successPreservesEveryOrderedInputAndResultField() {
        val record = record(
            function = InvocationFunction.LIST_TODOS_BEFORE,
            inputs = listOf(input("date", "2026-10-01")),
            status = InvocationStatus.SUCCESS,
            resultTodos = listOf(
                InvocationTodo("todo-a", "First", "2026-08-01", false),
                InvocationTodo("todo-b", "Second", "2026-09-01", true),
            ),
            resultCount = 2,
        )

        val presented = formatter.present(record, now)

        assertEquals("Success", presented.status.label)
        assertEquals(InvocationStatusRole.SUCCESS, presented.status.role)
        assertEquals("✓", presented.status.icon)
        assertEquals(record.inputs, presented.inputs)
        assertEquals(record.resultTodos, presented.resultTodos)
        assertEquals(2, presented.resultCount)
        assertNull(presented.errorCategory)
        assertNull(presented.errorMessage)
    }

    @Test
    fun failureKeepsTypedCategoryAndActionableMessageSeparate() {
        val record = record(
            function = InvocationFunction.CHANGE_TODO_DUE_DATE,
            inputs = listOf(input("todoId", "missing-id"), input("dueDate", "2026-08-02")),
            status = InvocationStatus.FAILURE,
            errorCategory = InvocationErrorCategory.ELEMENT_NOT_FOUND,
            errorMessage = "Todo not found: missing-id",
        )

        val presented = formatter.present(record, now)

        assertEquals("Failed", presented.status.label)
        assertEquals(InvocationStatusRole.FAILURE, presented.status.role)
        assertEquals("!", presented.status.icon)
        assertEquals(InvocationErrorCategory.ELEMENT_NOT_FOUND, presented.errorCategory)
        assertEquals("Todo not found: missing-id", presented.errorMessage)
        assertEquals(emptyList<InvocationTodo>(), presented.resultTodos)
        assertNull(presented.resultCount)
    }

    @Test
    fun stableNewestFirstIdentityIsPreservedByStateMapping() {
        val newest = record(InvocationFunction.SEARCH_TODOS, listOf(input("query", "newest")), id = "inv-z")
        val older = record(InvocationFunction.COMPLETE_TODO, listOf(input("todoId", "older")), id = "inv-a")

        val state = presentInvocationHistory(listOf(newest, older), now, formatter)

        assertEquals(listOf("inv-z", "inv-a"), state.invocations.map { it.invocationId })
        assertEquals(listOf("newest", "older"), state.invocations.map { it.inputs.single().value })
    }

    private fun input(name: String, value: String) = InvocationInput(name, value)

    private fun record(
        function: InvocationFunction,
        inputs: List<InvocationInput>,
        status: InvocationStatus = InvocationStatus.SUCCESS,
        resultTodos: List<InvocationTodo> = emptyList(),
        resultCount: Int? = null,
        errorCategory: InvocationErrorCategory? = null,
        errorMessage: String? = null,
        id: String = function.functionName,
    ) = InvocationRecord(
        invocationId = id,
        function = function,
        status = status,
        capturedAtMillis = now - 120_000L,
        inputs = inputs,
        resultTodos = resultTodos,
        resultCount = resultCount,
        errorCategory = errorCategory,
        errorMessage = errorMessage,
    )
}
