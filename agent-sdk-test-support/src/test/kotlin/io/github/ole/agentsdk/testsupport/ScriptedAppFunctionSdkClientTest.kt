package io.github.ole.agentsdk.testsupport

import io.github.ole.agentsdk.api.DiagnosticHistoryQuery
import io.github.ole.agentsdk.api.DiagnosticHistoryResult
import io.github.ole.agentsdk.api.DiscoveryOutcome
import io.github.ole.agentsdk.api.FunctionDescriptor
import io.github.ole.agentsdk.api.FunctionScope
import io.github.ole.agentsdk.api.InvocationCode
import io.github.ole.agentsdk.api.InvocationOutcome
import io.github.ole.agentsdk.api.PortableValue
import io.github.ole.agentsdk.api.PreparationOutcome
import io.github.ole.agentsdk.api.SelectionOutcome
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class ScriptedAppFunctionSdkClientTest {
    private val descriptor = FunctionDescriptor(
        packageName = "io.github.example.provider",
        functionId = "createTodo",
        scope = FunctionScope.GLOBAL,
        enabledAtDiscovery = true,
        fingerprint = "a".repeat(64),
    )

    @Test
    fun scriptsStagedOutcomesAndRecordsOnlyPublicCalls() = runTest {
        val client = ScriptedAppFunctionSdkClient(
            discovery = DiscoveryOutcome.Discovered,
            descriptors = listOf(descriptor),
            invocation = InvocationOutcome.Success,
        )

        val session = (client.discover(descriptor.packageName) as DiscoveryOutcome.Discovered).session
        val choice = (session.choose(descriptor) as SelectionOutcome.Chosen).function
        val prepared = (choice.prepare(PortableValue.Object(emptyMap())) as PreparationOutcome.Prepared).invocation

        assertEquals(InvocationCode.SUCCESS, prepared.invoke().code)
        assertEquals(
            listOf(
                ScriptedAppFunctionSdkClient.Call.Discover(descriptor.packageName),
                ScriptedAppFunctionSdkClient.Call.Choose(descriptor),
                ScriptedAppFunctionSdkClient.Call.Prepare(descriptor, PortableValue.Object(emptyMap())),
                ScriptedAppFunctionSdkClient.Call.Invoke(descriptor),
            ),
            client.calls,
        )
        assertEquals(1, client.invocationAttempts(prepared))
    }

    @Test
    fun choicesRequireTheirIssuedSessionAndPreparedCallsAreIndependentAndOneShot() = runTest {
        val client = ScriptedAppFunctionSdkClient(descriptors = listOf(descriptor))
        val otherSession = (client.discover(descriptor.packageName) as DiscoveryOutcome.Discovered).session
        val session = (client.discover(descriptor.packageName) as DiscoveryOutcome.Discovered).session

        assertEquals(SelectionOutcomeCode.NOT_ISSUED, (otherSession.choose(descriptor.copy(functionId = "other")) as SelectionOutcome.Problem).code)
        val choice = (session.choose(descriptor) as SelectionOutcome.Chosen).function
        val first = (choice.prepare(PortableValue.Object(mapOf("title" to PortableValue.StringValue("one")))) as PreparationOutcome.Prepared).invocation
        val second = (choice.prepare(PortableValue.Object(mapOf("title" to PortableValue.StringValue("two")))) as PreparationOutcome.Prepared).invocation

        assertEquals(InvocationCode.SUCCESS, first.invoke().code)
        assertEquals(InvocationCode.PREPARED_CALL_UNAVAILABLE, first.invoke().code)
        assertEquals(InvocationCode.SUCCESS, second.invoke().code)
        assertEquals(2, client.invocationAttempts(first))
        assertEquals(1, client.invocationAttempts(second))
    }

    @Test
    fun exposesDiagnosticsConfigurationAndBoundedHistoryOnSameClient() = runTest {
        val client = ScriptedAppFunctionSdkClient(descriptors = listOf(descriptor))
        val query = DiagnosticHistoryQuery(packageName = descriptor.packageName, limit = 1)

        client.updateDiagnosticsConfiguration(ScriptedAppFunctionSdkClient.diagnostics(captureEnabled = true, sharedPayloadByteLimit = 1024))
        assertTrue(client.configuration.captureEnabled)
        assertEquals(DiagnosticHistoryResult.InvalidCursor, client.diagnosticHistory(query))
        assertEquals(listOf(query), client.historyQueries)
    }
}
