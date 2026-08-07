package io.github.ole.agentsdk.android

import android.app.appfunctions.ExecuteAppFunctionResponse
import android.content.Context
import android.os.CancellationSignal
import android.os.OutcomeReceiver
import androidx.appfunctions.metadata.AppFunctionMetadata
import androidx.appfunctions.metadata.AppFunctionResponseMetadata
import androidx.appfunctions.metadata.AppFunctionUnitTypeMetadata
import io.github.ole.agentsdk.api.AppFunctionSdkClient
import io.github.ole.agentsdk.api.schema.CallableContract
import io.github.ole.agentsdk.api.schema.CallableMetadata
import io.github.ole.agentsdk.api.discovery.DiscoveryResult
import io.github.ole.agentsdk.api.discovery.FunctionDescriptor
import io.github.ole.agentsdk.api.discovery.FunctionScope
import io.github.ole.agentsdk.api.invocation.InvocationCode
import io.github.ole.agentsdk.api.invocation.InvocationOutcome
import io.github.ole.agentsdk.api.discovery.PackageSnapshot
import io.github.ole.agentsdk.api.value.PortableValue
import io.github.ole.agentsdk.api.diagnostics.DiagnosticsConfiguration
import io.github.ole.agentsdk.android.internal.diagnostics.DiagnosticStore
import java.lang.reflect.InvocationHandler
import java.lang.reflect.Method
import java.lang.reflect.Proxy
import kotlin.coroutines.Continuation
import kotlin.jvm.functions.Function2
import kotlinx.coroutines.CompletableDeferred

/**
 * Test-source-only driver for private Android invocation internals. It deliberately uses
 * reflection and dynamic proxies so no invocation control type becomes a Kotlin-visible SDK seam.
 */
internal class TestInvocationPlatform {
    enum class Fresh { CONFIRMED, STALE, TARGET_DISABLED, UNSUPPORTED, NOT_PERMITTED, PACKAGE_UNAVAILABLE }

    data class Observation(
        val recordId: String,
        val outcomeCode: InvocationCode,
        val scope: FunctionScope,
        val providerOrExceptionDetailAvailable: Boolean,
        val captureProvenance: Any?,
        val requestPayloadJson: String?,
        val resultPayloadJson: String?,
    )

    var fresh: Fresh = Fresh.CONFIRMED
    var rechecks = 0
    var selectionAttempts = 0
    var calls = 0
    var packageName: String? = null
    var functionId: String? = null
    var signal: CancellationSignal? = null
    var callback: OutcomeReceiver<ExecuteAppFunctionResponse, android.app.appfunctions.AppFunctionException>? = null
    var throwBeforeReturn = false
    var forceDecodeFailure = false
    val terminalObservations = mutableListOf<Observation>()
    val scheduler = TestTerminalScheduler()
    val clock = TestElapsedClock()
    private var diagnosticTerminalIdle = CompletableDeferred<Unit>()

    fun client(
        context: Context,
        descriptor: FunctionDescriptor = defaultDescriptor(),
        diagnosticsConfiguration: DiagnosticsConfiguration = DiagnosticsConfiguration(),
        failDiagnosticStoreOpen: Boolean = false,
        failDiagnosticStoreAppend: Boolean = false,
    ): AppFunctionSdkClient {
        val dependencyType = privateClass("internal.invocation.AndroidInvocationDependencies")
        val dependencies = Proxy.newProxyInstance(dependencyType.classLoader, arrayOf(dependencyType), InvocationHandler { _, method, args ->
            when (method.name) {
                "recheckExact" -> { rechecks++; exactRecheck() }
                "dispatch" -> dispatch(args!!)
                else -> error("Unexpected dependency method: ${method.name}")
            }
        })
        val discovery = object : Function2<String, Continuation<Any?>, Any?> {
            override fun invoke(packageName: String, continuation: Continuation<Any?>): Any? =
                testDiscovery(packageName, descriptor)
        }
        val factory = privateClass("internal.AndroidSdkClientComposition").getDeclaredMethod(
            "createStaged",
            Context::class.java,
            dependencyType,
            Function2::class.java,
            DiagnosticsConfiguration::class.java,
            Function1::class.java,
            Function0::class.java,
        ).apply { isAccessible = true }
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
        return factory.invoke(
            privateClass("internal.AndroidSdkClientComposition").getDeclaredField("INSTANCE").apply { isAccessible = true }.get(null),
            context,
            dependencies,
            discovery,
            diagnosticsConfiguration,
            storeFactory,
            { diagnosticTerminalIdle.complete(Unit) },
        ) as AppFunctionSdkClient
    }

