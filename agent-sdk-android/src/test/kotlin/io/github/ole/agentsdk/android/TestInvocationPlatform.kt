package io.github.ole.agentsdk.android

import android.os.CancellationSignal
import android.os.OutcomeReceiver
import android.app.appfunctions.ExecuteAppFunctionResponse
import androidx.appfunctions.metadata.AppFunctionMetadata
import androidx.appfunctions.metadata.AppFunctionResponseMetadata
import androidx.appfunctions.metadata.AppFunctionUnitTypeMetadata
import io.github.ole.agentsdk.api.FunctionDescriptor
import io.github.ole.agentsdk.api.PortableValue
import io.github.ole.agentsdk.android.internal.AndroidInvocationBridge

/** Test-source-only callback platform; production construction remains context-backed. */
internal class TestInvocationPlatform : AndroidInvocationDependencies {
    var fresh: ExactRecheck = ExactRecheck.Confirmed
    var rechecks = 0
    var calls = 0
    var packageName: String? = null
    var functionId: String? = null
    var signal: CancellationSignal? = null
    var callback: OutcomeReceiver<ExecuteAppFunctionResponse, android.app.appfunctions.AppFunctionException>? = null
    var throwBeforeReturn = false
    var forceDecodeFailure = false
    val terminalObservations = mutableListOf<AndroidInvocationBridge.TerminalObservation>()
    val scheduler = TestTerminalScheduler()
    val clock = TestElapsedClock()

    override suspend fun recheckExact(context: android.content.Context, selection: IssuedSelection): ExactRecheck {
        rechecks++
        return fresh
    }

    override suspend fun dispatch(
        context: android.content.Context,
        selection: IssuedSelection,
        rawMetadata: AppFunctionMetadata,
        descriptor: FunctionDescriptor,
        arguments: PortableValue.Object,
        terminalObserver: AndroidInvocationBridge.TerminalObserver?,
        capturePlan: AndroidInvocationBridge.CapturePlan,
    ) = AndroidInvocationBridge.invoke(
        selection = selection,
        rawMetadata = rawMetadata,
        descriptor = descriptor,
        arguments = arguments,
        executor = executor(),
        scheduler = scheduler,
        clock = clock,
        resultDecoder = { response, descriptor ->
            if (forceDecodeFailure) throw IllegalStateException("test decode failure")
            AndroidInvocationBridge.decodeSuccess(response, descriptor)
        },
        terminalObserver = AndroidInvocationBridge.TerminalObserver { observation ->
            terminalObservations += observation
            terminalObserver?.observe(observation)
        },
        capturePlan = capturePlan,
    )

    fun executor() = object : AndroidInvocationBridge.Executor {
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
    }

    fun succeed(response: ExecuteAppFunctionResponse) {
        checkNotNull(callback).onResult(response)
    }

    fun fail(errorCode: Int) {
        checkNotNull(callback).onError(android.app.appfunctions.AppFunctionException(errorCode, "test provider failure"))
    }

    fun advanceBy(millis: Long) {
        clock.advanceBy(millis)
        scheduler.advanceBy(millis)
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
    private data class Entry(val dueAtMillis: Long, val runnable: Runnable)
    private val entries = mutableListOf<Entry>()
    var nowMillis: Long = 0
        private set
    val scheduled: Runnable? get() = entries.singleOrNull()?.runnable
    val scheduledCount: Int get() = entries.size

    override fun schedule(delayMillis: Long, runnable: Runnable) {
        entries += Entry(nowMillis + delayMillis, runnable)
    }

    override fun cancel(runnable: Runnable) { entries.removeAll { it.runnable === runnable } }

    fun advanceBy(millis: Long) {
        require(millis >= 0)
        nowMillis += millis
        while (true) {
            val next = entries.filter { it.dueAtMillis <= nowMillis }.minByOrNull { it.dueAtMillis } ?: return
            entries.remove(next)
            next.runnable.run()
        }
    }
}

internal class TestElapsedClock : AndroidInvocationBridge.ElapsedClock {
    private var nowMillis: Long = 0
    override fun elapsedRealtime(): Long = nowMillis
    fun advanceBy(millis: Long) { nowMillis += millis }
}
