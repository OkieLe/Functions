package io.github.ole.agentsdk.android

import android.content.Context
import android.database.sqlite.SQLiteDatabase
import androidx.room.testing.MigrationTestHelper
import androidx.sqlite.db.framework.FrameworkSQLiteOpenHelperFactory
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import io.github.ole.agentsdk.api.DiagnosticHistoryQuery
import io.github.ole.agentsdk.api.DiagnosticHistoryResult
import io.github.ole.agentsdk.api.DiagnosticsConfiguration
import io.github.ole.agentsdk.android.internal.diagnostics.DiagnosticController
import io.github.ole.agentsdk.android.internal.diagnostics.DiagnosticHistoryDatabase
import io.github.ole.agentsdk.android.internal.diagnostics.DiagnosticStore
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith

/** Proves raw v1/v2 databases migrate under their shipped filename before a public reopen. */
@RunWith(AndroidJUnit4::class)
class DiagnosticHistoryMigrationTest {
    private val context: Context = ApplicationProvider.getApplicationContext()
    private val databaseName = DiagnosticStore.DATABASE_NAME

    @After fun removeDatabase() { context.deleteDatabase(databaseName) }

    @Test fun v1MigrationPreservesSafeRecordAfterCloseAndPublicReopen() = migrateAndQuery("v1.sql", 1)

    @Test fun v2MigrationPreservesSafeRecordAfterCloseAndPublicReopen() = migrateAndQuery("v2.sql", 2)

    private fun migrateAndQuery(asset: String, version: Int) = runBlocking {
        seedLegacyDatabase(asset, version)
        val helper = MigrationTestHelper(
            InstrumentationRegistry.getInstrumentation(),
            DiagnosticHistoryDatabase::class.java,
            emptyList(),
            FrameworkSQLiteOpenHelperFactory(),
        )
        // This validates the exact migrations registered by the production builder.
        helper.runMigrationsAndValidate(databaseName, 4, true, *DiagnosticHistoryDatabase.ALL_MIGRATIONS).close()

        val legacy = AppFunctionSdk.create(context, DiagnosticsConfiguration(DiagnosticStore.LEGACY_DIAGNOSTICS_NAMESPACE))
        val page = legacy.diagnosticHistory(DiagnosticHistoryQuery()) as DiagnosticHistoryResult.Page
        assertEquals(listOf("legacy-$version"), page.records.map { it.correlationId })
        assertEquals("Legacy diagnostic record", page.records.single().diagnosticMessage)
        assertFalse(page.records.single().diagnosticMessage.contains("payload", ignoreCase = true))
        legacy.close()

        val other = AppFunctionSdk.create(context, DiagnosticsConfiguration("different-namespace"))
        assertTrue((other.diagnosticHistory(DiagnosticHistoryQuery()) as DiagnosticHistoryResult.Page).records.isEmpty())
        other.close()
    }

    @Test fun forcedOpenFailureLeavesV1DatabaseUntouchedAndDiagnosticsUnavailable() = runBlocking {
        seedLegacyDatabase("v1.sql", 1)
        val controller = DiagnosticController(
            context = context,
            initialConfiguration = DiagnosticsConfiguration(DiagnosticStore.LEGACY_DIAGNOSTICS_NAMESPACE),
            storeFactory = { error("forced Room migration/open failure") },
        )

        assertEquals(DiagnosticHistoryResult.Unavailable, controller.history(DiagnosticHistoryQuery()))
        SQLiteDatabase.openDatabase(context.getDatabasePath(databaseName).path, null, SQLiteDatabase.OPEN_READONLY).use { database ->
            database.rawQuery("SELECT recordId FROM diagnostic_records", null).use { cursor ->
                assertTrue(cursor.moveToFirst())
                assertEquals("legacy-1", cursor.getString(0))
            }
        }
        controller.close()
    }

    private fun seedLegacyDatabase(asset: String, version: Int) {
        context.deleteDatabase(databaseName)
        val sql = context.assets.open("legacy-diagnostic-history/$asset").bufferedReader().use { it.readText() }
        SQLiteDatabase.openOrCreateDatabase(context.getDatabasePath(databaseName), null).use { database ->
            sql.split(";").map(String::trim).filter(String::isNotEmpty).forEach(database::execSQL)
            if (version == 1) {
                database.execSQL("INSERT INTO diagnostic_records VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?)", arrayOf<Any?>("legacy-1", "pkg", "function", "global", "Success", "SUCCESS", 123L, "payload-provenance", 1))
            } else {
                database.execSQL("INSERT INTO diagnostic_records VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?)", arrayOf<Any?>("legacy-2", "pkg", "function", "global", "Success", "SUCCESS", 123L, "payload-provenance", "request-secret", "result-secret", 8L, 1))
            }
            database.execSQL("PRAGMA user_version = $version")
        }
    }
}
