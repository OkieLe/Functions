package io.github.ole.funcexplorer.invocation

import io.github.ole.functions.api.invocation.InvocationCode
import io.github.ole.functions.api.invocation.InvocationOutcome
import io.github.ole.functions.api.value.PortableValue
import io.github.ole.functions.api.invocation.ResultEnvelope

/** Presentation-only terminal outcome mapping. It intentionally carries no staged SDK handle. */
data class PublicInvocationOutcome(
    val heading: String,
    val guidance: String,
    val recovery: Recovery,
    val correlationId: String? = null,
    /** Ephemeral on-screen details for a completed invocation; never written to diagnostics. */
    val approvedArguments: PortableValue.Object? = null,
    /** Ephemeral provider response for a completed invocation; never written to diagnostics. */
    val result: ResultEnvelope? = null,
) {
    enum class Recovery { EDIT_ARGUMENTS, FRESH_ENTRY, HISTORY_OR_ENTRY }

    companion object {
        fun present(
            outcome: InvocationOutcome,
            approvedArguments: PortableValue.Object? = null,
        ): PublicInvocationOutcome = when (outcome) {
            is InvocationOutcome.Success -> PublicInvocationOutcome(
                heading = "Invocation completed",
                guidance = "Review the returned result below. The SDK history remains redacted.",
                recovery = Recovery.HISTORY_OR_ENTRY,
                correlationId = outcome.diagnosticCorrelationId,
                approvedArguments = approvedArguments,
                result = outcome.result,
            )
            is InvocationOutcome.LocalRejection -> if (outcome.code == InvocationCode.ARGUMENT_REJECTED) {
                PublicInvocationOutcome("Arguments rejected", "Edit the arguments and prepare a new invocation.", Recovery.EDIT_ARGUMENTS)
            } else PublicInvocationOutcome("Prepared call is no longer valid", "Start a fresh package flow.", Recovery.FRESH_ENTRY)
            is InvocationOutcome.AvailabilityOrPolicy -> PublicInvocationOutcome("Target unavailable", outcome.summary, Recovery.FRESH_ENTRY)
            is InvocationOutcome.ProviderFailure -> PublicInvocationOutcome("Provider failed", outcome.message, Recovery.FRESH_ENTRY, outcome.diagnosticCorrelationId)
            is InvocationOutcome.SystemFailure -> PublicInvocationOutcome("System failure", outcome.message, Recovery.FRESH_ENTRY)
            is InvocationOutcome.UncertainAfterDispatch -> PublicInvocationOutcome("Invocation outcome uncertain", outcome.reason, Recovery.FRESH_ENTRY, outcome.diagnosticCorrelationId)
            is InvocationOutcome.CancelledBeforeDispatch -> PublicInvocationOutcome("Invocation cancelled", outcome.recovery, Recovery.FRESH_ENTRY)
            is InvocationOutcome.CancelledAfterDispatch -> PublicInvocationOutcome("Invocation may have run", outcome.recovery, Recovery.FRESH_ENTRY, outcome.diagnosticCorrelationId)
        }
    }
}
