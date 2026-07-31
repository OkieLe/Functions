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

    @Test fun diagnosticRecordRoundTripsOnlyTheDurableAllowlist() {
        val records = FunctionScope.entries.flatMap { scope ->
            listOf(
                diagnosticRecord(scope, providerOrExceptionDetailAvailable = false),
                diagnosticRecord(scope, providerOrExceptionDetailAvailable = true),
            )
        }

        records.forEach { record ->
            val encoded = json.encodeToString(DiagnosticRecord.serializer(), record)
            assertEquals(record, json.decodeFromString(DiagnosticRecord.serializer(), encoded))
            assertTrue(encoded.contains("providerOrExceptionDetailAvailable"))
            assertFalse(encoded.contains("detail"))
            assertFalse(encoded.contains("payload"))
            assertFalse(encoded.contains("fingerprint"))
        }
        assertEquals(
            setOf(
                "recordId", "packageName", "functionId", "scope", "outcomeCategory", "outcomeCode",
                "terminalCompletedAtEpochMillis", "captureProvenance", "providerOrExceptionDetailAvailable",
            ),
            descriptorElementNames(DiagnosticRecord.serializer().descriptor).toSet(),
        )
        assertEquals(
            listOf("captureProvenance"),
            descriptorElementNames(DiagnosticsConfiguration.serializer().descriptor),
        )
    }

    @Test fun everyInvocationOutcomeFamilyMapsToItsCoarseDiagnosticCategory() {
        val outcomes = listOf(
            InvocationOutcome.Success(ResultEnvelope()),
            InvocationOutcome.LocalRejection(InvocationCode.SELECTION_UNAVAILABLE),
            InvocationOutcome.AvailabilityOrPolicy(InvocationCode.TARGET_UNAVAILABLE),
            InvocationOutcome.ProviderFailure(),
            InvocationOutcome.SystemFailure(),
            InvocationOutcome.UncertainAfterDispatch(),
        )

        assertEquals(
            listOf(
                DiagnosticOutcomeCategory.Success,
                DiagnosticOutcomeCategory.LocalRejection,
                DiagnosticOutcomeCategory.AvailabilityOrPolicy,
                DiagnosticOutcomeCategory.ProviderFailure,
                DiagnosticOutcomeCategory.SystemFailure,
                DiagnosticOutcomeCategory.UncertainAfterDispatch,
            ),
            outcomes.map(::diagnosticOutcomeCategory),
        )
        assertEquals(outcomes.map { it.code }, outcomes.map(::diagnosticInvocationCode))
    }

    @Test fun diagnosticHistoryLimitUsesThePublicViewportNormalizationRule() {
        assertEquals(20, normalizeDiagnosticHistoryLimit(0))
        assertEquals(20, normalizeDiagnosticHistoryLimit(-1))
        assertEquals(1, normalizeDiagnosticHistoryLimit(1))
        assertEquals(20, normalizeDiagnosticHistoryLimit(20))
        assertEquals(100, normalizeDiagnosticHistoryLimit(100))
        assertEquals(100, normalizeDiagnosticHistoryLimit(101))
    }

    @Test fun portableFakeGetsNoOpConfigurationAndEmptyNormalizedHistory() = kotlinx.coroutines.runBlocking {
        val fake = object : AppFunctionClient {
            override suspend fun discover(packageName: String): DiscoveryResult = DiscoveryResult.PackageUnavailable("Unavailable")
            override fun select(snapshot: DiscoveryResult.Success, descriptor: FunctionDescriptor): SelectionResult = SelectionResult.ProvenanceUnavailable
        }

        fake.updateDiagnosticsConfiguration(DiagnosticsConfiguration())
        val defaultViewport = fake.diagnosticHistory()
        val normalizedViewport = fake.diagnosticHistory(101)

        assertEquals(20, defaultViewport.limit)
        assertEquals(100, normalizedViewport.limit)
        assertTrue(defaultViewport.records.isEmpty())
        assertTrue(normalizedViewport.records.isEmpty())
    }

    private fun diagnosticRecord(
        scope: FunctionScope,
        providerOrExceptionDetailAvailable: Boolean,
    ) = DiagnosticRecord(
        recordId = "6b7e2270-32cb-4ca4-94e9-15244172e33e",
        packageName = "com.example.target",
        functionId = "create",
        scope = scope,
        outcomeCategory = DiagnosticOutcomeCategory.Success,
        outcomeCode = InvocationCode.SUCCESS,
        terminalCompletedAtEpochMillis = 1_234L,
        captureProvenance = CaptureProvenance.Disabled,
        providerOrExceptionDetailAvailable = providerOrExceptionDetailAvailable,
    )

    private fun descriptorElementNames(descriptor: kotlinx.serialization.descriptors.SerialDescriptor): List<String> =
        (0 until descriptor.elementsCount).map(descriptor::getElementName)

    private fun selection() = SelectedFunction(
        packageName = "com.example.target",
        functionId = "create",
        scope = FunctionScope.GLOBAL,
        fingerprint = "a".repeat(64),
    )
}
