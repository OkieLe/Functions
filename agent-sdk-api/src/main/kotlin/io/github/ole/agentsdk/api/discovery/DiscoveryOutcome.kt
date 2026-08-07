package io.github.ole.agentsdk.api.discovery

import kotlinx.serialization.Serializable

private const val MAX_WORKFLOW_SUMMARY_LENGTH = 160
private fun requireSafeSummary(summary: String) { require(summary.isNotBlank() && summary.length <= MAX_WORKFLOW_SUMMARY_LENGTH) { "Workflow summary must be non-blank and bounded" } }

@Serializable
enum class DiscoveryOutcomeCode { DISCOVERED, INVALID_PACKAGE, PACKAGE_UNAVAILABLE, UNSUPPORTED_PLATFORM, MISSING_PRIVILEGE, PACKAGE_NOT_FOUND, VISIBILITY_RESTRICTED }

sealed interface DiscoveryOutcome {
    data class Discovered(val session: DiscoverySession) : DiscoveryOutcome
    @Serializable data class Problem(val code: DiscoveryOutcomeCode, val summary: String) : DiscoveryOutcome {
        init { require(code != DiscoveryOutcomeCode.DISCOVERED); requireSafeSummary(summary) }
    }
}
