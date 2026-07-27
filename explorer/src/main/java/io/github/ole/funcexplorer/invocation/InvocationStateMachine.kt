package io.github.ole.funcexplorer.invocation

import java.util.concurrent.atomic.AtomicLong
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

sealed interface InvocationExecutionState {
    data object Idle : InvocationExecutionState

    data class Reviewing(val request: ReviewedInvocation) : InvocationExecutionState

    data class Revalidating(val request: ReviewedInvocation) : InvocationExecutionState

    data class Dispatching(val request: ReviewedInvocation) : InvocationExecutionState

    data class Completed(val outcome: InvocationDispatchOutcome) : InvocationExecutionState

    data class Blocked(val reason: InvocationRevalidationBlock) : InvocationExecutionState
}

sealed interface InvocationDispatchOutcome {
    data object Accepted : InvocationDispatchOutcome

    data class Failed(val category: InvocationDispatchFailure) : InvocationDispatchOutcome
}

enum class InvocationDispatchFailure {
    PROVIDER_ERROR,
    SECURITY_ERROR,
    PLATFORM_ERROR,
    UNKNOWN,
}

fun interface InvocationDispatcher {
    suspend fun dispatch(request: ReviewedInvocation): InvocationDispatchOutcome
}

/** CAS-protected, one-token invocation coordinator. */
class InvocationStateMachine(
    private val revalidator: InvocationRevalidator,
    private val dispatcher: InvocationDispatcher,
) {
    private val mutableState = MutableStateFlow<InvocationExecutionState>(InvocationExecutionState.Idle)
    val state: StateFlow<InvocationExecutionState> = mutableState.asStateFlow()

    fun beginReview(request: ReviewedInvocation): Boolean {
        return mutableState.compareAndSet(InvocationExecutionState.Idle, InvocationExecutionState.Reviewing(request))
    }

    suspend fun confirm(token: AuthorizationToken): Boolean {
        val reviewing = mutableState.value as? InvocationExecutionState.Reviewing ?: return false
        if (reviewing.request.token != token) return false
        if (!mutableState.compareAndSet(reviewing, InvocationExecutionState.Revalidating(reviewing.request))) {
            return false
        }
        when (val fresh = revalidator.revalidate(reviewing.request)) {
            is InvocationRevalidationResult.Blocked -> {
                mutableState.compareAndSet(
                    InvocationExecutionState.Revalidating(reviewing.request),
                    InvocationExecutionState.Blocked(fresh.reason),
                )
                return false
            }
            InvocationRevalidationResult.Valid -> Unit
        }
        val dispatching = InvocationExecutionState.Dispatching(reviewing.request)
        if (!mutableState.compareAndSet(InvocationExecutionState.Revalidating(reviewing.request), dispatching)) {
            return false
        }
        val outcome = try {
            dispatcher.dispatch(reviewing.request)
        } catch (cancelled: CancellationException) {
            throw cancelled
        } catch (_: SecurityException) {
            InvocationDispatchOutcome.Failed(InvocationDispatchFailure.SECURITY_ERROR)
        } catch (_: Exception) {
            InvocationDispatchOutcome.Failed(InvocationDispatchFailure.UNKNOWN)
        }
        mutableState.compareAndSet(dispatching, InvocationExecutionState.Completed(outcome))
        return true
    }

    companion object {
        fun restored(): InvocationStateMachine = InvocationStateMachine(
            revalidator = InvocationRevalidator({ null }, { false }),
            dispatcher = InvocationDispatcher { InvocationDispatchOutcome.Failed(InvocationDispatchFailure.UNKNOWN) },
        )
    }
}
