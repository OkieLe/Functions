package io.github.ole.functions.android

import android.app.appfunctions.ExecuteAppFunctionResponse
import android.content.Context
import android.os.CancellationSignal
import android.os.OutcomeReceiver
import androidx.appfunctions.AppFunctionData
import androidx.appfunctions.metadata.AppFunctionMetadata
import androidx.appfunctions.metadata.AppFunctionResponseMetadata
import androidx.appfunctions.metadata.AppFunctionUnitTypeMetadata
import io.github.ole.functions.api.AppFunctionSdkClient
import io.github.ole.functions.api.contract.CallableContract
import io.github.ole.functions.api.contract.CallableMetadata
import io.github.ole.functions.android.internal.discovery.DiscoveryResult
import io.github.ole.functions.api.discovery.FunctionDescriptor
import io.github.ole.functions.api.discovery.FunctionScope
import io.github.ole.functions.api.invocation.InvocationCode
import io.github.ole.functions.api.invocation.InvocationOutcome
import io.github.ole.functions.api.discovery.PackageSnapshot
import io.github.ole.functions.api.diagnostics.DiagnosticsConfiguration
import io.github.ole.functions.android.internal.workflow.AndroidWorkflowEngine
import io.github.ole.functions.android.internal.workflow.StagedWorkflowClientAdapter
import io.github.ole.functions.android.internal.discovery.AndroidDiscoveryAttempt
import io.github.ole.functions.android.internal.discovery.AndroidDiscoveryPort
import io.github.ole.functions.android.internal.authorization.ExactRecheck
import io.github.ole.functions.android.internal.authorization.IssuedSelection
import io.github.ole.functions.android.internal.invocation.AndroidInvocationBridge
import io.github.ole.functions.android.internal.invocation.AndroidInvocationPort
import io.github.ole.functions.android.internal.diagnostics.DiagnosticStore
import android.app.appfunctions.AppFunctionException
import android.app.appfunctions.ExecuteAppFunctionRequest
import kotlinx.coroutines.CompletableDeferred

/**
 * Test-source-only driver for private Android invocation internals. It deliberately uses
 * reflection and dynamic proxies so no invocation control type becomes a Kotlin-visible SDK seam.
 */
internal class TestInvocationPlatform : AndroidDiscoveryPort, AndroidInvocationPort {
    enum class Fresh { CONFIRMED, STALE, TARGET_DISABLED, UNSUPPORTED, NOT_PERMITTED, PACKAGE_UNAVAILABLE }

    data class Observation(
        val recordId: String,
        val outcomeCode: InvocationCode,
        val scope: FunctionScope,
        val providerOrExceptionDetailAvailable: Boolean,
    )

    var fresh: Fresh = Fresh.CONFIRMED
    var rechecks = 0
    var selectionAttempts = 0
    var calls = 0
    var packageName: String? = null
    var functionId: String? = null
    var signal: CancellationSignal? = null
    var callback: OutcomeReceiver<ExecuteAppFunctionResponse, AppFunctionException>? = null
    var throwBeforeReturn = false
    var forceDecodeFailure = false
    val terminalObservations = mutableListOf<Observation>()
    val scheduler = TestTerminalScheduler()
    private var diagnosticTerminalIdle = CompletableDeferred<Unit>()
    private var discoveryDescriptor = defaultDescriptor()

    fun client(
        context: Context,
        descriptor: FunctionDescriptor = defaultDescriptor(),
        diagnosticsConfiguration: DiagnosticsConfiguration = DiagnosticsConfiguration(),
        failDiagnosticStoreOpen: Boolean = false,
        failDiagnosticStoreAppend: Boolean = false,
    ): AppFunctionSdkClient {
        discoveryDescriptor = descriptor
        diagnosticTerminalIdle = CompletableDeferred()
        val storeFactory: ((Context) -> DiagnosticStore)? = when {
            failDiagnosticStoreOpen -> ({ _: Context -> error("test diagnostic store open failure") })
            failDiagnosticStoreAppend -> {
                // A closed Room-backed store fails only when the private writer appends its
                // post-terminal observation. The factory itself still succeeds, keeping this
                // test-only failure mode distinct from an open failure.
                val closedStore = DiagnosticStore.open(context, "test-closed-diagnostic-${System.nanoTime()}.db")
                closedStore.close()
                ({ _: Context -> closedStore })
            }
            else -> null
        }
        return StagedWorkflowClientAdapter(
            AndroidWorkflowEngine(
            context,
            this,
            this,
            diagnosticsConfiguration,
            { storeContext: Context -> storeFactory?.invoke(storeContext) ?: DiagnosticStore.open(storeContext) },
            { diagnosticTerminalIdle.complete(Unit) },
            ),
        )
    }

    suspend fun awaitDiagnosticsIdle() = diagnosticTerminalIdle.await()

