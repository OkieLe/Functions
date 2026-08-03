package io.github.ole.agentsdk.android

import android.content.Context
import android.content.pm.PackageManager
import android.os.Build
import android.os.OutcomeReceiver
import androidx.annotation.RequiresApi
import androidx.appfunctions.AppFunctionManager
import androidx.appfunctions.AppFunctionSearchSpec
import androidx.appfunctions.metadata.AppFunctionMetadata
import io.github.ole.agentsdk.android.internal.AndroidArgumentEncoder
import io.github.ole.agentsdk.android.internal.AndroidInvocationBridge
import io.github.ole.agentsdk.android.internal.AndroidMetadataNormalizer
import io.github.ole.agentsdk.android.internal.CapabilityRegistry
import io.github.ole.agentsdk.android.internal.DiscoveryFailureMapper
import io.github.ole.agentsdk.android.internal.DiagnosticHistoryStorage
import io.github.ole.agentsdk.api.AppFunctionSdkClient
import io.github.ole.agentsdk.api.ArgumentPreflightResult
import io.github.ole.agentsdk.api.ChosenFunction
import io.github.ole.agentsdk.api.ConfirmationSnapshot
import io.github.ole.agentsdk.api.DiscoveryOutcome
import io.github.ole.agentsdk.api.DiscoveryOutcomeCode
import io.github.ole.agentsdk.api.DiscoverySession
import io.github.ole.agentsdk.api.CallableContract
import io.github.ole.agentsdk.api.CallableMetadata
import io.github.ole.agentsdk.api.ConversionDiagnostic
import io.github.ole.agentsdk.api.ConversionLimits
import io.github.ole.agentsdk.api.DiscoveryResult
import io.github.ole.agentsdk.api.DiagnosticHistoryViewport
import io.github.ole.agentsdk.api.DiagnosticHistoryQuery
import io.github.ole.agentsdk.api.DiagnosticHistoryResult
import io.github.ole.agentsdk.api.DiagnosticsConfiguration
import io.github.ole.agentsdk.api.FunctionDescriptor
import io.github.ole.agentsdk.api.FunctionIdentity
import io.github.ole.agentsdk.api.FunctionScope
import io.github.ole.agentsdk.api.InvocationCode
import io.github.ole.agentsdk.api.InvocationOutcome
import io.github.ole.agentsdk.api.PackageSnapshot
import io.github.ole.agentsdk.api.PortableValue
import io.github.ole.agentsdk.api.PreparedInvocation
import io.github.ole.agentsdk.api.PreparationOutcome
import io.github.ole.agentsdk.api.PreparationOutcomeCode
import io.github.ole.agentsdk.api.RejectedFunction
import io.github.ole.agentsdk.api.RejectionCategory
import io.github.ole.agentsdk.api.SelectionOutcome
import io.github.ole.agentsdk.api.SelectionOutcomeCode
import io.github.ole.agentsdk.api.ValueSchemaValidator
import io.github.ole.agentsdk.api.isValidPackageName
import io.github.ole.agentsdk.api.IssuedCapabilities
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import kotlinx.coroutines.suspendCancellableCoroutine
import java.util.IdentityHashMap
import java.util.concurrent.atomic.AtomicBoolean
import kotlin.coroutines.resume
import kotlin.coroutines.resumeWithException

/** Android-private authority retained only between discovery and the exact recheck. */
internal data class IssuedSelection(
    val packageName: String,
    val functionId: String,
    val scope: FunctionScope,
    val enabledAtIssue: Boolean,
    val fingerprint: String,
)

