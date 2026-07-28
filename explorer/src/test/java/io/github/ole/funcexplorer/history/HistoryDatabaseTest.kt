package io.github.ole.funcexplorer.history

import androidx.room.Room
import androidx.sqlite.db.SupportSQLiteDatabase
import androidx.sqlite.db.SupportSQLiteOpenHelper
import androidx.sqlite.db.framework.FrameworkSQLiteOpenHelperFactory
import androidx.test.core.app.ApplicationProvider
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class HistoryDatabaseTest {
    @Test
    fun migratesVersionOneDatabaseAndAddsResultSummaries() = runTest {
        val context = ApplicationProvider.getApplicationContext<android.content.Context>()
        val name = "migration-${System.nanoTime()}.db"
        val helper = FrameworkSQLiteOpenHelperFactory().create(
            SupportSQLiteOpenHelper.Configuration.builder(context)
                .name(name)
                .callback(object : SupportSQLiteOpenHelper.Callback(1) {
                    override fun onCreate(database: SupportSQLiteDatabase) {
                        database.execSQL(
                            """
                            CREATE TABLE history_records (
                                recordId TEXT NOT NULL PRIMARY KEY,
                                packageName TEXT NOT NULL,
                                functionId TEXT NOT NULL,
                                capturedAtMillis INTEGER NOT NULL,
                                status TEXT NOT NULL,
                                outcomeCategory TEXT
                            )
                            """.trimIndent(),
                        )
                        database.execSQL(
                            """
                            CREATE TABLE history_argument_summaries (
                                recordId TEXT NOT NULL,
                                ordinal INTEGER NOT NULL,
                                path TEXT NOT NULL,
                                presence TEXT NOT NULL,
                                type TEXT NOT NULL,
                                shape TEXT NOT NULL,
                                PRIMARY KEY(recordId, ordinal),
                                FOREIGN KEY(recordId) REFERENCES history_records(recordId) ON DELETE CASCADE
                            )
                            """.trimIndent(),
                        )
                        database.execSQL(
                            "CREATE INDEX index_history_records_capturedAtMillis ON history_records(capturedAtMillis)",
                        )
                        database.execSQL(
                            "CREATE INDEX index_history_records_outcomeCategory ON history_records(outcomeCategory)",
                        )
                        database.execSQL(
                            "CREATE INDEX index_history_argument_summaries_recordId ON history_argument_summaries(recordId)",
                        )
                    }

                    override fun onUpgrade(
                        database: SupportSQLiteDatabase,
                        oldVersion: Int,
                        newVersion: Int,
                    ) = Unit
                })
                .build(),
        )
        helper.writableDatabase.execSQL(
            "INSERT INTO history_records VALUES ('legacy', 'p', 'f', 1, 'SUCCEEDED', NULL)",
        )
        helper.close()

        val migrated = HistoryDatabase.open(context, name)
        val resultTable = migrated.openHelper.writableDatabase.query(
            "SELECT name FROM sqlite_master WHERE type = 'table' AND name = 'history_result_summaries'",
        )
        check(resultTable.moveToFirst())
        resultTable.close()
        assertEquals(listOf("legacy"), migrated.historyDao().observeRecords().first().map { it.recordId })
        migrated.close()
        context.deleteDatabase(name)
    }

    @Test
    fun recordsAreNewestFirstAndArgumentsCascadeOnClear() = runTest {
        val database = Room.inMemoryDatabaseBuilder(
            ApplicationProvider.getApplicationContext(), HistoryDatabase::class.java,
        ).allowMainThreadQueries().build()
        val dao = database.historyDao()
        dao.insertAggregate(
            HistoryRecordEntity("older", "p", "f", 1, "SUCCEEDED", null),
            listOf(HistoryArgumentSummaryEntity("older", 0, "title", "entered", "string", "text(3 chars)")),
        )
        dao.insertAggregate(HistoryRecordEntity("newer", "p", "f", 2, "FAILED", "PROVIDER_ERROR"), emptyList())
        assertEquals(listOf("newer", "older"), dao.observeRecords().first().map { it.recordId })
        assertEquals(1, dao.arguments("older").size)
        dao.clearRecords()
        assertEquals(emptyList<HistoryRecordEntity>(), dao.observeRecords().first())
        database.close()
    }
}