    fun succeed(response: ExecuteAppFunctionResponse) = checkNotNull(callback).onResult(response)
    fun fail(errorCode: Int) = checkNotNull(callback).onError(
        AppFunctionException(errorCode, "test provider failure"),
    )
    fun advanceBy(millis: Long) = scheduler.advanceBy(millis)

    fun providerFailureForCode(code: Int): InvocationOutcome.ProviderFailure = AndroidInvocationBridge.providerFailureForCode(code)
    fun postDispatchException(): InvocationOutcome.UncertainAfterDispatch = AndroidInvocationBridge.postDispatchException()
    fun terminalTimeout(): InvocationOutcome.UncertainAfterDispatch = AndroidInvocationBridge.terminalTimeout()

    override suspend fun discover(context: Context, packageName: String): AndroidDiscoveryAttempt =
        AndroidDiscoveryAttempt.Discovered(
            PackageSnapshot.create(packageName, listOf(discoveryDescriptor), emptyList()),
            mapOf(discoveryDescriptor to metadata()),
            { selectionAttempts++ },
        )

    override suspend fun recheckExact(context: Context, selection: IssuedSelection): ExactRecheck {
        rechecks++
        return exactRecheck()
    }

    override suspend fun dispatch(
        context: Context,
        selection: IssuedSelection,
        descriptor: FunctionDescriptor,
        encodedArguments: AppFunctionData,
        terminalObserver: AndroidInvocationBridge.TerminalObserver?,
    ): InvocationOutcome = AndroidInvocationBridge.invoke(
        selection = selection,
        descriptor = descriptor,
        encodedArguments = encodedArguments,
        executor = object : AndroidInvocationBridge.Executor {
            override fun execute(request: ExecuteAppFunctionRequest, cancellationSignal: CancellationSignal, receiver: OutcomeReceiver<ExecuteAppFunctionResponse, AppFunctionException>, onDispatchStarted: () -> Unit) {
                onDispatchStarted()
                calls++; packageName = request.targetPackageName; functionId = request.functionIdentifier
                signal = cancellationSignal; callback = receiver
                if (throwBeforeReturn) throw IllegalStateException("test pre-return failure")
            }
        },
        scheduler = object : AndroidInvocationBridge.TerminalScheduler {
            override fun schedule(delayMillis: Long, runnable: Runnable) = scheduler.schedule(delayMillis, runnable)
            override fun cancel(runnable: Runnable) = scheduler.cancel(runnable)
        },
        resultDecoder = { response, responseDescriptor ->
            if (forceDecodeFailure) error("test decode failure")
            AndroidInvocationBridge.decodeSuccess(response, responseDescriptor).copy(diagnosticCorrelationId = "test-diagnostic-correlation")
        },
        terminalObserver = AndroidInvocationBridge.TerminalObserver { value ->
            terminalObservations += Observation(
                recordId = value.recordId,
                outcomeCode = value.outcomeCode,
                scope = value.scope,
                providerOrExceptionDetailAvailable = value.providerOrExceptionDetailAvailable,
            )
            terminalObserver?.observe(value)
        },
    )

    private fun exactRecheck(): ExactRecheck = when (fresh) {
        Fresh.CONFIRMED -> ExactRecheck.Confirmed
        Fresh.STALE -> ExactRecheck.Stale
        else -> ExactRecheck.Availability(
            when (fresh) {
                Fresh.TARGET_DISABLED -> InvocationCode.TARGET_DISABLED
                Fresh.UNSUPPORTED -> InvocationCode.UNSUPPORTED_PLATFORM
                Fresh.NOT_PERMITTED -> InvocationCode.EXECUTION_NOT_PERMITTED
                Fresh.PACKAGE_UNAVAILABLE -> InvocationCode.PACKAGE_UNAVAILABLE
                else -> error("unreachable")
            },
        )
    }

    companion object {
        fun metadata(enabled: Boolean = true) = AppFunctionMetadata("create", "com.example.target", enabled, null, emptyList(), AppFunctionResponseMetadata(AppFunctionUnitTypeMetadata()))
        fun defaultDescriptor() = FunctionDescriptor.fromContract(CallableContract("com.example.target", "create", FunctionScope.GLOBAL, true, CallableMetadata()))
    }
}

internal class TestTerminalScheduler {
    private data class Entry(val dueAtMillis: Long, val runnable: Runnable)
    private val entries = mutableListOf<Entry>()
    var nowMillis: Long = 0; private set
    val scheduled: Runnable? get() = entries.singleOrNull()?.runnable
    val scheduledCount: Int get() = entries.size
    fun schedule(delayMillis: Long, runnable: Runnable) { entries += Entry(nowMillis + delayMillis, runnable) }
    fun cancel(runnable: Runnable) { entries.removeAll { it.runnable === runnable } }
    fun advanceBy(millis: Long) { nowMillis += millis; while (true) { val next = entries.filter { it.dueAtMillis <= nowMillis }.minByOrNull { it.dueAtMillis } ?: return; entries.remove(next); next.runnable.run() } }
}
