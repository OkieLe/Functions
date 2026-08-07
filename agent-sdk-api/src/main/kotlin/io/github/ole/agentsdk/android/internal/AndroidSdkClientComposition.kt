package io.github.ole.agentsdk.android.internal

import android.content.Context
import androidx.appfunctions.metadata.AppFunctionMetadata
import io.github.ole.agentsdk.android.internal.authority.AndroidDiscoveryAuthority
import io.github.ole.agentsdk.android.internal.authority.AndroidDiscoverySupport
import io.github.ole.agentsdk.android.internal.authority.AndroidTestDiscovery
import io.github.ole.agentsdk.android.internal.authority.IssuedSelection
import io.github.ole.agentsdk.android.internal.diagnostics.DiagnosticController
import io.github.ole.agentsdk.android.internal.diagnostics.DiagnosticStore
import io.github.ole.agentsdk.android.internal.diagnostics.TerminalDiagnostic
import io.github.ole.agentsdk.android.internal.invocation.AndroidInvocationBridge
import io.github.ole.agentsdk.android.internal.invocation.AndroidInvocationCoordinator
import io.github.ole.agentsdk.android.internal.invocation.AndroidInvocationDependencies
import io.github.ole.agentsdk.android.internal.invocation.ProductionAndroidInvocationDependencies
import io.github.ole.agentsdk.api.AppFunctionSdkClient
import io.github.ole.agentsdk.api.schema.ArgumentPreflightResult
import io.github.ole.agentsdk.api.selection.ChosenFunction
import io.github.ole.agentsdk.api.value.ConversionDiagnostic
import io.github.ole.agentsdk.api.value.ConversionLimits
import io.github.ole.agentsdk.api.diagnostics.DiagnosticHistoryQuery
import io.github.ole.agentsdk.api.diagnostics.DiagnosticHistoryResult
import io.github.ole.agentsdk.api.diagnostics.DiagnosticHistoryViewport
import io.github.ole.agentsdk.api.diagnostics.DiagnosticsConfiguration
import io.github.ole.agentsdk.api.discovery.DiscoveryOutcome
import io.github.ole.agentsdk.api.discovery.DiscoveryOutcomeCode
import io.github.ole.agentsdk.api.discovery.DiscoveryResult
import io.github.ole.agentsdk.api.discovery.DiscoverySession
import io.github.ole.agentsdk.api.discovery.FunctionDescriptor
import io.github.ole.agentsdk.api.discovery.FunctionScope
import io.github.ole.agentsdk.api.invocation.InvocationCode
import io.github.ole.agentsdk.api.invocation.InvocationOutcome
import io.github.ole.agentsdk.api.value.PortableValue
import io.github.ole.agentsdk.api.preparation.PreparationOutcome
import io.github.ole.agentsdk.api.preparation.PreparationOutcomeCode
import io.github.ole.agentsdk.api.preparation.PreparedInvocation
import io.github.ole.agentsdk.api.selection.SelectionOutcome
import io.github.ole.agentsdk.api.selection.SelectionOutcomeCode
import io.github.ole.agentsdk.api.schema.ValueSchemaValidator

private sealed interface LegacySelection {
    data class Selected(val selection: IssuedSelection) : LegacySelection
    data object NotIssued : LegacySelection
    data object Disabled : LegacySelection
    data class UnsupportedScope(val scope: FunctionScope) : LegacySelection

    companion object {
        val NotInSnapshot: LegacySelection = NotIssued
        val ProvenanceUnavailable: LegacySelection = NotIssued
    }
}

