package io.github.ole.agentsdk.android

import android.app.appfunctions.ExecuteAppFunctionResponse
import android.app.appsearch.GenericDocument
import androidx.test.core.app.ApplicationProvider
import io.github.ole.agentsdk.api.DiagnosticHistoryQuery
import io.github.ole.agentsdk.api.DiagnosticHistoryResult
import io.github.ole.agentsdk.api.DiagnosticsConfiguration
import io.github.ole.agentsdk.api.DiscoveryOutcome
import io.github.ole.agentsdk.api.InvocationOutcome
import io.github.ole.agentsdk.api.PortableValue
import io.github.ole.agentsdk.api.PreparationOutcome
import io.github.ole.agentsdk.api.SelectionOutcome
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.withTimeout
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.yield
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class DurableDiagnosticsInvocationTest {
    @Test fun terminalDiagnosticsAreFixedRedactedAndFailOpen() = runTest {
        val context = ApplicationProvider.getApplicationContext<android.content.Context>()
        val platform = TestInvocationPlatform()
        val client = platform.client(
            context = context,
            diagnosticsConfiguration = DiagnosticsConfiguration(namespace = "durable/release-redaction"),
        )

        val outcome = platform.invokePrepared(client)
        platform.awaitDiagnosticsIdle()
        val record = (client.diagnosticHistory(DiagnosticHistoryQuery()) as DiagnosticHistoryResult.Page).records.single()

        assertTrue(outcome is InvocationOutcome.Success)
        assertEquals(1, platform.calls)
        assertEquals("SUCCESS", record.diagnosticCode)
        assertEquals("Terminal invocation recorded: SUCCESS", record.diagnosticMessage)
        assertTrue(!record.diagnosticMessage.contains("test provider failure", ignoreCase = true))
        assertTrue(record.correlationId.isNotBlank())
        client.close()
    }

    @Test fun failingEnabledDiagnosticsDoNotChangeStagedTerminalOutcomeOrDispatch() = runTest {
        val context = ApplicationProvider.getApplicationContext<android.content.Context>()
        val control = TestInvocationPlatform()
        val controlOutcome = control.invokePrepared(control.client(context))

        val enabled = TestInvocationPlatform()
        val enabledClient = enabled.client(
            context = context,
            diagnosticsConfiguration = DiagnosticsConfiguration(namespace = "durable/failing-store"),
            failDiagnosticStoreOpen = true,
        )
        val enabledOutcome = enabled.invokePrepared(enabledClient)

        assertEquals(controlOutcome::class, enabledOutcome::class)
        assertEquals(1, control.calls)
        assertEquals(1, enabled.calls)
        enabled.awaitDiagnosticsIdle()
        assertEquals(DiagnosticHistoryResult.Unavailable, enabledClient.diagnosticHistory(DiagnosticHistoryQuery()))
    }

    @Test fun closingEnabledClientDuringStagedInvocationDoesNotChangeItsTerminalOutcomeOrDispatch() = runTest {
        val context = ApplicationProvider.getApplicationContext<android.content.Context>()
        val control = TestInvocationPlatform()
        val controlOutcome = control.invokePrepared(control.client(context))

        val enabled = TestInvocationPlatform()
        val client = enabled.client(
            context = context,
            diagnosticsConfiguration = DiagnosticsConfiguration(namespace = "durable/close-race"),
        )
        val session = (client.discover("com.example.target") as DiscoveryOutcome.Discovered).session
        val choice = (session.choose(TestInvocationPlatform.defaultDescriptor()) as SelectionOutcome.Chosen).function
        val prepared = (choice.prepare(PortableValue.Object(emptyMap())) as PreparationOutcome.Prepared).invocation

        coroutineScope {
            val invocation = async { prepared.invoke() }
            yield()
            assertEquals(1, enabled.calls)
            withTimeout(300) { client.close() }
            enabled.succeed(successResponse())
            val enabledOutcome = invocation.await()

            assertEquals(controlOutcome::class, enabledOutcome::class)
            assertEquals(1, enabled.calls)
        }
    }

    private suspend fun TestInvocationPlatform.invokePrepared(client: io.github.ole.agentsdk.api.AppFunctionSdkClient): InvocationOutcome {
        val session = (client.discover("com.example.target") as DiscoveryOutcome.Discovered).session
        val choice = (session.choose(TestInvocationPlatform.defaultDescriptor()) as SelectionOutcome.Chosen).function
        val prepared = (choice.prepare(PortableValue.Object(emptyMap())) as PreparationOutcome.Prepared).invocation
        return coroutineScope {
            val invocation = async { prepared.invoke() }
            yield()
            assertEquals(1, calls)
            succeed(successResponse())
            invocation.await().also { assertTrue(it is InvocationOutcome.Success) }
        }
    }

    private fun successResponse() = ExecuteAppFunctionResponse(
        GenericDocument.Builder<GenericDocument.Builder<*>>("n", "id", "s").build(),
    )
}