internal sealed interface LegacySelection {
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
internal interface LegacyAndroidClient {
    suspend fun discover(packageName: String): DiscoveryResult
    fun select(snapshot: DiscoveryResult.Success, descriptor: FunctionDescriptor): LegacySelection
    fun validateArguments(selection: IssuedSelection, arguments: PortableValue.Object): ArgumentPreflightResult = ArgumentPreflightResult.Unavailable
    suspend fun invoke(selection: IssuedSelection, arguments: PortableValue.Object): InvocationOutcome = InvocationOutcome.SystemFailure()
    fun updateDiagnosticsConfiguration(configuration: DiagnosticsConfiguration) = Unit
    suspend fun diagnosticHistory(limit: Int): DiagnosticHistoryViewport = DiagnosticHistoryViewport.empty(limit)
    suspend fun diagnosticHistory(query: DiagnosticHistoryQuery): DiagnosticHistoryResult =
        DiagnosticHistoryResult.Page(emptyList(), query.normalized())
}

/** Supported Android factory for the portable host-facing client. */
object AppFunctionSdk {
    @JvmStatic
    fun create(context: Context): AppFunctionSdkClient = create(context, DiagnosticsConfiguration())

    /** Creates a portable client with a privacy-safe, prospective diagnostics configuration. */
    @JvmStatic
    fun create(context: Context, configuration: DiagnosticsConfiguration): AppFunctionSdkClient =
        StagedAndroidClient(
            AndroidDiscoveryClient(context.applicationContext, ProductionAndroidInvocationDependencies, configuration = configuration),
        )

    /** Internal test factory: it is not part of the host-facing Android SDK contract. */
    internal fun create(
        context: Context,
        dependencies: AndroidInvocationDependencies,
        testDiscovery: suspend (String) -> AndroidInvocationTestDiscovery,
    ): LegacyAndroidClient = AndroidDiscoveryClient(context.applicationContext, dependencies, testDiscovery)

    /** Internal tracer factory; it exercises the exact released staged path with scripted Android dispatch. */
    internal fun createStaged(
        context: Context,
        dependencies: AndroidInvocationDependencies,
        testDiscovery: suspend (String) -> AndroidInvocationTestDiscovery,
    ): AppFunctionSdkClient = StagedAndroidClient(
        AndroidDiscoveryClient(context.applicationContext, dependencies, testDiscovery),
    )

    /** Extended internal test factory for deterministic diagnostics integration coverage. */
    internal fun createForDiagnostics(
        context: Context,
        dependencies: AndroidInvocationDependencies,
        testDiscovery: suspend (String) -> AndroidInvocationTestDiscovery,
        configuration: DiagnosticsConfiguration,
        diagnosticStorage: () -> DiagnosticHistoryStorage,
        diagnosticDispatcher: CoroutineDispatcher = Dispatchers.IO,
        onDiagnosticWorkSettled: () -> Unit = {},
    ): LegacyAndroidClient = AndroidDiscoveryClient(
        context.applicationContext,
        dependencies,
        testDiscovery,
        configuration,
        diagnosticStorage,
        diagnosticDispatcher,
        onDiagnosticWorkSettled,
    )

