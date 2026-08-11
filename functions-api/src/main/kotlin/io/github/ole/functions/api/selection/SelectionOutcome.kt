package io.github.ole.functions.api.selection

import io.github.ole.functions.api.internal.WorkflowProblemSummary
import kotlinx.serialization.Serializable

@Serializable
enum class SelectionOutcomeCode { CHOSEN, NOT_ISSUED, DISABLED, UNSUPPORTED_SCOPE, SESSION_UNAVAILABLE }

sealed interface SelectionOutcome {
    data class Chosen(val function: ChosenFunction) : SelectionOutcome
    @Serializable data class Problem(val code: SelectionOutcomeCode, val summary: String) : SelectionOutcome {
        init { require(code != SelectionOutcomeCode.CHOSEN); WorkflowProblemSummary.requireSafe(summary) }
    }
    companion object { val NotIssued = Problem(SelectionOutcomeCode.NOT_ISSUED, "The function was not issued by this discovery session") }
}
