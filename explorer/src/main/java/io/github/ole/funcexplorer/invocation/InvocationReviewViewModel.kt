package io.github.ole.funcexplorer.invocation

import androidx.lifecycle.ViewModel
import io.github.ole.funcexplorer.catalog.FunctionKey
import io.github.ole.funcexplorer.forms.CanonicalArguments
import java.util.concurrent.atomic.AtomicLong
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

sealed interface InvocationReviewState {
    data class Editing(
        val functionKey: FunctionKey,
        val arguments: CanonicalArguments,
    ) : InvocationReviewState

    data class Reviewing(val request: ReviewedInvocation) : InvocationReviewState
}

/** Owns an ephemeral, immutable review token; it has no dispatch capability. */
class InvocationReviewViewModel(
    functionKey: FunctionKey,
    canonicalArguments: CanonicalArguments,
    private val contractFingerprint: String = "",
) : ViewModel() {
    private val mutableState = MutableStateFlow<InvocationReviewState>(
        InvocationReviewState.Editing(functionKey, canonicalArguments),
    )
    val state: StateFlow<InvocationReviewState> = mutableState.asStateFlow()

    fun openReview(): ReviewedInvocation? {
        val editing = mutableState.value as? InvocationReviewState.Editing ?: return null
        val request = ReviewedInvocation(
            functionKey = editing.functionKey,
            arguments = editing.arguments,
            token = AuthorizationToken("review-${nextToken.incrementAndGet()}"),
            contractFingerprint = contractFingerprint,
        )
        mutableState.value = InvocationReviewState.Reviewing(request)
        return request
    }

    fun discardReview(): Boolean {
        val reviewing = mutableState.value as? InvocationReviewState.Reviewing ?: return false
        mutableState.value = InvocationReviewState.Editing(
            reviewing.request.functionKey,
            reviewing.request.arguments,
        )
        return true
    }

    fun blockStaleReview(): Boolean = discardReview()

    fun reviewedRequest(): ReviewedInvocation? =
        (mutableState.value as? InvocationReviewState.Reviewing)?.request

    private companion object {
        val nextToken = AtomicLong()
    }
}
