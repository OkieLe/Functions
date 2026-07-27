package io.github.ole.funcexplorer.history

import io.github.ole.funcexplorer.forms.ArgumentPresence
import io.github.ole.funcexplorer.forms.CanonicalArguments
import io.github.ole.funcexplorer.forms.CanonicalField
import io.github.ole.funcexplorer.forms.CanonicalValue
import io.github.ole.funcexplorer.invocation.InvocationResultNode
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Test

class HistorySanitizerTest {
    @Test
    fun argumentRowsNeverContainEnteredRawValue() {
        val rows = HistorySanitizer.arguments(
            "id",
            CanonicalArguments(listOf(CanonicalField("title", ArgumentPresence.Entered("secret"), CanonicalValue.StringValue("secret")))),
        )
        assertEquals("entered", rows.single().presence)
        assertEquals("text(6 chars)", rows.single().shape)
        assertFalse(rows.single().shape.contains("secret"))
    }

    @Test
    fun resultRowsStoreShapeOnly() {
        val rows = HistorySanitizer.results("id", InvocationResultNode.Scalar("provider-secret", "string"))
        assertEquals("SCALAR", rows.single().kind)
        assertEquals("bounded scalar", rows.single().shape)
        assertFalse(rows.single().shape!!.contains("provider-secret"))
    }

    @Test
    fun queryTodoIdIsTransientOnlyAndHistoryStoresListShape() {
        val result = InvocationResultNode.List(
            "result.todos",
            listOf(
                InvocationResultNode.Object(
                    listOf(
                        InvocationResultNode.Object.Entry(
                            "result.todos[0].todoId",
                            InvocationResultNode.Scalar("todo_123", "string"),
                        ),
                    ),
                ),
            ),
        )
        val rows = HistorySanitizer.results("id", result)
        assertEquals("LIST", rows.first().kind)
        assertEquals("1 bounded items", rows.first().shape)
        assertFalse(rows.joinToString { it.shape.orEmpty() }.contains("todo_123"))
    }
}
