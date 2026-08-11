package io.github.ole.functions.android.internal.invocation

import android.app.appfunctions.AppFunctionException
import android.app.appfunctions.AppFunctionManager
import android.app.appfunctions.ExecuteAppFunctionResponse
import android.os.CancellationSignal
import android.os.OutcomeReceiver

/** The sole production adapter that crosses into Android's App Function transport. */
internal class AndroidInvocationPlatformBridge(
    private val manager: AppFunctionManager,
) : AndroidInvocationBridge.Executor {
    override fun execute(
        request: android.app.appfunctions.ExecuteAppFunctionRequest,
        cancellationSignal: CancellationSignal,
        receiver: OutcomeReceiver<ExecuteAppFunctionResponse, AppFunctionException>,
        onDispatchStarted: () -> Unit,
    ) {
        onDispatchStarted()
        manager.executeAppFunction(request, Runnable::run, cancellationSignal, receiver)
    }
}
