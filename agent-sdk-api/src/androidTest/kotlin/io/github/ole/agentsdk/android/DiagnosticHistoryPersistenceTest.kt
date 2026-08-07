package io.github.ole.agentsdk.android

import android.content.Context
import android.database.sqlite.SQLiteDatabase
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import io.github.ole.agentsdk.api.diagnostics.DiagnosticHistoryQuery
import io.github.ole.agentsdk.api.diagnostics.DiagnosticHistoryResult
import io.github.ole.agentsdk.api.diagnostics.DiagnosticsConfiguration
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith

/** Public SDK clients use only the clean v1 store and ignore obsolete local database names. */
@RunWith(AndroidJUnit4::class)
class DiagnosticHistoryPersistenceTest {
    private val context: Context = ApplicationProvider.getApplicationContext()

    @After fun removeCleanDatabase() {
        context.deleteDatabase(CLEAN_DATABASE_NAME)
        context.getDatabasePath("$CLEAN_DATABASE_NAME-wal").delete()
        context.getDatabasePath("$CLEAN_DATABASE_NAME-shm").delete()
    }

    @Test fun obsoleteSdkAndExplorerFilesAreIgnoredAcrossCleanPublicReopen() = runBlocking {
        assertEquals("agent-sdk-diagnostic-history-v1.db", CLEAN_DATABASE_NAME)
        seedIgnoredFile(OBSOLETE_SDK_DATABASE_NAME, "obsolete_sdk_records")
        seedIgnoredFile(OBSOLETE_EXPLORER_DATABASE_NAME, "obsolete_explorer_records")

        val first = AppFunctionSdk.create(context, DiagnosticsConfiguration("clean-store-test"))
        try {
            assertTrue(first.diagnosticHistory(DiagnosticHistoryQuery()) is DiagnosticHistoryResult.Page)
            assertTrue((first.diagnosticHistory(DiagnosticHistoryQuery()) as DiagnosticHistoryResult.Page).records.isEmpty())
            assertTrue(context.getDatabasePath(CLEAN_DATABASE_NAME).exists())
        } finally {
            first.close()
        }

        val reopened = AppFunctionSdk.create(context, DiagnosticsConfiguration("clean-store-test"))
        try {
            assertTrue((reopened.diagnosticHistory(DiagnosticHistoryQuery()) as DiagnosticHistoryResult.Page).records.isEmpty())
        } finally {
            reopened.close()
        }
    }

    private fun seedIgnoredFile(name: String, table: String) {
        SQLiteDatabase.openOrCreateDatabase(context.getDatabasePath(name), null).use { database ->
            database.execSQL("CREATE TABLE IF NOT EXISTS $table (marker TEXT NOT NULL)")
            database.execSQL("INSERT INTO $table (marker) VALUES ('recognizable')")
        }
    }

    private companion object {
        const val CLEAN_DATABASE_NAME = "agent-sdk-diagnostic-history-v1.db"
        const val OBSOLETE_SDK_DATABASE_NAME = "agent-sdk-diagnostic-history.db"
        const val OBSOLETE_EXPLORER_DATABASE_NAME = "explorer-history.db"
    }
}
