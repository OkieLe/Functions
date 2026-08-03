package io.github.ole.agentsdk.hostfixture

import io.github.ole.agentsdk.api.DiagnosticHistoryQuery
import io.github.ole.agentsdk.api.DiagnosticHistoryResult
import io.github.ole.agentsdk.api.DiagnosticsConfiguration
import io.github.ole.agentsdk.api.DiscoveryOutcome
import io.github.ole.agentsdk.api.DiscoverySession
import io.github.ole.agentsdk.api.FunctionDescriptor
import io.github.ole.agentsdk.api.FunctionScope
import io.github.ole.agentsdk.api.InvocationCode
import io.github.ole.agentsdk.api.InvocationOutcome
import io.github.ole.agentsdk.api.PortableValue
import io.github.ole.agentsdk.api.PreparedInvocation
import io.github.ole.agentsdk.api.PreparationOutcome
import io.github.ole.agentsdk.api.SelectionOutcome
import io.github.ole.agentsdk.testsupport.ScriptedAppFunctionSdkClient
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class PublicHostFlowTest {
    private val descriptor = FunctionDescriptor(
        packageName = "io.github.example.provider",
        functionId = "createTodo",
        scope = FunctionScope.GLOBAL,
        enabledAtDiscovery = true,
        fingerprint = "a".repeat(64),
    )

    @Test
    fun hostRendersImmutableConfirmationBeforeExplicitApprovalInvokes() = runTest {
        val client = ScriptedAppFunctionSdkClient(descriptors = listOf(descriptor))
        val host = PublicHostFlow(client)

        host.discover(descriptor.packageName)
        host.choose(descriptor)
        val confirmation = host.prepare(PortableValue.Object(mapOf("title" to PortableValue.StringValue("Buy milk"))))

        assertEquals(descriptor, confirmation.descriptor)
        assertFalse(client.calls.any { it is ScriptedAppFunctionSdkClient.Call.Invoke })
        assertEquals(InvocationCode.SUCCESS, host.approve().code)
        assertEquals(1, client.calls.filterIsInstance<ScriptedAppFunctionSdkClient.Call.Invoke>().size)
    }

    @Test
    fun preparedCallsAreConsumedOnceWhileSeparatelyPreparedCallsRemainInvokable() = runTest {
        val client = ScriptedAppFunctionSdkClient(descriptors = listOf(descriptor))
        val host = PublicHostFlow(client)
        host.discover(descriptor.packageName)
        host.choose(descriptor)
        val first = host.prepare(PortableValue.Object(mapOf("title" to PortableValue.StringValue("first"))))
        val second = host.prepare(PortableValue.Object(mapOf("title" to PortableValue.StringValue("second"))))

        assertEquals(InvocationCode.SUCCESS, host.approve(first).code)
        assertEquals(InvocationCode.PREPARED_CALL_UNAVAILABLE, host.approve(first).code)
        assertEquals(InvocationCode.SUCCESS, host.approve(second).code)
    }

    @Test
    fun discardedAuthorityCannotAdvanceReplacementWorkflow() = runTest {
        val firstClient = ScriptedAppFunctionSdkClient(descriptors = listOf(descriptor))
        val firstHost = PublicHostFlow(firstClient)
        firstHost.discover(descriptor.packageName)
        firstHost.choose(descriptor)
        val discarded = firstHost.prepare(PortableValue.Object(emptyMap()))
        val replacement = ScriptedAppFunctionSdkClient(descriptors = listOf(descriptor))

        assertEquals(InvocationCode.SUCCESS, firstHost.approve(discarded).code)
        assertTrue(replacement.calls.isEmpty())

        val replacementHost = PublicHostFlow(replacement)
        replacementHost.discover(descriptor.packageName)
        replacementHost.choose(descriptor)
        val replacementPrepared = replacementHost.prepare(PortableValue.Object(emptyMap()))
        assertEquals(InvocationCode.SUCCESS, replacementHost.approve(replacementPrepared).code)
        assertEquals(1, replacement.calls.filterIsInstance<ScriptedAppFunctionSdkClient.Call.Invoke>().size)
    }

    @Test
    fun fixtureUsesSameClientForDiagnosticsConfigurationAndHistory() = runTest {
        val client = ScriptedAppFunctionSdkClient(descriptors = listOf(descriptor))
        val host = PublicHostFlow(client)
        val query = DiagnosticHistoryQuery(packageName = descriptor.packageName, limit = 1)

        host.enableDiagnostics()
        assertEquals(DiagnosticHistoryResult.InvalidCursor, host.history(query))
        assertTrue(client.configuration.captureEnabled)
        assertEquals(listOf(query), client.historyQueries)
    }
}

/** Example host-only workflow: rendering precedes the host's explicit approval action. */
private class PublicHostFlow(private val client: io.github.ole.agentsdk.api.AppFunctionSdkClient) {
    private lateinit var session: DiscoverySession
    private var chosen: io.github.ole.agentsdk.api.ChosenFunction? = null
    private val preparedByConfirmation = mutableMapOf<io.github.ole.agentsdk.api.ConfirmationSnapshot, PreparedInvocation>()
    private var latestConfirmation: io.github.ole.agentsdk.api.ConfirmationSnapshot? = null

    suspend fun discover(packageName: String) {
        session = (client.discover(packageName) as DiscoveryOutcome.Discovered).session
    }

    fun choose(descriptor: FunctionDescriptor) {
        chosen = (session.choose(descriptor) as SelectionOutcome.Chosen).function
    }

    fun prepare(arguments: PortableValue.Object): io.github.ole.agentsdk.api.ConfirmationSnapshot {
        val invocation = (checkNotNull(chosen).prepare(arguments) as PreparationOutcome.Prepared).invocation
        return invocation.confirmation.also { confirmation ->
            preparedByConfirmation[confirmation] = invocation
            latestConfirmation = confirmation
        }
    }

    suspend fun approve(
        confirmation: io.github.ole.agentsdk.api.ConfirmationSnapshot = checkNotNull(latestConfirmation),
    ): InvocationOutcome = checkNotNull(preparedByConfirmation[confirmation]).invoke()

    fun enableDiagnostics() {
        client.updateDiagnosticsConfiguration(DiagnosticsConfiguration(captureEnabled = true, sharedPayloadByteLimit = 1024))
    }

    suspend fun history(query: DiagnosticHistoryQuery): DiagnosticHistoryResult = client.diagnosticHistory(query)
}
