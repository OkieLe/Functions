package io.github.ole.agentsdk.api

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class DiscoveryWitnessAbiTest {
    @Test
    fun witnessHasNoPublicJvmConstructionCopyTokenOrMintingSurface() {
        val witnessClass = Class.forName("io.github.ole.agentsdk.api.DiscoveryWitness")
        val publicMembers = witnessClass.constructors.map { it.toString() } +
            witnessClass.methods.map { it.toString() }

        assertFalse(publicMembers.any { " issue(" in it || " getToken(" in it || " copy(" in it })
        assertFalse(publicMembers.any { it.contains("DiscoveryWitness(java.lang.String") })
        assertTrue(witnessClass.declaredConstructors.isEmpty())
    }

    @Test
    fun packageSnapshotDoesNotExposeWritableWitnessTransport() {
        val witnessAccessors = PackageSnapshot::class.java.methods.filter {
            it.name.contains("Witness", ignoreCase = true)
        }

        assertTrue(witnessAccessors.isEmpty())
    }
}
