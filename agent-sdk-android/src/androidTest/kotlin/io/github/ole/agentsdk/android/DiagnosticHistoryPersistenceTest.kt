package io.github.ole.agentsdk.android

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.room.testing.MigrationTestHelper
import androidx.sqlite.db.framework.FrameworkSQLiteOpenHelperFactory
import io.github.ole.agentsdk.android.internal.DiagnosticHistoryDatabase
import io.github.ole.agentsdk.android.internal.DiagnosticHistoryStorage
import io.github.ole.agentsdk.api.CaptureProvenance
import io.github.ole.agentsdk.api.DiagnosticOutcomeCategory
import io.github.ole.agentsdk.api.DiagnosticHistoryQuery
import io.github.ole.agentsdk.api.DiagnosticHistoryResult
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
    fun migrationPreservesV1EnvelopeAndV2ReopenPreservesPayloadProvenance() = runBlocking {
        val helper = MigrationTestHelper(
            androidx.test.platform.app.InstrumentationRegistry.getInstrumentation(),
            requireNotNull(DiagnosticHistoryDatabase::class.java.canonicalName),
            FrameworkSQLiteOpenHelperFactory(),
        )
        helper.createDatabase(databaseName, 1).apply {
            execSQL(
                "INSERT INTO diagnostic_records (recordId, packageName, functionId, scope, outcomeCategory, outcomeCode, terminalCompletedAtEpochMillis, captureProvenance, providerOrExceptionDetailAvailable) " +
                    "VALUES ('legacy', 'com.example.provider', 'function', 'GLOBAL', 'Success', 'SUCCESS', 1000, 'Disabled', 0)",
            )
            close()
        }
        helper.runMigrationsAndValidate(databaseName, 2, true, DiagnosticHistoryDatabase.MIGRATION_1_2).close()

        val storage = DiagnosticHistoryStorage.open(context, databaseName)
        try {
            val legacy = storage.history(100).records.single()
            assertEquals("legacy", legacy.recordId)
            assertEquals(CaptureProvenance.Disabled, legacy.captureProvenance)
            assertEquals(null, legacy.requestPayloadJson)
            assertEquals(null, legacy.resultPayloadJson)
            storage.enqueue(record("captured", 2_000L, FunctionScope.GLOBAL, false).copy(
                captureProvenance = CaptureProvenance.Captured,
                requestPayloadJson = "{\"request\":true}",
                resultPayloadJson = "{\"result\":true}",
            ))
            storage.enqueue(record("skipped", 3_000L, FunctionScope.UNKNOWN, true).copy(
                captureProvenance = CaptureProvenance.SafelySkipped,
                requestPayloadJson = "unsafe",
                resultPayloadJson = "unsafe",
            ))
            storage.enqueue(record("continuation", 4_000L, FunctionScope.GLOBAL, false))
        } finally {
            storage.close()
        }

        val reopened = DiagnosticHistoryStorage.open(context, databaseName)
        try {
            val all = reopened.history(100).records.associateBy(DiagnosticRecord::recordId)
            assertEquals("{\"request\":true}", all.getValue("captured").requestPayloadJson)
            assertEquals("{\"result\":true}", all.getValue("captured").resultPayloadJson)
            assertEquals(CaptureProvenance.Captured, all.getValue("captured").captureProvenance)
            assertEquals(CaptureProvenance.SafelySkipped, all.getValue("skipped").captureProvenance)
            assertEquals(null, all.getValue("skipped").requestPayloadJson)
            assertEquals(null, all.getValue("skipped").resultPayloadJson)

            val query = DiagnosticHistoryQuery(packageName = "com.example.provider", limit = 1)
            val first = reopened.history(query) as DiagnosticHistoryResult.Page
            assertEquals(listOf("continuation"), first.records.map(DiagnosticRecord::recordId))
            reopened.close()

            val recreated = DiagnosticHistoryStorage.open(context, databaseName)
            try {
                val second = recreated.history(query.copy(cursor = requireNotNull(first.nextCursor))) as DiagnosticHistoryResult.Page
                assertEquals(listOf("skipped"), second.records.map(DiagnosticRecord::recordId))
            } finally {
                recreated.close()
            }
        } finally {
            reopened.close()
        }
    }

    @Test
    fun versionTwoSchemaAssetContainsOnlyApprovedPayloadColumnsAndSafeEnvelope() {
        val schema = context.assets.open(
            "io.github.ole.agentsdk.android.internal.DiagnosticHistoryDatabase/2.json",
        ).bufferedReader().use { it.readText() }

        assertTrue(schema.contains("\"scope\""))
        assertTrue(schema.contains("\"providerOrExceptionDetailAvailable\""))
        assertTrue(schema.contains("\"requestPayloadJson\""))
        assertTrue(schema.contains("\"resultPayloadJson\""))
        listOf("message", "dispatchStart", "fingerprint", "detailSource", "detailType", "detailLength", "detailHash", "delete", "health", "retention").forEach {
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
