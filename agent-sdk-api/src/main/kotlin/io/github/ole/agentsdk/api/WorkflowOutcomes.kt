package io.github.ole.agentsdk.api

import kotlinx.serialization.Serializable

private const val MAX_WORKFLOW_SUMMARY_LENGTH = 160

private fun requireSafeSummary(summary: String) {
    require(summary.isNotBlank() && summary.length <= MAX_WORKFLOW_SUMMARY_LENGTH) {
        "Workflow summary must be non-blank and bounded"
    }
}

@Serializable
enum class DiscoveryOutcomeCode { DISCOVERED, INVALID_PACKAGE, PACKAGE_UNAVAILABLE, UNSUPPORTED_PLATFORM, MISSING_PRIVILEGE, PACKAGE_NOT_FOUND, VISIBILITY_RESTRICTED }

sealed interface DiscoveryOutcome {
    data class Discovered(val session: DiscoverySession) : DiscoveryOutcome

    @Serializable
    data class Problem(val code: DiscoveryOutcomeCode, val summary: String) : DiscoveryOutcome {
        init { require(code != DiscoveryOutcomeCode.DISCOVERED); requireSafeSummary(summary) }
    }
}

@Serializable
enum class SelectionOutcomeCode { CHOSEN, NOT_ISSUED, DISABLED, UNSUPPORTED_SCOPE, SESSION_UNAVAILABLE }

sealed interface SelectionOutcome {
    data class Chosen(val function: ChosenFunction) : SelectionOutcome

    @Serializable
    data class Problem(val code: SelectionOutcomeCode, val summary: String) : SelectionOutcome {
        init { require(code != SelectionOutcomeCode.CHOSEN); requireSafeSummary(summary) }
    }

    companion object {
        val NotIssued = Problem(SelectionOutcomeCode.NOT_ISSUED, "The function was not issued by this discovery session")
    }
}

@Serializable
enum class PreparationOutcomeCode { PREPARED, ARGUMENT_REJECTED, CHOICE_UNAVAILABLE }

sealed interface PreparationOutcome {
    data class Prepared(val invocation: PreparedInvocation) : PreparationOutcome

    @Serializable
    data class Problem(
        val code: PreparationOutcomeCode,
        val summary: String,
        val diagnostic: ConversionDiagnostic? = null,
    ) : PreparationOutcome {
        init { require(code != PreparationOutcomeCode.PREPARED); requireSafeSummary(summary) }
    }
}
