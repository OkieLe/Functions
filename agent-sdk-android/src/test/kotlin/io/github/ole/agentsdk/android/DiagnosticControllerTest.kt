package io.github.ole.agentsdk.android

import androidx.test.core.app.ApplicationProvider
import io.github.ole.agentsdk.api.DiagnosticHistoryQuery
import io.github.ole.agentsdk.api.DiagnosticHistoryResult
import io.github.ole.agentsdk.api.DiagnosticsConfiguration
import io.github.ole.agentsdk.api.InvocationCode
import io.github.ole.agentsdk.android.internal.diagnostics.DiagnosticController
import io.github.ole.agentsdk.android.internal.diagnostics.TerminalDiagnostic
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Assert.assertNull
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class DiagnosticControllerTest {
    @Test fun disabledControllerIsUnavailableAndNeverOpensStore() = runTest {
        val controller = DiagnosticController(ApplicationProvider.getApplicationContext(), DiagnosticsConfiguration())

        assertEquals(DiagnosticHistoryResult.Unavailable, controller.history(DiagnosticHistoryQuery()))
        assertEquals(0, controller.storeOpenCountForTest)
        controller.close()
    }

    @Test fun enabledControllerPersistsOneFixedRedactedTerminal() = runTest {
        val controller = DiagnosticController(
            ApplicationProvider.getApplicationContext(),
            DiagnosticsConfiguration(namespace = "test/client"),
        )

        controller.observeTerminal(
            controller.routeSnapshot(),
            TerminalDiagnostic(
                correlationId = "correlation-1",
                packageName = "com.example.target",
                functionId = "create",
                outcomeCode = InvocationCode.SUCCESS,
                completedAtEpochMillis = 100L,
            ),
        )
        controller.awaitIdleForTest()

        val page = controller.history(DiagnosticHistoryQuery()) as DiagnosticHistoryResult.Page
        assertEquals(listOf("correlation-1"), page.records.map { it.correlationId })
        assertTrue(page.records.single().diagnosticMessage.isNotBlank())
        controller.close()
    }

    @Test fun reconfigurationRoutesOnlyFutureRecordsAndCloseIsBounded() = runTest {
        val controller = DiagnosticController(ApplicationProvider.getApplicationContext(), DiagnosticsConfiguration("test/first"))
        val firstRoute = controller.routeSnapshot()
        controller.reconfigure(DiagnosticsConfiguration("test/second"))
        controller.observeTerminal(firstRoute, TerminalDiagnostic("old", "pkg", "first", InvocationCode.SUCCESS, 1L))
        controller.observeTerminal(controller.routeSnapshot(), TerminalDiagnostic("new", "pkg", "second", InvocationCode.SUCCESS, 2L))
        controller.awaitIdleForTest()

        assertEquals(listOf("new"), (controller.history(DiagnosticHistoryQuery()) as DiagnosticHistoryResult.Page).records.map { it.correlationId })
        val started = System.nanoTime(); controller.close()
        assertTrue((System.nanoTime() - started) / 1_000_000L <= 250L)
    }
}
