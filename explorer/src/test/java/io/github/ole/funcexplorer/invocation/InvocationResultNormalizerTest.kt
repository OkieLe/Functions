package io.github.ole.funcexplorer.invocation

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class InvocationResultNormalizerTest {
    @Test
    fun normalizesSortedBoundedObjectsAndScalars() {
        val result = InvocationResultNormalizer().normalize(
            RawInvocationValue.ObjectValue(
                mapOf(
                    "z" to RawInvocationValue.BooleanValue(true),
                    "a" to RawInvocationValue.StringValue("ok"),
                ),
            ),
        ) as InvocationResultNode.Object
        assertEquals(listOf("result.a", "result.z"), result.fields.map { it.path })
    }

    @Test
    fun marksUnsupportedAndDeepValues() {
        val result = InvocationResultNormalizer(maxDepth = 1).normalize(
            RawInvocationValue.ObjectValue(
                mapOf("nested" to RawInvocationValue.ObjectValue(mapOf("value" to RawInvocationValue.StringValue("x")))),
            ),
        ) as InvocationResultNode.Object
        val nested = result.fields.single().value as InvocationResultNode.Object
        assertTrue(nested.fields.single().value is InvocationResultNode.Unsupported)
    }

    @Test
    fun enforcesNodeBudgetWithTruncation() {
        val result = InvocationResultNormalizer(maxNodes = 2).normalize(
            RawInvocationValue.ObjectValue(
                mapOf("a" to RawInvocationValue.StringValue("a"), "b" to RawInvocationValue.StringValue("b")),
            ),
        ) as InvocationResultNode.Object
        assertTrue(result.fields.any { it.value is InvocationResultNode.Truncated })
    }

    @Test
    fun normalizesBoundedListsWithStableTodoIds() {
        val result = InvocationResultNormalizer().normalize(
            RawInvocationValue.ListValue(
                listOf(
                    RawInvocationValue.ObjectValue(
                        mapOf("todoId" to RawInvocationValue.StringValue("todo_123")),
                    ),
                ),
            ),
        ) as InvocationResultNode.List
        val item = result.items.single() as InvocationResultNode.Object
        assertEquals("result[0].todoId", item.fields.single().path)
        assertEquals("todo_123", (item.fields.single().value as InvocationResultNode.Scalar).value)
    }

    @Test
    fun preservesStableTodoIdsAcrossMultipleItemsWithinExpandedBudget() {
        val result = InvocationResultNormalizer().normalize(
            RawInvocationValue.ListValue(
                (0 until 6).map { index ->
                    RawInvocationValue.ObjectValue(
                        mapOf("todoId" to RawInvocationValue.StringValue("todo_$index")),
                    )
                },
            ),
        )
        assertTrue(result.toString().contains("todo_5"))
    }

    @Test
    fun unwrapsTodoQueryResponseEnvelopeWithinBoundedDepth() {
        val result = InvocationResultNormalizer().normalize(
            RawInvocationValue.ObjectValue(
                mapOf(
                    "androidAppfunctionsReturnValue" to RawInvocationValue.ListValue(
                        listOf(
                            RawInvocationValue.ObjectValue(
                                mapOf(
                                    "todos" to RawInvocationValue.ListValue(
                                        listOf(
                                            RawInvocationValue.ObjectValue(
                                                mapOf("todoId" to RawInvocationValue.StringValue("todo_123")),
                                            ),
                                        ),
                                    ),
                                ),
                            ),
                        ),
                    ),
                ),
            ),
        )
        val rendered = result.toString()
        assertTrue(rendered.contains("todo_123"))
    }

    @Test
    fun wrappedTodoIdAtSecondListItemIsNotDepthUnsupported() {
        val result = InvocationResultNormalizer().normalize(
            RawInvocationValue.ObjectValue(
                mapOf(
                    "androidAppfunctionsReturnValue" to RawInvocationValue.ListValue(
                        listOf(
                            RawInvocationValue.ObjectValue(
                                mapOf(
                                    "todos" to RawInvocationValue.ListValue(
                                        listOf(
                                            RawInvocationValue.ObjectValue(mapOf("todoId" to RawInvocationValue.StringValue("todo_1"))),
                                            RawInvocationValue.ObjectValue(mapOf("todoId" to RawInvocationValue.StringValue("todo_2"))),
                                        ),
                                    ),
                                ),
                            ),
                        ),
                    ),
                ),
            ),
        )
        val rendered = result.toString()
        assertTrue(rendered.contains("todo_2"))
        assertTrue(!rendered.contains("todos[1].todoId[0]: depth exceeds supported limit"))
    }
}
