package io.github.ole.funcexplorer.forms

import io.github.ole.agentsdk.api.schema.CallableMetadata
import io.github.ole.agentsdk.api.schema.MetadataNode
import io.github.ole.agentsdk.api.schema.ParameterNode
import io.github.ole.agentsdk.api.value.PortableValue
import io.github.ole.agentsdk.api.schema.ScalarKind
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class PublicMetadataFormTest {
    @Test fun `finite public object builds canonical portable arguments when valid`() {
        val form = PublicMetadataForm.create(
            CallableMetadata(parameters = listOf(
                ParameterNode("todo", true, MetadataNode.Object(mapOf(
                    "title" to MetadataNode.Scalar(ScalarKind.STRING),
                    "dueDate" to MetadataNode.Scalar(ScalarKind.STRING, nullable = true),
                ), requiredNames = setOf("title"))),
            )),
        ) as PublicMetadataForm.Available

        assertFalse(form.isValid)
        val completed = form.update("todo.title", "Buy milk")
        assertTrue(completed.isValid)
        assertEquals(
            PortableValue.Object(mapOf("todo" to PortableValue.Object(mapOf("title" to PortableValue.StringValue("Buy milk"))))),
            completed.arguments,
        )
    }

    @Test fun `lossy or unsupported metadata remains unavailable`() {
        val unavailable = PublicMetadataForm.create(
            CallableMetadata(parameters = listOf(
                ParameterNode("items", true, MetadataNode.Array(MetadataNode.Scalar(ScalarKind.STRING))),
            )),
        ) as PublicMetadataForm.Unavailable

        assertTrue(unavailable.reason.contains("arrays"))
    }
}
