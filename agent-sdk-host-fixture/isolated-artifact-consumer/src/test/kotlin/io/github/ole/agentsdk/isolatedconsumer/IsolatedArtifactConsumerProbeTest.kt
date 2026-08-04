package io.github.ole.agentsdk.isolatedconsumer

import androidx.test.core.app.ApplicationProvider
import io.github.ole.agentsdk.android.AppFunctionSdk
import kotlinx.coroutines.test.runTest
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
    fun packagedFactoriesConstructAClientAndObserveEmptyDisabledHistory() = runTest {
        val client = AppFunctionSdk.create(ApplicationProvider.getApplicationContext())

        val history = client.diagnosticHistory()
        assertEquals(20, history.limit)
        assertTrue(history.records.isEmpty())
        client.close()
    }
}
