package io.github.ole.agentsdk.isolatedconsumer

import androidx.test.core.app.ApplicationProvider
import io.github.ole.agentsdk.android.AppFunctionSdk
import io.github.ole.agentsdk.api.diagnostics.DiagnosticHistoryQuery
import io.github.ole.agentsdk.api.diagnostics.DiagnosticHistoryResult
import io.github.ole.agentsdk.api.diagnostics.DiagnosticsConfiguration
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.shadows.ShadowLog

/** Exercises clean diagnostic history and reopening using the staged AAR's public SDK surface only. */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class IsolatedReleaseDiagnosticsRuntimeTest {
    private val context = ApplicationProvider.getApplicationContext<android.content.Context>()

    @Test fun configuredPublicClientOpensCleanHistoryAndReopens() = runTest {
        ShadowLog.clear()
        val first = AppFunctionSdk.create(context, DiagnosticsConfiguration("phase24/clean-history"))
        assertEquals(emptyList<String>(), first.historyIdsOrReleaseCause())
        first.close()

        val reopened = AppFunctionSdk.create(context, DiagnosticsConfiguration("phase24/clean-history"))
        assertEquals(emptyList<String>(), reopened.historyIdsOrReleaseCause())
        reopened.close()
    }

    private suspend fun io.github.ole.agentsdk.api.AppFunctionSdkClient.historyIdsOrReleaseCause(): List<String> =
        when (val history = diagnosticHistory(DiagnosticHistoryQuery())) {
            is DiagnosticHistoryResult.Page -> history.records.map { it.correlationId }
            DiagnosticHistoryResult.Unavailable -> {
                val cause = ShadowLog.getLogsForTag(DIAGNOSTIC_LOG_TAG)
                    .lastOrNull { it.msg == "Diagnostic history is unavailable" }
                    ?.throwable
                throw AssertionError("Released SDK diagnostics failed open", cause)
            }
            else -> throw AssertionError("Unexpected public history result: $history")
        }

    private companion object {
        const val DIAGNOSTIC_LOG_TAG = "AgentSdkDiagnostics"
    }
}
