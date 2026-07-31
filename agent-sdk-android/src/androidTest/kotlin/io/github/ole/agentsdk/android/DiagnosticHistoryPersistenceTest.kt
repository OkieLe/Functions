package io.github.ole.agentsdk.android

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import io.github.ole.agentsdk.android.internal.DiagnosticHistoryStorage
import io.github.ole.agentsdk.api.CaptureProvenance
import io.github.ole.agentsdk.api.DiagnosticOutcomeCategory
import io.github.ole.agentsdk.api.DiagnosticRecord
import io.github.ole.agentsdk.api.FunctionScope
import io.github.ole.agentsdk.api.InvocationCode
import java.util.UUID
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class DiagnosticHistoryPersistenceTest {
    private val context: Context = ApplicationProvider.getApplicationContext()
    private val databaseName = "diagnostic-history-${UUID.randomUUID()}.db"

    @After
    fun tearDown() {
        context.deleteDatabase(databaseName)
    }

    @Test
    fun reopenPreservesSafeEnvelopeOrderBoundsScopesAndAvailability() = runBlocking {
        val storage = DiagnosticHistoryStorage.open(context, databaseName)
        try {
            storage.enqueue(record("record-global", 1_000L, FunctionScope.GLOBAL, false))
            storage.enqueue(record("record-unknown", 2_000L, FunctionScope.UNKNOWN, true))
            storage.enqueue(record("same-time-a", 3_000L, FunctionScope.ACTIVITY, false))
            storage.enqueue(record("same-time-z", 3_000L, FunctionScope.GLOBAL, true))
        } finally {
            storage.close()
        }

        val reopened = DiagnosticHistoryStorage.open(context, databaseName)
        try {
            val one = reopened.history(1)
            val all = reopened.history(100)

            assertEquals(listOf("same-time-z"), one.records.map(DiagnosticRecord::recordId))
            assertEquals(
                listOf("same-time-z", "same-time-a", "record-unknown", "record-global"),
                all.records.map(DiagnosticRecord::recordId),
            )
            assertEquals(setOf(FunctionScope.GLOBAL, FunctionScope.ACTIVITY, FunctionScope.UNKNOWN), all.records.map(DiagnosticRecord::scope).toSet())
            assertEquals(setOf(true, false), all.records.map(DiagnosticRecord::providerOrExceptionDetailAvailable).toSet())
        } finally {
            reopened.close()
        }
    }

    @Test
    fun versionOneSchemaAssetContainsOnlyTheApprovedEnvelopeColumns() {
        val schema = context.assets.open(
            "io.github.ole.agentsdk.android.internal.DiagnosticHistoryDatabase/1.json",
        ).bufferedReader().use { it.readText() }

        assertTrue(schema.contains("\"scope\""))
        assertTrue(schema.contains("\"providerOrExceptionDetailAvailable\""))
        listOf("payload", "request", "result", "message", "dispatchStart", "fingerprint", "detailSource", "detailType", "detailLength", "detailHash").forEach {
            forbidden -> assertFalse("Schema must not persist $forbidden", schema.contains("\"$forbidden\""))
        }
    }

    private fun record(
        recordId: String,
        terminalCompletedAtEpochMillis: Long,
        scope: FunctionScope,
        providerOrExceptionDetailAvailable: Boolean,
    ) = DiagnosticRecord(
        recordId = recordId,
        packageName = "com.example.provider",
        functionId = "function",
        scope = scope,
        outcomeCategory = DiagnosticOutcomeCategory.Success,
        outcomeCode = InvocationCode.SUCCESS,
        terminalCompletedAtEpochMillis = terminalCompletedAtEpochMillis,
        captureProvenance = CaptureProvenance.Disabled,
        providerOrExceptionDetailAvailable = providerOrExceptionDetailAvailable,
    )
}
