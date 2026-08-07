package io.github.ole.agentsdk.testsupport

import io.github.ole.agentsdk.api.diagnostics.DiagnosticHistoryQuery
import io.github.ole.agentsdk.api.diagnostics.DiagnosticHistoryResult
import io.github.ole.agentsdk.api.discovery.DiscoveryOutcome
import io.github.ole.agentsdk.api.discovery.FunctionDescriptor
import io.github.ole.agentsdk.api.discovery.FunctionScope
import io.github.ole.agentsdk.api.invocation.InvocationCode
import io.github.ole.agentsdk.api.invocation.InvocationOutcome
import io.github.ole.agentsdk.api.value.PortableValue
import io.github.ole.agentsdk.api.preparation.PreparationOutcome
import io.github.ole.agentsdk.api.selection.SelectionOutcome
import io.github.ole.agentsdk.api.selection.SelectionOutcomeCode
import kotlinx.coroutines.test.runTest
import java.util.concurrent.CountDownLatch
import java.util.concurrent.Executors
import java.util.concurrent.TimeUnit
import kotlinx.coroutines.runBlocking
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
            descriptors = listOf(descriptor),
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

        assertEquals(SelectionOutcome.NotIssued, otherSession.choose(descriptor.copy()))
        assertEquals(SelectionOutcome.NotIssued, otherSession.choose(descriptor.copy(functionId = "other")))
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
    fun preparedInvocationIsAtomicAndAccurateUnderConcurrentContention() = runTest {
        val client = ScriptedAppFunctionSdkClient(descriptors = listOf(descriptor))
        val session = (client.discover(descriptor.packageName) as DiscoveryOutcome.Discovered).session
        val choice = (session.choose(session.snapshot.functions.single()) as SelectionOutcome.Chosen).function
        val prepared = (choice.prepare(PortableValue.Object(emptyMap())) as PreparationOutcome.Prepared).invocation
        val contenders = 12
        val ready = CountDownLatch(contenders)
        val start = CountDownLatch(1)
        val finished = CountDownLatch(contenders)
        val outcomes = java.util.concurrent.ConcurrentLinkedQueue<InvocationOutcome>()
        val executor = Executors.newFixedThreadPool(contenders)

        repeat(contenders) {
            executor.execute {
                ready.countDown()
                start.await()
                outcomes += runBlocking { prepared.invoke() }
                finished.countDown()
            }
        }
        assertTrue(ready.await(5, TimeUnit.SECONDS))
        start.countDown()
        assertTrue(finished.await(5, TimeUnit.SECONDS))
        executor.shutdown()

        assertEquals(1, outcomes.count { it.code == InvocationCode.SUCCESS })
        assertEquals(contenders - 1, outcomes.count { it.code == InvocationCode.PREPARED_CALL_UNAVAILABLE })
        assertEquals(contenders, client.invocationAttempts(prepared))
        assertEquals(contenders, client.calls.count { it is ScriptedAppFunctionSdkClient.Call.Invoke })
    }

    @Test
    fun exposesDiagnosticsConfigurationAndBoundedHistoryOnSameClient() = runTest {
        val client = ScriptedAppFunctionSdkClient(descriptors = listOf(descriptor))
        val query = DiagnosticHistoryQuery(packageName = descriptor.packageName, limit = 1)

        client.updateDiagnosticsConfiguration(ScriptedAppFunctionSdkClient.diagnostics(namespace = "test"))
        assertTrue(client.configuration.enabled)
        assertEquals(DiagnosticHistoryResult.InvalidCursor, client.diagnosticHistory(query))
        assertEquals(listOf(query), client.historyQueries)
    }
}
