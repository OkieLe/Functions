package io.github.ole.agentsdk.android.internal

import android.app.appfunctions.AppFunctionManager
import android.app.appfunctions.ExecuteAppFunctionResponse
import android.content.Context
import android.os.CancellationSignal
import android.os.OutcomeReceiver
import androidx.appfunctions.ExecuteAppFunctionRequest
import androidx.appfunctions.metadata.AppFunctionMetadata
import io.github.ole.agentsdk.api.FunctionDescriptor
import io.github.ole.agentsdk.api.InvocationOutcome
import io.github.ole.agentsdk.api.MetadataNode
import io.github.ole.agentsdk.api.PortableValue
import io.github.ole.agentsdk.api.ResultEnvelope
import io.github.ole.agentsdk.api.SelectedFunction
import java.util.concurrent.atomic.AtomicBoolean
import kotlin.coroutines.resume
import kotlinx.coroutines.suspendCancellableCoroutine

/** The sole production direct platform execution route. */
internal object AndroidInvocationBridge {
    suspend fun invoke(
        context: Context,
        selection: SelectedFunction,
        rawMetadata: AppFunctionMetadata,
        descriptor: FunctionDescriptor,
        arguments: PortableValue.Object,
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
        val manager = context.getSystemService(AppFunctionManager::class.java)
            ?: return InvocationOutcome.SystemFailure(message = "Invocation is unavailable")

        return suspendCancellableCoroutine { continuation ->
            val completed = AtomicBoolean(false)
            // This signal intentionally has no host-wait cancellation listener.
            val signal = CancellationSignal()
            fun finish(outcome: () -> InvocationOutcome) {
                if (!completed.compareAndSet(false, true)) return
                val terminal = try {
                    outcome()
                } catch (_: Throwable) {
                    InvocationOutcome.UncertainAfterDispatch()
                }
                if (continuation.isActive) continuation.resume(terminal)
                // A cancelled host no longer receives delivery; signal ownership stays with SDK.
            }
            try {
                manager.executeAppFunction(
                    request,
                    Runnable::run,
                    signal,
                    object : OutcomeReceiver<ExecuteAppFunctionResponse, android.app.appfunctions.AppFunctionException> {
                        override fun onResult(result: ExecuteAppFunctionResponse) = finish {
                            decodeSuccess(result, descriptor)
                        }

                        override fun onError(error: android.app.appfunctions.AppFunctionException) = finish {
                            InvocationOutcome.ProviderFailure()
                        }
                    },
                )
            } catch (_: Throwable) {
                finish { InvocationOutcome.SystemFailure() }
            }
        }
    }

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
