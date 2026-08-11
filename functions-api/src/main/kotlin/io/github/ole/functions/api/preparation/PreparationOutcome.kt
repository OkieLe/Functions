package io.github.ole.functions.api.preparation

import io.github.ole.functions.api.validation.ConversionDiagnostic
import io.github.ole.functions.api.internal.WorkflowProblemSummary
import kotlinx.serialization.Serializable

@Serializable
enum class PreparationOutcomeCode { PREPARED, ARGUMENT_REJECTED, CHOICE_UNAVAILABLE }

sealed interface PreparationOutcome {
    data class Prepared(val invocation: PreparedInvocation) : PreparationOutcome
    @Serializable data class Problem(val code: PreparationOutcomeCode, val summary: String, val diagnostic: ConversionDiagnostic? = null) : PreparationOutcome {
        init { require(code != PreparationOutcomeCode.PREPARED); WorkflowProblemSummary.requireSafe(summary) }
    }
}
