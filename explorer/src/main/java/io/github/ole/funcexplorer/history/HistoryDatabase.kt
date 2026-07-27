package io.github.ole.funcexplorer.history

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase

@Database(
    entities = [HistoryRecordEntity::class, HistoryArgumentSummaryEntity::class],
    version = 1,
    exportSchema = true,
)
abstract class HistoryDatabase : RoomDatabase() {
    abstract fun historyDao(): HistoryDao

    companion object {
        fun open(context: Context, name: String = "explorer-history.db"): HistoryDatabase =
            Room.databaseBuilder(context.applicationContext, HistoryDatabase::class.java, name)
                .build()
    }
}
