package io.github.ole.funcexplorer.smoke

import java.util.concurrent.atomic.AtomicLong
import java.util.concurrent.atomic.AtomicBoolean
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

enum class SmokeStage {
    DISCOVERY,
    READINESS,
    REVIEW,
    DISPATCH,
    RESULT,
}

enum class SmokeFailure {
    NOT_READY,
    PROVIDER_ERROR,
    SECURITY_ERROR,
    UNSUPPORTED,
    PLATFORM_ERROR,
    UNEXPECTED_MARKER,
}

@JvmInline
value class SmokeAuthorizationToken(val value: String)

sealed interface SmokeGatewayOutcome {
    data class Success(val marker: String?) : SmokeGatewayOutcome

    data class Error(val category: SmokeFailure) : SmokeGatewayOutcome
}

fun interface SmokeDispatcher {
    suspend fun executeSmoke(): SmokeGatewayOutcome
}

sealed interface SmokeState {
    data object Blocked : SmokeState

    data object Ready : SmokeState

    data class Reviewing(
        val request: SmokeReview,
        val token: SmokeAuthorizationToken,
    ) : SmokeState

    data class Dispatching(val request: SmokeReview) : SmokeState

    data object Passed : SmokeState

    data class Failed(
        val stage: SmokeStage,
        val category: SmokeFailure,
    ) : SmokeState
}

/**
 * Owns one ephemeral authorization cycle for the fixed smoke request.
 *
 * Authorization is consumed by compare-and-transitioning to [SmokeState.Dispatching] before
 * suspension. No token or authorized state is serializable or restored across recreation.
 */
class SmokeStateMachine(
    private val dispatcher: SmokeDispatcher,
    private val nextToken: () -> SmokeAuthorizationToken = defaultTokenFactory(),
) {
    private val readinessReady = AtomicBoolean(false)
    private val mutableState = MutableStateFlow<SmokeState>(SmokeState.Blocked)
    val state: StateFlow<SmokeState> = mutableState.asStateFlow()

    fun updateReadiness(isReady: Boolean) {
        readinessReady.set(isReady)
        while (true) {
            val current = mutableState.value
            if (current is SmokeState.Dispatching) return
            val replacement = if (isReady) SmokeState.Ready else SmokeState.Blocked
            if (mutableState.compareAndSet(current, replacement)) return
        }
    }

    fun openReview(): SmokeState.Reviewing? {
        while (true) {
            val current = mutableState.value
            if (current != SmokeState.Ready) return null
            val reviewing = SmokeState.Reviewing(
                request = SmokeReview(),
                token = nextToken(),
            )
            if (mutableState.compareAndSet(current, reviewing)) return reviewing
        }
    }

    suspend fun authorize(token: SmokeAuthorizationToken): Boolean {
        val reviewing = mutableState.value as? SmokeState.Reviewing ?: return false
        if (reviewing.token != token) return false

        val dispatching = SmokeState.Dispatching(reviewing.request)
        if (!mutableState.compareAndSet(reviewing, dispatching)) return false

        val outcome = try {
            dispatcher.executeSmoke()
        } catch (cancelled: CancellationException) {
            throw cancelled
        } catch (_: SecurityException) {
            SmokeGatewayOutcome.Error(SmokeFailure.SECURITY_ERROR)
        } catch (_: Exception) {
            SmokeGatewayOutcome.Error(SmokeFailure.PLATFORM_ERROR)
        }
        val terminal = when (outcome) {
            is SmokeGatewayOutcome.Success ->
                if (outcome.marker == reviewing.request.expectedMarker) {
                    SmokeState.Passed
                } else {
                    SmokeState.Failed(SmokeStage.RESULT, SmokeFailure.UNEXPECTED_MARKER)
                }
            is SmokeGatewayOutcome.Error ->
                SmokeState.Failed(SmokeStage.DISPATCH, outcome.category)
        }
        mutableState.compareAndSet(
            dispatching,
            if (readinessReady.get()) terminal else SmokeState.Blocked,
        )
        return true
    }

    private companion object {
        fun defaultTokenFactory(): () -> SmokeAuthorizationToken {
            val sequence = AtomicLong()
            return {
                SmokeAuthorizationToken(
                    "smoke-${sequence.incrementAndGet()}-${System.nanoTime()}",
                )
            }
        }
    }
}
