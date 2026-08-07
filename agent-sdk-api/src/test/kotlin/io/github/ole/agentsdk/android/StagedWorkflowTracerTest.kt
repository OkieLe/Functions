package io.github.ole.agentsdk.android

import android.app.appfunctions.ExecuteAppFunctionResponse
import android.app.appsearch.GenericDocument
import androidx.test.core.app.ApplicationProvider
import io.github.ole.agentsdk.api.discovery.DiscoveryOutcome
import io.github.ole.agentsdk.api.invocation.InvocationOutcome
import io.github.ole.agentsdk.api.invocation.InvocationCode
import io.github.ole.agentsdk.api.model.PortableValue
import io.github.ole.agentsdk.api.preparation.PreparationOutcome
import io.github.ole.agentsdk.api.selection.SelectionOutcome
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

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class StagedWorkflowTracerTest {
    @Test fun issuedDiscoveryChoiceAndPreparedConfirmationDispatchExactlyOnce() = runTest {
        val platform = TestInvocationPlatform()
        val client = platform.client(ApplicationProvider.getApplicationContext())
        val session = (client.discover("com.example.target") as DiscoveryOutcome.Discovered).session
        val choice = (session.choose(session.snapshot.functions.single()) as SelectionOutcome.Chosen).function
        val prepared = (choice.prepare(PortableValue.Object(emptyMap())) as PreparationOutcome.Prepared).invocation
        val other = (choice.prepare(PortableValue.Object(emptyMap())) as PreparationOutcome.Prepared).invocation
        assertNotSame(prepared, other)
        val invocation = async { prepared.invoke() }; yield()
        assertEquals(1, platform.calls)
        platform.succeed(ExecuteAppFunctionResponse(GenericDocument.Builder<GenericDocument.Builder<*>>("n", "id", "s").build()))
        assertTrue(invocation.await() is InvocationOutcome.Success)
        assertEquals(1, platform.calls)
    }

    @Test fun staleIssuedTargetIsRejectedWithoutReplacementDispatch() = runTest {
        val platform = TestInvocationPlatform().apply { fresh = TestInvocationPlatform.Fresh.STALE }
        val client = platform.client(ApplicationProvider.getApplicationContext())
        val session = (client.discover("com.example.target") as DiscoveryOutcome.Discovered).session
        val choice = (session.choose(session.snapshot.functions.single()) as SelectionOutcome.Chosen).function
        val prepared = (choice.prepare(PortableValue.Object(emptyMap())) as PreparationOutcome.Prepared).invocation

        val outcome = prepared.invoke()

        assertEquals(InvocationCode.STALE_SELECTION, (outcome as io.github.ole.agentsdk.api.invocation.InvocationOutcome.LocalRejection).code)
        assertEquals(1, platform.rechecks)
        assertEquals(0, platform.calls)
        assertEquals(null, platform.packageName)
        assertEquals(null, platform.functionId)
    }

    @Test fun copiedSnapshotDescriptorIsRejectedBeforeSelectionResolutionOrDispatch() = runTest {
        val platform = TestInvocationPlatform()
        val client = platform.client(ApplicationProvider.getApplicationContext())
        val session = (client.discover("com.example.target") as DiscoveryOutcome.Discovered).session
        val issued = session.snapshot.functions.single()

        assertEquals(SelectionOutcome.NotIssued, session.choose(issued.copy()))
        assertEquals(0, platform.selectionAttempts)
        assertEquals(0, platform.calls)

        val choice = (session.choose(issued) as SelectionOutcome.Chosen).function
        val prepared = (choice.prepare(PortableValue.Object(emptyMap())) as PreparationOutcome.Prepared).invocation
        val invocation = async { prepared.invoke() }; yield()
        assertEquals(1, platform.selectionAttempts)
        assertEquals(1, platform.calls)
        platform.succeed(ExecuteAppFunctionResponse(GenericDocument.Builder<GenericDocument.Builder<*>>("n", "id", "s").build()))
        assertTrue(invocation.await() is InvocationOutcome.Success)
    }
}
