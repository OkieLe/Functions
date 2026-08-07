package io.github.ole.agentsdk.isolatedconsumer

import androidx.test.core.app.ApplicationProvider
import io.github.ole.agentsdk.android.AppFunctionSdk
import io.github.ole.agentsdk.api.discovery.DiscoveryOutcome
import io.github.ole.agentsdk.api.discovery.DiscoveryOutcomeCode
import kotlinx.coroutines.test.runTest
import kotlinx.serialization.json.Json
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.io.File

/** This independent build may use only released SDK coordinates and supported public types. */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class IsolatedArtifactConsumerProbeTest {
    @Test
    fun directStagedApiSerializesAndDeserializesPublicValue() {
        val value = DiscoveryOutcome.Problem(DiscoveryOutcomeCode.PACKAGE_NOT_FOUND, "missing")

        val encoded = Json.encodeToString(DiscoveryOutcome.Problem.serializer(), value)
        val decoded = Json.decodeFromString(DiscoveryOutcome.Problem.serializer(), encoded)

        assertEquals(value, decoded)
    }

    @Test
    fun packagedFactoriesConstructAClientAndObserveEmptyDisabledHistory() = runTest {
        val client = AppFunctionSdk.create(ApplicationProvider.getApplicationContext())

        val history = client.diagnosticHistory()
        assertEquals(20, history.limit)
        assertTrue(history.records.isEmpty())
        client.close()
    }

    @Test
    fun releaseWorkflowFixtureRemainsAnArtifactOnlyPublicContractFake() {
        val workflowSource = File(
            "src/test/kotlin/io/github/ole/agentsdk/isolatedconsumer/IsolatedExplorerWorkflowReleaseTest.kt",
        ).readText()
        val fixtureBuild = File("build.gradle.kts").readText()

        listOf(
            "ReleasedPublicWorkflowFixture",
            "Deterministic test-local REL-01 fake",
            "AppFunctionSdkClient",
            "AtomicInteger",
            "PREPARED_CALL_UNAVAILABLE",
            "DiagnosticHistoryResult.Page",
            "CORRELATION_ID",
        ).forEach { expected -> assertTrue("Missing public workflow contract: $expected", expected in workflowSource) }
        assertFalse("The deterministic fake is not Android runtime evidence", "privileged Android runtime" in workflowSource)
        assertTrue("The workflow fixture must have its own staged-public source guard", "assertReleaseWorkflowUsesPublicSdkOnly" in fixtureBuild)
    }
}
