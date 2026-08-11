package io.github.ole.functions.android.internal.diagnostics

import android.content.Context
import android.util.Log
import io.github.ole.functions.api.diagnostics.DiagnosticHistoryQuery
import io.github.ole.functions.api.diagnostics.DiagnosticHistoryResult
import io.github.ole.functions.api.diagnostics.DiagnosticOutcomeCategory
import io.github.ole.functions.api.diagnostics.DiagnosticsConfiguration
import io.github.ole.functions.api.invocation.InvocationCode
import java.security.MessageDigest
import java.util.concurrent.atomic.AtomicLong
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.channels.ReceiveChannel
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull

internal data class TerminalDiagnostic(
    val correlationId: String, val packageName: String, val functionId: String,
    val outcomeCode: InvocationCode, val completedAtEpochMillis: Long,
    val outcomeCategory: DiagnosticOutcomeCategory = DiagnosticOutcomeCategory.Success,
)

internal class DiagnosticController(private val context: Context, initialConfiguration: DiagnosticsConfiguration, private val storeFactory: (Context) -> DiagnosticStore = { storeContext -> DiagnosticStore.open(storeContext) }, private val terminalDrainedForTest: (() -> Unit)? = null, private val testHooks: TestHooks? = null) {
    /** Test-source-only synchronization hooks; unavailable to artifact consumers. */
    internal data class TestHooks(val beforeAppend: suspend (RouteGeneration) -> Unit = {}, val appendFailure: (RouteGeneration) -> Throwable? = { null })

    /** Immutable ownership captured when a terminal enters the diagnostics queue. */
    internal data class RouteGeneration(val namespaceDigest: String, val generation: Long)

    private val lock = Any()
    private var configuration = initialConfiguration
    private var configurationGeneration = if (initialConfiguration.namespace == null) 0L else 1L
    private var currentRoute = initialConfiguration.namespace?.let { RouteGeneration(digest(it), configurationGeneration) }
    // Diagnostics are observational: the writer must never retain an unbounded number of
    // terminal envelopes while storage is slow or unavailable.
    private val queue = Channel<QueueItem>(capacity = DIAGNOSTIC_QUEUE_CAPACITY)
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private var store: DiagnosticStore? = null
    private var unavailableGeneration: Long? = null
    internal var storeOpenCountForTest = 0; private set
    internal val droppedTerminalCountForTest: Long get() = droppedTerminalCount.get()
    private val droppedTerminalCount = AtomicLong()

    private val writer = scope.launch { drain(queue) }

    fun routeSnapshot(): RouteGeneration? = synchronized(lock) { currentRoute }
    fun reconfigure(next: DiagnosticsConfiguration) {
        synchronized(lock) {
            configuration = next
            // Diagnostics failures are client-local and observational. A host's explicit
            // reconfiguration is the only recovery boundary, never an invocation retry.
            configurationGeneration += 1
            currentRoute = next.namespace?.let { RouteGeneration(digest(it), configurationGeneration) }
            unavailableGeneration = null
        }
    }

    /** Non-suspending fail-open admission invoked only after the terminal winner is selected. */
    fun observeTerminal(route: RouteGeneration?, terminal: TerminalDiagnostic) {
        val queued = synchronized(lock) {
            route?.takeIf { it == currentRoute && unavailableGeneration != it.generation }
                ?.let { QueueTerminal(it, terminal) }
        } ?: return
        if (queue.trySend(queued).isFailure) {
            val dropped = droppedTerminalCount.incrementAndGet()
            if (dropped == 1L) {
                Log.w(LOG_TAG, "Diagnostic queue is full; dropping terminal records")
            }
        }
    }

    suspend fun history(query: DiagnosticHistoryQuery): DiagnosticHistoryResult {
        val route = synchronized(lock) {
            currentRoute?.takeUnless { unavailableGeneration == it.generation }
        } ?: return DiagnosticHistoryResult.Unavailable
        return try { withContext(Dispatchers.IO) { getStore().history(route.namespaceDigest, query) } }
        catch (error: Throwable) {
            // Keep the supported history contract fail-open while retaining the underlying
            // release-runtime failure in Android diagnostics for isolated artifact tests.
            Log.w(LOG_TAG, "Diagnostic history is unavailable", error)
            markUnavailable(route)
            DiagnosticHistoryResult.Unavailable
        }
    }

    suspend fun close() {
        queue.close()
        withTimeoutOrNull(CLOSE_TIMEOUT_MILLIS) { writer.join() }
        scope.cancel()
        try { store?.close() } catch (_: Throwable) { }
    }

    internal suspend fun awaitIdleForTest() {
        // A sentinel lets deterministic callers wait for every earlier queued record without
        // making invocation observation itself suspend.
        val barrier = CompletableDeferred<Unit>()
        queue.send(QueueBarrier(barrier))
        barrier.await()
    }

    private suspend fun drain(records: ReceiveChannel<QueueItem>) {
        for (item in records) when (item) {
            is QueueBarrier -> item.ack.complete(Unit)
            is QueueTerminal -> {
                try {
                    testHooks?.beforeAppend?.invoke(item.route)
                    testHooks?.appendFailure?.invoke(item.route)?.let { throw it }
                    getStore().append(item.route.namespaceDigest, item.terminal)
                }
                catch (error: Throwable) {
                    Log.w(LOG_TAG, "Diagnostic history append is unavailable", error)
                    markUnavailable(item.route)
                }
                finally { terminalDrainedForTest?.invoke() }
            }
        }
    }

    private fun getStore(): DiagnosticStore = store ?: storeFactory(context).also { store = it; storeOpenCountForTest++ }
    private fun markUnavailable(route: RouteGeneration) = synchronized(lock) {
        if (currentRoute?.generation == route.generation) unavailableGeneration = route.generation
    }
    private fun digest(namespace: String): String = MessageDigest.getInstance("SHA-256")
        .digest(namespace.toByteArray(Charsets.UTF_8)).joinToString("") { "%02x".format(it) }

    private companion object {
        const val CLOSE_TIMEOUT_MILLIS = 250L
        const val DIAGNOSTIC_QUEUE_CAPACITY = 64
        const val LOG_TAG = "AgentSdkDiagnostics"
    }

    private sealed interface QueueItem
    private data class QueueTerminal(val route: RouteGeneration, val terminal: TerminalDiagnostic) : QueueItem
    private data class QueueBarrier(val ack: CompletableDeferred<Unit>) : QueueItem
}
