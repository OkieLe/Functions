package io.github.ole.agentsdk.android

import io.github.ole.agentsdk.api.FunctionDescriptor
import io.github.ole.agentsdk.api.FunctionScope
import org.junit.Assert.assertEquals
import org.junit.Test

/** Normalized metadata is verified through portable descriptors, never a release raw seam. */
class AndroidMetadataNormalizerTest {
    @Test fun descriptorFingerprintIsOpaquePortableEvidence() {
        val descriptor = FunctionDescriptor("com.example.target", "create", FunctionScope.GLOBAL, true, "a".repeat(64), io.github.ole.agentsdk.api.CallableMetadata())
        assertEquals(64, descriptor.fingerprint.length)
    }
}
