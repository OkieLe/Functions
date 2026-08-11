package io.github.ole.functions.android.internal.workflow

import android.content.Context
import io.github.ole.functions.android.internal.discovery.AndroidDiscoveryCoordinator
import io.github.ole.functions.android.internal.discovery.AndroidDiscoveryPort
import io.github.ole.functions.android.internal.authorization.IssuedSelection
import io.github.ole.functions.android.internal.diagnostics.DiagnosticController
import io.github.ole.functions.android.internal.diagnostics.DiagnosticStore
import io.github.ole.functions.android.internal.diagnostics.TerminalDiagnostic
import io.github.ole.functions.android.internal.invocation.AndroidArgumentCompiler
import io.github.ole.functions.android.internal.invocation.AndroidInvocationBridge
import io.github.ole.functions.android.internal.invocation.AndroidInvocationCoordinator
import io.github.ole.functions.android.internal.invocation.AndroidInvocationPort
import io.github.ole.functions.api.diagnostics.DiagnosticHistoryQuery
import io.github.ole.functions.api.diagnostics.DiagnosticHistoryResult
import io.github.ole.functions.api.diagnostics.DiagnosticsConfiguration
import io.github.ole.functions.android.internal.discovery.DiscoveryResult
import io.github.ole.functions.api.discovery.FunctionDescriptor
import io.github.ole.functions.api.discovery.FunctionScope
import io.github.ole.functions.api.validation.ConversionDiagnostic
import io.github.ole.functions.api.value.PortableValue
import io.github.ole.functions.api.preparation.PreparedInvocation

internal sealed interface SelectionResolution {
    data class Selected(val selection: IssuedSelection) : SelectionResolution
    data object NotIssued : SelectionResolution
    data object Disabled : SelectionResolution
    data class UnsupportedScope(val scope: FunctionScope) : SelectionResolution

    companion object {
        val NotInSnapshot: SelectionResolution = NotIssued
        val ProvenanceUnavailable: SelectionResolution = NotIssued
    }
}

internal sealed interface InvocationPreparation {
    data class Prepared(val invocation: PreparedInvocation) : InvocationPreparation
    data class Rejected(val diagnostic: ConversionDiagnostic) : InvocationPreparation
    data object Unavailable : InvocationPreparation
}

/** Retains Android-only discovery witnesses and turns them into prepared invocations. */
internal class AndroidWorkflowEngine(
    private val context: Context,
    discovery: AndroidDiscoveryPort,
    private val invocation: AndroidInvocationPort,
    configuration: DiagnosticsConfiguration = DiagnosticsConfiguration(),
    diagnosticStoreFactory: (Context) -> DiagnosticStore = { storeContext -> DiagnosticStore.open(storeContext) },
    diagnosticTerminalDrained: (() -> Unit)? = null,
) {
    private val authority = AndroidDiscoveryCoordinator(
        context = context,
        platformDiscovery = discovery::discover,
    )
    private val diagnostics = DiagnosticController(context, configuration, diagnosticStoreFactory, diagnosticTerminalDrained)

    fun updateDiagnosticsConfiguration(configuration: DiagnosticsConfiguration) {
        diagnostics.reconfigure(configuration)
    }

    suspend fun diagnosticHistory(query: DiagnosticHistoryQuery): DiagnosticHistoryResult = diagnostics.history(query)

    suspend fun close() = diagnostics.close()

    fun select(snapshot: DiscoveryResult.Success, descriptor: FunctionDescriptor): SelectionResolution {
        if (!descriptor.enabledAtDiscovery) return SelectionResolution.Disabled
        if (descriptor.scope != FunctionScope.GLOBAL) return SelectionResolution.UnsupportedScope(descriptor.scope)
        return authority.issue(snapshot, descriptor)
            ?.let(SelectionResolution::Selected)
            ?: SelectionResolution.NotIssued
    }

    fun prepareInvocation(selection: IssuedSelection, arguments: PortableValue.Object): InvocationPreparation {
        val descriptor = authority.descriptorFor(selection) ?: return InvocationPreparation.Unavailable
        val raw = authority.rawMetadataFor(selection) ?: return InvocationPreparation.Unavailable
        val encodedArguments = when (val compiled = AndroidArgumentCompiler.compile(descriptor, raw, arguments)) {
            is AndroidArgumentCompiler.Result.Compiled -> compiled.data
            is AndroidArgumentCompiler.Result.Rejected -> return InvocationPreparation.Rejected(compiled.diagnostic)
        }
        // The route is captured at preparation, so a later configuration update cannot
        // retroactively change a prepared invocation's diagnostic policy.
        val diagnosticRoute = diagnostics.routeSnapshot()
        return InvocationPreparation.Prepared(AndroidInvocationCoordinator.prepare(
            context = context,
            selection = selection,
            descriptor = descriptor,
            arguments = arguments,
            encodedArguments = encodedArguments,
            dependencies = invocation,
            terminalObserver = terminalObserver(diagnosticRoute),
        ))
    }

    suspend fun discover(packageName: String): DiscoveryResult = authority.discover(packageName)

    private fun terminalObserver(route: DiagnosticController.RouteGeneration?): AndroidInvocationBridge.TerminalObserver =
        AndroidInvocationBridge.TerminalObserver { terminal ->
            try {
                diagnostics.observeTerminal(route, TerminalDiagnostic(
                    correlationId = terminal.recordId,
                    packageName = terminal.packageName,
                    functionId = terminal.functionId,
                    outcomeCode = terminal.outcomeCode,
                    completedAtEpochMillis = terminal.terminalCompletedAtEpochMillis,
                    outcomeCategory = terminal.outcomeCategory,
                ))
            } catch (_: Throwable) {
                // Queueing diagnostics is strictly fail-open.
            }
        }
}
