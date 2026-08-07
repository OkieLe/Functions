package io.github.ole.agentsdk.api

import io.github.ole.agentsdk.api.contract.*
import io.github.ole.agentsdk.api.diagnostics.*
import io.github.ole.agentsdk.api.discovery.*
import io.github.ole.agentsdk.api.invocation.*
import io.github.ole.agentsdk.api.preparation.*
import io.github.ole.agentsdk.api.schema.*
import io.github.ole.agentsdk.api.selection.*
import io.github.ole.agentsdk.api.value.*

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

    @Test
    fun stagedAuthorityHasNoPublicConstructionCopySerializationOrDirectDispatch() {
        listOf(DiscoverySession::class.java, ChosenFunction::class.java, PreparedInvocation::class.java).forEach { type ->
            assertTrue(type.isInterface)
            assertTrue(type.constructors.none { constructor -> !constructor.isSynthetic })
            assertFalse(type.methods.any { method ->
                method.name in setOf("copy", "serializer", "writeToParcel", "dispatch") ||
                    method.name.contains("token", ignoreCase = true) || method.name.contains("witness", ignoreCase = true)
            })
        }
        assertTrue(PreparedInvocation::class.java.methods.single { it.name == "invoke" }.parameterTypes.single().name.startsWith("kotlin.coroutines.Continuation"))
    }

    @Test
    fun retiredStructuralAuthorityTypesAreAbsentFromThePublicApi() {
        listOf("AppFunctionClient", "SelectedFunction", "SelectionResult", "RevalidationResult").forEach { retired ->
            assertTrue(runCatching { Class.forName("io.github.ole.agentsdk.api.$retired") }.isFailure)
        }
    }
}
