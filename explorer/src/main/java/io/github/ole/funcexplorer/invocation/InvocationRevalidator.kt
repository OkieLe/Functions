package io.github.ole.funcexplorer.invocation

import io.github.ole.funcexplorer.catalog.FunctionKey

sealed interface InvocationRevalidationResult {
    data object Valid : InvocationRevalidationResult

    data class Blocked(val reason: InvocationRevalidationBlock) : InvocationRevalidationResult
}

enum class InvocationRevalidationBlock {
    TARGET_MISSING,
    CONTRACT_CHANGED,
    TARGET_DISABLED,
}

/** Fresh, provider-neutral contract checks performed immediately before dispatch. */
class InvocationRevalidator(
    private val readContractFingerprint: suspend (FunctionKey) -> String?,
    private val readEnabled: suspend (FunctionKey) -> Boolean,
) {
    suspend fun revalidate(request: ReviewedInvocation): InvocationRevalidationResult {
        val currentFingerprint = readContractFingerprint(request.functionKey)
            ?: return InvocationRevalidationResult.Blocked(InvocationRevalidationBlock.TARGET_MISSING)
        if (request.contractFingerprint.isNotEmpty() &&
            currentFingerprint != request.contractFingerprint
        ) {
            return InvocationRevalidationResult.Blocked(InvocationRevalidationBlock.CONTRACT_CHANGED)
        }
        if (!readEnabled(request.functionKey)) {
            return InvocationRevalidationResult.Blocked(InvocationRevalidationBlock.TARGET_DISABLED)
        }
        return InvocationRevalidationResult.Valid
    }
}
