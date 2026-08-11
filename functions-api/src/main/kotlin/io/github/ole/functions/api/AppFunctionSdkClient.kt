package io.github.ole.functions.api

import io.github.ole.functions.api.diagnostics.DEFAULT_DIAGNOSTIC_HISTORY_LIMIT
import io.github.ole.functions.api.diagnostics.DiagnosticHistoryQuery
import io.github.ole.functions.api.diagnostics.DiagnosticHistoryResult
import io.github.ole.functions.api.diagnostics.DiagnosticHistoryViewport
import io.github.ole.functions.api.diagnostics.DiagnosticsConfiguration
import io.github.ole.functions.api.discovery.DiscoveryOutcome

/**
 * The Android-free host facade. Discovery issues an in-memory capability; diagnostic settings and
 * history deliberately remain on this same configured client.
 */
interface AppFunctionSdkClient {
    suspend fun discover(packageName: String): DiscoveryOutcome

    fun updateDiagnosticsConfiguration(configuration: DiagnosticsConfiguration)

    suspend fun diagnosticHistory(query: DiagnosticHistoryQuery): DiagnosticHistoryResult

    /** Performs bounded best-effort diagnostic shutdown; it never changes an invocation outcome. */
    suspend fun close()

    suspend fun diagnosticHistory(
        limit: Int = DEFAULT_DIAGNOSTIC_HISTORY_LIMIT,
    ): DiagnosticHistoryViewport = when (val result = diagnosticHistory(DiagnosticHistoryQuery(limit = limit))) {
        is DiagnosticHistoryResult.Page -> DiagnosticHistoryViewport(result.records, result.query.limit)
        DiagnosticHistoryResult.InvalidCursor -> DiagnosticHistoryViewport.empty(limit)
        DiagnosticHistoryResult.Unavailable -> DiagnosticHistoryViewport.empty(limit)
    }
}
