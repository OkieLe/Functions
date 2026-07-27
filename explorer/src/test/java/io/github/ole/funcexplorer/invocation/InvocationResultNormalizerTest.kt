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
}
