package io.github.ole.agentsdk.android.internal

import android.app.appfunctions.AppFunctionManager
import android.app.appfunctions.ExecuteAppFunctionResponse
import android.content.Context
import android.os.CancellationSignal
import android.os.Handler
import android.os.Looper
import android.os.OutcomeReceiver
import android.util.Log
import androidx.appfunctions.ExecuteAppFunctionRequest
import androidx.appfunctions.metadata.AppFunctionMetadata
import io.github.ole.agentsdk.api.FunctionDescriptor
import io.github.ole.agentsdk.api.FunctionScope
import io.github.ole.agentsdk.api.InvocationCode
import io.github.ole.agentsdk.api.InvocationOutcome
import io.github.ole.agentsdk.api.CaptureProvenance
import io.github.ole.agentsdk.api.DiagnosticOutcomeCategory
import io.github.ole.agentsdk.api.MetadataNode
import io.github.ole.agentsdk.api.PortableValue
import io.github.ole.agentsdk.android.IssuedSelection
import io.github.ole.agentsdk.api.utf8ByteCount
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import java.util.concurrent.atomic.AtomicBoolean
import kotlin.coroutines.resume

/** The sole production direct platform execution route. */
internal object AndroidInvocationBridge {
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
        val manager = context.getSystemService(AppFunctionManager::class.java)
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
    private class ContextExecutor(private val manager: AppFunctionManager) : Executor {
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
