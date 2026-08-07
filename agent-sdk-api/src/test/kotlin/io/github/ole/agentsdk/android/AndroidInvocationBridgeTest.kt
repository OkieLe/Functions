package io.github.ole.agentsdk.android

import android.app.appfunctions.ExecuteAppFunctionResponse
import android.app.appsearch.GenericDocument
import androidx.test.core.app.ApplicationProvider
import io.github.ole.agentsdk.api.discovery.DiscoveryOutcome
import io.github.ole.agentsdk.api.diagnostics.DiagnosticsConfiguration
import io.github.ole.agentsdk.api.schema.CallableMetadata
import io.github.ole.agentsdk.api.discovery.FunctionDescriptor
import io.github.ole.agentsdk.api.discovery.FunctionScope
import io.github.ole.agentsdk.api.invocation.InvocationCode
import io.github.ole.agentsdk.api.invocation.InvocationOutcome
import io.github.ole.agentsdk.api.schema.MetadataNode
import io.github.ole.agentsdk.api.value.PortableValue
import io.github.ole.agentsdk.api.preparation.PreparationOutcome
import io.github.ole.agentsdk.api.schema.ResponseNode
import io.github.ole.agentsdk.api.invocation.ResultValue
import io.github.ole.agentsdk.api.schema.ScalarKind
import io.github.ole.agentsdk.api.selection.SelectionOutcome
import io.github.ole.agentsdk.android.internal.invocation.AndroidInvocationBridge
import kotlinx.coroutines.async
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.yield
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class AndroidInvocationBridgeTest {
    @Test fun ownershipSourcesPlaceLiveDiscoveryAndInvocationMechanicsWithTheirOwners() {
        val root = executableSource("src/main/kotlin/io/github/ole/agentsdk/android/internal/AndroidSdkClientComposition.kt")
        val authority = executableSource("src/main/kotlin/io/github/ole/agentsdk/android/internal/authority/AndroidDiscoverySupport.kt")
        val invocation = executableSource("src/main/kotlin/io/github/ole/agentsdk/android/internal/invocation/AndroidInvocationBridge.kt")

        assertFalse(root.contains("internal object AndroidDiscoveryPlatformSupport"))
        assertFalse(root.contains("internal object AndroidInvocationBridge"))
        listOf("searchAppFunctions(", "executeAppFunction(", "CancellationSignal", "OutcomeReceiver", "AndroidArgumentEncoder", "AndroidResultDecoder", "AndroidMetadataNormalizer", "ExactRecheck").forEach { mechanic ->
            assertFalse("Composition must not retain $mechanic", root.contains(mechanic))
        }
        assertTrue(authority.contains("internal object AndroidDiscoverySupport"))
        assertTrue(authority.contains("suspend fun recheckExact"))
        assertTrue(authority.contains("searchAppFunctions"))
        assertTrue(authority.contains("rawMetadataBySnapshot"))
        assertFalse(authority.contains("io.github.ole.agentsdk.android.internal.AndroidSdkClientComposition"))
        assertTrue(invocation.contains("internal object AndroidInvocationBridge"))
        assertTrue(invocation.contains("suspend fun invoke"))
        listOf("CancellationSignal", "OutcomeReceiver", "AndroidArgumentEncoder", "AndroidResultDecoder", "executeAppFunction").forEach { mechanic ->
            assertTrue("Invocation owner must retain $mechanic", invocation.contains(mechanic))
        }
        assertFalse(invocation.contains("io.github.ole.agentsdk.android.internal.AndroidSdkClientComposition"))
    }

    @Test fun facadeDelegatesToPrivateCompositionInsteadOfOwningTransportMechanics() {
        val facade = java.io.File("src/main/kotlin/io/github/ole/agentsdk/android/AppFunctionSdk.kt").readText()

        assertTrue(facade.contains("AndroidSdkClientComposition.create"))
        assertFalse(facade.contains("AndroidInvocationBridge"))
        assertFalse(facade.contains("AndroidDiscoverySupport"))
    }

    @Test fun hostFacadeDeclaresOnlyDocumentedCreateOverloads() {
        val exported = AppFunctionSdk::class.java.declaredMethods.filter { java.lang.reflect.Modifier.isPublic(it.modifiers) || java.lang.reflect.Modifier.isProtected(it.modifiers) }.map { "${it.name}(${it.parameterTypes.joinToString { p -> p.name }}): ${it.returnType.name}" }.sorted()
        assertEquals(listOf("create(android.content.Context): io.github.ole.agentsdk.api.AppFunctionSdkClient", "create(android.content.Context, io.github.ole.agentsdk.api.diagnostics.DiagnosticsConfiguration): io.github.ole.agentsdk.api.AppFunctionSdkClient"), exported)
    }

    @Test fun factoryIssuedSelectionDispatchesItsOriginalTargetAndReturnsSuccess() = runTest {
        val platform = TestInvocationPlatform(); val invocation = async { prepared(platform).invoke() }; yield()
        assertEquals(1, platform.rechecks); assertEquals(1, platform.calls)
        assertEquals("com.example.target", platform.packageName); assertEquals("create", platform.functionId)
        platform.succeed(response()); assertTrue(invocation.await() is InvocationOutcome.Success)
    }

    @Test fun staleAndAvailabilityEvidenceNeverDispatches() = runTest {
        listOf(TestInvocationPlatform.Fresh.STALE, TestInvocationPlatform.Fresh.TARGET_DISABLED, TestInvocationPlatform.Fresh.UNSUPPORTED, TestInvocationPlatform.Fresh.NOT_PERMITTED).forEach { fresh ->
            val platform = TestInvocationPlatform().apply { this.fresh = fresh }
            val outcome = prepared(platform).invoke()
            assertEquals(1, platform.rechecks); assertEquals(0, platform.calls)
            assertTrue(outcome is InvocationOutcome.LocalRejection || outcome is InvocationOutcome.AvailabilityOrPolicy)
        }
    }

    @Test fun observerEnvelopeIsPrivateButBehaviorIsObservedThroughFixture() = runTest {
        val platform = TestInvocationPlatform(); val invocation = async { prepared(platform).invoke() }; yield(); platform.succeed(response())
        assertTrue(invocation.await() is InvocationOutcome.Success)
        val observation = platform.terminalObservations.single()
        assertEquals(InvocationCode.SUCCESS, observation.outcomeCode); assertEquals(false, observation.providerOrExceptionDetailAvailable)
    }

    @Test fun documentedFactoriesStillCreatePortableClient() = runTest {
        val context = ApplicationProvider.getApplicationContext<android.content.Context>()
        assertTrue(AppFunctionSdk.create(context) is io.github.ole.agentsdk.api.AppFunctionSdkClient)
        assertEquals(20, AppFunctionSdk.create(context, DiagnosticsConfiguration()).diagnosticHistory().limit)
    }

    @Test fun decodesSingletonReturnedDocumentInsteadOfItsResponseWrapper() {
        val returned = GenericDocument.Builder<GenericDocument.Builder<*>>("n", "result", "TodoQueryResult")
            .setPropertyLong("count", 1L)
            .build()
        val wrapper = GenericDocument.Builder<GenericDocument.Builder<*>>("n", "wrapper", "Response")
            .setPropertyDocument(ExecuteAppFunctionResponse.PROPERTY_RETURN_VALUE, returned)
            .build()
        val descriptor = FunctionDescriptor(
            packageName = "io.github.ole.todo",
            functionId = "searchTodos",
            scope = FunctionScope.GLOBAL,
            enabledAtDiscovery = true,
            fingerprint = "a".repeat(64),
            metadata = CallableMetadata(
                response = ResponseNode(MetadataNode.Object(mapOf("count" to MetadataNode.Scalar(ScalarKind.INTEGER)))),
            ),
        )

        val outcome = AndroidInvocationBridge.decodeSuccess(ExecuteAppFunctionResponse(wrapper), descriptor)

        assertEquals(ResultValue.IntValue(1), outcome.result.payload.fields["count"])
    }

    private suspend fun prepared(platform: TestInvocationPlatform) = run {
        val client = platform.client(ApplicationProvider.getApplicationContext())
        val session = (client.discover("com.example.target") as DiscoveryOutcome.Discovered).session
        val choice = (session.choose(session.snapshot.functions.single()) as SelectionOutcome.Chosen).function
        (choice.prepare(PortableValue.Object(emptyMap())) as PreparationOutcome.Prepared).invocation
    }
    private fun response() = ExecuteAppFunctionResponse(GenericDocument.Builder<GenericDocument.Builder<*>>("n", "id", "s").build())
    private fun executableSource(path: String): String = java.io.File(path).readText()
        .replace(Regex("(?s)/\\*.*?\\*/|//.*?$", setOf(RegexOption.MULTILINE)), "")
        .replace(Regex("\"(?:\\\\.|[^\"])*\""), "\"\"")
}
