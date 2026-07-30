package io.github.ole.agentsdk.api

import kotlinx.serialization.json.Json
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertThrows
import org.junit.Assert.assertTrue
import org.junit.Test

class InvocationModelsTest {
    private val json = Json { encodeDefaults = true; classDiscriminator = "type" }

    @Test fun everyClosedOutcomeRoundTripsWithItsStableCode() {
        val diagnostic = ConversionDiagnostic(JsonPointer.root.child("title"), ConversionReason.SCHEMA_MISMATCH)
        val outcomes = listOf<InvocationOutcome>(
            InvocationOutcome.Success(ResultEnvelope(rootLoss = ResultValue.Loss(JsonPointer.root, ConversionReason.ROOT_NOT_OBJECT))),
            InvocationOutcome.LocalRejection(InvocationCode.SELECTION_UNAVAILABLE),
            InvocationOutcome.LocalRejection(InvocationCode.ARGUMENT_REJECTED, diagnostic),
            InvocationOutcome.AvailabilityOrPolicy(InvocationCode.TARGET_UNAVAILABLE),
            InvocationOutcome.ProviderFailure(),
            InvocationOutcome.SystemFailure(),
            InvocationOutcome.UncertainAfterDispatch(),
        )

        outcomes.forEach { outcome ->
            val encoded = json.encodeToString(InvocationOutcome.serializer(), outcome)
            assertEquals(outcome, json.decodeFromString(InvocationOutcome.serializer(), encoded))
            assertTrue(encoded.contains(outcome.code.name))
        }
    }

    @Test fun providerAndSystemOutcomesUseOnlyBoundedCatalogMessages() {
        assertThrows(IllegalArgumentException::class.java) { InvocationOutcome.ProviderFailure(message = "") }
        assertThrows(IllegalArgumentException::class.java) { InvocationOutcome.SystemFailure(message = "x".repeat(161)) }

        val provider = json.encodeToString(InvocationOutcome.serializer(), InvocationOutcome.ProviderFailure())
        val system = json.encodeToString(InvocationOutcome.serializer(), InvocationOutcome.SystemFailure())
        assertTrue(provider.contains("The provider rejected the invocation"))
        assertTrue(system.contains("Invocation is unavailable"))
        assertFalse(provider.contains("Exception"))
        assertFalse(system.contains("Exception"))
    }

    @Test fun portableFakeNeedsNoAndroidDispatcherAndGetsClosedDefault() = kotlinx.coroutines.runBlocking {
        val fake = object : AppFunctionClient {
            override suspend fun discover(packageName: String): DiscoveryResult = DiscoveryResult.PackageUnavailable("Unavailable")
            override fun select(snapshot: DiscoveryResult.Success, descriptor: FunctionDescriptor): SelectionResult = SelectionResult.ProvenanceUnavailable
        }

        val outcome = fake.invoke(selection(), PortableValue.Object(emptyMap()))

        assertEquals(InvocationOutcome.SystemFailure(), outcome)
    }

    private fun selection() = SelectedFunction(
        packageName = "com.example.target",
        functionId = "create",
        scope = FunctionScope.GLOBAL,
        fingerprint = "a".repeat(64),
    )
}
