package io.github.ole.functions.testsupport

import io.github.ole.functions.api.AppFunctionSdkClient
import io.github.ole.functions.api.selection.ChosenFunction
import io.github.ole.functions.api.preparation.ConfirmationSnapshot
import io.github.ole.functions.api.diagnostics.DiagnosticHistoryQuery
import io.github.ole.functions.api.diagnostics.DiagnosticHistoryResult
import io.github.ole.functions.api.diagnostics.DiagnosticsConfiguration
import io.github.ole.functions.api.discovery.DiscoveryOutcome
import io.github.ole.functions.api.discovery.DiscoverySession
import io.github.ole.functions.api.discovery.FunctionDescriptor
import io.github.ole.functions.api.invocation.InvocationCode
import io.github.ole.functions.api.invocation.InvocationOutcome
import io.github.ole.functions.api.discovery.PackageSnapshot
import io.github.ole.functions.api.value.PortableValue
import io.github.ole.functions.api.preparation.PreparedInvocation
import io.github.ole.functions.api.preparation.PreparationOutcome
import io.github.ole.functions.api.preparation.PreparationOutcomeCode
import io.github.ole.functions.api.invocation.ResultEnvelope
import io.github.ole.functions.api.selection.SelectionOutcome
import java.util.concurrent.atomic.AtomicBoolean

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

    private val observationLock = Any()
    private val attempts = mutableMapOf<PreparedInvocation, Int>()

    override suspend fun discover(packageName: String): DiscoveryOutcome {
        recordCall(Call.Discover(packageName))
        discoveryProblem?.let { return it }
        val issued = descriptors.filter { it.packageName == packageName }
        val snapshot = PackageSnapshot.create(packageName, issued)
        return DiscoveryOutcome.Discovered(object : DiscoverySession {
            override val snapshot = snapshot

            override fun choose(descriptor: FunctionDescriptor): SelectionOutcome {
                recordCall(Call.Choose(descriptor))
                selectionProblem?.let { return it }
                if (snapshot.functions.none { it === descriptor }) return SelectionOutcome.NotIssued
                return SelectionOutcome.Chosen(object : ChosenFunction {
                    override val descriptor = descriptor

                    override fun prepare(arguments: PortableValue.Object): PreparationOutcome {
                        recordCall(Call.Prepare(descriptor, arguments))
                        preparationProblem?.let { return it }
                        val confirmation = ConfirmationSnapshot(descriptor, arguments)
                        val consumed = AtomicBoolean(false)
                        lateinit var prepared: PreparedInvocation
                        prepared = object : PreparedInvocation {
                            override val confirmation = confirmation

                            override suspend fun invoke(): InvocationOutcome {
                                synchronized(observationLock) {
                                    attempts[prepared] = (attempts[prepared] ?: 0) + 1
                                    calls += Call.Invoke(descriptor)
                                }
                                if (!consumed.compareAndSet(false, true)) {
                                    return InvocationOutcome.LocalRejection(InvocationCode.PREPARED_CALL_UNAVAILABLE)
                                }
                                return invocationOutcome
                            }
                        }
                        return PreparationOutcome.Prepared(prepared)
                    }
                })
            }
        })
    }

    override fun updateDiagnosticsConfiguration(configuration: DiagnosticsConfiguration) {
        this.configuration = configuration
        recordCall(Call.UpdateDiagnostics(configuration))
    }

    override suspend fun diagnosticHistory(query: DiagnosticHistoryQuery): DiagnosticHistoryResult {
        synchronized(observationLock) { historyQueries += query }
        recordCall(Call.DiagnosticHistory(query))
        return historyResult
    }

    override suspend fun close() = Unit

    fun invocationAttempts(invocation: PreparedInvocation): Int = synchronized(observationLock) {
        attempts[invocation] ?: 0
    }

    private fun recordCall(call: Call) = synchronized(observationLock) { calls += call }

    companion object {
        fun diagnostics(namespace: String? = "scripted"): DiagnosticsConfiguration =
            DiagnosticsConfiguration(namespace)

        fun argumentRejected(summary: String = "Fix the supplied arguments"): PreparationOutcome.Problem =
            PreparationOutcome.Problem(PreparationOutcomeCode.ARGUMENT_REJECTED, summary)
    }
}
