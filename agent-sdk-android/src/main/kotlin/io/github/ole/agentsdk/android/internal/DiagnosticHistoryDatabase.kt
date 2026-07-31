package io.github.ole.agentsdk.android.internal

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase

@Database(
    entities = [DiagnosticRecordEntity::class],
    version = 2,
    exportSchema = true,
)
internal abstract class DiagnosticHistoryDatabase : RoomDatabase() {
    internal abstract fun diagnosticRecordDao(): DiagnosticRecordDao

    internal companion object {
        fun open(context: Context, name: String): DiagnosticHistoryDatabase = Room.databaseBuilder(
            context.applicationContext,
            DiagnosticHistoryDatabase::class.java,
            name,
        ).addMigrations(MIGRATION_1_2).build()

        private val MIGRATION_1_2 = object : Migration(1, 2) {
            override fun migrate(database: SupportSQLiteDatabase) {
                database.execSQL("ALTER TABLE diagnostic_records ADD COLUMN requestPayloadJson TEXT")
                database.execSQL("ALTER TABLE diagnostic_records ADD COLUMN resultPayloadJson TEXT")
                database.execSQL("ALTER TABLE diagnostic_records ADD COLUMN historySequence INTEGER NOT NULL DEFAULT 0")
                database.execSQL(
                    "UPDATE diagnostic_records AS current SET historySequence = " +
                        "(SELECT COUNT(*) FROM diagnostic_records AS prior WHERE prior.recordId <= current.recordId)",
                )
            }
        }
    }
}