    /**
     * The issuing client retains identity-only discovery and selection witnesses. Public
     * descriptors stay portable, while raw Android metadata never leaves this registry.
     */
    private class AndroidDiscoveryClient(
        private val context: Context,
        private val invocationDependencies: AndroidInvocationDependencies,
        private val testDiscovery: (suspend (String) -> AndroidInvocationTestDiscovery)? = null,
        configuration: DiagnosticsConfiguration = DiagnosticsConfiguration(),
        diagnosticStorage: (() -> DiagnosticHistoryStorage)? = null,
        diagnosticDispatcher: CoroutineDispatcher = Dispatchers.IO,
        private val onDiagnosticWorkSettled: () -> Unit = {},
    ) : LegacyAndroidClient {
        private val capabilities = CapabilityRegistry()
        private val configurationLock = Any()
        private var diagnosticsConfiguration = configuration
        private val historyStorage: DiagnosticHistoryStorage by lazy {
            diagnosticStorage?.invoke() ?: DiagnosticHistoryStorage.open(context)
        }
        private val diagnosticScope = CoroutineScope(SupervisorJob() + diagnosticDispatcher)

        override fun updateDiagnosticsConfiguration(configuration: DiagnosticsConfiguration) {
            synchronized(configurationLock) {
                if (diagnosticsConfiguration == configuration) return
                diagnosticsConfiguration = configuration
            }
        }

        override suspend fun diagnosticHistory(limit: Int): DiagnosticHistoryViewport = historyStorage.history(limit)

        override suspend fun diagnosticHistory(query: DiagnosticHistoryQuery): DiagnosticHistoryResult = historyStorage.history(query)

        override fun select(snapshot: DiscoveryResult.Success, descriptor: FunctionDescriptor): LegacySelection {
            if (!descriptor.enabledAtDiscovery) return LegacySelection.Disabled
            if (descriptor.scope != FunctionScope.GLOBAL) return LegacySelection.UnsupportedScope(descriptor.scope)
            return capabilities.issue(snapshot.snapshot, descriptor)
                ?.let(LegacySelection::Selected)
                ?: LegacySelection.NotIssued
        }

        override fun validateArguments(selection: IssuedSelection, arguments: PortableValue.Object): ArgumentPreflightResult {
            val descriptor = capabilities.descriptorFor(selection) ?: return ArgumentPreflightResult.Unavailable
            val raw = capabilities.rawMetadataFor(selection) ?: return ArgumentPreflightResult.Unavailable
            val portable = ValueSchemaValidator.validate(descriptor.metadata, arguments, ConversionLimits.V1)
            if (portable !is ArgumentPreflightResult.Accepted) return portable
            val diagnostic: ConversionDiagnostic? = AndroidArgumentEncoder.preflight(raw, arguments)
            return diagnostic?.let(ArgumentPreflightResult::Rejected) ?: ArgumentPreflightResult.Accepted
        }

        override suspend fun invoke(selection: IssuedSelection, arguments: PortableValue.Object): InvocationOutcome {
            // A later update must not revise the provenance of an invocation already underway.
            val invocationConfiguration = synchronized(configurationLock) { diagnosticsConfiguration }
            val capturePlan = capturePlan(invocationConfiguration, arguments)
            val descriptor = capabilities.descriptorFor(selection)
                ?: return InvocationOutcome.LocalRejection(InvocationCode.SELECTION_UNAVAILABLE)
            val issuedRawMetadata = capabilities.rawMetadataFor(selection)
                ?: return InvocationOutcome.LocalRejection(InvocationCode.SELECTION_UNAVAILABLE)
            return when (val portable = ValueSchemaValidator.validate(descriptor.metadata, arguments, ConversionLimits.V1)) {
                is ArgumentPreflightResult.Rejected -> InvocationOutcome.LocalRejection(InvocationCode.ARGUMENT_REJECTED, portable.diagnostic)
                ArgumentPreflightResult.Accepted -> AndroidInvocationCoordinator.invoke(
                    context,
                    selection,
                    descriptor,
                    issuedRawMetadata,
                    arguments,
                    invocationDependencies,
                    capturePlan,
                    terminalObserver(),
                )
                else -> InvocationOutcome.SystemFailure(InvocationCode.PRE_DISPATCH_SYSTEM_ERROR, "Invocation is unavailable")
            }
        }

        override suspend fun discover(packageName: String): DiscoveryResult {
            val test = testDiscovery?.invoke(packageName)
            if (test != null) return test.result.also { record(it, test.rawMetadata) }
            return AndroidDiscoverySupport.discover(context, packageName).also(::record)
        }

        private fun terminalObserver(): AndroidInvocationBridge.TerminalObserver =
            AndroidInvocationBridge.TerminalObserver { terminal ->
                try {
                    diagnosticScope.launch {
                        historyStorage.enqueue(
                            io.github.ole.agentsdk.api.DiagnosticRecord(
                                recordId = terminal.recordId,
                                packageName = terminal.packageName,
                                functionId = terminal.functionId,
                                scope = terminal.scope,
                                outcomeCategory = terminal.outcomeCategory,
                                outcomeCode = terminal.outcomeCode,
                                terminalCompletedAtEpochMillis = terminal.terminalCompletedAtEpochMillis,
                                captureProvenance = terminal.captureProvenance,
                                requestPayloadJson = terminal.requestPayloadJson,
                                resultPayloadJson = terminal.resultPayloadJson,
                                providerOrExceptionDetailAvailable = terminal.providerOrExceptionDetailAvailable,
                            ),
                        )
                        onDiagnosticWorkSettled()
                    }
                } catch (_: Throwable) {
                    // Queueing diagnostics is strictly fail-open.
                }
            }

        private fun capturePlan(
            configuration: DiagnosticsConfiguration,
            arguments: PortableValue.Object,
        ): AndroidInvocationBridge.CapturePlan {
            if (!configuration.captureEnabled) return AndroidInvocationBridge.CapturePlan.disabled()
            return try {
                AndroidInvocationBridge.CapturePlan(
                    captureEnabled = true,
                    sharedPayloadByteLimit = configuration.sharedPayloadByteLimit,
                    requestPayloadJson = captureJson.encodeToString(arguments),
                    requestSerializationFailed = false,
                )
            } catch (_: Throwable) {
                AndroidInvocationBridge.CapturePlan(
                    captureEnabled = true,
                    sharedPayloadByteLimit = configuration.sharedPayloadByteLimit,
                    requestPayloadJson = null,
                    requestSerializationFailed = true,
                )
            }
        }

        private fun record(result: DiscoveryResult, suppliedMetadata: Map<FunctionDescriptor, AppFunctionMetadata>? = null) {
            val snapshot = (result as? DiscoveryResult.Success)?.snapshot ?: return
            val rawMetadata = suppliedMetadata ?: AndroidDiscoverySupport.takeRawMetadata(snapshot)
            capabilities.record(snapshot, rawMetadata)
        }

        private companion object {
            val captureJson = Json { encodeDefaults = true; explicitNulls = false }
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

    private fun issuedSession(issued: DiscoveryResult.Success): DiscoverySession =
        IssuedCapabilities.session(issued.snapshot) { descriptor ->
            when (val selected = legacy.select(issued, descriptor)) {
                is LegacySelection.Selected -> SelectionOutcome.Chosen(issuedChoice(descriptor, selected.selection))
                LegacySelection.NotIssued -> SelectionOutcome.NotIssued
                LegacySelection.Disabled -> SelectionOutcome.Problem(SelectionOutcomeCode.DISABLED, "The selected function is disabled")
                is LegacySelection.UnsupportedScope -> SelectionOutcome.Problem(SelectionOutcomeCode.UNSUPPORTED_SCOPE, "The selected function scope is unsupported")
            }
        }

    private fun issuedChoice(descriptor: FunctionDescriptor, selection: IssuedSelection): ChosenFunction =
        IssuedCapabilities.chosen(descriptor) { arguments ->
            when (val preflight = legacy.validateArguments(selection, arguments)) {
                ArgumentPreflightResult.Accepted -> PreparationOutcome.Prepared(issuedPrepared(descriptor, selection, arguments))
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

    private fun issuedPrepared(
        descriptor: FunctionDescriptor,
        selection: IssuedSelection,
        arguments: PortableValue.Object,
    ): PreparedInvocation {
        val consumed = AtomicBoolean(false)
        return IssuedCapabilities.prepared(ConfirmationSnapshot(descriptor, arguments)) {
            if (!consumed.compareAndSet(false, true)) {
                InvocationOutcome.LocalRejection(InvocationCode.PREPARED_CALL_UNAVAILABLE)
            } else {
                legacy.invoke(selection, arguments)
            }
        }
    }

    private fun discoveryProblem(code: DiscoveryOutcomeCode, summary: String): DiscoveryOutcome =
        DiscoveryOutcome.Problem(code, summary)
}

/** Internal invocation boundary; only the production singleton reaches Android system services. */
internal interface AndroidInvocationDependencies {
    suspend fun recheckExact(context: Context, selection: IssuedSelection): ExactRecheck
    suspend fun dispatch(
        context: Context,
        selection: IssuedSelection,
        rawMetadata: AppFunctionMetadata,
        descriptor: FunctionDescriptor,
        arguments: PortableValue.Object,
        terminalObserver: AndroidInvocationBridge.TerminalObserver?,
        capturePlan: AndroidInvocationBridge.CapturePlan,
    ): InvocationOutcome
}

private object ProductionAndroidInvocationDependencies : AndroidInvocationDependencies {
    override suspend fun recheckExact(context: Context, selection: IssuedSelection): ExactRecheck =
        AndroidDiscoverySupport.recheckExact(context, selection)

    override suspend fun dispatch(context: Context, selection: IssuedSelection, rawMetadata: AppFunctionMetadata, descriptor: FunctionDescriptor, arguments: PortableValue.Object, terminalObserver: AndroidInvocationBridge.TerminalObserver?, capturePlan: AndroidInvocationBridge.CapturePlan): InvocationOutcome =
        AndroidInvocationBridge.invoke(context, selection, rawMetadata, descriptor, arguments, terminalObserver, capturePlan)
}

/** Test-only discovery witness used by the internal factory overload; raw metadata remains internal. */
internal data class AndroidInvocationTestDiscovery(
    val result: DiscoveryResult,
    val rawMetadata: Map<FunctionDescriptor, AppFunctionMetadata>,
)

/**
 * Android transport discovery support. The supported factory retains the raw metadata witnesses
 * that this object transfers after a successful discovery.
 */
internal object AndroidDiscoverySupport {
    private enum class PackageEvidence { ConfirmedPresent, ConfirmedAbsent, ConfirmedVisibilityRestricted, AmbiguousUnavailable }
    private val rawMetadataBySnapshot = IdentityHashMap<PackageSnapshot, Map<FunctionDescriptor, AppFunctionMetadata>>()

    /** Consumed only by the factory's bounded witness record after a successful discovery. */
    @Synchronized
    fun takeRawMetadata(snapshot: PackageSnapshot): Map<FunctionDescriptor, AppFunctionMetadata> =
        rawMetadataBySnapshot.remove(snapshot).orEmpty()

    suspend fun discover(context: Context, packageName: String): DiscoveryResult {
            val normalizer = AndroidMetadataNormalizer()
            if (!isValidPackageName(packageName)) return DiscoveryResult.InvalidPackage("Package name is invalid")
            val manager = AppFunctionManager.getInstance(context) ?: return DiscoveryResult.UnsupportedPlatform("App Functions discovery is unsupported")
            when (packageEvidence(context, packageName)) {
                PackageEvidence.ConfirmedAbsent -> return DiscoveryResult.PackageNotFound("Package is not installed")
                PackageEvidence.ConfirmedVisibilityRestricted -> return DiscoveryResult.VisibilityRestricted("Package visibility is restricted")
                PackageEvidence.AmbiguousUnavailable -> return DiscoveryResult.PackageUnavailable("Package availability cannot be determined")
                PackageEvidence.ConfirmedPresent -> Unit
            }
            return try {
                val raw = manager.searchAppFunctions(AppFunctionSearchSpec(packageNames = setOf(packageName))).filter { it.packageName == packageName }
                val scopeGroups = platformScopes(context, packageName).mapValues { (_, values) -> values.distinct() }
                val rawGroups = raw.groupBy { it.packageName to it.id }
                val rejected = mutableListOf<RejectedFunction>()
                val identities = if (Build.VERSION.SDK_INT >= 37) rawGroups.keys.union(scopeGroups.keys) else rawGroups.keys
                val rawMetadata = IdentityHashMap<FunctionDescriptor, AppFunctionMetadata>()
                val descriptors = identities.sortedWith(compareBy<Pair<String, String>> { it.first }.thenBy { it.second }).mapNotNull { identity ->
                    val functions = rawGroups[identity].orEmpty()
                    val scopes = scopeGroups[identity].orEmpty()
                    if (functions.size != 1) {
                        rejected += RejectedFunction(FunctionIdentity(identity.first, identity.second), if (functions.isEmpty()) RejectionCategory.PLATFORM_MISMATCH else RejectionCategory.DUPLICATE_IDENTITY, if (functions.isEmpty()) "Platform scope has no metadata counterpart" else "Duplicate function identity")
                        return@mapNotNull null
                    }
                    val scope = if (Build.VERSION.SDK_INT >= 37) {
                        if (scopes.size != 1) {
                            rejected += RejectedFunction(FunctionIdentity(identity.first, identity.second), RejectionCategory.PLATFORM_MISMATCH, if (scopes.isEmpty()) "Platform scope counterpart is missing" else "Platform scope reconciliation is ambiguous")
                            return@mapNotNull null
                        }
                        scopes.single()
                    } else FunctionScope.GLOBAL
                    val function = functions.single()
                    (normalizer.normalize(function, scope) ?: FunctionDescriptor.fromContract(function.let { CallableContract(it.packageName, it.id, scope, it.isEnabled, CallableMetadata()) })).also {
                        rawMetadata[it] = function
                    }
                }
                val snapshot = PackageSnapshot.create(packageName, descriptors, rejected)
                synchronized(this@AndroidDiscoverySupport) { rawMetadataBySnapshot[snapshot] = rawMetadata }
                DiscoveryResult.Success(snapshot)
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (error: Throwable) {
                DiscoveryFailureMapper.map(error)
            }
        }

    /** Fresh evidence for the original selection only; this never discovers a replacement. */
    internal suspend fun recheckExact(context: Context, selection: IssuedSelection): ExactRecheck {
        val manager = AppFunctionManager.getInstance(context) ?: return ExactRecheck.Availability(
            InvocationCode.UNSUPPORTED_PLATFORM)
        when (packageEvidence(context, selection.packageName)) {
            PackageEvidence.ConfirmedAbsent, PackageEvidence.ConfirmedVisibilityRestricted, PackageEvidence.AmbiguousUnavailable ->
                return ExactRecheck.Availability(InvocationCode.PACKAGE_UNAVAILABLE)
            PackageEvidence.ConfirmedPresent -> Unit
        }
        return try {
            val matches = manager.searchAppFunctions(
                AppFunctionSearchSpec(packageNames = setOf(selection.packageName)),
            ).filter { it.packageName == selection.packageName && it.id == selection.functionId }
            if (matches.size != 1) return ExactRecheck.Stale
            val scope = if (Build.VERSION.SDK_INT >= 37) {
                val scopes = platformScopes(context, selection.packageName)[selection.packageName to selection.functionId].orEmpty().distinct()
                if (scopes.size != 1 || scopes.single() != selection.scope) return ExactRecheck.Stale
                scopes.single()
            } else FunctionScope.GLOBAL
            val raw = matches.single()
            val fresh = AndroidMetadataNormalizer().normalize(raw, scope) ?: return ExactRecheck.Stale
            if (fresh.packageName != selection.packageName || fresh.functionId != selection.functionId ||
                fresh.scope != selection.scope || fresh.enabledAtDiscovery != selection.enabledAtIssue ||
                fresh.fingerprint != selection.fingerprint
            ) return ExactRecheck.Stale
            if (Build.VERSION.SDK_INT >= 37) {
                val enabled = Api37StateReader.enabled(context, selection) ?: return ExactRecheck.Stale
                if (enabled != selection.enabledAtIssue || enabled != fresh.enabledAtDiscovery) return ExactRecheck.Stale
            }
            ExactRecheck.Confirmed
        } catch (cancelled: CancellationException) {
            throw cancelled
        } catch (_: SecurityException) {
            ExactRecheck.Availability(InvocationCode.EXECUTION_NOT_PERMITTED)
        } catch (_: Throwable) {
            ExactRecheck.Availability(InvocationCode.PACKAGE_UNAVAILABLE)
        }
    }

    private fun packageEvidence(context: Context, packageName: String): PackageEvidence = try {
            if (Build.VERSION.SDK_INT >= 36 && !context.packageManager.canPackageQuery(context.packageName, packageName)) PackageEvidence.ConfirmedVisibilityRestricted
            else { context.packageManager.getApplicationInfo(packageName, 0); PackageEvidence.ConfirmedPresent }
        } catch (_: PackageManager.NameNotFoundException) { PackageEvidence.ConfirmedAbsent
        } catch (_: SecurityException) { PackageEvidence.AmbiguousUnavailable
        } catch (_: RuntimeException) { PackageEvidence.AmbiguousUnavailable }

    private suspend fun platformScopes(context: Context, packageName: String): Map<Pair<String, String>, List<FunctionScope>> =
            if (Build.VERSION.SDK_INT < 37) emptyMap() else Api37ScopeReader.search(context, packageName)

    @RequiresApi(37)
    private object Api37ScopeReader {
        suspend fun search(context: Context, packageName: String): Map<Pair<String, String>, List<FunctionScope>> = suspendCancellableCoroutine { continuation ->
            val manager = context.getSystemService(android.app.appfunctions.AppFunctionManager::class.java)
            val spec = android.app.appfunctions.AppFunctionSearchSpec.Builder().setPackageNames(setOf(packageName)).build()
            manager.searchAppFunctions(spec, Runnable::run, object : OutcomeReceiver<List<android.app.appfunctions.AppFunctionMetadata>, Exception> {
                override fun onResult(result: List<android.app.appfunctions.AppFunctionMetadata>) = continuation.resume(
                    result.filter { it.name.packageName == packageName }.groupBy(
                        keySelector = { it.name.packageName to it.name.functionIdentifier },
                        valueTransform = {
                            when (it.scope) {
                                android.app.appfunctions.AppFunctionMetadata.SCOPE_GLOBAL -> FunctionScope.GLOBAL
                                android.app.appfunctions.AppFunctionMetadata.SCOPE_ACTIVITY -> FunctionScope.ACTIVITY
                                else -> FunctionScope.UNKNOWN
                            }
                        },
                    ),
                )
                override fun onError(error: Exception) = continuation.resumeWithException(error)
            })
        }
    }

    /** API 37 exposes current enabled state, but no stable per-function version token. */
    @RequiresApi(37)
    private object Api37StateReader {
        suspend fun enabled(context: Context, selection: IssuedSelection): Boolean? = suspendCancellableCoroutine { continuation ->
            val manager = context.getSystemService(android.app.appfunctions.AppFunctionManager::class.java)
            val name = android.app.appfunctions.AppFunctionName(selection.packageName, selection.functionId)
            manager.getAppFunctionStates(listOf(name), Runnable::run,
                object : OutcomeReceiver<List<android.app.appfunctions.AppFunctionState>, Exception> {
                    override fun onResult(result: List<android.app.appfunctions.AppFunctionState>) {
                        val matches = result.filter {
                            it.functionName.packageName == selection.packageName &&
                                it.functionName.functionIdentifier == selection.functionId
                        }
                        continuation.resume(matches.singleOrNull()?.isEnabled)
                    }

                    override fun onError(error: Exception) = continuation.resume(null)
                },
            )
        }
    }

}

internal sealed interface ExactRecheck {
    data object Confirmed : ExactRecheck
    data class Availability(val code: InvocationCode) : ExactRecheck
    /** Fresh evidence is not exact enough to authorize the issued target. */
    data object Stale : ExactRecheck
}

/** Keeps the Java-private factory client asynchronous without publishing a transport seam. */
internal object AndroidInvocationCoordinator {
    suspend fun invoke(
        context: Context,
        selection: IssuedSelection,
        descriptor: FunctionDescriptor,
        issuedRawMetadata: AppFunctionMetadata,
        arguments: PortableValue.Object,
        dependencies: AndroidInvocationDependencies = ProductionAndroidInvocationDependencies,
        capturePlan: AndroidInvocationBridge.CapturePlan = AndroidInvocationBridge.CapturePlan.disabled(),
        terminalObserver: AndroidInvocationBridge.TerminalObserver? = null,
    ): InvocationOutcome = when (val fresh = dependencies.recheckExact(context, selection)) {
        ExactRecheck.Stale -> InvocationOutcome.LocalRejection(InvocationCode.STALE_SELECTION)
        is ExactRecheck.Availability -> InvocationOutcome.AvailabilityOrPolicy(fresh.code)
        ExactRecheck.Confirmed -> dependencies.dispatch(
            context,
            selection,
            issuedRawMetadata,
            descriptor,
            arguments,
            terminalObserver,
            capturePlan,
        )
    }
}
