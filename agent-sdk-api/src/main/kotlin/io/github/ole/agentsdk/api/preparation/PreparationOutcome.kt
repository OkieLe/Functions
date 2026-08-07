package io.github.ole.agentsdk.api.preparation

import io.github.ole.agentsdk.api.value.ConversionDiagnostic
import kotlinx.serialization.Serializable

private const val MAX_WORKFLOW_SUMMARY_LENGTH = 160
private fun requireSafeSummary(summary: String) { require(summary.isNotBlank() && summary.length <= MAX_WORKFLOW_SUMMARY_LENGTH) { "Workflow summary must be non-blank and bounded" } }

@Serializable
enum class PreparationOutcomeCode { PREPARED, ARGUMENT_REJECTED, CHOICE_UNAVAILABLE }

sealed interface PreparationOutcome {
    data class Prepared(val invocation: PreparedInvocation) : PreparationOutcome
    @Serializable data class Problem(val code: PreparationOutcomeCode, val summary: String, val diagnostic: ConversionDiagnostic? = null) : PreparationOutcome {
        init { require(code != PreparationOutcomeCode.PREPARED); requireSafeSummary(summary) }
    }
}
