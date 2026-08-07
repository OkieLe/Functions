package io.github.ole.funcexplorer

import io.github.ole.agentsdk.api.AppFunctionSdkClient
import io.github.ole.agentsdk.api.selection.ChosenFunction
import io.github.ole.agentsdk.api.preparation.ConfirmationSnapshot
import io.github.ole.agentsdk.api.diagnostics.DiagnosticHistoryQuery
import io.github.ole.agentsdk.api.diagnostics.DiagnosticHistoryResult
import io.github.ole.agentsdk.api.diagnostics.DiagnosticOutcomeCategory
import io.github.ole.agentsdk.api.diagnostics.DiagnosticRecord
import io.github.ole.agentsdk.api.diagnostics.DiagnosticsConfiguration
import io.github.ole.agentsdk.api.discovery.DiscoveryOutcome
import io.github.ole.agentsdk.api.discovery.DiscoverySession
import io.github.ole.agentsdk.api.discovery.FunctionDescriptor
import io.github.ole.agentsdk.api.discovery.FunctionScope
import io.github.ole.agentsdk.api.invocation.InvocationOutcome
import io.github.ole.agentsdk.api.discovery.PackageSnapshot
import io.github.ole.agentsdk.api.model.PortableValue
import io.github.ole.agentsdk.api.preparation.PreparedInvocation
import io.github.ole.agentsdk.api.preparation.PreparationOutcome
import io.github.ole.agentsdk.api.selection.SelectionOutcome
import io.github.ole.agentsdk.api.invocation.ResultEnvelope
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class ExplorerSdkDiagnosticsRecreationTest {
    @Test
    fun stableCompositionNamespaceReturnsTerminalCorrelationAfterClientRecreation() = runBlocking {
        val store = DurablePublicDiagnosticStore()
        var capturedNamespace: String? = null
        val factory: (DiagnosticsConfiguration) -> AppFunctionSdkClient = { configuration ->
            capturedNamespace = configuration.namespace
            DurablePublicClient(configuration.namespace!!, store)
        }

        val first = ExplorerSdkComposition.configured(factory)
        val outcome = stagedInvocation(first).invoke()
        first.close()
        val second = ExplorerSdkComposition.configured(factory)
        val page = second.diagnosticHistory(DiagnosticHistoryQuery(limit = 10)) as DiagnosticHistoryResult.Page

        assertEquals(ExplorerSdkComposition.DIAGNOSTICS_NAMESPACE, capturedNamespace)
        assertEquals((outcome as InvocationOutcome.Success).diagnosticCorrelationId, page.records.single().correlationId)
        assertTrue(page.records.single().diagnosticMessage.contains("redacted"))
    }

    private suspend fun stagedInvocation(client: AppFunctionSdkClient): PreparedInvocation {
        val discovered = client.discover("io.github.ole.todo") as DiscoveryOutcome.Discovered
        val chosen = discovered.session.choose(discovered.session.snapshot.functions.single()) as SelectionOutcome.Chosen
        return (chosen.function.prepare(PortableValue.Object(mapOf("title" to PortableValue.StringValue("milk")))) as PreparationOutcome.Prepared).invocation
    }
}

private class DurablePublicDiagnosticStore {
    val records = mutableListOf<DiagnosticRecord>()
}

private class DurablePublicClient(
    private val namespace: String,
    private val store: DurablePublicDiagnosticStore,
) : AppFunctionSdkClient {
    private val descriptor = FunctionDescriptor(
        packageName = "io.github.ole.todo",
        functionId = "createTodo",
        scope = FunctionScope.GLOBAL,
        enabledAtDiscovery = true,
        fingerprint = "b".repeat(64),
    )

    override suspend fun discover(packageName: String): DiscoveryOutcome = DiscoveryOutcome.Discovered(object : DiscoverySession {
        override val snapshot = PackageSnapshot.create(packageName, listOf(descriptor))
        override fun choose(descriptor: FunctionDescriptor): SelectionOutcome = SelectionOutcome.Chosen(object : ChosenFunction {
            override val descriptor = this@DurablePublicClient.descriptor
            override fun prepare(arguments: PortableValue.Object): PreparationOutcome = PreparationOutcome.Prepared(object : PreparedInvocation {
                override val confirmation = ConfirmationSnapshot(this@DurablePublicClient.descriptor, arguments)
                override suspend fun invoke(): InvocationOutcome.Success {
                    val outcome = InvocationOutcome.Success(ResultEnvelope(), diagnosticCorrelationId = "diag-fixed-correlation")
                    store.records += DiagnosticRecord(
                        correlationId = outcome.diagnosticCorrelationId,
                        packageName = this@DurablePublicClient.descriptor.packageName,
                        functionId = this@DurablePublicClient.descriptor.functionId,
                        outcomeCategory = DiagnosticOutcomeCategory.Success,
                        terminalCompletedAtEpochMillis = 1L,
                        diagnosticCode = outcome.code.name,
                        diagnosticMessage = "fixed-redacted terminal success in $namespace",
                    )
                    return outcome
                }
            })
        })
    })

    override fun updateDiagnosticsConfiguration(configuration: DiagnosticsConfiguration) = Unit
    override suspend fun diagnosticHistory(query: DiagnosticHistoryQuery): DiagnosticHistoryResult =
        DiagnosticHistoryResult.Page(store.records.take(query.limit), query.normalized())
    override suspend fun close() = Unit
}
