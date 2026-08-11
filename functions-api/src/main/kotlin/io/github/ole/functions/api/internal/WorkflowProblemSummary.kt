package io.github.ole.functions.api.internal

/** Shared invariant for the concise recovery text carried by staged workflow problems. */
internal object WorkflowProblemSummary {
    private const val MAX_LENGTH = 160

    fun requireSafe(value: String) {
        require(value.isNotBlank() && value.length <= MAX_LENGTH) {
            "Workflow summary must be non-blank and bounded"
        }
    }
}
