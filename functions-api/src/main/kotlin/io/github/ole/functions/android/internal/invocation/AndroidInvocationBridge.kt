package io.github.ole.functions.android.internal.invocation

import android.app.appfunctions.AppFunctionManager as PlatformAppFunctionManager
import android.app.appfunctions.ExecuteAppFunctionResponse
import android.app.appsearch.GenericDocument
import android.content.Context
import android.os.CancellationSignal
import android.os.Handler
import android.os.Looper
import android.os.OutcomeReceiver
import androidx.appfunctions.AppFunctionData
import androidx.appfunctions.ExecuteAppFunctionRequest
import io.github.ole.functions.api.validation.ConversionDiagnostic
import io.github.ole.functions.api.diagnostics.DiagnosticOutcomeCategory
import io.github.ole.functions.api.discovery.FunctionDescriptor
import io.github.ole.functions.api.discovery.FunctionScope
import io.github.ole.functions.api.invocation.InvocationCode
import io.github.ole.functions.api.invocation.InvocationOutcome
import io.github.ole.functions.api.contract.MetadataNode
import java.util.concurrent.atomic.AtomicBoolean
import kotlin.coroutines.resume
import kotlinx.coroutines.suspendCancellableCoroutine
import io.github.ole.functions.android.internal.authorization.IssuedSelection
import android.app.appfunctions.AppFunctionException
import java.util.UUID

/** The sole production direct platform execution route. */
internal object AndroidInvocationBridge {
    private const val TERMINAL_TIMEOUT_MILLIS = 30_000L
    private const val TAG = "AgentSdkInvocation"

    /** Terminal envelope carries only canonical successful payloads, never error or provider text. */
    internal data class TerminalObservation(
        val recordId: String,
        val packageName: String,
        val functionId: String,
        val scope: FunctionScope,
        val outcomeCategory: DiagnosticOutcomeCategory,
        val outcomeCode: InvocationCode,
        val terminalCompletedAtEpochMillis: Long,
        val providerOrExceptionDetailAvailable: Boolean,
    )

    internal fun interface TerminalObserver {
        fun observe(observation: TerminalObservation)
    }
    suspend fun invoke(
        context: Context,
        selection: IssuedSelection,
        descriptor: FunctionDescriptor,
        encodedArguments: AppFunctionData,
        terminalObserver: TerminalObserver? = null,
    ): InvocationOutcome {
        val manager = context.getSystemService(PlatformAppFunctionManager::class.java)
            ?: return InvocationOutcome.AvailabilityOrPolicy(InvocationCode.UNSUPPORTED_PLATFORM)
        return invoke(
            selection = selection,
            descriptor = descriptor,
            encodedArguments = encodedArguments,
            executor = AndroidInvocationPlatformBridge(manager),
            scheduler = HandlerTerminalScheduler,
            terminalObserver = terminalObserver,
        )
    }

