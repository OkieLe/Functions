package io.github.ole.agentsdk.android.internal.invocation

import android.app.appfunctions.AppFunctionManager
import android.app.appfunctions.ExecuteAppFunctionResponse
import android.os.CancellationSignal
import android.os.OutcomeReceiver
import io.github.ole.agentsdk.android.internal.AndroidInvocationBridge

/**
 * Android-only terminal transport used solely by [AndroidInvocationBridge].  Keeping the direct
 * platform call here prevents discovery and coordinator code from acquiring a dispatch route.
 */
internal class AndroidInvocationPlatformBridge(
    private val manager: AppFunctionManager,
) : AndroidInvocationBridge.Executor {
    override fun execute(
        request: android.app.appfunctions.ExecuteAppFunctionRequest,
        cancellationSignal: CancellationSignal,
        receiver: OutcomeReceiver<ExecuteAppFunctionResponse, android.app.appfunctions.AppFunctionException>,
    ) {
        manager.executeAppFunction(request, Runnable::run, cancellationSignal, receiver)
    }
}
