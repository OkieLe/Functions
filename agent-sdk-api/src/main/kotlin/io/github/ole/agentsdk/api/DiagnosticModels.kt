package io.github.ole.agentsdk.api

import kotlinx.serialization.Serializable

/** The default number of diagnostic records returned by a one-shot history query. */
const val DEFAULT_DIAGNOSTIC_HISTORY_LIMIT = 20

/** The largest diagnostic history viewport that a caller can request. */
const val MAX_DIAGNOSTIC_HISTORY_LIMIT = 100

/** The default shared UTF-8 byte limit for opt-in request and result JSON capture. */
const val DEFAULT_DIAGNOSTIC_CAPTURE_PAYLOAD_BYTE_LIMIT = 64 * 1024

/** The largest shared UTF-8 byte limit a host can configure for captured JSON. */
const val MAX_DIAGNOSTIC_CAPTURE_PAYLOAD_BYTE_LIMIT = 1024 * 1024

/**
 * Normalizes a one-shot history viewport request without preserving the caller's raw value.
 * Non-positive values use the default; values above the maximum use the maximum.
 */
fun normalizeDiagnosticHistoryLimit(limit: Int): Int = limit.coerceIn(
    minimumValue = 1,
    maximumValue = MAX_DIAGNOSTIC_HISTORY_LIMIT,
).let { normalized ->
    if (limit <= 0) DEFAULT_DIAGNOSTIC_HISTORY_LIMIT else normalized
}

/**
 * Normalizes the shared request/result capture limit. Non-positive values use the privacy-safe
 * default; values above the public ceiling use that ceiling.
 */
fun normalizeDiagnosticCapturePayloadByteLimit(limit: Int): Int = limit.coerceIn(
    minimumValue = 1,
    maximumValue = MAX_DIAGNOSTIC_CAPTURE_PAYLOAD_BYTE_LIMIT,
).let { normalized ->
    if (limit <= 0) DEFAULT_DIAGNOSTIC_CAPTURE_PAYLOAD_BYTE_LIMIT else normalized
}

/**
 * Immutable prospective capture policy. It never grants retention, deletion, health, or payload
 * search authority. Capture is disabled unless a host explicitly enables it.
 */
@Serializable
data class DiagnosticsConfiguration(
    val captureEnabled: Boolean = false,
    val sharedPayloadByteLimit: Int = DEFAULT_DIAGNOSTIC_CAPTURE_PAYLOAD_BYTE_LIMIT,
) {
    init {
        require(sharedPayloadByteLimit in 1..MAX_DIAGNOSTIC_CAPTURE_PAYLOAD_BYTE_LIMIT) {
            "sharedPayloadByteLimit must be in 1..$MAX_DIAGNOSTIC_CAPTURE_PAYLOAD_BYTE_LIMIT"
        }
    }

    companion object {
        /** Creates the policy after applying the documented default/maximum normalization rule. */
        fun normalized(
            captureEnabled: Boolean = false,
            sharedPayloadByteLimit: Int = DEFAULT_DIAGNOSTIC_CAPTURE_PAYLOAD_BYTE_LIMIT,
        ): DiagnosticsConfiguration = DiagnosticsConfiguration(
            captureEnabled = captureEnabled,
            sharedPayloadByteLimit = normalizeDiagnosticCapturePayloadByteLimit(sharedPayloadByteLimit),
        )
    }
}

/** Truthful provenance for the optional all-or-nothing captured JSON fields. */
@Serializable
enum class CaptureProvenance {
    Disabled,
    Captured,
    SafelySkipped,
}

/** Android-free coarse category for a terminal invocation outcome. */
@Serializable
enum class DiagnosticOutcomeCategory {
    Success,
    LocalRejection,
    AvailabilityOrPolicy,
    ProviderFailure,
    SystemFailure,
    UncertainAfterDispatch,
    CancelledBeforeDispatch,
    CancelledAfterDispatch,
}

/** Maps the closed invocation-outcome family without retaining the outcome's unsafe members. */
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

/** Returns the stable code already assigned by the closed outcome family. */
fun diagnosticInvocationCode(outcome: InvocationOutcome): InvocationCode = outcome.code

/**
 * Durable, Android-free diagnostic envelope. The record ID is an opaque SDK-generated random
 * string; callers must not infer target, request, or terminal contents from it.
 */
@Serializable
data class DiagnosticRecord(
    val recordId: String,
    val packageName: String,
    val functionId: String,
    val scope: FunctionScope,
    val outcomeCategory: DiagnosticOutcomeCategory,
    val outcomeCode: InvocationCode,
    val terminalCompletedAtEpochMillis: Long,
    val captureProvenance: CaptureProvenance = CaptureProvenance.Disabled,
    /** Canonical request JSON retained only for an explicitly enabled, bounded successful capture. */
    val requestPayloadJson: String? = null,
    /** Canonical successful-result JSON retained with [requestPayloadJson], or not at all. */
    val resultPayloadJson: String? = null,
    val providerOrExceptionDetailAvailable: Boolean,
)

/**
 * Immutable history request. Exact package/function/category filters combine with AND semantics.
 * Start and end completion times are inclusive; an inverted interval is rejected. Use [normalized]
 * before evaluating or binding a cursor so the public default/maximum limit rule is stable.
 */
@Serializable
data class DiagnosticHistoryQuery(
    val packageName: String? = null,
    val functionId: String? = null,
    val outcomeCategory: DiagnosticOutcomeCategory? = null,
    val startCompletedAtEpochMillis: Long? = null,
    val endCompletedAtEpochMillis: Long? = null,
    val limit: Int = DEFAULT_DIAGNOSTIC_HISTORY_LIMIT,
    val cursor: String? = null,
) {
    init {
        require(
            startCompletedAtEpochMillis == null ||
                endCompletedAtEpochMillis == null ||
                startCompletedAtEpochMillis <= endCompletedAtEpochMillis,
        ) { "startCompletedAtEpochMillis must not be after endCompletedAtEpochMillis" }
    }

    /** Returns the equivalent request with the bounded page limit normalized. */
    fun normalized(): DiagnosticHistoryQuery = copy(limit = normalizeDiagnosticHistoryLimit(limit))
}

/** A typed paged-history outcome; malformed or mismatched cursors never restart a query. */
@Serializable
sealed interface DiagnosticHistoryResult {
    /** A bounded page and the normalized query metadata that selected it. */
    @Serializable
    data class Page(
        val records: List<DiagnosticRecord>,
        val query: DiagnosticHistoryQuery,
        val nextCursor: String? = null,
    ) : DiagnosticHistoryResult {
        init {
            require(query.limit in 1..MAX_DIAGNOSTIC_HISTORY_LIMIT)
            require(records.size <= query.limit)
        }
    }

    /** The supplied opaque cursor was malformed or incompatible with the normalized query. */
    @Serializable
    data object InvalidCursor : DiagnosticHistoryResult
}

/** A bounded, one-shot diagnostic history viewport; no live observation contract is exposed. */
@Serializable
data class DiagnosticHistoryViewport(
    val records: List<DiagnosticRecord>,
    val limit: Int,
) {
    init {
        require(limit in 1..MAX_DIAGNOSTIC_HISTORY_LIMIT)
        require(records.size <= limit)
    }

    companion object {
        fun empty(requestedLimit: Int = DEFAULT_DIAGNOSTIC_HISTORY_LIMIT): DiagnosticHistoryViewport =
            DiagnosticHistoryViewport(emptyList(), normalizeDiagnosticHistoryLimit(requestedLimit))
    }
}
