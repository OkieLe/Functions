package io.github.ole.agentsdk.android

import io.github.ole.agentsdk.api.InvocationCode
import io.github.ole.agentsdk.api.InvocationOutcome
import org.junit.Assert.assertEquals
import org.junit.Test

/** The direct callback bridge is private; only closed portable outcomes are test-visible. */
class AndroidInvocationBridgeTest {
    @Test fun providerFailureHasClosedPortableCode() {
        assertEquals(InvocationCode.PROVIDER_UNKNOWN, InvocationOutcome.ProviderFailure(InvocationCode.PROVIDER_UNKNOWN, "The provider could not complete the invocation").code)
    }
}
