package io.github.ole.functions.api.discovery

import io.github.ole.functions.api.internal.WorkflowProblemSummary
import kotlinx.serialization.Serializable

@Serializable
enum class DiscoveryOutcomeCode { DISCOVERED, INVALID_PACKAGE, PACKAGE_UNAVAILABLE, UNSUPPORTED_PLATFORM, MISSING_PRIVILEGE, PACKAGE_NOT_FOUND, VISIBILITY_RESTRICTED }

sealed interface DiscoveryOutcome {
    data class Discovered(val session: DiscoverySession) : DiscoveryOutcome
    @Serializable data class Problem(val code: DiscoveryOutcomeCode, val summary: String) : DiscoveryOutcome {
        init { require(code != DiscoveryOutcomeCode.DISCOVERED); WorkflowProblemSummary.requireSafe(summary) }
    }
}
