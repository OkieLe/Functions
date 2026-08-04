package io.github.ole.agentsdk.android

import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import io.github.ole.agentsdk.api.DiagnosticRecord
import io.github.ole.agentsdk.api.DiagnosticsConfiguration
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith

/** Compatibility inputs stay independent of the deleted Java implementation. */
@RunWith(AndroidJUnit4::class)
class DiagnosticHistoryPersistenceTest {
    @Test fun legacyFixturesAreSensitiveInputsButPublicRecordsExposeOnlySafeEnvelope() = runBlocking {
        val assets = ApplicationProvider.getApplicationContext<android.content.Context>().assets
        val v1 = assets.open("legacy-diagnostic-history/v1.sql").bufferedReader().readText()
        val v2 = assets.open("legacy-diagnostic-history/v2.sql").bufferedReader().readText()
        assertTrue(v1.contains("providerOrExceptionDetailAvailable"))
        assertTrue(v2.contains("historySequence"))
        assertTrue(v2.contains("requestPayloadJson"))
        assertTrue(DiagnosticRecord::class.java.declaredFields.none {
            it.name.contains("payload", ignoreCase = true) || it.name.contains("provenance", ignoreCase = true)
        })
        assertTrue(AppFunctionSdk.create(ApplicationProvider.getApplicationContext(), DiagnosticsConfiguration())
            .diagnosticHistory().records.isEmpty())
    }
}
