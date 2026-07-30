package io.github.ole.agentsdk.android

import io.github.ole.agentsdk.api.ResultEnvelope
import io.github.ole.agentsdk.api.ResultValue
import org.junit.Assert.assertEquals
import org.junit.Test

/** Portable result assertions must not require a released GenericDocument decoder facade. */
class AndroidResultDecoderTest {
    @Test fun portableSuccessEnvelopeKeepsAnObjectPayload() {
        assertEquals(ResultValue.Object(emptyMap()), ResultEnvelope().payload)
    }
}
