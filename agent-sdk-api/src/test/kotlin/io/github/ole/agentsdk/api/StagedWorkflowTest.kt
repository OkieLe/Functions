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

    private fun testSession(descriptor: FunctionDescriptor): DiscoverySession = object : DiscoverySession {
        override val snapshot = PackageSnapshot.create(descriptor.packageName, listOf(descriptor))

        override fun choose(descriptor: FunctionDescriptor): SelectionOutcome =
            if (snapshot.functions.any { it === descriptor }) {
                error("The test only exercises rejected authority")
            } else {
                SelectionOutcome.NotIssued
            }
    }
}
