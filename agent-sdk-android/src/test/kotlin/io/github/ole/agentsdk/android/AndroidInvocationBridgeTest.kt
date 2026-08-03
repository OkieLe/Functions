package io.github.ole.agentsdk.android

import io.github.ole.agentsdk.api.InvocationOutcome
import io.github.ole.agentsdk.api.InvocationCode
import io.github.ole.agentsdk.api.PortableValue
import io.github.ole.agentsdk.api.CallableContract
import io.github.ole.agentsdk.api.CaptureProvenance
import io.github.ole.agentsdk.api.CallableMetadata
import io.github.ole.agentsdk.api.DiagnosticsConfiguration
import io.github.ole.agentsdk.api.FunctionDescriptor
import io.github.ole.agentsdk.api.FunctionScope
import io.github.ole.agentsdk.api.MetadataNode
import io.github.ole.agentsdk.api.ResponseNode
import io.github.ole.agentsdk.api.ResultValue
import io.github.ole.agentsdk.api.ScalarKind
import io.github.ole.agentsdk.android.internal.AndroidInvocationBridge
import io.github.ole.agentsdk.android.internal.DiagnosticHistoryStorage
import android.app.appfunctions.ExecuteAppFunctionResponse
import android.app.appsearch.GenericDocument
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.async
import kotlinx.coroutines.yield
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.util.UUID

