package io.github.ole.agentsdk.android

import android.app.appfunctions.ExecuteAppFunctionResponse
import android.app.appsearch.GenericDocument
import androidx.test.core.app.ApplicationProvider
import io.github.ole.agentsdk.api.diagnostics.DiagnosticHistoryQuery
import io.github.ole.agentsdk.api.diagnostics.DiagnosticHistoryResult
import io.github.ole.agentsdk.api.diagnostics.DiagnosticsConfiguration
import io.github.ole.agentsdk.api.discovery.DiscoveryOutcome
import io.github.ole.agentsdk.api.invocation.InvocationOutcome
import io.github.ole.agentsdk.api.value.PortableValue
import io.github.ole.agentsdk.api.preparation.PreparationOutcome
import io.github.ole.agentsdk.api.selection.SelectionOutcome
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

    @Test fun failingDiagnosticStoreOpenDoesNotChangeFullTerminalOutcomeOrDispatch() = runTest {
        assertFailingDiagnosticsPreserveOutcome { platform, context ->
            platform.client(
                context = context,
                diagnosticsConfiguration = DiagnosticsConfiguration(namespace = "durable/failing-store-open"),
                failDiagnosticStoreOpen = true,
            )
        }
    }

    @Test fun failingDiagnosticStoreAppendDoesNotChangeFullTerminalOutcomeOrDispatch() = runTest {
        assertFailingDiagnosticsPreserveOutcome { platform, context ->
            platform.client(
                context = context,
                diagnosticsConfiguration = DiagnosticsConfiguration(namespace = "durable/failing-store-append"),
                failDiagnosticStoreAppend = true,
            )
        }
    }

    private suspend fun assertFailingDiagnosticsPreserveOutcome(
        createFailingClient: (TestInvocationPlatform, android.content.Context) -> io.github.ole.agentsdk.api.AppFunctionSdkClient,
    ) {
        val context = ApplicationProvider.getApplicationContext<android.content.Context>()
        val control = TestInvocationPlatform()
        val controlClient = control.client(context)
        val controlOutcome = control.invokePrepared(controlClient)

        val enabled = TestInvocationPlatform()
        val enabledClient = createFailingClient(enabled, context)
        val enabledOutcome = enabled.invokePrepared(enabledClient)

        // InvocationOutcome is a closed set of data classes. Structural equality therefore
        // covers the subtype, code, nested payload, and any diagnostic correlation ID.
        assertEquals(controlOutcome, enabledOutcome)
        assertEquals(controlOutcome.code, enabledOutcome.code)
        assertEquals(1, control.calls)
        assertEquals(1, enabled.calls)
        enabled.awaitDiagnosticsIdle()
        assertEquals(DiagnosticHistoryResult.Unavailable, enabledClient.diagnosticHistory(DiagnosticHistoryQuery()))
        controlClient.close()
        enabledClient.close()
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
        val choice = (session.choose(session.snapshot.functions.single()) as SelectionOutcome.Chosen).function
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
        val choice = (session.choose(session.snapshot.functions.single()) as SelectionOutcome.Chosen).function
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
