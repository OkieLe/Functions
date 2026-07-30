package io.github.ole.agentsdk.android

import android.os.CancellationSignal
import android.os.OutcomeReceiver
import android.app.appfunctions.ExecuteAppFunctionResponse
import androidx.appfunctions.metadata.AppFunctionMetadata
import androidx.appfunctions.metadata.AppFunctionResponseMetadata
import androidx.appfunctions.metadata.AppFunctionUnitTypeMetadata
import io.github.ole.agentsdk.api.FunctionDescriptor
import io.github.ole.agentsdk.api.PortableValue
import io.github.ole.agentsdk.api.SelectedFunction
import io.github.ole.agentsdk.android.internal.AndroidInvocationBridge

/** Test-source-only callback platform; production construction remains context-backed. */
internal class TestInvocationPlatform : AndroidInvocationDependencies {
    var fresh: ExactRecheck = ExactRecheck.Confirmed(metadata())
    var calls = 0
    var packageName: String? = null
    var functionId: String? = null
    var signal: CancellationSignal? = null
    var callback: OutcomeReceiver<ExecuteAppFunctionResponse, android.app.appfunctions.AppFunctionException>? = null
    var throwBeforeReturn = false
    val scheduler = TestTerminalScheduler()

    override suspend fun recheckExact(context: android.content.Context, selection: SelectedFunction): ExactRecheck = fresh

    override suspend fun dispatch(
        context: android.content.Context,
        selection: SelectedFunction,
        rawMetadata: AppFunctionMetadata,
        descriptor: FunctionDescriptor,
        arguments: PortableValue.Object,
    ) = AndroidInvocationBridge.invoke(
        selection = selection,
        rawMetadata = rawMetadata,
        descriptor = descriptor,
        arguments = arguments,
        executor = object : AndroidInvocationBridge.Executor {
            override fun execute(
                request: android.app.appfunctions.ExecuteAppFunctionRequest,
                cancellationSignal: CancellationSignal,
                receiver: OutcomeReceiver<ExecuteAppFunctionResponse, android.app.appfunctions.AppFunctionException>,
            ) {
                calls++
                packageName = request.targetPackageName
                functionId = request.functionIdentifier
                signal = cancellationSignal
                callback = receiver
                if (throwBeforeReturn) throw IllegalStateException("test pre-return failure")
            }
        },
        scheduler = scheduler,
    )

    fun succeed(response: ExecuteAppFunctionResponse) {
        checkNotNull(callback).onResult(response)
    }

    companion object {
        fun metadata(enabled: Boolean = true) = AppFunctionMetadata(
            id = "create",
            packageName = "com.example.target",
            isEnabled = enabled,
            schema = null,
            parameters = emptyList(),
            response = AppFunctionResponseMetadata(AppFunctionUnitTypeMetadata()),
        )
    }
}

internal class TestTerminalScheduler : AndroidInvocationBridge.TerminalScheduler {
    var scheduled: Runnable? = null
    override fun schedule(delayMillis: Long, runnable: Runnable) { scheduled = runnable }
    override fun cancel(runnable: Runnable) { if (scheduled === runnable) scheduled = null }
}