/** Internal adapter seam; never exported from the Android factory. */
private interface LegacyAndroidClient {
    suspend fun discover(packageName: String): DiscoveryResult
    fun select(snapshot: DiscoveryResult.Success, descriptor: FunctionDescriptor): LegacySelection
    fun validateArguments(selection: IssuedSelection, arguments: PortableValue.Object): ArgumentPreflightResult = ArgumentPreflightResult.Unavailable
    fun prepareInvocation(selection: IssuedSelection, arguments: PortableValue.Object): PreparedInvocation? = null
    suspend fun invoke(selection: IssuedSelection, arguments: PortableValue.Object): InvocationOutcome = InvocationOutcome.SystemFailure()
    fun updateDiagnosticsConfiguration(configuration: DiagnosticsConfiguration) = Unit
    suspend fun diagnosticHistory(limit: Int): DiagnosticHistoryViewport = DiagnosticHistoryViewport.empty(limit)
    suspend fun diagnosticHistory(query: DiagnosticHistoryQuery): DiagnosticHistoryResult =
        DiagnosticHistoryResult.Unavailable
    suspend fun close() = Unit
}

/** Supported Android factory for the portable host-facing client. */
internal object AndroidSdkClientComposition {
    @JvmStatic
    fun create(context: Context): AppFunctionSdkClient = create(context, DiagnosticsConfiguration())

    /** Creates a portable client with a privacy-safe, prospective diagnostics configuration. */
    @JvmStatic
    fun create(context: Context, configuration: DiagnosticsConfiguration): AppFunctionSdkClient =
        StagedAndroidClient(
            AndroidDiscoveryClient(context.applicationContext, ProductionAndroidInvocationDependencies, configuration = configuration),
        )

    /** Internal test factory: it is not part of the host-facing Android SDK contract. */
    private fun create(
        context: Context,
        dependencies: AndroidInvocationDependencies,
        testDiscovery: suspend (String) -> AndroidTestDiscovery,
    ): LegacyAndroidClient = AndroidDiscoveryClient(context.applicationContext, dependencies, testDiscovery)

    /** Internal tracer factory; it exercises the exact released staged path with scripted Android dispatch. */
    private fun createStaged(
        context: Context,
        dependencies: AndroidInvocationDependencies,
        testDiscovery: suspend (String) -> AndroidTestDiscovery,
        configuration: DiagnosticsConfiguration = DiagnosticsConfiguration(),
        diagnosticStoreFactory: ((Context) -> DiagnosticStore)? = null,
        diagnosticTerminalDrained: (() -> Unit)? = null,
    ): AppFunctionSdkClient = StagedAndroidClient(
        AndroidDiscoveryClient(
            context.applicationContext,
            dependencies,
            testDiscovery,
            configuration,
            diagnosticStoreFactory ?: { storeContext -> DiagnosticStore.open(storeContext) },
            diagnosticTerminalDrained,
        ),
    )

