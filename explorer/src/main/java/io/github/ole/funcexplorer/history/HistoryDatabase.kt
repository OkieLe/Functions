package io.github.ole.funcexplorer.history

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase

@Database(
    entities = [HistoryRecordEntity::class, HistoryArgumentSummaryEntity::class, HistoryResultSummaryEntity::class],
    version = 2,
    exportSchema = true,
)
abstract class HistoryDatabase : RoomDatabase() {
    abstract fun historyDao(): HistoryDao

    companion object {
        val MIGRATION_1_2 = androidx.room.migration.Migration(1, 2) { database ->
            database.execSQL("CREATE TABLE IF NOT EXISTS history_result_summaries (recordId TEXT NOT NULL, ordinal INTEGER NOT NULL, path TEXT NOT NULL, kind TEXT NOT NULL, type TEXT, shape TEXT, PRIMARY KEY(recordId, ordinal), FOREIGN KEY(recordId) REFERENCES history_records(recordId) ON UPDATE NO ACTION ON DELETE CASCADE)")
            database.execSQL("CREATE INDEX IF NOT EXISTS index_history_result_summaries_recordId ON history_result_summaries(recordId)")
        }

        fun open(context: Context, name: String = "explorer-history.db"): HistoryDatabase =
            Room.databaseBuilder(context.applicationContext, HistoryDatabase::class.java, name)
                .addMigrations(MIGRATION_1_2)
                .build()
    }
}
