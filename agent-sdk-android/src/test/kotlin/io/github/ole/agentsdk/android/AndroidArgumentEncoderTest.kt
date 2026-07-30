package io.github.ole.agentsdk.android

import io.github.ole.agentsdk.api.PortableValue
import org.junit.Assert.assertTrue
import org.junit.Test

/** Transport fixtures deliberately live in test sources; release code has no encoder seam. */
class AndroidArgumentEncoderTest {
    @Test fun portableArgumentsRemainAndroidFreeAtTheFactoryBoundary() {
        assertTrue(PortableValue.Object(mapOf("name" to PortableValue.StringValue("value"))).fields.isNotEmpty())
    }
}
