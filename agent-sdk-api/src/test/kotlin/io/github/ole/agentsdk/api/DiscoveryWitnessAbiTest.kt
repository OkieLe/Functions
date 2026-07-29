package io.github.ole.agentsdk.api

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class DiscoveryWitnessAbiTest {
    @Test
    fun witnessHasNoPublicJvmConstructionCopyTokenOrMintingSurface() {
        val witness = runCatching { Class.forName("io.github.ole.agentsdk.api.DiscoveryWitness") }

        assertTrue(witness.isFailure)
    }

    @Test
    fun packageSnapshotDoesNotExposeWritableWitnessTransport() {
        val witnessAccessors = PackageSnapshot::class.java.methods.filter {
            it.name.contains("Witness", ignoreCase = true)
        }

        assertTrue(witnessAccessors.isEmpty())
    }
}
