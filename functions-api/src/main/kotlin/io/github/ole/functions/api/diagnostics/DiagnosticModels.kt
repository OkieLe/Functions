package io.github.ole.functions.api.diagnostics

import io.github.ole.functions.api.invocation.InvocationOutcome
import kotlinx.serialization.Serializable

const val DEFAULT_DIAGNOSTIC_HISTORY_LIMIT = 20
const val MAX_DIAGNOSTIC_HISTORY_LIMIT = 100
const val MAX_DIAGNOSTIC_NAMESPACE_LENGTH = 160

fun normalizeDiagnosticHistoryLimit(limit: Int): Int = limit.coerceIn(1, MAX_DIAGNOSTIC_HISTORY_LIMIT)
    .let { if (limit <= 0) DEFAULT_DIAGNOSTIC_HISTORY_LIMIT else it }

/**
 * Client-owned opt-in for durable diagnostic history. A null namespace disables diagnostics.
 * Namespaces are opaque stable host identifiers; the Android implementation stores only a digest.
 */
@Serializable
data class DiagnosticsConfiguration(val namespace: String? = null) {
    init {
        require(namespace == null || namespace.isNotBlank()) { "namespace must not be blank" }
        require(namespace == null || namespace.length <= MAX_DIAGNOSTIC_NAMESPACE_LENGTH) {
            "namespace must be at most $MAX_DIAGNOSTIC_NAMESPACE_LENGTH characters"
        }
    }

    val enabled: Boolean get() = namespace != null
}

/** Retained only for Android-internal terminal-observer compatibility; never persisted or returned. */
@Serializable
enum class CaptureProvenance { Disabled, Captured, SafelySkipped }

@Serializable
enum class DiagnosticOutcomeCategory {
    Success, LocalRejection, AvailabilityOrPolicy, ProviderFailure, SystemFailure,
    UncertainAfterDispatch, CancelledBeforeDispatch, CancelledAfterDispatch,
}

fun diagnosticOutcomeCategory(outcome: InvocationOutcome): DiagnosticOutcomeCategory = when (outcome) {
    is InvocationOutcome.Success -> DiagnosticOutcomeCategory.Success
    is InvocationOutcome.LocalRejection -> DiagnosticOutcomeCategory.LocalRejection
    is InvocationOutcome.AvailabilityOrPolicy -> DiagnosticOutcomeCategory.AvailabilityOrPolicy
    is InvocationOutcome.ProviderFailure -> DiagnosticOutcomeCategory.ProviderFailure
    is InvocationOutcome.SystemFailure -> DiagnosticOutcomeCategory.SystemFailure
    is InvocationOutcome.UncertainAfterDispatch -> DiagnosticOutcomeCategory.UncertainAfterDispatch
    is InvocationOutcome.CancelledBeforeDispatch -> DiagnosticOutcomeCategory.CancelledBeforeDispatch
    is InvocationOutcome.CancelledAfterDispatch -> DiagnosticOutcomeCategory.CancelledAfterDispatch
}

/** Fixed-redacted terminal summary. It intentionally contains no payload or transport details. */
@Serializable
data class DiagnosticRecord(
    val correlationId: String,
    val packageName: String,
    val functionId: String,
    val outcomeCategory: DiagnosticOutcomeCategory,
    val terminalCompletedAtEpochMillis: Long,
    val diagnosticCode: String,
    val diagnosticMessage: String,
)

@Serializable
data class DiagnosticHistoryQuery(
    val packageName: String? = null,
    val functionId: String? = null,
    val outcomeCategory: DiagnosticOutcomeCategory? = null,
    val correlationId: String? = null,
    val startCompletedAtEpochMillis: Long? = null,
    val endCompletedAtEpochMillis: Long? = null,
    val limit: Int = DEFAULT_DIAGNOSTIC_HISTORY_LIMIT,
    val cursor: String? = null,
) {
    init {
        require(startCompletedAtEpochMillis == null || endCompletedAtEpochMillis == null ||
            startCompletedAtEpochMillis <= endCompletedAtEpochMillis)
    }
    fun normalized(): DiagnosticHistoryQuery = copy(limit = normalizeDiagnosticHistoryLimit(limit))
}

@Serializable
sealed interface DiagnosticHistoryResult {
    @Serializable data class Page(
        val records: List<DiagnosticRecord>, val query: DiagnosticHistoryQuery, val nextCursor: String? = null,
    ) : DiagnosticHistoryResult {
        init { require(records.size <= query.limit) }
    }
    @Serializable data object InvalidCursor : DiagnosticHistoryResult
    /** Disabled or failed diagnostics never become an invocation failure. */
    @Serializable data object Unavailable : DiagnosticHistoryResult
}

@Serializable
data class DiagnosticHistoryViewport(val records: List<DiagnosticRecord>, val limit: Int) {
    init { require(limit in 1..MAX_DIAGNOSTIC_HISTORY_LIMIT); require(records.size <= limit) }
    companion object { fun empty(requestedLimit: Int = DEFAULT_DIAGNOSTIC_HISTORY_LIMIT) =
        DiagnosticHistoryViewport(emptyList(), normalizeDiagnosticHistoryLimit(requestedLimit)) }
}
