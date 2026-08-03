package io.github.ole.agentsdk.android

import android.app.appsearch.GenericDocument
import androidx.test.core.app.ApplicationProvider
import io.github.ole.agentsdk.api.CallableContract
import io.github.ole.agentsdk.api.CallableMetadata
import io.github.ole.agentsdk.api.DiscoveryOutcome
import io.github.ole.agentsdk.api.DiscoveryResult
import io.github.ole.agentsdk.api.FunctionDescriptor
import io.github.ole.agentsdk.api.FunctionScope
import io.github.ole.agentsdk.api.PackageSnapshot
import io.github.ole.agentsdk.api.PortableValue
import io.github.ole.agentsdk.api.PreparationOutcome
import io.github.ole.agentsdk.api.SelectionOutcome
import kotlinx.coroutines.async
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.yield
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotSame
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/** Proves that one host-confirmed prepared authority reaches the exact Android coordinator once. */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class StagedWorkflowTracerTest {
    @Test fun issuedDiscoveryChoiceAndPreparedConfirmationDispatchExactlyOnce() = runTest {
        val platform = TestInvocationPlatform()
        val client = AppFunctionSdk.createStaged(
            ApplicationProvider.getApplicationContext(),
            platform,
        ) { AndroidInvocationTestDiscovery(DiscoveryResult.Success(PackageSnapshot.create(descriptor.packageName, listOf(descriptor))), mapOf(descriptor to TestInvocationPlatform.metadata())) }

        val session = (client.discover(descriptor.packageName) as DiscoveryOutcome.Discovered).session
        val choice = (session.choose(descriptor) as SelectionOutcome.Chosen).function
        val prepared = (choice.prepare(PortableValue.Object(emptyMap())) as PreparationOutcome.Prepared).invocation
        val separatelyPrepared = (choice.prepare(PortableValue.Object(emptyMap())) as PreparationOutcome.Prepared).invocation

        assertEquals(descriptor, prepared.confirmation.descriptor)
        assertNotSame("Each confirmation issues a distinct one-shot capability", prepared, separatelyPrepared)
        val invocation = async { prepared.invoke() }
        yield()
        assertEquals(1, platform.calls)
        platform.succeed(
            android.app.appfunctions.ExecuteAppFunctionResponse(
                GenericDocument.Builder<GenericDocument.Builder<*>>("namespace", "id", "schema").build(),
            ),
        )
        assertTrue(invocation.await() is io.github.ole.agentsdk.api.InvocationOutcome.Success)
        assertEquals(1, platform.calls)
    }

    private companion object {
        val descriptor: FunctionDescriptor = FunctionDescriptor.fromContract(
            CallableContract("com.example.target", "create", FunctionScope.GLOBAL, true, CallableMetadata()),
        )
    }
}
