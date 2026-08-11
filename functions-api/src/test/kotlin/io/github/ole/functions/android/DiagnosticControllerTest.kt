package io.github.ole.functions.android

import androidx.test.core.app.ApplicationProvider
import io.github.ole.functions.api.diagnostics.DiagnosticHistoryQuery
import io.github.ole.functions.api.diagnostics.DiagnosticHistoryResult
import io.github.ole.functions.api.diagnostics.DiagnosticsConfiguration
import io.github.ole.functions.api.invocation.InvocationCode
import io.github.ole.functions.android.internal.diagnostics.DiagnosticController
import io.github.ole.functions.android.internal.diagnostics.DiagnosticStore
import io.github.ole.functions.android.internal.diagnostics.TerminalDiagnostic
import android.content.Context
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.CompletableDeferred
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.util.UUID

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class DiagnosticControllerTest {
    @Test fun diagnosticRouteSnapshotCarriesItsConfigurationGeneration() = runTest {
        val controller = DiagnosticController(
            ApplicationProvider.getApplicationContext(),
            DiagnosticsConfiguration("test/generation"),
        )

        val route = checkNotNull(controller.routeSnapshot())
        assertTrue(route.javaClass.declaredFields.any { it.name == "generation" })
        controller.close()
    }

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

    @Test fun delayedOldGenerationAppendFailureDoesNotDisableRecoveredRoute() = runTest {
        val oldAppendHeld = CompletableDeferred<Unit>()
        val releaseOldAppend = CompletableDeferred<Unit>()
        var firstAppend = true
        val controller = DiagnosticController(
            ApplicationProvider.getApplicationContext(),
            DiagnosticsConfiguration("test/generation-old"),
            testHooks = DiagnosticController.TestHooks(
                beforeAppend = {
                    if (firstAppend) {
                        oldAppendHeld.complete(Unit)
                        releaseOldAppend.await()
                    }
                },
                appendFailure = {
                    if (firstAppend) {
                        firstAppend = false
                        IllegalStateException("held old generation append failure")
                    } else null
                },
            ),
        )

        controller.observeTerminal(controller.routeSnapshot(), TerminalDiagnostic("old", "pkg", "first", InvocationCode.SUCCESS, 1L))
        oldAppendHeld.await()
        controller.reconfigure(DiagnosticsConfiguration("test/generation-new"))
        releaseOldAppend.complete(Unit)
        controller.observeTerminal(controller.routeSnapshot(), TerminalDiagnostic("new", "pkg", "second", InvocationCode.SUCCESS, 2L))
        controller.awaitIdleForTest()

        assertEquals(listOf("new"), (controller.history(DiagnosticHistoryQuery()) as DiagnosticHistoryResult.Page).records.map { it.correlationId })
        controller.close()
    }

    @Test fun storageFailureIsUnavailableUntilExplicitReconfiguration() = runTest {
        var failStoreOpen = true
        val databaseName = "diagnostic-recovery-${UUID.randomUUID()}.db"
        val context = ApplicationProvider.getApplicationContext<Context>()
        val controller = DiagnosticController(
            context,
            DiagnosticsConfiguration("test/failure"),
            storeFactory = {
                if (failStoreOpen) error("sensitive write detail must not escape")
                DiagnosticStore.open(context, databaseName)
            },
        )

        assertEquals(DiagnosticHistoryResult.Unavailable, controller.history(DiagnosticHistoryQuery()))
        controller.observeTerminal(controller.routeSnapshot(), TerminalDiagnostic("ignored", "pkg", "create", InvocationCode.SUCCESS, 1L))
        controller.awaitIdleForTest()
        failStoreOpen = false
        controller.reconfigure(DiagnosticsConfiguration("test/recovered"))
        controller.observeTerminal(controller.routeSnapshot(), TerminalDiagnostic("saved", "pkg", "create", InvocationCode.SUCCESS, 2L))
        controller.awaitIdleForTest()

        assertEquals(listOf("saved"), (controller.history(DiagnosticHistoryQuery()) as DiagnosticHistoryResult.Page).records.map { it.correlationId })
        controller.close(); context.deleteDatabase(databaseName)
    }

    @Test fun persistedRecordUsesOnlyFixedRedaction() = runTest {
        val controller = DiagnosticController(ApplicationProvider.getApplicationContext(), DiagnosticsConfiguration("test/redaction"))
        controller.observeTerminal(controller.routeSnapshot(), TerminalDiagnostic("correlation", "pkg", "create", InvocationCode.SUCCESS, 1L))
        controller.awaitIdleForTest()
        val record = (controller.history(DiagnosticHistoryQuery()) as DiagnosticHistoryResult.Page).records.single()
        assertEquals("SUCCESS", record.diagnosticCode)
        assertEquals("Terminal invocation recorded: SUCCESS", record.diagnosticMessage)
        assertTrue(!record.diagnosticMessage.contains("sensitive", ignoreCase = true))
        controller.close()
    }

    @Test fun saturatedWriterQueueDropsExcessDiagnosticsWithoutBlockingTheCaller() = runTest {
        val appendStarted = CompletableDeferred<Unit>()
        val releaseAppend = CompletableDeferred<Unit>()
        val controller = DiagnosticController(
            ApplicationProvider.getApplicationContext(),
            DiagnosticsConfiguration("test/queue-saturation"),
            testHooks = DiagnosticController.TestHooks(
                beforeAppend = {
                    appendStarted.complete(Unit)
                    releaseAppend.await()
                },
            ),
        )

        val route = checkNotNull(controller.routeSnapshot())
        controller.observeTerminal(route, TerminalDiagnostic("held", "pkg", "create", InvocationCode.SUCCESS, 0L))
        appendStarted.await()
        (1..65).forEach { index ->
            controller.observeTerminal(route, TerminalDiagnostic("queued-$index", "pkg", "create", InvocationCode.SUCCESS, index.toLong()))
        }
        releaseAppend.complete(Unit)
        controller.awaitIdleForTest()

        val records = (controller.history(DiagnosticHistoryQuery(limit = 100)) as DiagnosticHistoryResult.Page).records
        assertEquals(65, records.size)
        assertEquals(1L, controller.droppedTerminalCountForTest)
        assertEquals((setOf("held") + (1..64).map { "queued-$it" }), records.map { it.correlationId }.toSet())
        controller.close()
    }
}
