package io.github.ole.agentsdk.android.internal

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase

@Database(
    entities = [DiagnosticRecordEntity::class],
    version = 1,
    exportSchema = true,
)
internal abstract class DiagnosticHistoryDatabase : RoomDatabase() {
    internal abstract fun diagnosticRecordDao(): DiagnosticRecordDao

    internal companion object {
        fun open(context: Context, name: String): DiagnosticHistoryDatabase = Room.databaseBuilder(
            context.applicationContext,
            DiagnosticHistoryDatabase::class.java,
            name,
        ).build()
    }
}
