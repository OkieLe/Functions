package io.github.ole.agentsdk.hostfixture

import androidx.test.core.app.ApplicationProvider
import io.github.ole.agentsdk.android.AppFunctionSdk
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/** The release AAR is consumed through the fixture-owned staged Maven coordinates. */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class ReleasedArtifactSmokeTest {
    @Test
    fun publicFactoryConstructsAndRunsControlledWorkflow() = runTest {
        val client = AppFunctionSdk.create(ApplicationProvider.getApplicationContext())

        val outcome = client.discover("not a package")
        assertTrue(outcome is io.github.ole.agentsdk.api.discovery.DiscoveryOutcome.Problem)
        assertEquals(
            io.github.ole.agentsdk.api.discovery.DiscoveryOutcomeCode.INVALID_PACKAGE,
            (outcome as io.github.ole.agentsdk.api.discovery.DiscoveryOutcome.Problem).code,
        )
        client.close()
    }
}
