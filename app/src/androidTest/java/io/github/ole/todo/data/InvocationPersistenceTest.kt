package io.github.ole.todo.data

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import io.github.ole.todo.data.local.TodoDatabase
import io.github.ole.todo.diagnostics.InvocationErrorCategory
import io.github.ole.todo.diagnostics.InvocationFunction
import io.github.ole.todo.diagnostics.InvocationHistoryRepository
import io.github.ole.todo.diagnostics.InvocationInput
import io.github.ole.todo.diagnostics.InvocationStatus
import io.github.ole.todo.diagnostics.InvocationTodo
import java.util.UUID
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class InvocationPersistenceTest {
    private lateinit var context: Context
    private lateinit var databaseName: String

    @Before
    fun setUp() {
        context = ApplicationProvider.getApplicationContext()
        databaseName = "invocation-persistence-${UUID.randomUUID()}.db"
    }

    @After
    fun tearDown() {
        context.deleteDatabase(databaseName)
    }

    @Test
    fun completeAggregatesSurviveCloseAndReopenInDeterministicOrder() = runBlocking {
        val firstDatabase = TodoDatabase.open(context, databaseName)
        try {
            val ids = listOf("invocation-a", "invocation-z").iterator()
            val repository = InvocationHistoryRepository(
                invocationDao = firstDatabase.invocationDao(),
                idFactory = ids::next,
                clockMillis = { 1_786_953_600_000L },
            )

            val success = repository.beginInvocation(
                function = InvocationFunction.LIST_TODOS_BEFORE,
                inputs = listOf(InvocationInput(name = "date", value = "2026-09-01")),
            )
            repository.recordSuccess(
                draft = success,
                resultTodos = listOf(
                    InvocationTodo(
                        todoId = "todo-b",
                        description = "Second by ordinal",
                        dueDate = "2026-08-20",
                        completed = false,
                    ),
                    InvocationTodo(
                        todoId = "todo-a",
                        description = "First by ID, not ordinal",
                        dueDate = "2026-08-10",
                        completed = true,
                    ),
                ),
                resultCount = 2,
            )

            val failure = repository.beginInvocation(
                function = InvocationFunction.CHANGE_TODO_DUE_DATE,
                inputs = listOf(
                    InvocationInput(name = "todoId", value = "missing-id"),
                    InvocationInput(name = "dueDate", value = "2026-09-02"),
                ),
            )
            repository.recordFailure(
                draft = failure,
                errorCategory = InvocationErrorCategory.ELEMENT_NOT_FOUND,
                errorMessage = "Todo not found: missing-id",
            )
        } finally {
            firstDatabase.close()
        }

        val reopenedDatabase = TodoDatabase.open(context, databaseName)
        try {
            val records = InvocationHistoryRepository(reopenedDatabase.invocationDao())
                .observeNewestFirst()
                .first()

            assertEquals(listOf("invocation-z", "invocation-a"), records.map { it.invocationId })

            val failure = records[0]
            assertEquals(InvocationFunction.CHANGE_TODO_DUE_DATE, failure.function)
            assertEquals(InvocationStatus.FAILURE, failure.status)
            assertEquals(1_786_953_600_000L, failure.capturedAtMillis)
            assertEquals(
                listOf(
                    InvocationInput(name = "todoId", value = "missing-id"),
                    InvocationInput(name = "dueDate", value = "2026-09-02"),
                ),
                failure.inputs,
            )
            assertEquals(InvocationErrorCategory.ELEMENT_NOT_FOUND, failure.errorCategory)
            assertEquals("Todo not found: missing-id", failure.errorMessage)
            assertTrueEmpty(failure.resultTodos)
            assertNull(failure.resultCount)

            val success = records[1]
            assertEquals(InvocationFunction.LIST_TODOS_BEFORE, success.function)
            assertEquals(InvocationStatus.SUCCESS, success.status)
            assertEquals(1_786_953_600_000L, success.capturedAtMillis)
            assertEquals(
                listOf(InvocationInput(name = "date", value = "2026-09-01")),
                success.inputs,
            )
            assertEquals(
                listOf(
                    InvocationTodo(
                        todoId = "todo-b",
                        description = "Second by ordinal",
                        dueDate = "2026-08-20",
                        completed = false,
                    ),
                    InvocationTodo(
                        todoId = "todo-a",
                        description = "First by ID, not ordinal",
                        dueDate = "2026-08-10",
                        completed = true,
                    ),
                ),
                success.resultTodos,
            )
            assertEquals(2, success.resultCount)
            assertNull(success.errorCategory)
            assertNull(success.errorMessage)
        } finally {
            reopenedDatabase.close()
        }
    }

    private fun assertTrueEmpty(values: List<*>) {
        assertEquals(emptyList<Any>(), values)
    }
}
