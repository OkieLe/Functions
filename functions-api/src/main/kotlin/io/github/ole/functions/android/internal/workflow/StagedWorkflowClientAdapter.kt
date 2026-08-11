package io.github.ole.functions.android.internal.workflow

import io.github.ole.functions.android.internal.authorization.IssuedSelection
import io.github.ole.functions.api.AppFunctionSdkClient
import io.github.ole.functions.api.diagnostics.DiagnosticHistoryQuery
import io.github.ole.functions.api.diagnostics.DiagnosticHistoryResult
import io.github.ole.functions.api.diagnostics.DiagnosticsConfiguration
import io.github.ole.functions.api.discovery.DiscoveryOutcome
import io.github.ole.functions.api.discovery.DiscoveryOutcomeCode
import io.github.ole.functions.android.internal.discovery.DiscoveryResult
import io.github.ole.functions.api.discovery.DiscoverySession
import io.github.ole.functions.api.discovery.FunctionDescriptor
import io.github.ole.functions.api.value.PortableValue
import io.github.ole.functions.api.preparation.PreparationOutcome
import io.github.ole.functions.api.preparation.PreparationOutcomeCode
import io.github.ole.functions.api.selection.ChosenFunction
import io.github.ole.functions.api.selection.SelectionOutcome
import io.github.ole.functions.api.selection.SelectionOutcomeCode

/** Adapts identity-witnessed Android workflow state to the released staged client interface. */
internal class StagedWorkflowClientAdapter(
    private val engine: AndroidWorkflowEngine,
) : AppFunctionSdkClient {
    override suspend fun discover(packageName: String): DiscoveryOutcome = when (val result = engine.discover(packageName)) {
        is DiscoveryResult.Success -> DiscoveryOutcome.Discovered(issuedSession(result))
        is DiscoveryResult.InvalidPackage -> discoveryProblem(DiscoveryOutcomeCode.INVALID_PACKAGE, result.message)
        is DiscoveryResult.PackageUnavailable -> discoveryProblem(DiscoveryOutcomeCode.PACKAGE_UNAVAILABLE, result.message)
        is DiscoveryResult.UnsupportedPlatform -> discoveryProblem(DiscoveryOutcomeCode.UNSUPPORTED_PLATFORM, result.message)
        is DiscoveryResult.MissingPrivilege -> discoveryProblem(DiscoveryOutcomeCode.MISSING_PRIVILEGE, result.message)
        is DiscoveryResult.PackageNotFound -> discoveryProblem(DiscoveryOutcomeCode.PACKAGE_NOT_FOUND, result.message)
        is DiscoveryResult.VisibilityRestricted -> discoveryProblem(DiscoveryOutcomeCode.VISIBILITY_RESTRICTED, result.message)
    }

    override fun updateDiagnosticsConfiguration(configuration: DiagnosticsConfiguration) =
        engine.updateDiagnosticsConfiguration(configuration)

    override suspend fun diagnosticHistory(query: DiagnosticHistoryQuery): DiagnosticHistoryResult =
        engine.diagnosticHistory(query)

    override suspend fun close() = engine.close()

    private fun issuedSession(issued: DiscoveryResult.Success): DiscoverySession =
        object : DiscoverySession {
            override val snapshot = issued.snapshot

            override fun choose(descriptor: FunctionDescriptor): SelectionOutcome =
                if (snapshot.functions.none { it === descriptor }) {
                    SelectionOutcome.NotIssued
                } else when (val selected = engine.select(issued, descriptor)) {
                    is SelectionResolution.Selected -> SelectionOutcome.Chosen(issuedChoice(descriptor, selected.selection))
                    SelectionResolution.NotIssued -> SelectionOutcome.NotIssued
                    SelectionResolution.Disabled -> SelectionOutcome.Problem(SelectionOutcomeCode.DISABLED, "The selected function is disabled")
                    is SelectionResolution.UnsupportedScope -> SelectionOutcome.Problem(SelectionOutcomeCode.UNSUPPORTED_SCOPE, "The selected function scope is unsupported")
                }
        }

    private fun issuedChoice(descriptor: FunctionDescriptor, selection: IssuedSelection): ChosenFunction =
        object : ChosenFunction {
            override val descriptor = descriptor

            override fun prepare(arguments: PortableValue.Object): PreparationOutcome =
                when (val preparation = engine.prepareInvocation(selection, arguments)) {
                    is InvocationPreparation.Prepared -> PreparationOutcome.Prepared(preparation.invocation)
                    is InvocationPreparation.Rejected -> PreparationOutcome.Problem(
                        PreparationOutcomeCode.ARGUMENT_REJECTED,
                        "The arguments do not match the selected function",
                        preparation.diagnostic,
                    )
                    InvocationPreparation.Unavailable -> PreparationOutcome.Problem(
                        PreparationOutcomeCode.CHOICE_UNAVAILABLE,
                        "The selected function is no longer available",
                    )
                }
        }

    private fun discoveryProblem(code: DiscoveryOutcomeCode, summary: String): DiscoveryOutcome =
        DiscoveryOutcome.Problem(code, summary)
}
