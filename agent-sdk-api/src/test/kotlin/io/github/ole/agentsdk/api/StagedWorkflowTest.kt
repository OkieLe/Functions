package io.github.ole.agentsdk.api

import io.github.ole.agentsdk.api.discovery.*
import io.github.ole.agentsdk.api.invocation.*
import io.github.ole.agentsdk.api.model.CallableContract
import io.github.ole.agentsdk.api.model.CallableMetadata
import io.github.ole.agentsdk.api.model.PortableValue
import io.github.ole.agentsdk.api.preparation.*
import io.github.ole.agentsdk.api.selection.*

import kotlinx.serialization.json.Json
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertThrows
import org.junit.Assert.assertTrue
import org.junit.Test

class StagedWorkflowTest {
    private val descriptor = FunctionDescriptor.fromContract(
        CallableContract(
            "com.example.target",
            "create",
            FunctionScope.GLOBAL,
            true,
            CallableMetadata()
        ),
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
    fun emptySnapshotHasNoSelectableDescriptorAndSnapshotOrderingIsDeterministic() {
        val beta = descriptor.copy(functionId = "beta", fingerprint = "b".repeat(64))
        val alpha = descriptor.copy(functionId = "alpha", fingerprint = "a".repeat(64))
        val empty = PackageSnapshot.create(descriptor.packageName, emptyList())
        val session = fakeSession(empty)

        assertTrue(session.snapshot.functions.isEmpty())
        assertEquals(SelectionOutcome.NotIssued, session.choose(descriptor))
        assertEquals(listOf("alpha", "beta"), PackageSnapshot.create(descriptor.packageName, listOf(beta, alpha)).functions.map { it.functionId })
    }

    @Test
    fun issuedSessionIsPackageScopedImmutableAndPreparationsHaveIndependentConfirmationAndLifecycle() = runBlocking {
        val first = descriptor.copy(functionId = "first", fingerprint = "1".repeat(64))
        val session = issuedSession(first)
        val choice = (session.choose(first) as SelectionOutcome.Chosen).function
        val firstPrepared = (choice.prepare(PortableValue.Object(mapOf("title" to PortableValue.StringValue("one")))) as PreparationOutcome.Prepared).invocation
        val secondPrepared = (choice.prepare(PortableValue.Object(mapOf("title" to PortableValue.StringValue("two")))) as PreparationOutcome.Prepared).invocation

        assertEquals("com.example.target", session.snapshot.packageName)
        assertEquals("one", (firstPrepared.confirmation.arguments.fields.getValue("title") as PortableValue.StringValue).value)
        assertEquals("two", (secondPrepared.confirmation.arguments.fields.getValue("title") as PortableValue.StringValue).value)
        assertEquals(InvocationCode.SUCCESS, firstPrepared.invoke().code)
        assertEquals(InvocationCode.SUCCESS, secondPrepared.invoke().code)
        assertEquals(InvocationCode.PREPARED_CALL_UNAVAILABLE, firstPrepared.invoke().code)
        assertEquals(InvocationCode.PREPARED_CALL_UNAVAILABLE, secondPrepared.invoke().code)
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

    private fun testSession(descriptor: FunctionDescriptor): DiscoverySession {
        val snapshot = PackageSnapshot.create(descriptor.packageName, listOf(descriptor))
        return fakeSession(snapshot)
    }

    private fun issuedSession(descriptor: FunctionDescriptor): DiscoverySession {
        val snapshot = PackageSnapshot.create(descriptor.packageName, listOf(descriptor))
        return object : DiscoverySession {
            override val snapshot = snapshot
            override fun choose(selected: FunctionDescriptor): SelectionOutcome {
                if (snapshot.functions.single() !== selected) return SelectionOutcome.NotIssued
                return SelectionOutcome.Chosen(object : ChosenFunction {
                    override val descriptor = selected
                    override fun prepare(arguments: PortableValue.Object): PreparationOutcome {
                        var consumed = false
                        return PreparationOutcome.Prepared(object : PreparedInvocation {
                            override val confirmation = ConfirmationSnapshot(selected, arguments)
                            override suspend fun invoke(): InvocationOutcome = if (consumed) {
                                InvocationOutcome.LocalRejection(InvocationCode.PREPARED_CALL_UNAVAILABLE)
                            } else {
                                consumed = true
                                InvocationOutcome.Success(ResultEnvelope())
                            }
                        })
                    }
                })
            }
        }
    }

    private fun fakeSession(snapshot: PackageSnapshot): DiscoverySession = object : DiscoverySession {
        override val snapshot = snapshot
        override fun choose(descriptor: FunctionDescriptor): SelectionOutcome = SelectionOutcome.NotIssued
    }
}
