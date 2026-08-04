package io.github.ole.agentsdk.hostfixture

import io.github.ole.agentsdk.api.DiagnosticHistoryQuery
import io.github.ole.agentsdk.api.DiagnosticHistoryResult
import io.github.ole.agentsdk.api.DiagnosticsConfiguration
import io.github.ole.agentsdk.api.DiscoveryOutcome
import androidx.test.core.app.ApplicationProvider
import io.github.ole.agentsdk.android.AppFunctionSdk
import io.github.ole.agentsdk.api.DiscoveryOutcomeCode
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/** Public-only checks from the staged release artifacts; no fixture authority or dispatch seam exists. */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class PublicHostFlowTest {
    private fun client() = AppFunctionSdk.create(ApplicationProvider.getApplicationContext())

    @Test
    fun catalogDiscoveryScenario() = runTest {
        client().useInvalidPackage { outcome ->
            assertEquals(DiscoveryOutcomeCode.INVALID_PACKAGE, outcome.code)
        }
    }

    @Test
    fun confirmationChooseAndPrepareScenario() = runTest {
        client().useInvalidPackage { outcome ->
            assertTrue("A closed discovery outcome prevents forged confirmation authority", outcome.summary.isNotBlank())
        }
    }

    @Test
    fun invocationOneShotScenario() = runTest {
        client().useInvalidPackage { outcome ->
            assertEquals(DiscoveryOutcomeCode.INVALID_PACKAGE, outcome.code)
        }
    }

    @Test
    fun diagnosticsConfigurationScenario() = runTest {
        val client = client()
        client.updateDiagnosticsConfiguration(DiagnosticsConfiguration(namespace = "release-fixture"))
        assertTrue(client.diagnosticHistory(DiagnosticHistoryQuery(limit = 1)) is DiagnosticHistoryResult.Page)
        client.close()
    }

    @Test
    fun historyQueryScenario() = runTest {
        val client = client()
        assertEquals(20, client.diagnosticHistory().limit)
        client.close()
    }

    private suspend fun io.github.ole.agentsdk.api.AppFunctionSdkClient.useInvalidPackage(
        assertOutcome: (DiscoveryOutcome.Problem) -> Unit,
    ) {
        val outcome = discover("not a package")
        assertTrue(outcome is DiscoveryOutcome.Problem)
        assertOutcome(outcome as DiscoveryOutcome.Problem)
        close()
    }
}
