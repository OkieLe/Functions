package io.github.ole.agentsdk.api

import kotlinx.serialization.json.Json
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertThrows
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

    @Test
    fun closedProblemsAndTerminalOutcomesCarrySafeSerializableRecoveryData() {
        val discovery = DiscoveryOutcome.Problem(DiscoveryOutcomeCode.PACKAGE_UNAVAILABLE, "The package cannot be discovered")
        val selection = SelectionOutcome.Problem(SelectionOutcomeCode.SESSION_UNAVAILABLE, "Discover the package again")
        val preparation = PreparationOutcome.Problem(PreparationOutcomeCode.ARGUMENT_REJECTED, "Fix the supplied arguments")
        val unavailable = InvocationOutcome.AvailabilityOrPolicy(
            InvocationCode.TARGET_UNAVAILABLE,
            "The target is unavailable; rediscover before another attempt",
        )
        val provider = InvocationOutcome.ProviderFailure()
        val stale = InvocationOutcome.LocalRejection(InvocationCode.STALE_SELECTION)
        val uncertain = InvocationOutcome.UncertainAfterDispatch(
            reason = "The provider may have received the invocation",
            diagnosticCorrelationId = "correlation-123",
        )

        assertTrue(Json.encodeToString(DiscoveryOutcome.Problem.serializer(), discovery).contains("summary"))
        assertTrue(Json.encodeToString(SelectionOutcome.Problem.serializer(), selection).contains("summary"))
        assertTrue(Json.encodeToString(PreparationOutcome.Problem.serializer(), preparation).contains("summary"))
        assertEquals("The target is unavailable; rediscover before another attempt", unavailable.summary)
        assertEquals(InvocationCode.STALE_SELECTION, stale.code)
        assertEquals("correlation-123", uncertain.diagnosticCorrelationId)
        assertFalse(Json.encodeToString(uncertain).contains("retry"))
        assertTrue(Json { encodeDefaults = true }.encodeToString(InvocationOutcome.ProviderFailure.serializer(), provider).contains("message"))
        assertThrows(IllegalArgumentException::class.java) {
            InvocationOutcome.UncertainAfterDispatch(reason = "", diagnosticCorrelationId = "correlation-123")
        }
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
