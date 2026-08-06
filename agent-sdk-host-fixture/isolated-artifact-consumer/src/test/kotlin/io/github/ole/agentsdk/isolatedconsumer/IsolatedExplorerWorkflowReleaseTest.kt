package io.github.ole.agentsdk.isolatedconsumer

import io.github.ole.agentsdk.api.DiagnosticHistoryQuery
import io.github.ole.agentsdk.api.DiagnosticHistoryResult
import io.github.ole.agentsdk.api.DiscoveryOutcome
import io.github.ole.agentsdk.api.InvocationCode
import io.github.ole.agentsdk.api.InvocationOutcome
import io.github.ole.agentsdk.api.PortableValue
import io.github.ole.agentsdk.api.PreparationOutcome
import io.github.ole.agentsdk.api.SelectionOutcome
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertSame
import org.junit.Assert.assertTrue
import org.junit.Test

class IsolatedExplorerWorkflowReleaseTest {
    @Test
    fun stagedPublicWorkflowCompletesExactlyOneDispatchAndReadsMatchingHistory() = runTest {
        val fixture = ReleasedPublicWorkflowFixture()
        val discovery = fixture.discover("io.github.releasefixture") as DiscoveryOutcome.Discovered
        val issuedDescriptor = discovery.session.snapshot.functions.single()
        val chosen = discovery.session.choose(issuedDescriptor) as SelectionOutcome.Chosen
        val arguments = PortableValue.Object(mapOf("query" to PortableValue.StringValue("release fixture")))
        val prepared = chosen.function.prepare(arguments) as PreparationOutcome.Prepared

        assertSame(issuedDescriptor, prepared.invocation.confirmation.descriptor)
        assertEquals(arguments, prepared.invocation.confirmation.arguments)

        val first = prepared.invocation.invoke() as InvocationOutcome.Success
        assertEquals(ReleasedPublicWorkflowFixture.CORRELATION_ID, first.diagnosticCorrelationId)
        val second = prepared.invocation.invoke() as InvocationOutcome.LocalRejection
        assertEquals(InvocationCode.PREPARED_CALL_UNAVAILABLE, second.code)
        assertEquals(1, fixture.dispatchCount)

        val history = fixture.diagnosticHistory(
            DiagnosticHistoryQuery(correlationId = first.diagnosticCorrelationId),
        ) as DiagnosticHistoryResult.Page
        assertEquals(listOf(first.diagnosticCorrelationId), history.records.map { it.correlationId })
        assertTrue(history.records.all { it.packageName == issuedDescriptor.packageName })
    }
}
