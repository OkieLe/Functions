package io.github.ole.agentsdk.isolatedconsumer

import io.github.ole.agentsdk.api.diagnostics.DiagnosticHistoryQuery
import io.github.ole.agentsdk.api.diagnostics.DiagnosticHistoryResult
import io.github.ole.agentsdk.api.diagnostics.DiagnosticOutcomeCategory
import io.github.ole.agentsdk.api.diagnostics.DiagnosticRecord
import io.github.ole.agentsdk.api.diagnostics.DiagnosticsConfiguration
import io.github.ole.agentsdk.api.discovery.DiscoveryOutcome
import io.github.ole.agentsdk.api.discovery.DiscoverySession
import io.github.ole.agentsdk.api.discovery.FunctionDescriptor
import io.github.ole.agentsdk.api.discovery.FunctionScope
import io.github.ole.agentsdk.api.invocation.InvocationCode
import io.github.ole.agentsdk.api.invocation.InvocationOutcome
import io.github.ole.agentsdk.api.discovery.PackageSnapshot
import io.github.ole.agentsdk.api.model.PortableValue
import io.github.ole.agentsdk.api.preparation.PreparedInvocation
import io.github.ole.agentsdk.api.preparation.PreparationOutcome
import io.github.ole.agentsdk.api.selection.ChosenFunction
import io.github.ole.agentsdk.api.preparation.ConfirmationSnapshot
import io.github.ole.agentsdk.api.AppFunctionSdkClient
import io.github.ole.agentsdk.api.invocation.ResultEnvelope
import io.github.ole.agentsdk.api.selection.SelectionOutcome
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertSame
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File
import java.util.concurrent.atomic.AtomicInteger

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

    @Test
    fun releaseEvidenceKeepsArtifactProofSeparateFromAospAcceptance() {
        val evidence = File("../../docs/sdk-release-evidence.md").readText()

        listOf(
            "authorized Android 16",
            "machine-validated",
            "human review",
            "not establish AOSP-02",
            "ReleasedPublicWorkflowFixture",
        ).forEach { expected -> assertTrue("Missing release-evidence boundary: $expected", expected in evidence) }
    }
}

/** Deterministic test-local REL-01 fake that conforms only to staged public API interfaces. */
private class ReleasedPublicWorkflowFixture : AppFunctionSdkClient {
    private val issuedDescriptor = FunctionDescriptor(
        packageName = PACKAGE_NAME,
        functionId = FUNCTION_ID,
        scope = FunctionScope.GLOBAL,
        enabledAtDiscovery = true,
        fingerprint = "a".repeat(64),
    )
    private val dispatches = AtomicInteger(0)
    private val terminalRecord = DiagnosticRecord(
        correlationId = CORRELATION_ID,
        packageName = PACKAGE_NAME,
        functionId = FUNCTION_ID,
        outcomeCategory = DiagnosticOutcomeCategory.Success,
        terminalCompletedAtEpochMillis = 1_700_000_000_000L,
        diagnosticCode = "SUCCESS",
        diagnosticMessage = "Deterministic fixture completed",
    )

    val dispatchCount: Int get() = dispatches.get()

    override suspend fun discover(packageName: String): DiscoveryOutcome = DiscoveryOutcome.Discovered(
        object : DiscoverySession {
            override val snapshot = PackageSnapshot.create(PACKAGE_NAME, listOf(issuedDescriptor))

            override fun choose(descriptor: FunctionDescriptor): SelectionOutcome =
                if (descriptor === issuedDescriptor) SelectionOutcome.Chosen(chosenFunction) else SelectionOutcome.NotIssued
        },
    )

    override fun updateDiagnosticsConfiguration(configuration: DiagnosticsConfiguration) = Unit

    override suspend fun diagnosticHistory(query: DiagnosticHistoryQuery): DiagnosticHistoryResult.Page {
        val normalized = query.normalized()
        val records = if (normalized.correlationId == null || normalized.correlationId == CORRELATION_ID) {
            listOf(terminalRecord)
        } else {
            emptyList()
        }
        return DiagnosticHistoryResult.Page(records, normalized)
    }

    override suspend fun close() = Unit

    private val chosenFunction = object : ChosenFunction {
        override val descriptor: FunctionDescriptor = issuedDescriptor

        override fun prepare(arguments: PortableValue.Object): PreparationOutcome = PreparationOutcome.Prepared(
            object : PreparedInvocation {
                override val confirmation = ConfirmationSnapshot(issuedDescriptor, arguments)

                override suspend fun invoke(): InvocationOutcome = if (dispatches.compareAndSet(0, 1)) {
                    InvocationOutcome.Success(ResultEnvelope(), CORRELATION_ID)
                } else {
                    InvocationOutcome.LocalRejection(InvocationCode.PREPARED_CALL_UNAVAILABLE)
                }
            },
        )
    }

    companion object {
        const val PACKAGE_NAME = "io.github.releasefixture"
        const val FUNCTION_ID = "io.github.releasefixture.Workflow#invoke"
        const val CORRELATION_ID = "released-public-workflow-correlation"
    }
}