/**
 * Tracer contract: the production client exposes one portable invocation operation and returns
 * a portable success envelope. Platform callback wiring is exercised by the implementation's
 * focused regression suite as the bridge becomes available.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
@OptIn(ExperimentalCoroutinesApi::class)
class AndroidInvocationBridgeTest {
    @Test fun hostFacadeDeclaresOnlyDocumentedCreateOverloads() {
        val exported = AppFunctionSdk::class.java.declaredMethods
            .filter { java.lang.reflect.Modifier.isPublic(it.modifiers) || java.lang.reflect.Modifier.isProtected(it.modifiers) }
            .map { method ->
                "${method.name}(${method.parameterTypes.joinToString { it.name }}): ${method.returnType.name}"
            }
            .sorted()

        assertEquals(
            listOf(
                "create(android.content.Context): io.github.ole.agentsdk.api.AppFunctionSdkClient",
                "create(android.content.Context, io.github.ole.agentsdk.api.DiagnosticsConfiguration): io.github.ole.agentsdk.api.AppFunctionSdkClient",
            ),
            exported,
        )
    }


    @Test fun factoryIssuedSelectionDispatchesOnlyItsOriginalTargetAndReturnsCallbackSuccess() = runTest {
        val platform = TestInvocationPlatform()
        val client = AppFunctionSdk.create(
            androidx.test.core.app.ApplicationProvider.getApplicationContext(),
            platform,
            testDiscovery(platform),
        )
        val discovery = client.discover("com.example.target") as io.github.ole.agentsdk.api.DiscoveryResult.Success
        val descriptor = discovery.snapshot.functions.single()
        val selection = (client.select(discovery, descriptor) as LegacySelection.Selected).selection

        val invocation = async { client.invoke(selection, PortableValue.Object(emptyMap())) }
        yield()

        assertEquals(1, platform.calls)
        assertEquals(selection.packageName, platform.packageName)
        assertEquals(selection.functionId, platform.functionId)
        assertTrue(platform.signal != null)
        assertTrue(platform.callback != null)
        assertTrue(platform.scheduler.scheduled != null)
        platform.succeed(successResponse())
        assertTrue(invocation.await() is InvocationOutcome.Success)
    }

    @Test fun staleFreshEvidenceNeverDispatchesOrSubstitutesTarget() = runTest {
        val cases = listOf(
            "disappeared" to ExactRecheck.Stale,
            "duplicate" to ExactRecheck.Stale,
            "malformed" to ExactRecheck.Stale,
            "identity changed" to ExactRecheck.Stale,
            "schema changed" to ExactRecheck.Stale,
            "enabled state changed" to ExactRecheck.Stale,
            "scope changed" to ExactRecheck.Stale,
        )
        cases.forEach { (_, fresh) ->
            val platform = TestInvocationPlatform().apply { this.fresh = fresh }
            val client = clientFor(platform)
            val discovery = client.discover("com.example.target") as io.github.ole.agentsdk.api.DiscoveryResult.Success
            val selected = (client.select(discovery, discovery.snapshot.functions.single()) as LegacySelection.Selected).selection

            val outcome = client.invoke(selected, PortableValue.Object(emptyMap()))

            assertEquals(InvocationOutcome.LocalRejection::class, outcome::class)
            assertEquals(InvocationCode.STALE_SELECTION, outcome.code)
            assertEquals(0, platform.calls)
            assertEquals(null, platform.packageName)
            assertEquals(null, platform.functionId)
        }
    }

    @Test fun availabilityFreshEvidenceNeverDispatchesOrSubstitutesTarget() = runTest {
        val cases = listOf(
            ExactRecheck.Availability(InvocationCode.TARGET_DISABLED) to InvocationOutcome.AvailabilityOrPolicy::class,
            ExactRecheck.Availability(InvocationCode.UNSUPPORTED_PLATFORM) to InvocationOutcome.AvailabilityOrPolicy::class,
            ExactRecheck.Availability(InvocationCode.EXECUTION_NOT_PERMITTED) to InvocationOutcome.AvailabilityOrPolicy::class,
            ExactRecheck.Availability(InvocationCode.PACKAGE_UNAVAILABLE) to InvocationOutcome.AvailabilityOrPolicy::class,
        )
        cases.forEach { (fresh, outcomeType) ->
            val platform = TestInvocationPlatform().apply { this.fresh = fresh }
            val client = clientFor(platform)
            val discovery = client.discover("com.example.target") as io.github.ole.agentsdk.api.DiscoveryResult.Success
            val selected = (client.select(discovery, discovery.snapshot.functions.single()) as LegacySelection.Selected).selection

            val outcome = client.invoke(selected, PortableValue.Object(emptyMap()))

            assertEquals(outcomeType, outcome::class)
            assertEquals(0, platform.calls)
            assertEquals(null, platform.packageName)
            assertEquals(null, platform.functionId)
        }
    }

    @Test fun malformedForeignAndInvalidInputsHaveZeroDispatches() = runTest {
        val platform = TestInvocationPlatform()
        val client = clientFor(platform)
        val discovery = client.discover("com.example.target") as io.github.ole.agentsdk.api.DiscoveryResult.Success
        val selected = (client.select(discovery, discovery.snapshot.functions.single()) as LegacySelection.Selected).selection

        platform.fresh = ExactRecheck.Stale
        val stale = client.invoke(selected, PortableValue.Object(emptyMap())) as InvocationOutcome.LocalRejection
        assertEquals(InvocationCode.STALE_SELECTION, stale.code)
        assertEquals(0, platform.calls)

        val foreign = selected.copy(packageName = "com.example.replacement", functionId = "createReplacement")
        assertEquals(InvocationOutcome.LocalRejection::class, client.invoke(foreign, PortableValue.Object(emptyMap()))::class)
        assertEquals(0, platform.calls)

        platform.fresh = ExactRecheck.Confirmed
        val invalid = client.invoke(selected, PortableValue.Object(mapOf("replacement" to PortableValue.StringValue("no"))))
        assertEquals(InvocationOutcome.LocalRejection::class, invalid::class)
        assertEquals(0, platform.calls)
        assertEquals(null, platform.packageName)
    }

    @Test fun executorThrowAfterDispatchBoundaryIsOneCorrelatedUncertainAttempt() = runTest {
        val platform = TestInvocationPlatform().apply { throwBeforeReturn = true }
        val client = clientFor(platform)
        val discovery = client.discover("com.example.target") as io.github.ole.agentsdk.api.DiscoveryResult.Success
        val selected = (client.select(discovery, discovery.snapshot.functions.single()) as LegacySelection.Selected).selection

        val outcome = client.invoke(selected, PortableValue.Object(emptyMap()))

        assertEquals(1, platform.calls)
        assertEquals(InvocationOutcome.UncertainAfterDispatch::class, outcome::class)
        assertEquals(InvocationCode.POST_DISPATCH_EXCEPTION, (outcome as InvocationOutcome.UncertainAfterDispatch).code)
        assertTrue(outcome.diagnosticCorrelationId.isNotBlank())
    }

    @Test fun factoryClientExposesOnlyTheStagedFacade() = runTest {
        val client = AppFunctionSdk.create(androidx.test.core.app.ApplicationProvider.getApplicationContext())

        assertTrue(client is io.github.ole.agentsdk.api.AppFunctionSdkClient)
    }

    @Test fun terminalProviderErrorsUseClosedCatalogInsteadOfPlatformText() {
        val outcome = AndroidInvocationBridge.providerFailureForCode(
            android.app.appfunctions.AppFunctionException.ERROR_DENIED,
        )

        assertEquals(InvocationCode.PROVIDER_PERMISSION_REQUIRED, outcome.code)
        assertEquals("The provider requires permission to complete the invocation", outcome.message)
        assertTrue(!outcome.message.contains("provider-secret"))
    }

    @Test fun terminalTimeoutUsesDedicatedUncertainCode() {
        assertEquals(
            InvocationCode.TERMINAL_TIMEOUT,
            AndroidInvocationBridge.terminalTimeout().code,
        )
    }

    @Test fun terminalObserverReceivesOnlyOneSafeEnvelopeFromTheWinningCallback() = runTest {
        val platform = TestInvocationPlatform()
        val observed = mutableListOf<AndroidInvocationBridge.TerminalObservation>()
        val invocation = async {
            AndroidInvocationBridge.invoke(
                selection = selection(),
                rawMetadata = TestInvocationPlatform.metadata(),
                descriptor = descriptor(),
                arguments = PortableValue.Object(emptyMap()),
                executor = platform.executor(),
                scheduler = platform.scheduler,
                terminalObserver = AndroidInvocationBridge.TerminalObserver { observed += it },
            )
        }
        yield()

        platform.succeed(successResponse())
        platform.fail(android.app.appfunctions.AppFunctionException.ERROR_SYSTEM_ERROR)

        assertTrue(invocation.await() is InvocationOutcome.Success)
        assertEquals(1, platform.calls)
        assertEquals(1, observed.size)
        assertEquals(FunctionScope.GLOBAL, observed.single().scope)
        assertEquals(false, observed.single().providerOrExceptionDetailAvailable)
    }

    @Test fun terminalObserverFailureDoesNotChangeTheSingleDispatchOrOutcome() = runTest {
        val platform = TestInvocationPlatform()
        val invocation = async {
            AndroidInvocationBridge.invoke(
                selection = selection(), rawMetadata = TestInvocationPlatform.metadata(), descriptor = descriptor(),
                arguments = PortableValue.Object(emptyMap()), executor = platform.executor(), scheduler = platform.scheduler,
                terminalObserver = AndroidInvocationBridge.TerminalObserver { throw IllegalStateException("storage unavailable") },
            )
        }
        yield()

        platform.succeed(successResponse())

        assertTrue(invocation.await() is InvocationOutcome.Success)
        assertEquals(1, platform.calls)
    }

    @Test fun terminalWinnerCapturesOnlyEnabledSuccessfulBoundedPayloadPairs() = runTest {
        val platform = TestInvocationPlatform()
        val observations = mutableListOf<AndroidInvocationBridge.TerminalObservation>()
        val invocation = async {
            AndroidInvocationBridge.invoke(
                selection = selection(), rawMetadata = TestInvocationPlatform.metadata(), descriptor = descriptor(),
                arguments = PortableValue.Object(emptyMap()), executor = platform.executor(), scheduler = platform.scheduler,
                terminalObserver = AndroidInvocationBridge.TerminalObserver { observations += it },
                capturePlan = AndroidInvocationBridge.CapturePlan(true, 64 * 1024, "{\"request\":true}", false),
            )
        }
        yield()
        platform.succeed(successResponse())

        assertTrue(invocation.await() is InvocationOutcome.Success)
        assertEquals(1, platform.calls)
        assertEquals(CaptureProvenance.Captured, observations.single().captureProvenance)
        assertEquals("{\"request\":true}", observations.single().requestPayloadJson)
        assertTrue(observations.single().resultPayloadJson != null)
    }

    @Test fun terminalWinnerNeverCapturesPayloadsForDisabledOrFailedAttempts() = runTest {
        val platform = TestInvocationPlatform()
        val observations = mutableListOf<AndroidInvocationBridge.TerminalObservation>()
        val invocation = async {
            AndroidInvocationBridge.invoke(
                selection = selection(), rawMetadata = TestInvocationPlatform.metadata(), descriptor = descriptor(),
                arguments = PortableValue.Object(emptyMap()), executor = platform.executor(), scheduler = platform.scheduler,
                terminalObserver = AndroidInvocationBridge.TerminalObserver { observations += it },
                capturePlan = AndroidInvocationBridge.CapturePlan(true, 64 * 1024, "{\"request\":true}", false),
            )
        }
        yield()
        platform.fail(android.app.appfunctions.AppFunctionException.ERROR_SYSTEM_ERROR)

        assertEquals(InvocationOutcome.ProviderFailure::class, invocation.await()::class)
        assertEquals(1, platform.calls)
        assertEquals(CaptureProvenance.SafelySkipped, observations.single().captureProvenance)
        assertEquals(null, observations.single().requestPayloadJson)
        assertEquals(null, observations.single().resultPayloadJson)
    }

    @Test fun successfulCaptureStillUsesOneTerminalObservationForHistoryEnvelope() = runTest {
        val platform = TestInvocationPlatform()
        val observations = mutableListOf<AndroidInvocationBridge.TerminalObservation>()
        val invocation = async {
            AndroidInvocationBridge.invoke(
                selection = selection(), rawMetadata = TestInvocationPlatform.metadata(), descriptor = descriptor(),
                arguments = PortableValue.Object(emptyMap()), executor = platform.executor(), scheduler = platform.scheduler,
                terminalObserver = AndroidInvocationBridge.TerminalObserver { observations += it },
                capturePlan = AndroidInvocationBridge.CapturePlan(true, 64 * 1024, "{\"request\":true}", false),
            )
        }
        yield()
        platform.succeed(successResponse())

        assertTrue(invocation.await() is InvocationOutcome.Success)
        assertEquals(1, platform.calls)
        assertEquals(1, observations.size)
        assertEquals(CaptureProvenance.Captured, observations.single().captureProvenance)
    }

    @Test fun heldInvocationKeepsStartTimePolicyWhileLaterInvocationCapturesThroughDurableHistory() = runTest {
        val context = androidx.test.core.app.ApplicationProvider.getApplicationContext<android.content.Context>()
        val databaseName = "diagnostic-policy-transition-${UUID.randomUUID()}.db"
        val storage = DiagnosticHistoryStorage.open(context, databaseName)
        val platform = TestInvocationPlatform()
        val diagnosticWork = Channel<Unit>(capacity = 2)
        val client = AppFunctionSdk.createForDiagnostics(
            context = context,
            dependencies = platform,
            testDiscovery = testDiscovery(platform),
            configuration = DiagnosticsConfiguration(),
            diagnosticStorage = { storage },
            diagnosticDispatcher = StandardTestDispatcher(testScheduler),
            onDiagnosticWorkSettled = { diagnosticWork.trySend(Unit) },
        )
        try {
            val discovery = client.discover("com.example.target") as io.github.ole.agentsdk.api.DiscoveryResult.Success
            val selected = (client.select(discovery, discovery.snapshot.functions.single()) as LegacySelection.Selected).selection

            val first = async { client.invoke(selected, PortableValue.Object(emptyMap())) }
            advanceUntilIdle()
            assertEquals(1, platform.calls)

            client.updateDiagnosticsConfiguration(DiagnosticsConfiguration(captureEnabled = true, sharedPayloadByteLimit = 1_024))
            platform.succeed(successResponse())
            assertTrue(first.await() is InvocationOutcome.Success)
            advanceUntilIdle()
            diagnosticWork.receive()

            val second = async { client.invoke(selected, PortableValue.Object(emptyMap())) }
            advanceUntilIdle()
            assertEquals(2, platform.calls)
            platform.succeed(successResponse())
            assertTrue(second.await() is InvocationOutcome.Success)
            advanceUntilIdle()
            diagnosticWork.receive()

            val records = client.diagnosticHistory(10).records
            assertEquals(2, records.size)
            val firstRecord = records.single { it.requestPayloadJson == null && it.captureProvenance == CaptureProvenance.Disabled }
            assertEquals(null, firstRecord.resultPayloadJson)
            val secondRecord = records.single { it.captureProvenance == CaptureProvenance.Captured }
            assertTrue(secondRecord.requestPayloadJson != null)
            assertTrue(secondRecord.resultPayloadJson != null)
            assertEquals(2, platform.calls)
        } finally {
            storage.close()
            diagnosticWork.close()
            context.deleteDatabase(databaseName)
        }
    }

    @Test fun successfulCallbackKeepsPhase13LossInsidePortableSuccess() {
        val result = ExecuteAppFunctionResponse(
            GenericDocument.Builder<GenericDocument.Builder<*>>("namespace", "id", "schema")
                .setPropertyString(ExecuteAppFunctionResponse.PROPERTY_RETURN_VALUE, "not-an-object")
                .build(),
        )

        val outcome = AndroidInvocationBridge.decodeSuccess(result, descriptor())

        assertEquals(
            ResultValue.Loss::class,
            outcome.result.payload.fields.getValue(ExecuteAppFunctionResponse.PROPERTY_RETURN_VALUE)::class,
        )
    }

    @Test
    fun portableFakeReceivesClosedDefaultInvocationOutcome() = runTest {
        val client = object : LegacyAndroidClient {
            override suspend fun discover(packageName: String) = io.github.ole.agentsdk.api.DiscoveryResult.PackageUnavailable("Unavailable")
            override fun select(snapshot: io.github.ole.agentsdk.api.DiscoveryResult.Success, descriptor: io.github.ole.agentsdk.api.FunctionDescriptor) = LegacySelection.NotIssued
        }
        val outcome = client.invoke(
            selection = selection(),
            arguments = PortableValue.Object(emptyMap()),
        )

        assertTrue(outcome is InvocationOutcome.SystemFailure)
        assertEquals(InvocationCode.PRE_DISPATCH_SYSTEM_ERROR, (outcome as InvocationOutcome.SystemFailure).code)
    }

    private fun selection() = IssuedSelection(
        packageName = "com.example.target",
        functionId = "create",
        scope = io.github.ole.agentsdk.api.FunctionScope.GLOBAL,
        enabledAtIssue = true,
        fingerprint = "a".repeat(64),
    )

    private fun descriptor(): FunctionDescriptor = FunctionDescriptor.fromContract(
        CallableContract(
            packageName = "com.example.target",
            functionId = "create",
            scope = FunctionScope.GLOBAL,
            enabledAtDiscovery = true,
            metadata = CallableMetadata(response = ResponseNode(MetadataNode.Object(mapOf("name" to MetadataNode.Scalar(ScalarKind.STRING)), emptySet()))),
        ),
    )

    private fun testDiscovery(platform: TestInvocationPlatform): suspend (String) -> AndroidInvocationTestDiscovery = { packageName ->
        val descriptor = FunctionDescriptor.fromContract(
            CallableContract(
                packageName = packageName,
                functionId = "create",
                scope = FunctionScope.GLOBAL,
                enabledAtDiscovery = true,
                metadata = CallableMetadata(),
            ),
        )
        AndroidInvocationTestDiscovery(
            io.github.ole.agentsdk.api.DiscoveryResult.Success(
                io.github.ole.agentsdk.api.PackageSnapshot.create(packageName, listOf(descriptor), emptyList()),
            ),
            mapOf(descriptor to TestInvocationPlatform.metadata()),
        )
    }

    private fun clientFor(platform: TestInvocationPlatform) = AppFunctionSdk.create(
        androidx.test.core.app.ApplicationProvider.getApplicationContext(), platform, testDiscovery(platform),
    )

    private fun successResponse() = ExecuteAppFunctionResponse(
        GenericDocument.Builder<GenericDocument.Builder<*>>("namespace", "id", "schema").build(),
    )
}
