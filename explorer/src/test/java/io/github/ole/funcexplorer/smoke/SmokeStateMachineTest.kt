package io.github.ole.funcexplorer.smoke

import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.async
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class SmokeStateMachineTest {
    private val dispatcher = StandardTestDispatcher()

    @Test
    fun readyOpensOneFrozenReviewMatchingTheIndependentFixtureContract() =
        runTest(dispatcher) {
            val gateway = CountingGateway()
            val machine = SmokeStateMachine(gateway)

            machine.updateReadiness(isReady = true)
            val review = machine.openReview()

            assertEquals(SmokeContract.PACKAGE_NAME, review?.request?.packageName)
            assertEquals(SmokeContract.FUNCTION_ID, review?.request?.functionId)
            assertEquals(0, review?.request?.argumentCount)
            assertEquals(SmokeContract.HARMLESS_BEHAVIOR, review?.request?.harmlessBehavior)
            assertEquals(SmokeContract.EXPECTED_RESULT, review?.request?.expectedMarker)
            assertEquals(review, machine.state.value)
            assertEquals(0, gateway.callCount)
        }

    @Test
    fun authorizationIsConsumedBeforeSuspensionAndDuplicateEventsDispatchOnce() =
        runTest(dispatcher) {
            val gate = CompletableDeferred<Unit>()
            val gateway = CountingGateway(beforeReturn = { gate.await() })
            val machine = SmokeStateMachine(gateway)
            machine.updateReadiness(isReady = true)
            val review = requireNotNull(machine.openReview())

            val first = async { machine.authorize(review.token) }
            testScheduler.runCurrent()
            assertEquals(1, gateway.callCount)
            assertTrue(machine.state.value is SmokeState.Dispatching)

            assertFalse(machine.authorize(review.token))
            assertFalse(machine.authorize(SmokeAuthorizationToken("repeated-callback")))
            assertEquals(1, gateway.callCount)

            gate.complete(Unit)
            assertTrue(first.await())
            assertEquals(SmokeState.Passed, machine.state.value)
            assertEquals(1, gateway.callCount)
        }

    @Test
    fun recreationCannotReplayAnAuthorizedOrDispatchingReview() = runTest(dispatcher) {
        val gateway = CountingGateway()
        val first = SmokeStateMachine(gateway)
        first.updateReadiness(isReady = true)
        val oldReview = requireNotNull(first.openReview())

        val recreated = SmokeStateMachine(gateway)
        recreated.updateReadiness(isReady = true)

        assertFalse(recreated.authorize(oldReview.token))
        assertEquals(SmokeState.Ready, recreated.state.value)
        assertEquals(0, gateway.callCount)
    }

    @Test
    fun wrongMarkerFailsAtResultAndNeverRetries() = runTest(dispatcher) {
        val gateway = CountingGateway(
            outcome = SmokeGatewayOutcome.Success("WRONG_PROVIDER_VALUE"),
        )
        val machine = SmokeStateMachine(gateway)
        machine.updateReadiness(isReady = true)
        val review = requireNotNull(machine.openReview())

        assertTrue(machine.authorize(review.token))

        assertEquals(
            SmokeState.Failed(SmokeStage.RESULT, SmokeFailure.UNEXPECTED_MARKER),
            machine.state.value,
        )
        assertEquals(1, gateway.callCount)
        assertFalse(machine.authorize(review.token))
        assertEquals(1, gateway.callCount)
    }

    @Test
    fun typedGatewayErrorFailsAtDispatchAndNeverRetries() = runTest(dispatcher) {
        val gateway = CountingGateway(
            outcome = SmokeGatewayOutcome.Error(SmokeFailure.PROVIDER_ERROR),
        )
        val machine = SmokeStateMachine(gateway)
        machine.updateReadiness(isReady = true)
        val review = requireNotNull(machine.openReview())

        assertTrue(machine.authorize(review.token))

        assertEquals(
            SmokeState.Failed(SmokeStage.DISPATCH, SmokeFailure.PROVIDER_ERROR),
            machine.state.value,
        )
        assertEquals(1, gateway.callCount)
        assertFalse(machine.authorize(review.token))
        assertEquals(1, gateway.callCount)
    }

    @Test
    fun anotherCallRequiresAReadyResetAndAUniqueReviewToken() = runTest(dispatcher) {
        val gateway = CountingGateway()
        val machine = SmokeStateMachine(gateway)
        machine.updateReadiness(isReady = true)
        val firstReview = requireNotNull(machine.openReview())
        assertTrue(machine.authorize(firstReview.token))

        assertEquals(SmokeState.Passed, machine.state.value)
        assertEquals(null, machine.openReview())

        machine.updateReadiness(isReady = true)
        val secondReview = requireNotNull(machine.openReview())
        assertNotEquals(firstReview.token, secondReview.token)
        assertTrue(machine.authorize(secondReview.token))
        assertEquals(2, gateway.callCount)
    }

    @Test
    fun readinessRefreshCannotOpenASecondCallWhileDispatchIsInFlight() =
        runTest(dispatcher) {
            val gate = CompletableDeferred<Unit>()
            val gateway = CountingGateway(beforeReturn = { gate.await() })
            val machine = SmokeStateMachine(gateway)
            machine.updateReadiness(isReady = true)
            val review = requireNotNull(machine.openReview())
            val call = async { machine.authorize(review.token) }
            testScheduler.runCurrent()

            machine.updateReadiness(isReady = false)
            machine.updateReadiness(isReady = true)

            assertTrue(machine.state.value is SmokeState.Dispatching)
            assertEquals(null, machine.openReview())
            assertEquals(1, gateway.callCount)

            gate.complete(Unit)
            assertTrue(call.await())
            assertEquals(SmokeState.Passed, machine.state.value)
        }

    private class CountingGateway(
        private val outcome: SmokeGatewayOutcome =
            SmokeGatewayOutcome.Success(SmokeContract.EXPECTED_RESULT),
        private val beforeReturn: suspend () -> Unit = {},
    ) : SmokeDispatcher {
        var callCount: Int = 0
            private set

        override suspend fun executeSmoke(): SmokeGatewayOutcome {
            callCount += 1
            beforeReturn()
            return outcome
        }
    }
}
