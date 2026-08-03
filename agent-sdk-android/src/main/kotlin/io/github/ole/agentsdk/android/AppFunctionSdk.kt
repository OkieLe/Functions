package io.github.ole.agentsdk.android
import android.app.appfunctions.AppFunctionManager as PlatformAppFunctionManager
import android.app.appfunctions.ExecuteAppFunctionResponse
import android.app.appsearch.GenericDocument
import android.content.Context
import android.content.pm.PackageManager
import android.os.Build
import android.os.CancellationSignal
import android.os.Handler
import android.os.Looper
import android.os.OutcomeReceiver
import android.util.Log
import androidx.annotation.RequiresApi
import androidx.appfunctions.AppFunctionData
import androidx.appfunctions.AppFunctionManager
import androidx.appfunctions.AppFunctionSearchSpec
import androidx.appfunctions.ExecuteAppFunctionRequest
import androidx.appfunctions.metadata.AppFunctionAllOfTypeMetadata
import androidx.appfunctions.metadata.AppFunctionArrayTypeMetadata
import androidx.appfunctions.metadata.AppFunctionBooleanTypeMetadata
import androidx.appfunctions.metadata.AppFunctionBytesTypeMetadata
import androidx.appfunctions.metadata.AppFunctionDataTypeMetadata
import androidx.appfunctions.metadata.AppFunctionDoubleTypeMetadata
import androidx.appfunctions.metadata.AppFunctionFloatTypeMetadata
import androidx.appfunctions.metadata.AppFunctionIntTypeMetadata
import androidx.appfunctions.metadata.AppFunctionLongTypeMetadata
import androidx.appfunctions.metadata.AppFunctionMetadata
import androidx.appfunctions.metadata.AppFunctionObjectTypeMetadata
import androidx.appfunctions.metadata.AppFunctionOneOfTypeMetadata
import androidx.appfunctions.metadata.AppFunctionParcelableTypeMetadata
import androidx.appfunctions.metadata.AppFunctionReferenceTypeMetadata
import androidx.appfunctions.metadata.AppFunctionStringTypeMetadata
import androidx.appfunctions.metadata.AppFunctionUnitTypeMetadata
import io.github.ole.agentsdk.api.AppFunctionSdkClient
import io.github.ole.agentsdk.api.ArgumentPreflightResult
import io.github.ole.agentsdk.api.CallableContract
import io.github.ole.agentsdk.api.CallableMetadata
import io.github.ole.agentsdk.api.CaptureProvenance
import io.github.ole.agentsdk.api.ChosenFunction
import io.github.ole.agentsdk.api.CollectionBudgetKind
import io.github.ole.agentsdk.api.CollectionTruncation
import io.github.ole.agentsdk.api.ConfirmationSnapshot
import io.github.ole.agentsdk.api.ConversionDiagnostic
import io.github.ole.agentsdk.api.ConversionLimitKind
import io.github.ole.agentsdk.api.ConversionLimits
import io.github.ole.agentsdk.api.ConversionReason
import io.github.ole.agentsdk.api.DiagnosticHistoryQuery
import io.github.ole.agentsdk.api.DiagnosticHistoryResult
import io.github.ole.agentsdk.api.DiagnosticHistoryViewport
import io.github.ole.agentsdk.api.DiagnosticOutcomeCategory
import io.github.ole.agentsdk.api.DiagnosticRecord
import io.github.ole.agentsdk.api.DiagnosticsConfiguration
import io.github.ole.agentsdk.api.DiscoveryOutcome
import io.github.ole.agentsdk.api.DiscoveryOutcomeCode
import io.github.ole.agentsdk.api.DiscoveryResult
import io.github.ole.agentsdk.api.DiscoverySession
import io.github.ole.agentsdk.api.EnumValue
import io.github.ole.agentsdk.api.FunctionDescriptor
import io.github.ole.agentsdk.api.FunctionIdentity
import io.github.ole.agentsdk.api.FunctionScope
import io.github.ole.agentsdk.api.InvocationCode
import io.github.ole.agentsdk.api.InvocationOutcome
import io.github.ole.agentsdk.api.IssuedCapabilities
import io.github.ole.agentsdk.api.JsonPointer
import io.github.ole.agentsdk.api.MetadataNode
import io.github.ole.agentsdk.api.PackageSnapshot
import io.github.ole.agentsdk.api.ParameterNode
import io.github.ole.agentsdk.api.PortableValue
import io.github.ole.agentsdk.api.PreparationOutcome
import io.github.ole.agentsdk.api.PreparationOutcomeCode
import io.github.ole.agentsdk.api.PreparedInvocation
import io.github.ole.agentsdk.api.ProviderText
import io.github.ole.agentsdk.api.RejectedFunction
import io.github.ole.agentsdk.api.RejectionCategory
import io.github.ole.agentsdk.api.ResponseNode
import io.github.ole.agentsdk.api.ResultEnvelope
import io.github.ole.agentsdk.api.ResultValue
import io.github.ole.agentsdk.api.ScalarKind
import io.github.ole.agentsdk.api.SelectionOutcome
import io.github.ole.agentsdk.api.SelectionOutcomeCode
import io.github.ole.agentsdk.api.StructuralType
import io.github.ole.agentsdk.api.TruncationKind
import io.github.ole.agentsdk.api.ValueSchemaValidator
import io.github.ole.agentsdk.api.isValidPackageName
import io.github.ole.agentsdk.api.normalizeDiagnosticHistoryLimit
import io.github.ole.agentsdk.api.utf8ByteCount
import java.io.ByteArrayInputStream
import java.io.ByteArrayOutputStream
import java.io.DataInputStream
import java.io.DataOutputStream
import java.security.MessageDigest
import java.security.SecureRandom
import java.util.ArrayDeque
import java.util.Base64
import java.util.IdentityHashMap
import java.util.PriorityQueue
import java.util.concurrent.atomic.AtomicBoolean
import javax.crypto.Mac
import javax.crypto.spec.SecretKeySpec
import kotlin.coroutines.resume
import kotlin.coroutines.resumeWithException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
/** Android-private authority retained only between discovery and the exact recheck. */
private data class IssuedSelection(
    val packageName: String,
    val functionId: String,
    val scope: FunctionScope,
    val enabledAtIssue: Boolean,
    val fingerprint: String,
)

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
    private fun create(
        context: Context,
        dependencies: AndroidInvocationDependencies,
        testDiscovery: suspend (String) -> AndroidInvocationTestDiscovery,
    ): LegacyAndroidClient = AndroidDiscoveryClient(context.applicationContext, dependencies, testDiscovery)

    /** Internal tracer factory; it exercises the exact released staged path with scripted Android dispatch. */
    private fun createStaged(
        context: Context,
        dependencies: AndroidInvocationDependencies,
        testDiscovery: suspend (String) -> AndroidInvocationTestDiscovery,
    ): AppFunctionSdkClient = StagedAndroidClient(
        AndroidDiscoveryClient(context.applicationContext, dependencies, testDiscovery),
    )

    /** Extended internal test factory for deterministic diagnostics integration coverage. */
    private fun createForDiagnostics(
        context: Context,
        dependencies: AndroidInvocationDependencies,
        testDiscovery: suspend (String) -> AndroidInvocationTestDiscovery,
        configuration: DiagnosticsConfiguration,
        diagnosticStorage: () -> JavaDiagnosticHistoryStore,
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
        diagnosticStorage: (() -> JavaDiagnosticHistoryStore)? = null,
        diagnosticDispatcher: CoroutineDispatcher = Dispatchers.IO,
        private val onDiagnosticWorkSettled: () -> Unit = {},
    ) : LegacyAndroidClient {
        private val capabilities = CapabilityRegistry()
        private val configurationLock = Any()
        private var diagnosticsConfiguration = configuration
        private val historyStorage: JavaDiagnosticHistoryStore by lazy {
            diagnosticStorage?.invoke() ?: JavaDiagnosticHistoryStore.open(context)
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
private interface AndroidInvocationDependencies {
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
private data class AndroidInvocationTestDiscovery(
    val result: DiscoveryResult,
    val rawMetadata: Map<FunctionDescriptor, AppFunctionMetadata>,
)

/**
 * Android transport discovery support. The supported factory retains the raw metadata witnesses
 * that this object transfers after a successful discovery.
 */
private object AndroidDiscoverySupport {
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

private sealed interface ExactRecheck {
    data object Confirmed : ExactRecheck
    data class Availability(val code: InvocationCode) : ExactRecheck
    /** Fresh evidence is not exact enough to authorize the issued target. */
    data object Stale : ExactRecheck
}

/** Keeps the Java-private factory client asynchronous without publishing a transport seam. */
private object AndroidInvocationCoordinator {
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
/** The sole production direct platform execution route. */
private object AndroidInvocationBridge {
    private const val TERMINAL_TIMEOUT_MILLIS = 30_000L
    private const val TAG = "AgentSdkInvocation"

    /** Immutable invocation-start capture decision; it is never revised by later policy updates. */
    internal data class CapturePlan(
        val captureEnabled: Boolean,
        val sharedPayloadByteLimit: Int,
        val requestPayloadJson: String?,
        val requestSerializationFailed: Boolean,
    ) {
        companion object {
            fun disabled() = CapturePlan(false, 0, null, false)
        }
    }

    /** Terminal envelope carries only canonical successful payloads, never error or provider text. */
    internal data class TerminalObservation(
        val recordId: String,
        val packageName: String,
        val functionId: String,
        val scope: FunctionScope,
        val outcomeCategory: DiagnosticOutcomeCategory,
        val outcomeCode: InvocationCode,
        val terminalCompletedAtEpochMillis: Long,
        val captureProvenance: CaptureProvenance,
        val requestPayloadJson: String?,
        val resultPayloadJson: String?,
        val providerOrExceptionDetailAvailable: Boolean,
    )

    internal fun interface TerminalObserver {
        fun observe(observation: TerminalObservation)
    }
    suspend fun invoke(
        context: Context,
        selection: IssuedSelection,
        rawMetadata: AppFunctionMetadata,
        descriptor: FunctionDescriptor,
        arguments: PortableValue.Object,
        terminalObserver: TerminalObserver? = null,
        capturePlan: CapturePlan = CapturePlan.disabled(),
    ): InvocationOutcome {
        val manager = context.getSystemService(PlatformAppFunctionManager::class.java)
            ?: return InvocationOutcome.AvailabilityOrPolicy(InvocationCode.UNSUPPORTED_PLATFORM)
        return invoke(
            selection = selection,
            rawMetadata = rawMetadata,
            descriptor = descriptor,
            arguments = arguments,
            executor = ContextExecutor(manager),
            scheduler = HandlerTerminalScheduler,
            terminalObserver = terminalObserver,
            capturePlan = capturePlan,
        )
    }

    /** Internal test seam; production reaches it only through [ContextExecutor]. */
    internal suspend fun invoke(
        selection: IssuedSelection,
        rawMetadata: AppFunctionMetadata,
        descriptor: FunctionDescriptor,
        arguments: PortableValue.Object,
        executor: Executor,
        scheduler: TerminalScheduler,
        clock: ElapsedClock = SystemElapsedClock,
        resultDecoder: (ExecuteAppFunctionResponse, FunctionDescriptor) -> InvocationOutcome.Success = ::decodeSuccess,
        terminalObserver: TerminalObserver? = null,
        capturePlan: CapturePlan = CapturePlan.disabled(),
    ): InvocationOutcome {
        val encoded = when (val result = AndroidArgumentEncoder.encode(rawMetadata, arguments)) {
            is AndroidArgumentEncoder.Result.Encoded -> result.data
            is AndroidArgumentEncoder.Result.Rejected -> return InvocationOutcome.LocalRejection(
                code = io.github.ole.agentsdk.api.InvocationCode.ARGUMENT_REJECTED,
                diagnostic = result.diagnostic,
            )
        }
        val request = ExecuteAppFunctionRequest(
            selection.packageName,
            selection.functionId,
            encoded,
        ).toPlatformExecuteAppFunctionRequest()
        return suspendCancellableCoroutine { continuation ->
            val completed = AtomicBoolean(false)
            val dispatchStarted = AtomicBoolean(false)
            val signalCancelled = AtomicBoolean(false)
            val signal = CancellationSignal()
            val startedAtMillis = clock.elapsedRealtime()
            var watchdog: Runnable? = null
            fun finish(outcome: () -> InvocationOutcome) {
                if (!completed.compareAndSet(false, true)) return
                val terminal = try {
                    outcome()
                } catch (_: Throwable) {
                    postDispatchException()
                }
                try {
                    val payload = capturePayload(capturePlan, terminal)
                    terminalObserver?.observe(
                        TerminalObservation(
                            recordId = terminal.diagnosticCorrelationIdOrNull() ?: java.util.UUID.randomUUID().toString(),
                            packageName = selection.packageName,
                            functionId = selection.functionId,
                            scope = selection.scope,
                            outcomeCategory = diagnosticCategory(terminal),
                            outcomeCode = terminal.code,
                            terminalCompletedAtEpochMillis = System.currentTimeMillis(),
                            captureProvenance = payload.provenance,
                            requestPayloadJson = payload.requestPayloadJson,
                            resultPayloadJson = payload.resultPayloadJson,
                            providerOrExceptionDetailAvailable = terminal is InvocationOutcome.ProviderFailure ||
                                terminal is InvocationOutcome.SystemFailure,
                        ),
                    )
                } catch (_: Throwable) {
                    // Observation is fail-open and cannot alter a dispatched terminal outcome.
                }
                watchdog?.let(scheduler::cancel)
                if (continuation.isActive) continuation.resume(terminal)
            }
            fun cancelSignal() {
                if (signalCancelled.compareAndSet(false, true)) signal.cancel()
            }
            continuation.invokeOnCancellation {
                cancelSignal()
                finish {
                    if (dispatchStarted.get()) InvocationOutcome.CancelledAfterDispatch()
                    else InvocationOutcome.CancelledBeforeDispatch()
                }
            }
            try {
                if (!continuation.isActive) return@suspendCancellableCoroutine
                dispatchStarted.set(true)
                if (completed.get()) return@suspendCancellableCoroutine
                executor.execute(
                    request,
                    signal,
                    object : OutcomeReceiver<ExecuteAppFunctionResponse, android.app.appfunctions.AppFunctionException> {
                        override fun onResult(result: ExecuteAppFunctionResponse) = finish {
                            try {
                                resultDecoder(result, descriptor)
                            } catch (_: Throwable) {
                                responseDecodeFailure()
                            }
                        }

                        override fun onError(error: android.app.appfunctions.AppFunctionException) = finish {
                            providerFailureForCode(error.errorCode)
                        }
                    },
                )
                // A synchronous callback may already have won the terminal gate.  In that
                // case there is no live invocation to watch (or stale task to retain).
                if (!completed.get()) {
                    watchdog = Runnable { finish(::terminalTimeout) }
                    scheduler.schedule(TERMINAL_TIMEOUT_MILLIS, watchdog!!)
                }
            } catch (_: Throwable) {
                finish(::postDispatchException)
            }
        }
    }

    internal interface Executor {
        fun execute(
            request: android.app.appfunctions.ExecuteAppFunctionRequest,
            cancellationSignal: CancellationSignal,
            receiver: OutcomeReceiver<ExecuteAppFunctionResponse, android.app.appfunctions.AppFunctionException>,
        )
    }

    internal interface TerminalScheduler {
        fun schedule(delayMillis: Long, runnable: Runnable)
        fun cancel(runnable: Runnable)
    }

    internal interface ElapsedClock {
        fun elapsedRealtime(): Long
    }

    private object SystemElapsedClock : ElapsedClock {
        override fun elapsedRealtime(): Long = android.os.SystemClock.elapsedRealtime()
    }

    /** The only production location that directly calls AppFunctionManager.executeAppFunction. */
    private class ContextExecutor(private val manager: PlatformAppFunctionManager) : Executor {
        override fun execute(
            request: android.app.appfunctions.ExecuteAppFunctionRequest,
            cancellationSignal: CancellationSignal,
            receiver: OutcomeReceiver<ExecuteAppFunctionResponse, android.app.appfunctions.AppFunctionException>,
        ) {
            manager.executeAppFunction(request, Runnable::run, cancellationSignal, receiver)
        }
    }

    private object HandlerTerminalScheduler : TerminalScheduler {
        private val handler = Handler(Looper.getMainLooper())
        override fun schedule(delayMillis: Long, runnable: Runnable) { handler.postDelayed(runnable, delayMillis) }
        override fun cancel(runnable: Runnable) { handler.removeCallbacks(runnable) }
    }

    /** Closed platform-error catalog: it deliberately never accepts a provider message or extras. */
    internal fun providerFailureForCode(platformCode: Int): InvocationOutcome.ProviderFailure = when (platformCode) {
        android.app.appfunctions.AppFunctionException.ERROR_DENIED -> InvocationOutcome.ProviderFailure(
            InvocationCode.PROVIDER_PERMISSION_REQUIRED,
            "The provider requires permission to complete the invocation",
        )
        android.app.appfunctions.AppFunctionException.ERROR_DISABLED,
        android.app.appfunctions.AppFunctionException.ERROR_FUNCTION_NOT_FOUND -> InvocationOutcome.ProviderFailure(
            InvocationCode.PROVIDER_NOT_SUPPORTED,
            "The provider does not support the selected invocation",
        )
        android.app.appfunctions.AppFunctionException.ERROR_SYSTEM_ERROR,
        android.app.appfunctions.AppFunctionException.ERROR_APP_UNKNOWN_ERROR -> InvocationOutcome.ProviderFailure(
            InvocationCode.PROVIDER_ERROR_UNKNOWN,
            "The provider could not complete the invocation",
        )
        else -> InvocationOutcome.ProviderFailure(
            InvocationCode.PROVIDER_UNKNOWN,
            "The provider returned an unrecognized terminal error",
        )
    }

    internal fun terminalTimeout(): InvocationOutcome.UncertainAfterDispatch =
        InvocationOutcome.UncertainAfterDispatch(InvocationCode.TERMINAL_TIMEOUT)

    internal fun postDispatchException(): InvocationOutcome.UncertainAfterDispatch =
        InvocationOutcome.UncertainAfterDispatch(InvocationCode.POST_DISPATCH_EXCEPTION)

    internal fun responseDecodeFailure(): InvocationOutcome.UncertainAfterDispatch =
        InvocationOutcome.UncertainAfterDispatch(InvocationCode.RESPONSE_DECODE_FAILURE)

    private fun diagnosticCategory(outcome: InvocationOutcome): DiagnosticOutcomeCategory = when (outcome) {
        is InvocationOutcome.Success -> DiagnosticOutcomeCategory.Success
        is InvocationOutcome.LocalRejection -> DiagnosticOutcomeCategory.LocalRejection
        is InvocationOutcome.AvailabilityOrPolicy -> DiagnosticOutcomeCategory.AvailabilityOrPolicy
        is InvocationOutcome.ProviderFailure -> DiagnosticOutcomeCategory.ProviderFailure
        is InvocationOutcome.SystemFailure -> DiagnosticOutcomeCategory.SystemFailure
        is InvocationOutcome.UncertainAfterDispatch -> DiagnosticOutcomeCategory.UncertainAfterDispatch
        is InvocationOutcome.CancelledBeforeDispatch -> DiagnosticOutcomeCategory.CancelledBeforeDispatch
        is InvocationOutcome.CancelledAfterDispatch -> DiagnosticOutcomeCategory.CancelledAfterDispatch
    }

    private data class CapturedPayload(
        val provenance: CaptureProvenance,
        val requestPayloadJson: String? = null,
        val resultPayloadJson: String? = null,
    )

    private fun capturePayload(plan: CapturePlan, outcome: InvocationOutcome): CapturedPayload {
        if (!plan.captureEnabled) return CapturedPayload(CaptureProvenance.Disabled)
        val success = outcome as? InvocationOutcome.Success
            ?: return CapturedPayload(CaptureProvenance.SafelySkipped)
        val request = plan.requestPayloadJson
        if (plan.requestSerializationFailed || request == null) return CapturedPayload(CaptureProvenance.SafelySkipped)
        val result = try {
            captureJson.encodeToString(success.result)
        } catch (_: Throwable) {
            return CapturedPayload(CaptureProvenance.SafelySkipped)
        }
        return if (utf8ByteCount(request) <= plan.sharedPayloadByteLimit &&
            utf8ByteCount(result) <= plan.sharedPayloadByteLimit
        ) {
            CapturedPayload(CaptureProvenance.Captured, request, result)
        } else {
            CapturedPayload(CaptureProvenance.SafelySkipped)
        }
    }

    private val captureJson = Json { encodeDefaults = true; explicitNulls = false }

    /** Kept internal so tests prove Phase 13 loss preservation without exporting transport. */
    internal fun decodeSuccess(
        result: ExecuteAppFunctionResponse,
        descriptor: FunctionDescriptor,
    ): InvocationOutcome.Success {
        val response = descriptor.metadata.response?.node ?: MetadataNode.Unsupported("response", "not-advertised")
        val value = result.resultDocument.getProperty(ExecuteAppFunctionResponse.PROPERTY_RETURN_VALUE)
        val document = value as? android.app.appsearch.GenericDocument ?: result.resultDocument
        return InvocationOutcome.Success(AndroidResultDecoder.decode(document, response))
    }
}

private fun InvocationOutcome.diagnosticCorrelationIdOrNull(): String? = when (this) {
    is InvocationOutcome.Success -> diagnosticCorrelationId
    is InvocationOutcome.ProviderFailure -> diagnosticCorrelationId
    is InvocationOutcome.UncertainAfterDispatch -> diagnosticCorrelationId
    is InvocationOutcome.CancelledAfterDispatch -> diagnosticCorrelationId
    is InvocationOutcome.LocalRejection,
    is InvocationOutcome.AvailabilityOrPolicy,
    is InvocationOutcome.SystemFailure,
    is InvocationOutcome.CancelledBeforeDispatch -> null
}
/**
 * Factory-owned, bounded registry for Android-only discovery witnesses.
 *
 * Public snapshots and descriptors are presentation data. Only the exact object instances
 * issued by a discovery session can reach the raw platform metadata retained here.
 */
private class CapabilityRegistry(private val maxSnapshots: Int = DEFAULT_MAX_SNAPSHOTS) {
    private val snapshots = IdentityHashMap<PackageSnapshot, SnapshotWitness>()
    private val selections = IdentityHashMap<IssuedSelection, SelectionWitness>()
    private val order = ArrayDeque<PackageSnapshot>()

    fun record(snapshot: PackageSnapshot, rawMetadata: Map<FunctionDescriptor, AppFunctionMetadata>) {
        if (order.size >= maxSnapshots) {
            snapshots.remove(order.removeFirst())?.selections?.forEach(selections::remove)
        }
        // The public session accepts an equal portable descriptor value. Snapshot ownership is
        // still identity-bound below; metadata lookup must not reject that portable round-trip.
        val metadata = HashMap<FunctionDescriptor, AppFunctionMetadata>()
        snapshot.functions.forEach { descriptor -> rawMetadata[descriptor]?.let { metadata[descriptor] = it } }
        snapshots[snapshot] = SnapshotWitness(metadata)
        order.addLast(snapshot)
    }

    fun issue(snapshot: PackageSnapshot, descriptor: FunctionDescriptor): IssuedSelection? {
        val witness = snapshots[snapshot] ?: return null
        val rawMetadata = witness.metadata[descriptor] ?: return null
        val selection = IssuedSelection(
            packageName = descriptor.packageName,
            functionId = descriptor.functionId,
            scope = descriptor.scope,
            enabledAtIssue = descriptor.enabledAtDiscovery,
            fingerprint = descriptor.fingerprint,
        )
        witness.selections += selection
        selections[selection] = SelectionWitness(descriptor, rawMetadata)
        return selection
    }

    fun descriptorFor(selection: IssuedSelection): FunctionDescriptor? = selections[selection]?.descriptor

    fun rawMetadataFor(selection: IssuedSelection): AppFunctionMetadata? = selections[selection]?.rawMetadata

    private class SnapshotWitness(
        val metadata: Map<FunctionDescriptor, AppFunctionMetadata>,
        val selections: ArrayDeque<IssuedSelection> = ArrayDeque(),
    )

    private data class SelectionWitness(
        val descriptor: FunctionDescriptor,
        val rawMetadata: AppFunctionMetadata,
    )

    companion object {
        const val DEFAULT_MAX_SNAPSHOTS = 64
    }
}


/** Private alpha10 conversion seam. It never retains or publishes encoded transport data. */
private object AndroidArgumentEncoder {
    internal sealed interface Result {
        data class Encoded(internal val data: AppFunctionData) : Result
        data class Rejected(internal val diagnostic: ConversionDiagnostic) : Result
    }

    fun encode(metadata: AppFunctionMetadata, arguments: PortableValue.Object): Result {
        findExplicitNull(metadata.parameters.associate { it.name to it.dataType }, arguments, JsonPointer.root, metadata)
            ?.let { return Result.Rejected(it) }
        return try {
            val builder = AppFunctionData.Builder(metadata.parameters, metadata.components)
            writeObject(builder, metadata.parameters.associate { it.name to it.dataType }, arguments, metadata)
            Result.Encoded(builder.build())
        } catch (_: IllegalArgumentException) {
            Result.Rejected(ConversionDiagnostic(JsonPointer.root, ConversionReason.UNSUPPORTED_VALUE))
        }
    }

    /** Java factory bridge: conversion is checked and immediately discarded. */
    @JvmStatic
    fun preflight(metadata: AppFunctionMetadata, arguments: PortableValue.Object): ConversionDiagnostic? =
        when (val result = encode(metadata, arguments)) {
            is Result.Encoded -> null
            is Result.Rejected -> result.diagnostic
        }

    private fun findExplicitNull(
        properties: Map<String, AppFunctionDataTypeMetadata>,
        value: PortableValue.Object,
        pointer: JsonPointer,
        metadata: AppFunctionMetadata,
    ): ConversionDiagnostic? = value.fields.toSortedMap().entries.firstNotNullOfOrNull { (name, child) ->
        val childPointer = pointer.child(name)
        when {
            child === PortableValue.Null -> nullDiagnostic(childPointer)
            else -> properties[name]?.let { findExplicitNull(it, child, childPointer, metadata) }
        }
    }

    private fun findExplicitNull(
        type: AppFunctionDataTypeMetadata,
        value: PortableValue,
        pointer: JsonPointer,
        metadata: AppFunctionMetadata,
    ): ConversionDiagnostic? = when {
        value === PortableValue.Null -> nullDiagnostic(pointer)
        type is AppFunctionReferenceTypeMetadata -> metadata.components.dataTypes[type.referenceDataType]
            ?.let { findExplicitNull(it, value, pointer, metadata) }
        type is AppFunctionObjectTypeMetadata && value is PortableValue.Object ->
            findExplicitNull(type.properties, value, pointer, metadata)
        type is AppFunctionArrayTypeMetadata && value is PortableValue.ListValue ->
            value.values.forEachIndexed { index, child ->
                findExplicitNull(type.itemType, child, pointer.index(index), metadata)?.let { return it }
            }.let { null }
        else -> null
    }

    private fun nullDiagnostic(pointer: JsonPointer) = ConversionDiagnostic(
        pointer = pointer,
        reason = ConversionReason.PLATFORM_NULL_UNREPRESENTABLE,
        structuralType = StructuralType.NULL,
    )

    private fun writeObject(
        builder: AppFunctionData.Builder,
        properties: Map<String, AppFunctionDataTypeMetadata>,
        value: PortableValue.Object,
        metadata: AppFunctionMetadata,
    ) {
        value.fields.toSortedMap().forEach { (name, child) ->
            // Omitted values are absent from fields and intentionally have no setter call.
            val type = requireNotNull(properties[name])
            write(builder, name, resolve(type, metadata), child, metadata)
        }
    }

    private fun write(
        builder: AppFunctionData.Builder,
        name: String,
        type: AppFunctionDataTypeMetadata,
        value: PortableValue,
        metadata: AppFunctionMetadata,
    ) = when (type) {
        is AppFunctionStringTypeMetadata -> builder.setString(name, (value as PortableValue.StringValue).value)
        is AppFunctionIntTypeMetadata -> builder.setInt(name, (value as PortableValue.IntValue).value)
        is AppFunctionLongTypeMetadata -> builder.setLong(name, (value as PortableValue.LongValue).value)
        is AppFunctionFloatTypeMetadata -> builder.setFloat(name, (value as PortableValue.FloatValue).value)
        is AppFunctionDoubleTypeMetadata -> builder.setDouble(name, (value as PortableValue.DoubleValue).value)
        is AppFunctionBooleanTypeMetadata -> builder.setBoolean(name, (value as PortableValue.BooleanValue).value)
        is AppFunctionBytesTypeMetadata -> builder.setByteArray(name, (value as PortableValue.BytesValue).value)
        is AppFunctionObjectTypeMetadata -> builder.setAppFunctionData(name, objectData(type, value as PortableValue.Object, metadata))
        is AppFunctionArrayTypeMetadata -> writeArray(builder, name, resolve(type.itemType, metadata), value as PortableValue.ListValue, metadata)
        else -> throw IllegalArgumentException("Unsupported portable transport type")
    }

    private fun writeArray(
        builder: AppFunctionData.Builder,
        name: String,
        element: AppFunctionDataTypeMetadata,
        value: PortableValue.ListValue,
        metadata: AppFunctionMetadata,
    ) = when (element) {
        is AppFunctionStringTypeMetadata -> builder.setStringList(name, value.values.map { (it as PortableValue.StringValue).value })
        is AppFunctionIntTypeMetadata -> builder.setIntArray(name, value.values.map { (it as PortableValue.IntValue).value }.toIntArray())
        is AppFunctionLongTypeMetadata -> builder.setLongArray(name, value.values.map { (it as PortableValue.LongValue).value }.toLongArray())
        is AppFunctionFloatTypeMetadata -> builder.setFloatArray(name, value.values.map { (it as PortableValue.FloatValue).value }.toFloatArray())
        is AppFunctionDoubleTypeMetadata -> builder.setDoubleArray(name, value.values.map { (it as PortableValue.DoubleValue).value }.toDoubleArray())
        is AppFunctionBooleanTypeMetadata -> builder.setBooleanArray(name, value.values.map { (it as PortableValue.BooleanValue).value }.toBooleanArray())
        is AppFunctionObjectTypeMetadata -> builder.setAppFunctionDataList(name, value.values.map { objectData(element, it as PortableValue.Object, metadata) })
        else -> throw IllegalArgumentException("Unsupported portable array transport type")
    }

    private fun objectData(type: AppFunctionObjectTypeMetadata, value: PortableValue.Object, metadata: AppFunctionMetadata): AppFunctionData {
        val builder = AppFunctionData.Builder(type, metadata.components)
        writeObject(builder, type.properties, value, metadata)
        return builder.build()
    }

    private fun resolve(type: AppFunctionDataTypeMetadata, metadata: AppFunctionMetadata): AppFunctionDataTypeMetadata =
        if (type is AppFunctionReferenceTypeMetadata) requireNotNull(metadata.components.dataTypes[type.referenceDataType]) else type
}


/** Sole conversion boundary from alpha10 metadata to the serializable SDK graph. */
private class AndroidMetadataNormalizer(
    private val maxDepth: Int = 10,
    private val maxNodes: Int = 256,
    private val maxText: Int = 4_096,
    private val maxParameters: Int = 64,
    private val maxProperties: Int = 64,
    private val maxComponents: Int = 64,
    private val maxEnumValues: Int = 64,
    private val maxCompositionChildren: Int = 64,
) {
    private lateinit var budget: OutputBudget

    fun normalize(source: AppFunctionMetadata, scope: FunctionScope = FunctionScope.GLOBAL): FunctionDescriptor {
        budget = OutputBudget(maxNodes)
        val components = source.components.dataTypes
        val parameterEntries = retainSorted(source.parameters, maxParameters, compareBy { it.name })
        val componentEntries = retainSorted(components.entries, maxComponents, compareBy { it.key })
        val metadata = CallableMetadata(
            description = text(source.description),
            schema = source.schema?.let { text("${it.category}/${it.name}@${it.version}") } ?: ProviderText.NotAdvertised,
            deprecated = source.deprecation != null,
            parameters = parameterEntries.values.mapNotNull { parameter ->
                normalizeType(parameter.name, parameter.dataType, components, emptySet(), 0)?.let {
                    ParameterNode(parameter.name, parameter.isRequired, it, text(parameter.description))
                }
            },
            parametersTruncation = if (budget.terminalEmitted) null else collectionMarker("parameters", CollectionBudgetKind.PARAMETERS, parameterEntries.omitted),
            response = if (budget.terminalEmitted) null else normalizeType("response", source.response.valueType, components, emptySet(), 0)?.let {
                ResponseNode(it, text(source.response.description))
            },
            components = if (budget.terminalEmitted) emptyMap() else buildMap {
                for ((name, type) in componentEntries.values) {
                    val node = normalizeType("components.$name", type, components, active = setOf(name)) ?: break
                    put(name, node)
                    if (budget.terminalEmitted) break
                }
            },
            componentsTruncation = if (budget.terminalEmitted) null else collectionMarker("components", CollectionBudgetKind.COMPONENTS, componentEntries.omitted),
        )
        return FunctionDescriptor.fromContract(CallableContract(source.packageName, source.id, scope, source.isEnabled, metadata))
    }

    fun normalizeType(path: String, source: AppFunctionDataTypeMetadata, components: Map<String, AppFunctionDataTypeMetadata>): MetadataNode {
        budget = OutputBudget(maxNodes)
        return normalizeType(path, source, components, emptySet(), 0) ?: MetadataNode.Truncated(path, TruncationKind.NODE_BUDGET)
    }

    private fun normalizeType(path: String, source: AppFunctionDataTypeMetadata, components: Map<String, AppFunctionDataTypeMetadata>, active: Set<String> = emptySet(), depth: Int = 0): MetadataNode? {
        if (budget.terminalEmitted) return null
        if (depth > maxDepth) return budget.terminal(path, TruncationKind.DEPTH_BUDGET)
        if (!budget.reserve()) return budget.terminal(path, TruncationKind.NODE_BUDGET)
        return when (source) {
            is AppFunctionStringTypeMetadata -> scalarWithEnum(ScalarKind.STRING, source.isNullable, source.enumValues.orEmpty(), path, source.description)
            is AppFunctionIntTypeMetadata -> scalarWithEnum(ScalarKind.INTEGER, source.isNullable, source.enumValues.orEmpty().map(Int::toString), path, source.description)
            is AppFunctionLongTypeMetadata -> scalar(ScalarKind.LONG, source)
            is AppFunctionFloatTypeMetadata -> scalar(ScalarKind.FLOAT, source)
            is AppFunctionDoubleTypeMetadata -> scalar(ScalarKind.DOUBLE, source)
            is AppFunctionBooleanTypeMetadata -> scalar(ScalarKind.BOOLEAN, source)
            is AppFunctionBytesTypeMetadata -> scalar(ScalarKind.BYTES, source)
            is AppFunctionArrayTypeMetadata -> normalizeType("$path[]", source.itemType, components, active, depth + 1)?.let {
                MetadataNode.Array(it, source.isNullable, description = text(source.description))
            }
            is AppFunctionObjectTypeMetadata -> objectNode(path, source, components, active, depth)
            is AppFunctionReferenceTypeMetadata -> reference(path, source, components, active, depth)
            is AppFunctionAllOfTypeMetadata -> allOfNode(path, source, components, active, depth)
            is AppFunctionOneOfTypeMetadata -> oneOfNode(path, source, components, active, depth)
            is AppFunctionParcelableTypeMetadata -> MetadataNode.Parcelable(source.qualifiedName)
            is AppFunctionUnitTypeMetadata -> MetadataNode.Unit
            else -> if (budget.reserve()) MetadataNode.Unsupported(path, source::class.java.name.take(160))
            else budget.terminal(path, TruncationKind.NODE_BUDGET)
        }
    }

    private fun objectNode(path: String, source: AppFunctionObjectTypeMetadata, components: Map<String, AppFunctionDataTypeMetadata>, active: Set<String>, depth: Int): MetadataNode? {
        val entries = retainSorted(source.properties.entries, maxProperties, compareBy { it.key })
        val truncation = collectionMarker(path, CollectionBudgetKind.OBJECT_PROPERTIES, entries.omitted)
        if (entries.omitted > 0 && truncation == null) return budget.terminal(path, TruncationKind.NODE_BUDGET)
        val properties = buildMap {
            for ((name, child) in entries.values) {
                val node = normalizeType("$path.$name", child, components, active, depth + 1) ?: break
                put(name, node)
                if (budget.terminalEmitted) break
            }
        }
        return MetadataNode.Object(
            properties = properties,
            requiredNames = source.required.filter { it in properties }.toSortedSet(),
            nullable = source.isNullable,
            description = text(source.description),
            propertiesTruncation = truncation,
        )
    }

    private fun normalizeChildren(path: String, children: List<AppFunctionDataTypeMetadata>, components: Map<String, AppFunctionDataTypeMetadata>, active: Set<String>, depth: Int): Retained<MetadataNode> {
        val retained = retainFirst(children, maxCompositionChildren)
        val normalized = buildList {
            for ((index, child) in retained.values.withIndex()) {
                val node = normalizeType("$path[$index]", child, components, active, depth + 1) ?: break
                add(node)
                if (budget.terminalEmitted) break
            }
        }
        return Retained(normalized, retained.omitted)
    }

    private fun allOfNode(path: String, source: AppFunctionAllOfTypeMetadata, components: Map<String, AppFunctionDataTypeMetadata>, active: Set<String>, depth: Int): MetadataNode? {
        val children = normalizeChildren("$path.allOf", source.matchAll, components, active, depth)
        val truncation = collectionMarker("$path.allOf", CollectionBudgetKind.ALL_OF_CHILDREN, children.omitted)
        return if (children.omitted > 0 && truncation == null) budget.terminal(path, TruncationKind.NODE_BUDGET)
        else MetadataNode.AllOf(source.qualifiedName, children.values, truncation)
    }

    private fun oneOfNode(path: String, source: AppFunctionOneOfTypeMetadata, components: Map<String, AppFunctionDataTypeMetadata>, active: Set<String>, depth: Int): MetadataNode? {
        val children = normalizeChildren("$path.oneOf", source.matchOneOf, components, active, depth)
        val truncation = collectionMarker("$path.oneOf", CollectionBudgetKind.ONE_OF_CHILDREN, children.omitted)
        return if (children.omitted > 0 && truncation == null) budget.terminal(path, TruncationKind.NODE_BUDGET)
        else MetadataNode.OneOf(source.qualifiedName, children.values, truncation)
    }

    private fun scalarWithEnum(kind: ScalarKind, nullable: Boolean, values: Collection<String>, path: String, description: String): MetadataNode? {
        val retained = retainSorted(values, maxEnumValues, naturalOrder<String>())
        val truncation = collectionMarker("$path.enum", CollectionBudgetKind.ENUM_VALUES, retained.omitted)
        return if (retained.omitted > 0 && truncation == null) budget.terminal(path, TruncationKind.NODE_BUDGET)
        else MetadataNode.Scalar(kind, nullable, retained.values.map(::enumValue), description = text(description), enumValuesTruncation = truncation)
    }

    private fun reference(path: String, source: AppFunctionReferenceTypeMetadata, components: Map<String, AppFunctionDataTypeMetadata>, active: Set<String>, depth: Int): MetadataNode? {
        val name = source.referenceDataType
        if (name in active) {
            if (!budget.reserve()) return budget.terminal(path, TruncationKind.NODE_BUDGET)
            return MetadataNode.Reference(name, MetadataNode.Cycle("$path.\$ref[$name]"), source.isNullable)
        }
        val resolved = components[name]?.let { normalizeType("$path.\$ref[$name]", it, components, active + name, depth + 1) }
        if (resolved == null && !budget.reserve()) return budget.terminal(path, TruncationKind.NODE_BUDGET)
        return MetadataNode.Reference(name, resolved ?: MetadataNode.Unsupported(path, "unknown-reference"), source.isNullable)
    }

    private fun scalar(kind: ScalarKind, source: AppFunctionDataTypeMetadata): MetadataNode? =
        if (budget.terminalEmitted) null else MetadataNode.Scalar(kind, source.isNullable, description = text(source.description))
    private fun collectionMarker(path: String, kind: CollectionBudgetKind, omitted: Int): CollectionTruncation? =
        if (omitted > 0 && budget.reserve()) CollectionTruncation(path, kind, omitted) else null
    private fun text(value: String?): ProviderText = when {
        value.isNullOrBlank() -> ProviderText.NotAdvertised
        !budget.reserve() -> ProviderText.Exhausted(value.length, sha256(value))
        value.length <= maxText -> ProviderText.Value(value)
        else -> ProviderText.Truncated(value.length, value.take(maxText))
    }

    private fun enumValue(value: String): EnumValue = if (value.length <= maxText) {
        EnumValue.Complete(value)
    } else {
        EnumValue.Truncated(value.take(maxText), value.length, sha256(value))
    }

    private fun sha256(value: String): String = MessageDigest.getInstance("SHA-256")
        .digest(value.toByteArray(Charsets.UTF_8)).joinToString("") { "%02x".format(it) }

    private data class Retained<T>(val values: List<T>, val omitted: Int)

    /** One call-scoped budget; the final slot is reserved for a single terminal marker. */
    private class OutputBudget(private val limit: Int) {
        private var used = 0
        private var hasTerminalMarker = false

        val terminalEmitted: Boolean get() = hasTerminalMarker

        fun reserve(): Boolean = !hasTerminalMarker && used < limit - 1 && run { used++; true }

        fun terminal(path: String, kind: TruncationKind): MetadataNode.Truncated {
            if (!hasTerminalMarker && used < limit) {
                used++
                hasTerminalMarker = true
            }
            return MetadataNode.Truncated(path, kind)
        }
    }

    private fun <T> retainFirst(values: Iterable<T>, cap: Int): Retained<T> {
        val retained = ArrayList<T>(cap)
        var omitted = 0
        values.forEach { value -> if (retained.size < cap) retained += value else omitted++ }
        return Retained(retained, omitted)
    }

    /** Scans provider data once while retaining at most [cap] candidates before canonical sorting. */
    private fun <T> retainSorted(values: Iterable<T>, cap: Int, comparator: Comparator<in T>): Retained<T> {
        val retained = PriorityQueue<T>(cap + 1, comparator.reversed())
        var count = 0
        values.forEach { value ->
            count++
            if (retained.size < cap) retained += value
            else if (comparator.compare(value, retained.peek()) < 0) { retained.poll(); retained += value }
        }
        return Retained(retained.sortedWith(comparator), (count - retained.size).coerceAtLeast(0))
    }
}


/** Converts alpha10's physical AppSearch response storage into the portable, bounded result tree. */
private object AndroidResultDecoder {
    fun decode(document: GenericDocument, response: MetadataNode): ResultEnvelope =
        Decoder().decodeRoot(document, response)

    /** Test-only raw seam for transport shapes that AppSearch cannot construct directly, including nulls. */
    internal fun decodeRaw(value: Any?, response: MetadataNode): ResultEnvelope =
        Decoder().decodeRoot(value, response)

    private class Decoder {
        private val limits = ConversionLimits.V1
        private var nodes = 0
        private var payloadBytes = 0
        private var terminal = false

        fun decodeRoot(value: Any?, response: MetadataNode): ResultEnvelope {
            val rootSchema = resolve(response) as? MetadataNode.Object
            if (!isObject(value) || rootSchema == null) {
                return ResultEnvelope(rootLoss = loss(JsonPointer.root, ConversionReason.ROOT_NOT_OBJECT, typeOf(value)))
            }
            if (!reserveNode(JsonPointer.root)) {
                return ResultEnvelope(rootLoss = loss(JsonPointer.root, ConversionReason.LIMIT_EXCEEDED, StructuralType.OBJECT, ConversionLimitKind.NODES))
            }
            return ResultEnvelope(payload = decodeObject(requireNotNull(value), rootSchema, JsonPointer.root, depth = 0) as? ResultValue.Object
                ?: ResultValue.Object(emptyMap()))
        }

        private fun decode(value: Any?, expected: MetadataNode?, pointer: JsonPointer, depth: Int): ResultValue {
            if (terminal) return loss(pointer, ConversionReason.LIMIT_EXCEEDED, typeOf(value), ConversionLimitKind.NODES)
            if (depth > limits.maxDepth) return loss(pointer, ConversionReason.LIMIT_EXCEEDED, typeOf(value), ConversionLimitKind.DEPTH)
            if (value == null) return ResultValue.Null
            val node = resolve(expected) ?: return loss(pointer, ConversionReason.UNSUPPORTED_VALUE, typeOf(value))
            if (!reserveNode(pointer)) return loss(pointer, ConversionReason.LIMIT_EXCEEDED, typeOf(value), ConversionLimitKind.NODES)
            return when (node) {
                is MetadataNode.Scalar -> decodeScalar(value, node.kind, pointer)
                is MetadataNode.Object -> objectValue(value)?.let { decodeObject(it, node, pointer, depth) } ?: mismatch(pointer, value)
                is MetadataNode.Array -> if (isList(value)) decodeList(value, node, pointer, depth) else mismatch(pointer, value)
                else -> loss(pointer, ConversionReason.UNSUPPORTED_VALUE, typeOf(value))
            }
        }

        private fun decodeObject(value: Any, expected: MetadataNode.Object, pointer: JsonPointer, depth: Int): ResultValue {
            val names = propertyNames(value).sorted()
            if (names.size > limits.maxEntries) return loss(pointer, ConversionReason.LIMIT_EXCEEDED, StructuralType.OBJECT, ConversionLimitKind.ENTRIES)
            val fields = linkedMapOf<String, ResultValue>()
            for (name in names) {
                if (terminal) break
                val childPointer = pointer.child(name)
                val keyBytes = utf8ByteCount(name)
                if (keyBytes > limits.maxKeyUtf8Bytes) {
                    fields[name] = loss(childPointer, ConversionReason.LIMIT_EXCEEDED, limit = ConversionLimitKind.KEY_UTF8_BYTES)
                    continue
                }
                if (!reservePayload(keyBytes)) {
                    fields[name] = loss(childPointer, ConversionReason.LIMIT_EXCEEDED, limit = ConversionLimitKind.PAYLOAD_BYTES)
                    break
                }
                val child = property(value, name)
                fields[name] = when (val expectedChild = expected.properties[name]) {
                    null -> loss(childPointer, ConversionReason.SCHEMA_MISMATCH, typeOf(child))
                    else -> decode(child, expectedChild, childPointer, depth + 1)
                }
            }
            return ResultValue.Object(fields)
        }

        private fun decodeList(value: Any, expected: MetadataNode.Array, pointer: JsonPointer, depth: Int): ResultValue {
            val items = listValues(value)
            if (items.size > limits.maxEntries) return loss(pointer, ConversionReason.LIMIT_EXCEEDED, StructuralType.LIST, ConversionLimitKind.ENTRIES)
            val decoded = ArrayList<ResultValue>(items.size)
            items.forEachIndexed { index, child ->
                if (!terminal) decoded += decode(child, expected.element, pointer.index(index), depth + 1)
            }
            return ResultValue.ListValue(decoded)
        }

        private fun decodeScalar(value: Any, kind: ScalarKind, pointer: JsonPointer): ResultValue = when (kind) {
            ScalarKind.STRING -> singleString(value)?.let { string ->
                if (utf8ByteCount(string) > limits.maxStringUtf8Bytes) loss(pointer, ConversionReason.LIMIT_EXCEEDED, StructuralType.STRING, ConversionLimitKind.STRING_UTF8_BYTES)
                else if (!reservePayload(utf8ByteCount(string))) loss(pointer, ConversionReason.LIMIT_EXCEEDED, StructuralType.STRING, ConversionLimitKind.PAYLOAD_BYTES)
                else ResultValue.StringValue(string)
            } ?: mismatch(pointer, value)
            ScalarKind.INTEGER -> singleLong(value)?.let { number ->
                if (number in Int.MIN_VALUE..Int.MAX_VALUE) ResultValue.IntValue(number.toInt()) else mismatch(pointer, value)
            } ?: mismatch(pointer, value)
            ScalarKind.LONG -> singleLong(value)?.let(ResultValue::LongValue) ?: mismatch(pointer, value)
            ScalarKind.FLOAT -> singleDouble(value)?.let { number ->
                when {
                    !number.isFinite() -> loss(pointer, ConversionReason.NON_FINITE_NUMBER, StructuralType.DOUBLE)
                    number < -Float.MAX_VALUE || number > Float.MAX_VALUE -> mismatch(pointer, value)
                    else -> ResultValue.FloatValue(number.toFloat())
                }
            } ?: mismatch(pointer, value)
            ScalarKind.DOUBLE -> singleDouble(value)?.let { number ->
                if (number.isFinite()) ResultValue.DoubleValue(number) else loss(pointer, ConversionReason.NON_FINITE_NUMBER, StructuralType.DOUBLE)
            } ?: mismatch(pointer, value)
            ScalarKind.BOOLEAN -> singleBoolean(value)?.let(ResultValue::BooleanValue) ?: mismatch(pointer, value)
            ScalarKind.BYTES -> singleBytes(value)?.let { bytes ->
                when {
                    bytes.size > limits.maxByteArrayBytes -> loss(pointer, ConversionReason.LIMIT_EXCEEDED, StructuralType.BYTES, ConversionLimitKind.BYTE_ARRAY_BYTES)
                    !reservePayload(bytes.size) -> loss(pointer, ConversionReason.LIMIT_EXCEEDED, StructuralType.BYTES, ConversionLimitKind.PAYLOAD_BYTES)
                    else -> ResultValue.BytesValue(bytes)
                }
            } ?: mismatch(pointer, value)
            ScalarKind.UNKNOWN -> loss(pointer, ConversionReason.UNSUPPORTED_VALUE, typeOf(value))
        }

        private fun resolve(node: MetadataNode?): MetadataNode? = when (node) {
            is MetadataNode.Reference -> node.resolved
            is MetadataNode.AllOf, is MetadataNode.OneOf, is MetadataNode.Parcelable, is MetadataNode.Unit,
            is MetadataNode.Cycle, is MetadataNode.Truncated, is MetadataNode.Unsupported, null -> null
            else -> node
        }

        private fun reserveNode(pointer: JsonPointer): Boolean {
            if (nodes >= limits.maxNodes) {
                terminal = true
                return false
            }
            nodes++
            return true
        }

        private fun reservePayload(bytes: Int): Boolean {
            if (payloadBytes + bytes > limits.maxPayloadBytes) {
                terminal = true
                return false
            }
            payloadBytes += bytes
            return true
        }

        private fun mismatch(pointer: JsonPointer, value: Any?) = loss(pointer, ConversionReason.SCHEMA_MISMATCH, typeOf(value))
        private fun loss(pointer: JsonPointer, reason: ConversionReason, structuralType: StructuralType? = null, limit: ConversionLimitKind? = null) =
            ResultValue.Loss(pointer, reason, structuralType, limit)

        private fun isObject(value: Any?): Boolean = value is GenericDocument || value is Map<*, *>
        private fun objectValue(value: Any): Any? = when (value) {
            is GenericDocument, is Map<*, *> -> value
            is Array<*> -> value.singleOrNull()?.takeIf(::isObject)
            else -> null
        }
        private fun isList(value: Any?): Boolean = value is Array<*> || value is Iterable<*> || value is LongArray || value is DoubleArray || value is BooleanArray
        private fun propertyNames(value: Any): Set<String> = when (value) {
            is GenericDocument -> value.propertyNames
            is Map<*, *> -> value.keys.filterIsInstance<String>().toSet()
            else -> emptySet()
        }
        private fun property(value: Any, name: String): Any? = when (value) {
            is GenericDocument -> value.getProperty(name)
            is Map<*, *> -> value[name]
            else -> null
        }
        private fun listValues(value: Any): List<Any?> = when (value) {
            is Array<*> -> value.toList()
            is Iterable<*> -> value.toList()
            is LongArray -> value.map(Long::toLong)
            is DoubleArray -> value.map(Double::toDouble)
            is BooleanArray -> value.map { it }
            else -> emptyList()
        }
        private fun singleString(value: Any): String? = when (value) { is String -> value; is Array<*> -> value.singleOrNull() as? String; else -> null }
        private fun singleLong(value: Any): Long? = when (value) { is Long -> value; is LongArray -> value.singleOrNull(); else -> null }
        private fun singleDouble(value: Any): Double? = when (value) { is Double -> value; is DoubleArray -> value.singleOrNull(); else -> null }
        private fun singleBoolean(value: Any): Boolean? = when (value) { is Boolean -> value; is BooleanArray -> value.singleOrNull(); else -> null }
        private fun singleBytes(value: Any): ByteArray? = when (value) {
            is ByteArray -> value
            is Array<*> -> value.singleOrNull() as? ByteArray
            else -> null
        }
        private fun typeOf(value: Any?): StructuralType? = when (value) {
            null -> StructuralType.NULL
            is String, is Array<*> -> StructuralType.STRING
            is Long, is LongArray -> StructuralType.LONG
            is Double, is DoubleArray -> StructuralType.DOUBLE
            is Boolean, is BooleanArray -> StructuralType.BOOLEAN
            is ByteArray -> StructuralType.BYTES
            is GenericDocument, is Map<*, *> -> StructuralType.OBJECT
            is Iterable<*> -> StructuralType.LIST
            else -> null
        }
    }
}


/*
 * Superseded Kotlin diagnostics implementation. It remains only as a migration reference in
 * this working-tree transition and is excluded from compilation; JavaDiagnosticHistoryStore is
 * the sole compiled SQLite/cursor boundary so JVM access is package-private.
 *
 * Private, authenticated cursor protocol. It protects integrity, not confidentiality.
 *
private class DiagnosticCursorCodec private constructor(
    private val signingKey: ByteArray,
) {
    data class Cursor(
        val snapshotSequence: Long,
        val seekCompletedAtEpochMillis: Long,
        val seekRecordId: String,
    )

    fun encode(
        query: DiagnosticHistoryQuery,
        snapshotSequence: Long,
        seekCompletedAtEpochMillis: Long,
        seekRecordId: String,
    ): String {
        val payload = ByteArrayOutputStream().use { bytes ->
            DataOutputStream(bytes).use { output ->
                output.writeInt(CURSOR_VERSION)
                output.writeInt(ORDERING_VERSION)
                output.write(fingerprint(query))
                output.writeLong(snapshotSequence)
                output.writeLong(seekCompletedAtEpochMillis)
                output.writeUTF(seekRecordId)
            }
            bytes.toByteArray()
        }
        return "${base64.encodeToString(payload)}.${base64.encodeToString(mac(payload))}"
    }

    fun decode(token: String, query: DiagnosticHistoryQuery): Cursor? {
        return try {
            val pieces = token.split('.', limit = 3)
            if (pieces.size != 2) return null
            val payload = base64Decoder.decode(pieces[0])
            val suppliedMac = base64Decoder.decode(pieces[1])
            if (!MessageDigest.isEqual(mac(payload), suppliedMac)) return null
            DataInputStream(ByteArrayInputStream(payload)).use { input ->
                if (input.readInt() != CURSOR_VERSION || input.readInt() != ORDERING_VERSION) return null
                val storedFingerprint = ByteArray(FINGERPRINT_BYTES).also(input::readFully)
                if (!MessageDigest.isEqual(storedFingerprint, fingerprint(query))) return null
                val cursor = Cursor(
                    snapshotSequence = input.readLong(),
                    seekCompletedAtEpochMillis = input.readLong(),
                    seekRecordId = input.readUTF(),
                )
                if (cursor.snapshotSequence < 0L || input.available() != 0) null else cursor
            }
        } catch (_: Throwable) {
            null
        }
    }

    private fun mac(payload: ByteArray): ByteArray = Mac.getInstance(HMAC_ALGORITHM).run {
        init(SecretKeySpec(signingKey, HMAC_ALGORITHM))
        doFinal(payload)
    }

    private fun fingerprint(query: DiagnosticHistoryQuery): ByteArray = ByteArrayOutputStream().use { bytes ->
        DataOutputStream(bytes).use { output ->
            writeNullableString(output, query.packageName)
            writeNullableString(output, query.functionId)
            writeNullableString(output, query.outcomeCategory?.name)
            writeNullableLong(output, query.startCompletedAtEpochMillis)
            writeNullableLong(output, query.endCompletedAtEpochMillis)
            output.writeInt(query.limit)
        }
        MessageDigest.getInstance("SHA-256").digest(bytes.toByteArray())
    }

    private fun writeNullableString(output: DataOutputStream, value: String?) {
        output.writeBoolean(value != null)
        value?.let(output::writeUTF)
    }

    private fun writeNullableLong(output: DataOutputStream, value: Long?) {
        output.writeBoolean(value != null)
        value?.let(output::writeLong)
    }

    companion object {
        const val CURSOR_VERSION = 1
        const val ORDERING_VERSION = 1
        const val FINGERPRINT_BYTES = 32
        const val HMAC_ALGORITHM = "HmacSHA256"
        val base64: Base64.Encoder = Base64.getUrlEncoder().withoutPadding()
        val base64Decoder: Base64.Decoder = Base64.getUrlDecoder()

        private const val PREFERENCES_NAME = "agent_sdk_diagnostic_cursor"
        private const val SIGNING_KEY_NAME = "hmac_signing_key_v1"
        private const val KEY_BYTES = 32
        private val keyLock = Any()

        fun open(context: Context): DiagnosticCursorCodec = DiagnosticCursorCodec(loadOrCreateKey(context))

        private fun loadOrCreateKey(context: Context): ByteArray = synchronized(keyLock) {
            val preferences = context.applicationContext.getSharedPreferences(PREFERENCES_NAME, Context.MODE_PRIVATE)
            preferences.getString(SIGNING_KEY_NAME, null)?.let(base64Decoder::decode)?.also { return@synchronized it }
            val generated = ByteArray(KEY_BYTES).also(SecureRandom()::nextBytes)
            check(preferences.edit().putString(SIGNING_KEY_NAME, base64.encodeToString(generated)).commit())
            generated
        }
    }
}


/**
 * Private, fail-open persistence for the fixed diagnostic envelope. Storage failures are
 * deliberately diagnostic-only: they never affect dispatch and never emit unsafe diagnostics.
 */
private class DiagnosticHistoryStorage private constructor(
    private val helper: DiagnosticHistorySqliteHelper?,
    private val cursorCodec: DiagnosticCursorCodec?,
) {
    suspend fun enqueue(record: DiagnosticRecord) {
        try {
            helper?.insert(record.safeForPersistence())
        } catch (_: Throwable) {
            // Diagnostics are optional and must never affect invocation behavior.
        }
    }

    suspend fun history(requestedLimit: Int): DiagnosticHistoryViewport {
        val normalizedLimit = normalizeDiagnosticHistoryLimit(requestedLimit)
        return when (val result = history(DiagnosticHistoryQuery(limit = normalizedLimit))) {
            is DiagnosticHistoryResult.Page -> DiagnosticHistoryViewport(result.records, result.query.limit)
            DiagnosticHistoryResult.InvalidCursor -> DiagnosticHistoryViewport.empty(normalizedLimit)
        }
    }

    suspend fun history(request: DiagnosticHistoryQuery): DiagnosticHistoryResult {
        val query = request.normalized()
        return try {
            val codec = cursorCodec
            val cursor = query.cursor?.let { token -> codec?.decode(token, query) ?: return DiagnosticHistoryResult.InvalidCursor }
            val snapshotSequence = cursor?.snapshotSequence ?: helper?.maxHistorySequence().orZero()
            val records = helper?.newestFirstInSnapshot(query, snapshotSequence, cursor, query.limit + 1).orEmpty()
            val pageRows = records.take(query.limit)
            val nextCursor = if (records.size > query.limit && codec != null) {
                pageRows.lastOrNull()?.let { row ->
                    codec.encode(query, snapshotSequence, row.terminalCompletedAtEpochMillis, row.recordId)
                }
            } else {
                null
            }
            DiagnosticHistoryResult.Page(pageRows, query, nextCursor)
        } catch (_: Throwable) {
            DiagnosticHistoryResult.Page(emptyList(), query)
        }
    }

    fun close() {
        try {
            helper?.close()
        } catch (_: Throwable) {
            // Closing diagnostics storage must remain invisible to SDK callers.
        }
    }

    companion object {
        const val DEFAULT_DATABASE_NAME = "agent-sdk-diagnostic-history.db"

        fun open(context: Context, name: String = DEFAULT_DATABASE_NAME): DiagnosticHistoryStorage = try {
            DiagnosticHistoryStorage(DiagnosticHistorySqliteHelper(context.applicationContext, name), DiagnosticCursorCodec.open(context))
        } catch (_: Throwable) {
            DiagnosticHistoryStorage(helper = null, cursorCodec = null)
        }
    }
}

/** The one file-private database implementation; schema and ordering retain the prior Room contract. */
private class DiagnosticHistorySqliteHelper(context: Context, name: String) : android.database.sqlite.SQLiteOpenHelper(context, name, null, 2) {
    override fun onCreate(db: android.database.sqlite.SQLiteDatabase) {
        db.execSQL("CREATE TABLE diagnostic_records (recordId TEXT NOT NULL PRIMARY KEY, packageName TEXT NOT NULL, functionId TEXT NOT NULL, scope TEXT NOT NULL, outcomeCategory TEXT NOT NULL, outcomeCode TEXT NOT NULL, terminalCompletedAtEpochMillis INTEGER NOT NULL, captureProvenance TEXT NOT NULL, requestPayloadJson TEXT, resultPayloadJson TEXT, historySequence INTEGER NOT NULL, providerOrExceptionDetailAvailable INTEGER NOT NULL)")
        db.execSQL("CREATE INDEX index_diagnostic_records_terminal ON diagnostic_records(terminalCompletedAtEpochMillis, recordId)")
        db.execSQL("CREATE INDEX index_diagnostic_records_historySequence ON diagnostic_records(historySequence)")
    }

    override fun onUpgrade(db: android.database.sqlite.SQLiteDatabase, oldVersion: Int, newVersion: Int) {
        if (oldVersion < 2) {
            db.execSQL("ALTER TABLE diagnostic_records ADD COLUMN requestPayloadJson TEXT")
            db.execSQL("ALTER TABLE diagnostic_records ADD COLUMN resultPayloadJson TEXT")
            db.execSQL("ALTER TABLE diagnostic_records ADD COLUMN historySequence INTEGER NOT NULL DEFAULT 0")
            db.execSQL("UPDATE diagnostic_records AS current SET historySequence = (SELECT COUNT(*) FROM diagnostic_records AS prior WHERE prior.recordId <= current.recordId)")
            db.execSQL("CREATE INDEX IF NOT EXISTS index_diagnostic_records_historySequence ON diagnostic_records(historySequence)")
        }
    }

    @Synchronized fun insert(record: DiagnosticRecord) {
        writableDatabase.beginTransaction()
        try {
            val sequence = maxHistorySequence() + 1L
            val values = android.content.ContentValues().apply {
                put("recordId", record.recordId); put("packageName", record.packageName); put("functionId", record.functionId)
                put("scope", record.scope.name); put("outcomeCategory", record.outcomeCategory.name); put("outcomeCode", record.outcomeCode.name)
                put("terminalCompletedAtEpochMillis", record.terminalCompletedAtEpochMillis); put("captureProvenance", record.captureProvenance.name)
                put("requestPayloadJson", record.requestPayloadJson); put("resultPayloadJson", record.resultPayloadJson)
                put("historySequence", sequence); put("providerOrExceptionDetailAvailable", if (record.providerOrExceptionDetailAvailable) 1 else 0)
            }
            writableDatabase.insertOrThrow("diagnostic_records", null, values)
            writableDatabase.setTransactionSuccessful()
        } finally { writableDatabase.endTransaction() }
    }

    @Synchronized fun maxHistorySequence(): Long = readableDatabase.rawQuery("SELECT COALESCE(MAX(historySequence), 0) FROM diagnostic_records", null).use { cursor ->
        if (cursor.moveToFirst()) cursor.getLong(0) else 0L
    }

    @Synchronized fun newestFirstInSnapshot(query: DiagnosticHistoryQuery, snapshot: Long, cursor: DiagnosticCursorCodec.Cursor?, limit: Int): List<DiagnosticRecord> {
        val where = mutableListOf("historySequence <= ?")
        val args = mutableListOf(snapshot.toString())
        fun add(value: String?, clause: String) { if (value != null) { where += clause; args += value } }
        add(query.packageName, "packageName = ?"); add(query.functionId, "functionId = ?"); add(query.outcomeCategory?.name, "outcomeCategory = ?")
        query.startCompletedAtEpochMillis?.let { where += "terminalCompletedAtEpochMillis >= ?"; args += it.toString() }
        query.endCompletedAtEpochMillis?.let { where += "terminalCompletedAtEpochMillis <= ?"; args += it.toString() }
        if (cursor != null) { where += "(terminalCompletedAtEpochMillis < ? OR (terminalCompletedAtEpochMillis = ? AND recordId < ?))"; args += cursor.seekCompletedAtEpochMillis.toString(); args += cursor.seekCompletedAtEpochMillis.toString(); args += cursor.seekRecordId }
        return readableDatabase.query("diagnostic_records", null, where.joinToString(" AND "), args.toTypedArray(), null, null, "terminalCompletedAtEpochMillis DESC, recordId DESC", limit.toString()).use { rows ->
            buildList { while (rows.moveToNext()) add(rows.toDiagnosticRecord()) }
        }
    }
}

private fun android.database.Cursor.toDiagnosticRecord() = DiagnosticRecord(
    recordId = getString(getColumnIndexOrThrow("recordId")), packageName = getString(getColumnIndexOrThrow("packageName")), functionId = getString(getColumnIndexOrThrow("functionId")),
    scope = FunctionScope.valueOf(getString(getColumnIndexOrThrow("scope"))), outcomeCategory = DiagnosticOutcomeCategory.valueOf(getString(getColumnIndexOrThrow("outcomeCategory"))), outcomeCode = InvocationCode.valueOf(getString(getColumnIndexOrThrow("outcomeCode"))),
    terminalCompletedAtEpochMillis = getLong(getColumnIndexOrThrow("terminalCompletedAtEpochMillis")), captureProvenance = CaptureProvenance.valueOf(getString(getColumnIndexOrThrow("captureProvenance"))),
    requestPayloadJson = getString(getColumnIndexOrThrow("requestPayloadJson")), resultPayloadJson = getString(getColumnIndexOrThrow("resultPayloadJson")), providerOrExceptionDetailAvailable = getInt(getColumnIndexOrThrow("providerOrExceptionDetailAvailable")) != 0,
)

private fun Long?.orZero(): Long = this ?: 0L

private fun DiagnosticRecord.safeForPersistence(): DiagnosticRecord = when {
    captureProvenance == CaptureProvenance.Captured && requestPayloadJson != null && resultPayloadJson != null -> this
    captureProvenance == CaptureProvenance.Disabled -> copy(requestPayloadJson = null, resultPayloadJson = null)
    else -> copy(
        captureProvenance = CaptureProvenance.SafelySkipped,
        requestPayloadJson = null,
        resultPayloadJson = null,
    )
}
*/

private object DiscoveryFailureMapper {
    fun map(error: Throwable): DiscoveryResult {
        if (error is CancellationException) throw error
        return when (error) {
            is SecurityException -> DiscoveryResult.MissingPrivilege("Discovery privilege is unavailable")
            else -> DiscoveryResult.PackageUnavailable("Platform discovery is unavailable")
        }
    }
}
