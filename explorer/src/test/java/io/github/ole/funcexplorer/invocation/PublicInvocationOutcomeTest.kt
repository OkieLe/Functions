package io.github.ole.funcexplorer.invocation

import io.github.ole.agentsdk.api.InvocationCode
import io.github.ole.agentsdk.api.InvocationOutcome
import io.github.ole.agentsdk.api.ResultEnvelope
import org.junit.Assert.assertEquals
import org.junit.Test

class PublicInvocationOutcomeTest {
    @Test fun `success routes only to package entry or history`() {
        val presentation = PublicInvocationOutcome.present(InvocationOutcome.Success(ResultEnvelope(), "correlation"))
        assertEquals(PublicInvocationOutcome.Recovery.HISTORY_OR_ENTRY, presentation.recovery)
        assertEquals("correlation", presentation.correlationId)
    }

    @Test fun `local argument rejection alone allows editing`() {
        assertEquals(
            PublicInvocationOutcome.Recovery.EDIT_ARGUMENTS,
            PublicInvocationOutcome.present(InvocationOutcome.LocalRejection(InvocationCode.ARGUMENT_REJECTED)).recovery,
        )
        assertEquals(
            PublicInvocationOutcome.Recovery.FRESH_ENTRY,
            PublicInvocationOutcome.present(InvocationOutcome.CancelledAfterDispatch()).recovery,
        )
    }
    @Test fun allNonSuccessTerminalVariantsForceFreshFlow() {
        val fresh = listOf(
            InvocationOutcome.LocalRejection(InvocationCode.STALE_SELECTION),
            InvocationOutcome.AvailabilityOrPolicy(InvocationCode.TARGET_UNAVAILABLE),
            InvocationOutcome.ProviderFailure(),
            InvocationOutcome.SystemFailure(),
            InvocationOutcome.UncertainAfterDispatch(),
            InvocationOutcome.CancelledBeforeDispatch(),
            InvocationOutcome.CancelledAfterDispatch(),
        )
        fresh.forEach { outcome ->
            assertEquals(PublicInvocationOutcome.Recovery.FRESH_ENTRY, PublicInvocationOutcome.present(outcome).recovery)
        }
    }
}
