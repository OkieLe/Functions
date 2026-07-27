package io.github.ole.funcexplorer.invocation

import io.github.ole.funcexplorer.catalog.FunctionKey
import io.github.ole.funcexplorer.forms.CanonicalArguments
import java.util.concurrent.atomic.AtomicInteger
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class InvocationStateMachineTest {
    private fun request() = ReviewedInvocation(
        functionKey = FunctionKey("provider.example", "create"),
        arguments = CanonicalArguments(emptyList()),
        token = AuthorizationToken("token"),
        contractFingerprint = "schema-v1",
    )

    @Test
    fun repeatedConcurrentConfirmDispatchesExactlyOnce() = runTest {
        val calls = AtomicInteger()
        val machine = InvocationStateMachine(
            InvocationRevalidator({ "schema-v1" }, { true }),
            InvocationDispatcher { calls.incrementAndGet(); InvocationDispatchOutcome.Accepted },
        )
        val reviewed = request()
        assertTrue(machine.beginReview(reviewed))
        val results = (1..8).map { async { machine.confirm(reviewed.token) } }.awaitAll()
        assertEquals(1, results.count { it })
        assertEquals(1, calls.get())
        assertTrue(machine.state.value is InvocationExecutionState.Completed)
    }

    @Test
    fun restoredMachineHasNoReviewTokenOrDispatchCapability() = runTest {
        val restored = InvocationStateMachine.restored()
        assertFalse(restored.confirm(AuthorizationToken("token")))
        assertTrue(restored.state.value is InvocationExecutionState.Idle)
    }

    @Test
    fun changedContractBlocksWithoutDispatcherCall() = runTest {
        val calls = AtomicInteger()
        val machine = InvocationStateMachine(
            InvocationRevalidator({ "schema-v2" }, { true }),
            InvocationDispatcher { calls.incrementAndGet(); InvocationDispatchOutcome.Accepted },
        )
        val reviewed = request()
        machine.beginReview(reviewed)
        assertFalse(machine.confirm(reviewed.token))
        assertEquals(0, calls.get())
        assertEquals(
            InvocationExecutionState.Blocked(InvocationRevalidationBlock.CONTRACT_CHANGED),
            machine.state.value,
        )
    }
}
