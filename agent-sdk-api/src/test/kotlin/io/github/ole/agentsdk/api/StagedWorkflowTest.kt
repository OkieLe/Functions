package io.github.ole.agentsdk.api

import kotlinx.serialization.json.Json
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class StagedWorkflowTest {
    private val descriptor = FunctionDescriptor.fromContract(
        CallableContract("com.example.target", "create", FunctionScope.GLOBAL, true, CallableMetadata()),
    )

    @Test
    fun confirmationSnapshotIsImmutableSerializableAndCanonical() {
        val snapshot = ConfirmationSnapshot(
            descriptor = descriptor,
            arguments = PortableValue.Object(mapOf("z" to PortableValue.StringValue("last"), "a" to PortableValue.IntValue(1))),
        )

        val encoded = Json.encodeToString(ConfirmationSnapshot.serializer(), snapshot)
        val decoded = Json.decodeFromString(ConfirmationSnapshot.serializer(), encoded)

        assertEquals(snapshot, decoded)
        assertEquals(listOf("a", "z"), snapshot.arguments.fields.keys.toList())
        assertFalse(DiscoverySession::class.java.interfaces.any { it.name == "java.io.Serializable" })
        assertFalse(ChosenFunction::class.java.interfaces.any { it.name == "java.io.Serializable" })
        assertFalse(PreparedInvocation::class.java.interfaces.any { it.name == "java.io.Serializable" })
    }

    @Test
    fun copiedDisplayDescriptorCannotBeChosenByAnIssuedSession() {
        val session = testSession(descriptor)
        val copied = descriptor.copy()

        assertEquals(SelectionOutcome.NotIssued, session.choose(copied))
    }

    private fun testSession(descriptor: FunctionDescriptor): DiscoverySession =
        error("The staged test implementation is introduced with the public contract")
}
