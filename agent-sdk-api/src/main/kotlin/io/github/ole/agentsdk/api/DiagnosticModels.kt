package io.github.ole.agentsdk.api

import kotlinx.serialization.Serializable

/** The default number of diagnostic records returned by a one-shot history query. */
const val DEFAULT_DIAGNOSTIC_HISTORY_LIMIT = 20

/** The largest diagnostic history viewport that a caller can request. */
const val MAX_DIAGNOSTIC_HISTORY_LIMIT = 100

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
 * Immutable diagnostics configuration. Phase 15 intentionally has no capture, retention, or
 * health controls; every construction is therefore privacy-safe.
 */
@Serializable
data class DiagnosticsConfiguration(
    val captureProvenance: CaptureProvenance = CaptureProvenance.Disabled,
)

/** The only Phase 15 capture state: an envelope was recorded without serialized value capture. */
@Serializable
enum class CaptureProvenance {
    Disabled,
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
}

/** Maps the closed invocation-outcome family without retaining the outcome's unsafe members. */
fun diagnosticOutcomeCategory(outcome: InvocationOutcome): DiagnosticOutcomeCategory = when (outcome) {
    is InvocationOutcome.Success -> DiagnosticOutcomeCategory.Success
    is InvocationOutcome.LocalRejection -> DiagnosticOutcomeCategory.LocalRejection
    is InvocationOutcome.AvailabilityOrPolicy -> DiagnosticOutcomeCategory.AvailabilityOrPolicy
    is InvocationOutcome.ProviderFailure -> DiagnosticOutcomeCategory.ProviderFailure
    is InvocationOutcome.SystemFailure -> DiagnosticOutcomeCategory.SystemFailure
    is InvocationOutcome.UncertainAfterDispatch -> DiagnosticOutcomeCategory.UncertainAfterDispatch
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
    val providerOrExceptionDetailAvailable: Boolean,
)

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