    /** Internal test seam; production reaches it only through [ContextExecutor]. */
    internal suspend fun invoke(
        selection: IssuedSelection,
        descriptor: FunctionDescriptor,
        encodedArguments: AppFunctionData,
        executor: Executor,
        scheduler: TerminalScheduler,
        resultDecoder: (ExecuteAppFunctionResponse, FunctionDescriptor) -> InvocationOutcome.Success = ::decodeSuccess,
        terminalObserver: TerminalObserver? = null,
    ): InvocationOutcome {
        val request = ExecuteAppFunctionRequest(
            selection.packageName,
            selection.functionId,
            encodedArguments,
        ).toPlatformExecuteAppFunctionRequest()
        return suspendCancellableCoroutine { continuation ->
            val completed = AtomicBoolean(false)
            val dispatchStarted = AtomicBoolean(false)
            val signalCancelled = AtomicBoolean(false)
            val signal = CancellationSignal()
            val watchdogLock = Any()
            var watchdog: Runnable? = null
            fun finish(outcome: () -> InvocationOutcome) {
                if (!completed.compareAndSet(false, true)) return
                val terminal = try {
                    outcome()
                } catch (_: Throwable) {
                    postDispatchException()
                }
                try {
                    terminalObserver?.observe(
                        TerminalObservation(
                            recordId = terminal.diagnosticCorrelationIdOrNull() ?: UUID.randomUUID().toString(),
                            packageName = selection.packageName,
                            functionId = selection.functionId,
                            scope = selection.scope,
                            outcomeCategory = diagnosticCategory(terminal),
                            outcomeCode = terminal.code,
                            terminalCompletedAtEpochMillis = System.currentTimeMillis(),
                            providerOrExceptionDetailAvailable = terminal is InvocationOutcome.ProviderFailure ||
                                terminal is InvocationOutcome.SystemFailure,
                        ),
                    )
                } catch (_: Throwable) {
                    // Observation is fail-open and cannot alter a dispatched terminal outcome.
                }
                synchronized(watchdogLock) {
                    watchdog?.also { watchdog = null }?.let(scheduler::cancel)
                }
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
                    object : OutcomeReceiver<ExecuteAppFunctionResponse, AppFunctionException> {
                        override fun onResult(result: ExecuteAppFunctionResponse) = finish {
                            try {
                                resultDecoder(result, descriptor)
                            } catch (_: Throwable) {
                                responseDecodeFailure()
                            }
                        }

                        override fun onError(error: AppFunctionException) = finish {
                            providerFailureForCode(error.errorCode)
                        }
                    },
                    { dispatchStarted.set(true) },
                )
                // Install and schedule under the same lock used by terminal completion. This
                // prevents a callback from winning between the active check and registration,
                // which would otherwise leave an uncancelled no-op timer on the main queue.
                synchronized(watchdogLock) {
                    if (!completed.get()) {
                        watchdog = Runnable { finish(::terminalTimeout) }
                        scheduler.schedule(TERMINAL_TIMEOUT_MILLIS, checkNotNull(watchdog))
                    }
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
            receiver: OutcomeReceiver<ExecuteAppFunctionResponse, AppFunctionException>,
            onDispatchStarted: () -> Unit,
        )
    }

    internal interface TerminalScheduler {
        fun schedule(delayMillis: Long, runnable: Runnable)
        fun cancel(runnable: Runnable)
    }

    private object HandlerTerminalScheduler : TerminalScheduler {
        private val handler = Handler(Looper.getMainLooper())
        override fun schedule(delayMillis: Long, runnable: Runnable) { handler.postDelayed(runnable, delayMillis) }
        override fun cancel(runnable: Runnable) { handler.removeCallbacks(runnable) }
    }

    /** Closed platform-error catalog: it deliberately never accepts a provider message or extras. */
    internal fun providerFailureForCode(platformCode: Int): InvocationOutcome.ProviderFailure = when (platformCode) {
        AppFunctionException.ERROR_DENIED -> InvocationOutcome.ProviderFailure(
            InvocationCode.PROVIDER_PERMISSION_REQUIRED,
            "The provider requires permission to complete the invocation",
        )
        AppFunctionException.ERROR_DISABLED,
        AppFunctionException.ERROR_FUNCTION_NOT_FOUND -> InvocationOutcome.ProviderFailure(
            InvocationCode.PROVIDER_NOT_SUPPORTED,
            "The provider does not support the selected invocation",
        )
        AppFunctionException.ERROR_SYSTEM_ERROR,
        AppFunctionException.ERROR_APP_UNKNOWN_ERROR -> InvocationOutcome.ProviderFailure(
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

    /** Kept internal so tests prove Phase 13 loss preservation without exporting transport. */
    internal fun decodeSuccess(
        result: ExecuteAppFunctionResponse,
        descriptor: FunctionDescriptor,
    ): InvocationOutcome.Success {
        val response = descriptor.metadata.response?.node ?: MetadataNode.Unsupported("response", "not-advertised")
        val value = result.resultDocument.getProperty(ExecuteAppFunctionResponse.PROPERTY_RETURN_VALUE)
        val document = when (value) {
            is GenericDocument -> value
            is Array<*> -> value.singleOrNull() as? GenericDocument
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
