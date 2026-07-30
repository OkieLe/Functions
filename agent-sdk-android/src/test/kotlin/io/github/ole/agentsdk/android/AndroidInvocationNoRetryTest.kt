package io.github.ole.agentsdk.android

import io.github.ole.agentsdk.api.InvocationCode
import io.github.ole.agentsdk.api.InvocationOutcome
import org.junit.Assert.assertEquals
import org.junit.Test

class AndroidInvocationNoRetryTest {
    @Test fun postBoundaryUncertaintyIsNotAReplayInstruction() {
        assertEquals(InvocationCode.POST_DISPATCH_EXCEPTION, InvocationOutcome.UncertainAfterDispatch(InvocationCode.POST_DISPATCH_EXCEPTION).code)
    }
}
