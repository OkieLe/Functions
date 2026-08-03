package io.github.ole.agentsdk.testsupport

import io.github.ole.agentsdk.api.AppFunctionSdkClient
import io.github.ole.agentsdk.api.ChosenFunction
import io.github.ole.agentsdk.api.ConfirmationSnapshot
import io.github.ole.agentsdk.api.DiagnosticHistoryQuery
import io.github.ole.agentsdk.api.DiagnosticHistoryResult
import io.github.ole.agentsdk.api.DiagnosticsConfiguration
import io.github.ole.agentsdk.api.DiscoveryOutcome
import io.github.ole.agentsdk.api.DiscoverySession
import io.github.ole.agentsdk.api.FunctionDescriptor
import io.github.ole.agentsdk.api.InvocationCode
import io.github.ole.agentsdk.api.InvocationOutcome
import io.github.ole.agentsdk.api.PackageSnapshot
import io.github.ole.agentsdk.api.PortableValue
import io.github.ole.agentsdk.api.PreparedInvocation
import io.github.ole.agentsdk.api.PreparationOutcome
import io.github.ole.agentsdk.api.PreparationOutcomeCode
import io.github.ole.agentsdk.api.ResultEnvelope
import io.github.ole.agentsdk.api.SelectionOutcome

/**
 * Deterministic JVM-only implementation of the released staged SDK facade for host tests.
 * Scripts and observations use only public API values; issued workflow authority stays private.
 */
class ScriptedAppFunctionSdkClient(
    private val descriptors: List<FunctionDescriptor> = emptyList(),
    var discoveryProblem: DiscoveryOutcome.Problem? = null,
    var selectionProblem: SelectionOutcome.Problem? = null,
    var preparationProblem: PreparationOutcome.Problem? = null,
    var invocationOutcome: InvocationOutcome = InvocationOutcome.Success(ResultEnvelope()),
    var historyResult: DiagnosticHistoryResult = DiagnosticHistoryResult.InvalidCursor,
) : AppFunctionSdkClient {
    sealed interface Call {
        data class Discover(val packageName: String) : Call
        data class Choose(val descriptor: FunctionDescriptor) : Call
        data class Prepare(val descriptor: FunctionDescriptor, val arguments: PortableValue.Object) : Call
        data class Invoke(val descriptor: FunctionDescriptor) : Call
        data class UpdateDiagnostics(val configuration: DiagnosticsConfiguration) : Call
        data class DiagnosticHistory(val query: DiagnosticHistoryQuery) : Call
    }

    val calls = mutableListOf<Call>()
    val historyQueries = mutableListOf<DiagnosticHistoryQuery>()
    var configuration: DiagnosticsConfiguration = DiagnosticsConfiguration()
        private set

    private val attempts = mutableMapOf<PreparedInvocation, Int>()

    override suspend fun discover(packageName: String): DiscoveryOutcome {
        calls += Call.Discover(packageName)
        discoveryProblem?.let { return it }
        val issued = descriptors.filter { it.packageName == packageName }
        return DiscoveryOutcome.Discovered(Session(PackageSnapshot.create(packageName, issued)))
    }

    override fun updateDiagnosticsConfiguration(configuration: DiagnosticsConfiguration) {
        this.configuration = configuration
        calls += Call.UpdateDiagnostics(configuration)
    }

    override suspend fun diagnosticHistory(query: DiagnosticHistoryQuery): DiagnosticHistoryResult {
        historyQueries += query
        calls += Call.DiagnosticHistory(query)
        return historyResult
    }

    fun invocationAttempts(invocation: PreparedInvocation): Int = attempts[invocation] ?: 0

    private inner class Session(override val snapshot: PackageSnapshot) : DiscoverySession {
        override fun choose(descriptor: FunctionDescriptor): SelectionOutcome {
            calls += Call.Choose(descriptor)
            selectionProblem?.let { return it }
            if (descriptor !in snapshot.functions) return SelectionOutcome.NotIssued
            return SelectionOutcome.Chosen(Choice(descriptor))
        }
    }

    private inner class Choice(override val descriptor: FunctionDescriptor) : ChosenFunction {
        override fun prepare(arguments: PortableValue.Object): PreparationOutcome {
            calls += Call.Prepare(descriptor, arguments)
            preparationProblem?.let { return it }
            return PreparationOutcome.Prepared(Prepared(ConfirmationSnapshot(descriptor, arguments)))
        }
    }

    private inner class Prepared(override val confirmation: ConfirmationSnapshot) : PreparedInvocation {
        private var consumed = false

        override suspend fun invoke(): InvocationOutcome {
            attempts[this] = invocationAttempts(this) + 1
            calls += Call.Invoke(confirmation.descriptor)
            if (consumed) return InvocationOutcome.LocalRejection(InvocationCode.PREPARED_CALL_UNAVAILABLE)
            consumed = true
            return invocationOutcome
        }
    }

    companion object {
        fun diagnostics(
            captureEnabled: Boolean = false,
            sharedPayloadByteLimit: Int = 64 * 1024,
        ): DiagnosticsConfiguration = DiagnosticsConfiguration(captureEnabled, sharedPayloadByteLimit)

        fun argumentRejected(summary: String = "Fix the supplied arguments"): PreparationOutcome.Problem =
            PreparationOutcome.Problem(PreparationOutcomeCode.ARGUMENT_REJECTED, summary)
    }
}