    suspend fun awaitDiagnosticsIdle() = diagnosticTerminalIdle.await()

    fun succeed(response: ExecuteAppFunctionResponse) = checkNotNull(callback).onResult(response)
    fun fail(errorCode: Int) = checkNotNull(callback).onError(
        android.app.appfunctions.AppFunctionException(errorCode, "test provider failure"),
    )
    fun advanceBy(millis: Long) { clock.advanceBy(millis); scheduler.advanceBy(millis) }

    fun providerFailureForCode(code: Int): InvocationOutcome.ProviderFailure = invokeBridgeHelper("providerFailureForCode", code) as InvocationOutcome.ProviderFailure
    fun postDispatchException(): InvocationOutcome.UncertainAfterDispatch = invokeBridgeHelper("postDispatchException") as InvocationOutcome.UncertainAfterDispatch
    fun terminalTimeout(): InvocationOutcome.UncertainAfterDispatch = invokeBridgeHelper("terminalTimeout") as InvocationOutcome.UncertainAfterDispatch

    private fun dispatch(args: Array<Any?>): Any? {
        val bridge = privateClass("internal.invocation.AndroidInvocationBridge")
        val executorType = bridge.declaredClasses.single { it.simpleName == "Executor" }
        val schedulerType = bridge.declaredClasses.single { it.simpleName == "TerminalScheduler" }
        val clockType = bridge.declaredClasses.single { it.simpleName == "ElapsedClock" }
        val observerType = bridge.declaredClasses.single { it.simpleName == "TerminalObserver" }
        val capturePlanType = bridge.declaredClasses.single { it.simpleName == "CapturePlan" }
        val executor = Proxy.newProxyInstance(executorType.classLoader, arrayOf(executorType), InvocationHandler { _, method, values ->
            if (method.name == "execute") {
                @Suppress("UNCHECKED_CAST") (values!![3] as Function0<Unit>).invoke()
                val request = values!![0] as android.app.appfunctions.ExecuteAppFunctionRequest
                calls++; packageName = request.targetPackageName; functionId = request.functionIdentifier
                signal = values[1] as CancellationSignal
                @Suppress("UNCHECKED_CAST") callback = values[2] as OutcomeReceiver<ExecuteAppFunctionResponse, android.app.appfunctions.AppFunctionException>
                if (throwBeforeReturn) throw IllegalStateException("test pre-return failure")
            }
            null
        })
        val schedulerProxy = Proxy.newProxyInstance(schedulerType.classLoader, arrayOf(schedulerType), InvocationHandler { _, method, values ->
            when (method.name) {
                "schedule" -> scheduler.schedule(values!![0] as Long, values[1] as Runnable)
                "cancel" -> scheduler.cancel(values!![0] as Runnable)
            }; null
        })
        val clockProxy = Proxy.newProxyInstance(clockType.classLoader, arrayOf(clockType), InvocationHandler { _, _, _ -> clock.elapsedRealtime() })
        val diagnosticsObserver = args[5]
        val observer = Proxy.newProxyInstance(observerType.classLoader, arrayOf(observerType), InvocationHandler { _, _, values ->
            val value = values!![0]
            terminalObservations += Observation(
                recordId = value.read("recordId") as String,
                outcomeCode = value.read("outcomeCode") as InvocationCode,
                scope = value.read("scope") as FunctionScope,
                providerOrExceptionDetailAvailable = value.read("providerOrExceptionDetailAvailable") as Boolean,
                captureProvenance = value.read("captureProvenance"),
                requestPayloadJson = value.read("requestPayloadJson") as String?,
                resultPayloadJson = value.read("resultPayloadJson") as String?,
            )
            if (diagnosticsObserver != null) {
                observerType.declaredMethods.single { it.name == "observe" && it.parameterCount == 1 }
                    .apply { isAccessible = true }
                    .invoke(diagnosticsObserver, value)
            }
            null
        })
        val capturePlan = capturePlanType.getDeclaredConstructor(Boolean::class.javaPrimitiveType, Int::class.javaPrimitiveType, String::class.java, Boolean::class.javaPrimitiveType)
            .apply { isAccessible = true }.newInstance(false, 0, null, false)
        val decoder = object : Function2<ExecuteAppFunctionResponse, FunctionDescriptor, InvocationOutcome.Success> {
            override fun invoke(response: ExecuteAppFunctionResponse, descriptor: FunctionDescriptor): InvocationOutcome.Success {
                if (forceDecodeFailure) error("test decode failure")
                return (invokeBridgeHelper("decodeSuccess", response, descriptor) as InvocationOutcome.Success)
                    .copy(diagnosticCorrelationId = "test-diagnostic-correlation")
            }
        }
        val method = bridge.declaredMethods.single { it.name.startsWith("invoke") && !it.name.contains("default") && it.parameterCount == 11 }.apply { isAccessible = true }
        return method.invoke(bridge.getDeclaredField("INSTANCE").apply { isAccessible = true }.get(null), args[1], args[2], args[3], args[4], executor, schedulerProxy, clockProxy, decoder, observer, capturePlan, args[7])
    }