    /**
     * The issuing client retains identity-only discovery and selection witnesses. Public
     * descriptors stay portable, while raw Android metadata never leaves this registry.
     */
    private class AndroidDiscoveryClient(
        private val context: Context,
        private val invocationDependencies: AndroidInvocationDependencies,
        testDiscovery: (suspend (String) -> AndroidTestDiscovery)? = null,
        configuration: DiagnosticsConfiguration = DiagnosticsConfiguration(),
        diagnosticStoreFactory: (Context) -> DiagnosticStore = { storeContext -> DiagnosticStore.open(storeContext) },
        diagnosticTerminalDrained: (() -> Unit)? = null,
    ) : LegacyAndroidClient {
        private val authority = AndroidDiscoveryAuthority(
            context = context,
            testDiscovery = testDiscovery,
            platformDiscovery = AndroidDiscoverySupport::discover,
            takeRawMetadata = AndroidDiscoverySupport::takeRawMetadata,
        )
        private val diagnostics = DiagnosticController(context, configuration, diagnosticStoreFactory, diagnosticTerminalDrained)

        override fun updateDiagnosticsConfiguration(configuration: DiagnosticsConfiguration) {
            diagnostics.reconfigure(configuration)
        }

        override suspend fun diagnosticHistory(limit: Int): DiagnosticHistoryViewport = when (
            val result = diagnostics.history(DiagnosticHistoryQuery(limit = limit))
        ) {
            is DiagnosticHistoryResult.Page -> DiagnosticHistoryViewport(result.records, result.query.limit)
            DiagnosticHistoryResult.InvalidCursor, DiagnosticHistoryResult.Unavailable -> DiagnosticHistoryViewport.empty(limit)
        }

        override suspend fun diagnosticHistory(query: DiagnosticHistoryQuery): DiagnosticHistoryResult = diagnostics.history(query)

        override suspend fun close() = diagnostics.close()

        override fun select(snapshot: DiscoveryResult.Success, descriptor: FunctionDescriptor): LegacySelection {
            if (!descriptor.enabledAtDiscovery) return LegacySelection.Disabled
            if (descriptor.scope != FunctionScope.GLOBAL) return LegacySelection.UnsupportedScope(descriptor.scope)
            return authority.issue(snapshot, descriptor)
                ?.let(LegacySelection::Selected)
                ?: LegacySelection.NotIssued
        }

        override fun validateArguments(selection: IssuedSelection, arguments: PortableValue.Object): ArgumentPreflightResult {
            val descriptor = authority.descriptorFor(selection) ?: return ArgumentPreflightResult.Unavailable
            val raw = authority.rawMetadataFor(selection) ?: return ArgumentPreflightResult.Unavailable
            val portable = ValueSchemaValidator.validate(descriptor.metadata, arguments, ConversionLimits.V1)
            if (portable !is ArgumentPreflightResult.Accepted) return portable
            val diagnostic: ConversionDiagnostic? = AndroidInvocationBridge.preflight(raw, arguments)
            return diagnostic?.let(ArgumentPreflightResult::Rejected) ?: ArgumentPreflightResult.Accepted
        }

        override fun prepareInvocation(selection: IssuedSelection, arguments: PortableValue.Object): PreparedInvocation? {
            val descriptor = authority.descriptorFor(selection) ?: return null
            val issuedRawMetadata = authority.rawMetadataFor(selection) ?: return null
            // The route is captured at preparation, so a later configuration update cannot
            // retroactively change a prepared invocation's diagnostic policy.
            val diagnosticRoute = diagnostics.routeSnapshot()
            return AndroidInvocationCoordinator.prepare(
                context = context,
                selection = selection,
                descriptor = descriptor,
                issuedRawMetadata = issuedRawMetadata,
                arguments = arguments,
                dependencies = invocationDependencies,
                capturePlan = AndroidInvocationBridge.CapturePlan.disabled(),
                terminalObserver = terminalObserver(diagnosticRoute),
            )
        }

        override suspend fun invoke(selection: IssuedSelection, arguments: PortableValue.Object): InvocationOutcome {
            // A later update must not revise the route of an invocation already underway.
            val diagnosticRoute = diagnostics.routeSnapshot()
            val descriptor = authority.descriptorFor(selection)
                ?: return InvocationOutcome.LocalRejection(InvocationCode.SELECTION_UNAVAILABLE)
            val issuedRawMetadata = authority.rawMetadataFor(selection)
                ?: return InvocationOutcome.LocalRejection(InvocationCode.SELECTION_UNAVAILABLE)
            return when (val portable = ValueSchemaValidator.validate(descriptor.metadata, arguments, ConversionLimits.V1)) {
                is ArgumentPreflightResult.Rejected -> InvocationOutcome.LocalRejection(InvocationCode.ARGUMENT_REJECTED, portable.diagnostic)
                ArgumentPreflightResult.Accepted -> AndroidInvocationCoordinator.dispatch(
                    context, selection, descriptor, issuedRawMetadata, arguments, invocationDependencies,
                    AndroidInvocationBridge.CapturePlan.disabled(), terminalObserver(diagnosticRoute),
                )
                else -> InvocationOutcome.SystemFailure(InvocationCode.PRE_DISPATCH_SYSTEM_ERROR, "Invocation is unavailable")
            }
        }

        override suspend fun discover(packageName: String): DiscoveryResult {
            return authority.discover(packageName)
        }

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
}

/**
 * Adapts the private, identity-witnessed Android client to the released staged contract. The
 * retired method bag never leaves this file; prepared calls are the only route to dispatch.
 */
private class StagedAndroidClient(private val legacy: LegacyAndroidClient) : AppFunctionSdkClient {
    override suspend fun discover(packageName: String): DiscoveryOutcome = when (val result = legacy.discover(packageName)) {
        is DiscoveryResult.Success -> DiscoveryOutcome.Discovered(issuedSession(result))
        is DiscoveryResult.InvalidPackage -> discoveryProblem(DiscoveryOutcomeCode.INVALID_PACKAGE, result.message)
        is DiscoveryResult.PackageUnavailable -> discoveryProblem(DiscoveryOutcomeCode.PACKAGE_UNAVAILABLE, result.message)
        is DiscoveryResult.UnsupportedPlatform -> discoveryProblem(DiscoveryOutcomeCode.UNSUPPORTED_PLATFORM, result.message)
        is DiscoveryResult.MissingPrivilege -> discoveryProblem(DiscoveryOutcomeCode.MISSING_PRIVILEGE, result.message)
        is DiscoveryResult.PackageNotFound -> discoveryProblem(DiscoveryOutcomeCode.PACKAGE_NOT_FOUND, result.message)
        is DiscoveryResult.VisibilityRestricted -> discoveryProblem(DiscoveryOutcomeCode.VISIBILITY_RESTRICTED, result.message)
    }

