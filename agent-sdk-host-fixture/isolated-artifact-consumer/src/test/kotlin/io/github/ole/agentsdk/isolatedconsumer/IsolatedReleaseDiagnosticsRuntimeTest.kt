package io.github.ole.agentsdk.isolatedconsumer

import android.database.sqlite.SQLiteDatabase
import androidx.test.core.app.ApplicationProvider
import io.github.ole.agentsdk.android.AppFunctionSdk
import io.github.ole.agentsdk.api.DiagnosticHistoryQuery
import io.github.ole.agentsdk.api.DiagnosticHistoryResult
import io.github.ole.agentsdk.api.DiagnosticsConfiguration
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.shadows.ShadowLog

/** Exercises Room migration and reopening using the staged AAR's public SDK surface only. */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class IsolatedReleaseDiagnosticsRuntimeTest {
    private val context = ApplicationProvider.getApplicationContext<android.content.Context>()

    @After fun deleteFixtureDatabase() { context.deleteDatabase(DATABASE_NAME) }

    @Test fun configuredPublicClientOpensEmptyReleaseHistory() = runTest {
        val client = AppFunctionSdk.create(context, DiagnosticsConfiguration(LEGACY_NAMESPACE))

        assertEquals(emptyList<String>(), client.historyIdsOrReleaseCause())

        client.close()
    }

    @Test fun publicClientMigratesAndReopensV3DiagnosticHistory() = runTest {
        ShadowLog.clear()
        seedV3Database()

        val first = AppFunctionSdk.create(context, DiagnosticsConfiguration(LEGACY_NAMESPACE))
        assertEquals(listOf("legacy-v3"), first.historyIdsOrReleaseCause())
        first.close()

        val reopened = AppFunctionSdk.create(context, DiagnosticsConfiguration(LEGACY_NAMESPACE))
        assertEquals(listOf("legacy-v3"), reopened.historyIdsOrReleaseCause())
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

    private fun seedV3Database() {
        context.deleteDatabase(DATABASE_NAME)
        SQLiteDatabase.openOrCreateDatabase(context.getDatabasePath(DATABASE_NAME), null).use { database ->
            database.execSQL("CREATE TABLE diagnostic_records (correlationId TEXT PRIMARY KEY NOT NULL, namespaceDigest TEXT NOT NULL, packageName TEXT NOT NULL, functionId TEXT NOT NULL, outcomeCategory TEXT NOT NULL, terminalCompletedAtEpochMillis INTEGER NOT NULL, diagnosticCode TEXT NOT NULL, diagnosticMessage TEXT NOT NULL)")
            database.execSQL(
                "INSERT INTO diagnostic_records VALUES (?, ?, ?, ?, ?, ?, ?, ?)",
                arrayOf<Any?>("legacy-v3", LEGACY_NAMESPACE_DIGEST, "fixture.pkg", "fixture", "Success", 42L, "SUCCESS", "Legacy diagnostic record"),
            )
            database.execSQL("CREATE INDEX index_diagnostic_records_namespaceDigest_terminalCompletedAtEpochMillis_correlationId ON diagnostic_records(namespaceDigest, terminalCompletedAtEpochMillis, correlationId)")
            database.execSQL("PRAGMA user_version = 3")
        }
    }

    private companion object {
        const val DATABASE_NAME = "agent-sdk-diagnostic-history.db"
        const val LEGACY_NAMESPACE = "legacy/agent-sdk-diagnostic-history"
        const val DIAGNOSTIC_LOG_TAG = "AgentSdkDiagnostics"
        // Stable digest of LEGACY_NAMESPACE in the v3 on-disk fixture, not an SDK implementation type.
        const val LEGACY_NAMESPACE_DIGEST = "4e89ad14a20eb9ce3d303a21a3b11d3a68911e4d8a3a04271fd98a5c8a0a008d"
    }
}
