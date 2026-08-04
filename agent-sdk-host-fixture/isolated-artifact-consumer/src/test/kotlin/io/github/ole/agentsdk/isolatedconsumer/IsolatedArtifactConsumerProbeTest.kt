package io.github.ole.agentsdk.isolatedconsumer

import androidx.test.core.app.ApplicationProvider
import io.github.ole.agentsdk.android.AppFunctionSdk
import io.github.ole.agentsdk.api.DiscoveryOutcome
import io.github.ole.agentsdk.api.DiscoveryOutcomeCode
import kotlinx.coroutines.test.runTest
import kotlinx.serialization.json.Json
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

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
}
