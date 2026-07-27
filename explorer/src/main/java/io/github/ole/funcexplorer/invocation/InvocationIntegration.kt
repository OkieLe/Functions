package io.github.ole.funcexplorer.invocation

import io.github.ole.funcexplorer.catalog.FunctionKey
import io.github.ole.funcexplorer.forms.FormValidationResult

sealed interface InvocationReviewPreparation {
    data class Ready(val request: ReviewedInvocation) : InvocationReviewPreparation

    data class Blocked(val reason: String) : InvocationReviewPreparation
}

/** Closed integration seam from Phase 8 validation into the Phase 9 review state. */
fun prepareInvocationReview(
    functionKey: FunctionKey,
    validation: FormValidationResult,
    contractFingerprint: String,
): InvocationReviewPreparation = when (validation) {
    is FormValidationResult.Valid -> InvocationReviewPreparation.Ready(
        ReviewedInvocation(
            functionKey = functionKey,
            arguments = validation.arguments,
            token = AuthorizationToken("pending-review"),
            contractFingerprint = contractFingerprint,
        ),
    )
    is FormValidationResult.Invalid -> InvocationReviewPreparation.Blocked(
        "Correct ${validation.errors.size} validation error(s) before review",
    )
    is FormValidationResult.Unsupported -> InvocationReviewPreparation.Blocked(
        "Unsupported schema at ${validation.issue.path}: ${validation.issue.reason}",
    )
}
