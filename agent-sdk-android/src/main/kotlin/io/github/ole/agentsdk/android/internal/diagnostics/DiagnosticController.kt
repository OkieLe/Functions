package io.github.ole.agentsdk.android.internal.diagnostics

import android.content.Context
import android.util.Log
import io.github.ole.agentsdk.api.DiagnosticHistoryQuery
import io.github.ole.agentsdk.api.DiagnosticHistoryResult
import io.github.ole.agentsdk.api.DiagnosticOutcomeCategory
import io.github.ole.agentsdk.api.DiagnosticsConfiguration
import io.github.ole.agentsdk.api.InvocationCode
import java.security.MessageDigest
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

internal class DiagnosticController(
    private val context: Context,
    initialConfiguration: DiagnosticsConfiguration,
    private val storeFactory: (Context) -> DiagnosticStore = { storeContext -> DiagnosticStore.open(storeContext) },
    private val terminalDrainedForTest: (() -> Unit)? = null,
) {
    private val lock = Any()
    private var configuration = initialConfiguration
    private val queue = Channel<QueueItem>(capacity = 64)
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private var store: DiagnosticStore? = null
    @Volatile private var unavailable = false
    internal var storeOpenCountForTest = 0; private set

    private val writer = scope.launch { drain(queue) }

    fun routeSnapshot(): String? = synchronized(lock) { configuration.namespace?.let(::digest) }
    fun reconfigure(next: DiagnosticsConfiguration) {
        synchronized(lock) {
            configuration = next
            // Diagnostics failures are client-local and observational. A host's explicit
            // reconfiguration is the only recovery boundary, never an invocation retry.
            unavailable = false
        }
    }

    /** Non-suspending fail-open admission invoked only after the terminal winner is selected. */
    fun observeTerminal(route: String?, terminal: TerminalDiagnostic) {
        if (route == null || unavailable) return
        queue.trySend(QueueItem.Terminal(route, terminal))
    }

    suspend fun history(query: DiagnosticHistoryQuery): DiagnosticHistoryResult {
        val route = routeSnapshot() ?: return DiagnosticHistoryResult.Unavailable
        if (unavailable) return DiagnosticHistoryResult.Unavailable
        return try { withContext(Dispatchers.IO) { getStore().history(route, query) } }
        catch (error: Throwable) {
            // Keep the supported history contract fail-open while retaining the underlying
            // release-runtime failure in Android diagnostics for isolated artifact tests.
            Log.w(LOG_TAG, "Diagnostic history is unavailable", error)
            unavailable = true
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
        queue.send(QueueItem.Barrier(barrier))
        barrier.await()
    }

    private suspend fun drain(records: ReceiveChannel<QueueItem>) {
        for (item in records) when (item) {
            is QueueItem.Barrier -> item.ack.complete(Unit)
            is QueueItem.Terminal -> {
                try { getStore().append(item.route, item.terminal) }
                catch (error: Throwable) {
                    Log.w(LOG_TAG, "Diagnostic history append is unavailable", error)
                    unavailable = true
                }
                finally { terminalDrainedForTest?.invoke() }
            }
        }
    }

    private fun getStore(): DiagnosticStore = store ?: storeFactory(context).also { store = it; storeOpenCountForTest++ }
    private fun digest(namespace: String): String = MessageDigest.getInstance("SHA-256")
        .digest(namespace.toByteArray(Charsets.UTF_8)).joinToString("") { "%02x".format(it) }

    private companion object {
        const val CLOSE_TIMEOUT_MILLIS = 250L
        const val LOG_TAG = "AgentSdkDiagnostics"
    }

    private sealed interface QueueItem {
        data class Terminal(val route: String, val terminal: TerminalDiagnostic) : QueueItem
        data class Barrier(val ack: CompletableDeferred<Unit>) : QueueItem
    }
}