    override fun updateDiagnosticsConfiguration(configuration: DiagnosticsConfiguration) =
        legacy.updateDiagnosticsConfiguration(configuration)

    override suspend fun diagnosticHistory(query: DiagnosticHistoryQuery): DiagnosticHistoryResult =
        legacy.diagnosticHistory(query)

    override suspend fun close() = legacy.close()

    private fun issuedSession(issued: DiscoveryResult.Success): DiscoverySession =
        object : DiscoverySession {
            override val snapshot = issued.snapshot

            override fun choose(descriptor: FunctionDescriptor): SelectionOutcome =
            if (snapshot.functions.none { it === descriptor }) {
                SelectionOutcome.NotIssued
            } else when (val selected = legacy.select(issued, descriptor)) {
                is LegacySelection.Selected -> SelectionOutcome.Chosen(issuedChoice(descriptor, selected.selection))
                LegacySelection.NotIssued -> SelectionOutcome.NotIssued
                LegacySelection.Disabled -> SelectionOutcome.Problem(SelectionOutcomeCode.DISABLED, "The selected function is disabled")
                is LegacySelection.UnsupportedScope -> SelectionOutcome.Problem(SelectionOutcomeCode.UNSUPPORTED_SCOPE, "The selected function scope is unsupported")
            }
        }

    private fun issuedChoice(descriptor: FunctionDescriptor, selection: IssuedSelection): ChosenFunction =
        object : ChosenFunction {
            override val descriptor = descriptor

            override fun prepare(arguments: PortableValue.Object): PreparationOutcome =
            when (val preflight = legacy.validateArguments(selection, arguments)) {
                ArgumentPreflightResult.Accepted -> legacy.prepareInvocation(selection, arguments)?.let(PreparationOutcome::Prepared)
                    ?: PreparationOutcome.Problem(
                        PreparationOutcomeCode.CHOICE_UNAVAILABLE,
                        "The selected function is no longer available",
                    )
                is ArgumentPreflightResult.Rejected -> PreparationOutcome.Problem(
                    PreparationOutcomeCode.ARGUMENT_REJECTED,
                    "The arguments do not match the selected function",
                    preflight.diagnostic,
                )
                ArgumentPreflightResult.Unavailable -> PreparationOutcome.Problem(
                    PreparationOutcomeCode.CHOICE_UNAVAILABLE,
                    "The selected function is no longer available",
                )
            }
        }

    private fun discoveryProblem(code: DiscoveryOutcomeCode, summary: String): DiscoveryOutcome =
        DiscoveryOutcome.Problem(code, summary)
}


/** Test-only discovery witness used by the internal factory overload; raw metadata remains internal. */
/**
 * Android transport discovery support. The supported factory retains the raw metadata witnesses
 * that this object transfers after a successful discovery.
 */