    private fun exactRecheck(): Any = when (fresh) {
        Fresh.CONFIRMED -> privateClass("internal.authority.ExactRecheck\$Confirmed").getDeclaredField("INSTANCE").apply { isAccessible = true }.get(null)
        Fresh.STALE -> privateClass("internal.authority.ExactRecheck\$Stale").getDeclaredField("INSTANCE").apply { isAccessible = true }.get(null)
        else -> privateClass("internal.authority.ExactRecheck\$Availability").declaredConstructors.single().apply { isAccessible = true }.newInstance(
            when (fresh) {
                Fresh.TARGET_DISABLED -> InvocationCode.TARGET_DISABLED
                Fresh.UNSUPPORTED -> InvocationCode.UNSUPPORTED_PLATFORM
                Fresh.NOT_PERMITTED -> InvocationCode.EXECUTION_NOT_PERMITTED
                Fresh.PACKAGE_UNAVAILABLE -> InvocationCode.PACKAGE_UNAVAILABLE
                else -> error("unreachable")
            },
        )
    }

    private fun testDiscovery(packageName: String, descriptor: FunctionDescriptor): Any {
        val snapshot = PackageSnapshot.create(packageName, listOf(descriptor), emptyList())
        return privateClass("internal.authority.AndroidTestDiscovery").declaredConstructors.single { it.parameterCount == 3 }.apply { isAccessible = true }
            .newInstance(
                DiscoveryResult.Success(snapshot),
                mapOf(descriptor to metadata()),
                { selectionAttempts++ },
            )
    }

    private fun invokeBridgeHelper(name: String, vararg args: Any): Any {
        val bridge = privateClass("internal.invocation.AndroidInvocationBridge")
        val method: Method = bridge.declaredMethods.single { it.name.startsWith(name) && it.parameterCount == args.size }.apply { isAccessible = true }
        return method.invoke(bridge.getDeclaredField("INSTANCE").apply { isAccessible = true }.get(null), *args)
    }

    private fun privateClass(simpleName: String): Class<*> = Class.forName("io.github.ole.agentsdk.android.$simpleName")
    private fun Any.read(name: String): Any? = javaClass.getDeclaredMethod("get${name.replaceFirstChar(Char::uppercase)}").apply { isAccessible = true }.invoke(this)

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

internal class TestElapsedClock { private var now = 0L; fun elapsedRealtime() = now; fun advanceBy(millis: Long) { now += millis } }
