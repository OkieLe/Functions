package io.github.ole.funcexplorer.invocation

import io.github.ole.agentsdk.api.invocation.InvocationCode
import io.github.ole.agentsdk.api.invocation.InvocationOutcome
import io.github.ole.agentsdk.api.value.PortableValue
import io.github.ole.agentsdk.api.invocation.ResultEnvelope
import io.github.ole.agentsdk.api.invocation.ResultValue
import org.junit.Assert.assertEquals
import org.junit.Test

class PublicInvocationOutcomeTest {
    @Test fun `success retains only on-screen arguments and returned payload`() {
        val arguments = PortableValue.Object(mapOf("query" to PortableValue.StringValue("unique fixture")))
        val result = ResultEnvelope(
            ResultValue.Object(
                mapOf(
                    "count" to ResultValue.IntValue(1),
                    "todos" to ResultValue.ListValue(listOf(ResultValue.Object(mapOf("todoId" to ResultValue.StringValue("opaque-id"))))),
                ),
            ),
        )
        val presentation = PublicInvocationOutcome.present(
            InvocationOutcome.Success(result, "correlation"),
            approvedArguments = arguments,
        )
        assertEquals(PublicInvocationOutcome.Recovery.HISTORY_OR_ENTRY, presentation.recovery)
        assertEquals("correlation", presentation.correlationId)
        assertEquals(arguments, presentation.approvedArguments)
        assertEquals(result, presentation.result)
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
