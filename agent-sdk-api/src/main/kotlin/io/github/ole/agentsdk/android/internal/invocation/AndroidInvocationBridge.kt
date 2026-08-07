package io.github.ole.agentsdk.android.internal.invocation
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
import io.github.ole.agentsdk.api.schema.ArgumentPreflightResult
import io.github.ole.agentsdk.api.schema.CallableContract
import io.github.ole.agentsdk.api.schema.CallableMetadata
import io.github.ole.agentsdk.api.selection.ChosenFunction
import io.github.ole.agentsdk.api.diagnostics.CaptureProvenance
import io.github.ole.agentsdk.api.schema.CollectionBudgetKind
import io.github.ole.agentsdk.api.schema.CollectionTruncation
import io.github.ole.agentsdk.api.preparation.ConfirmationSnapshot
import io.github.ole.agentsdk.api.value.ConversionDiagnostic
import io.github.ole.agentsdk.api.value.ConversionLimitKind
import io.github.ole.agentsdk.api.value.ConversionLimits
import io.github.ole.agentsdk.api.value.ConversionReason
import io.github.ole.agentsdk.api.diagnostics.DiagnosticHistoryQuery
import io.github.ole.agentsdk.api.diagnostics.DiagnosticHistoryResult
import io.github.ole.agentsdk.api.diagnostics.DiagnosticHistoryViewport
import io.github.ole.agentsdk.api.diagnostics.DiagnosticOutcomeCategory
import io.github.ole.agentsdk.api.diagnostics.DiagnosticsConfiguration
import io.github.ole.agentsdk.api.discovery.DiscoveryOutcome
import io.github.ole.agentsdk.api.discovery.DiscoveryOutcomeCode
import io.github.ole.agentsdk.api.discovery.DiscoveryResult
import io.github.ole.agentsdk.api.discovery.DiscoverySession
import io.github.ole.agentsdk.api.schema.EnumValue
import io.github.ole.agentsdk.api.discovery.FunctionDescriptor
import io.github.ole.agentsdk.api.discovery.FunctionIdentity
import io.github.ole.agentsdk.api.discovery.FunctionScope
import io.github.ole.agentsdk.api.invocation.InvocationCode
import io.github.ole.agentsdk.api.invocation.InvocationOutcome
import io.github.ole.agentsdk.api.schema.JsonPointer
import io.github.ole.agentsdk.api.schema.MetadataNode
import io.github.ole.agentsdk.api.discovery.PackageSnapshot
import io.github.ole.agentsdk.api.schema.ParameterNode
import io.github.ole.agentsdk.api.value.PortableValue
import io.github.ole.agentsdk.api.preparation.PreparationOutcome
import io.github.ole.agentsdk.api.preparation.PreparationOutcomeCode
import io.github.ole.agentsdk.api.preparation.PreparedInvocation
import io.github.ole.agentsdk.api.schema.ProviderText
import io.github.ole.agentsdk.api.discovery.RejectedFunction
import io.github.ole.agentsdk.api.discovery.RejectionCategory
import io.github.ole.agentsdk.api.schema.ResponseNode
import io.github.ole.agentsdk.api.invocation.ResultEnvelope
import io.github.ole.agentsdk.api.invocation.ResultValue
import io.github.ole.agentsdk.api.schema.ScalarKind
import io.github.ole.agentsdk.api.selection.SelectionOutcome
import io.github.ole.agentsdk.api.selection.SelectionOutcomeCode
import io.github.ole.agentsdk.api.value.StructuralType
import io.github.ole.agentsdk.api.schema.TruncationKind
import io.github.ole.agentsdk.api.schema.ValueSchemaValidator
import io.github.ole.agentsdk.api.discovery.isValidPackageName
import io.github.ole.agentsdk.api.value.utf8ByteCount
import java.util.IdentityHashMap
import java.util.PriorityQueue
import java.security.MessageDigest
import java.util.concurrent.atomic.AtomicBoolean
import kotlin.coroutines.resume
import kotlin.coroutines.resumeWithException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.serialization.json.Json
import io.github.ole.agentsdk.android.internal.diagnostics.DiagnosticController
import io.github.ole.agentsdk.android.internal.diagnostics.DiagnosticStore
import io.github.ole.agentsdk.android.internal.diagnostics.TerminalDiagnostic
import io.github.ole.agentsdk.android.internal.authority.AndroidDiscoveryAuthority
import io.github.ole.agentsdk.android.internal.authority.AndroidDiscoverySupport
import io.github.ole.agentsdk.android.internal.authority.ExactRecheck
import io.github.ole.agentsdk.android.internal.authority.AndroidTestDiscovery
import io.github.ole.agentsdk.android.internal.authority.IssuedSelection
import io.github.ole.agentsdk.android.internal.invocation.AndroidInvocationCoordinator
import io.github.ole.agentsdk.android.internal.invocation.AndroidInvocationPlatformBridge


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
internal object ProductionAndroidInvocationDependencies : AndroidInvocationDependencies {
    override suspend fun recheckExact(context: Context, selection: IssuedSelection): ExactRecheck =
        AndroidDiscoverySupport.recheckExact(context, selection)

    override suspend fun dispatch(context: Context, selection: IssuedSelection, rawMetadata: AppFunctionMetadata, descriptor: FunctionDescriptor, arguments: PortableValue.Object, terminalObserver: AndroidInvocationBridge.TerminalObserver?, capturePlan: AndroidInvocationBridge.CapturePlan): InvocationOutcome =
        AndroidInvocationBridge.invoke(context, selection, rawMetadata, descriptor, arguments, terminalObserver, capturePlan)
}

/** Test-only discovery witness used by the internal factory overload; raw metadata remains internal. */
/**
 * Android transport discovery support. The supported factory retains the raw metadata witnesses
 * that this object transfers after a successful discovery.
 */

/** The sole production direct platform execution route. */
internal object AndroidInvocationBridge {
    private const val TERMINAL_TIMEOUT_MILLIS = 30_000L
    private const val TAG = "AgentSdkInvocation"

    /** Validation-only codec path used by composition before a prepared call is created. */
    fun preflight(metadata: AppFunctionMetadata, arguments: PortableValue.Object): ConversionDiagnostic? =
        AndroidArgumentEncoder.preflight(metadata, arguments)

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
            executor = AndroidInvocationPlatformBridge(manager),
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
                code = io.github.ole.agentsdk.api.invocation.InvocationCode.ARGUMENT_REJECTED,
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
                    { dispatchStarted.set(true) },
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
            onDispatchStarted: () -> Unit,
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
        val document = when (value) {
            is android.app.appsearch.GenericDocument -> value
            is Array<*> -> value.singleOrNull() as? android.app.appsearch.GenericDocument
            else -> null
        } ?: result.resultDocument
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

/** The only production code path that directly calls Android's executeAppFunction API. */
internal class AndroidInvocationPlatformBridge(
    private val manager: android.app.appfunctions.AppFunctionManager,
) : AndroidInvocationBridge.Executor {
    override fun execute(
        request: android.app.appfunctions.ExecuteAppFunctionRequest,
        cancellationSignal: CancellationSignal,
        receiver: OutcomeReceiver<ExecuteAppFunctionResponse, android.app.appfunctions.AppFunctionException>,
        onDispatchStarted: () -> Unit,
    ) {
        onDispatchStarted()
        manager.executeAppFunction(request, Runnable::run, cancellationSignal, receiver)
    }
}
