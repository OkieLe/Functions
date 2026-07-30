package io.github.ole.agentsdk.android

import io.github.ole.agentsdk.api.InvocationCode
import io.github.ole.agentsdk.android.internal.AndroidInvocationBridge
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Test

/** Regression guard for the closed post-dispatch terminal vocabulary. */
class AndroidInvocationNoRetryTest {
    @Test fun unknownProviderErrorIsClosedAndDoesNotReuseProviderMessage() {
        val outcome = AndroidInvocationBridge.providerFailureForCode(-999)

        assertEquals(InvocationCode.PROVIDER_UNKNOWN, outcome.code)
        assertEquals("The provider returned an unrecognized terminal error", outcome.message)
        assertFalse(outcome.message.contains("sentinel-provider-message"))
    }

    @Test fun postBoundaryCodesCannotBeMistakenForAReplayInstruction() {
        assertEquals(InvocationCode.POST_DISPATCH_EXCEPTION, AndroidInvocationBridge.postDispatchException().code)
        assertEquals(InvocationCode.RESPONSE_DECODE_FAILURE, AndroidInvocationBridge.responseDecodeFailure().code)
    }
}
