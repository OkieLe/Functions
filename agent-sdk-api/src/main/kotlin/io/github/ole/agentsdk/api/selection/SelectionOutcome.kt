package io.github.ole.agentsdk.api.selection

import kotlinx.serialization.Serializable

private const val MAX_WORKFLOW_SUMMARY_LENGTH = 160
private fun requireSafeSummary(summary: String) { require(summary.isNotBlank() && summary.length <= MAX_WORKFLOW_SUMMARY_LENGTH) { "Workflow summary must be non-blank and bounded" } }

@Serializable
enum class SelectionOutcomeCode { CHOSEN, NOT_ISSUED, DISABLED, UNSUPPORTED_SCOPE, SESSION_UNAVAILABLE }

sealed interface SelectionOutcome {
    data class Chosen(val function: ChosenFunction) : SelectionOutcome
    @Serializable data class Problem(val code: SelectionOutcomeCode, val summary: String) : SelectionOutcome {
        init { require(code != SelectionOutcomeCode.CHOSEN); requireSafeSummary(summary) }
    }
    companion object { val NotIssued = Problem(SelectionOutcomeCode.NOT_ISSUED, "The function was not issued by this discovery session") }
}
