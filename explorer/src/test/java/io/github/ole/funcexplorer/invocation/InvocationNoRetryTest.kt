package io.github.ole.funcexplorer.invocation

import io.github.ole.funcexplorer.catalog.FunctionKey
import io.github.ole.funcexplorer.forms.CanonicalArguments
import java.util.concurrent.atomic.AtomicInteger
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class InvocationNoRetryTest {
    @Test
    fun terminalFailureDoesNotRetryOldAuthorization() = runTest {
        val calls = AtomicInteger()
        val request = ReviewedInvocation(FunctionKey("p", "f"), CanonicalArguments(emptyList()), AuthorizationToken("t"), "v1")
        val machine = InvocationStateMachine(
            InvocationRevalidator({ "v1" }, { true }),
            InvocationDispatcher { calls.incrementAndGet(); InvocationDispatchOutcome.Failed(InvocationDispatchFailure.PROVIDER_ERROR) },
        )
        assertTrue(machine.beginReview(request))
        assertTrue(machine.confirm(request.token))
        assertFalse(machine.confirm(request.token))
        assertEquals(1, calls.get())
    }
}
