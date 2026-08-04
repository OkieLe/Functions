package io.github.ole.agentsdk.android.internal.diagnostics

import androidx.room.Dao
import androidx.room.Database
import androidx.room.Entity
import androidx.room.Index
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.PrimaryKey
import androidx.room.Query
import androidx.room.RoomDatabase
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase

@Entity(
    tableName = "diagnostic_records",
    indices = [Index(value = ["namespaceDigest", "terminalCompletedAtEpochMillis", "correlationId"])],
)
internal data class DiagnosticEntity(
    @PrimaryKey
    val correlationId: String,
    val namespaceDigest: String,
    val packageName: String,
    val functionId: String,
    val outcomeCategory: String,
    val terminalCompletedAtEpochMillis: Long,
    val diagnosticCode: String,
    val diagnosticMessage: String,
)

@Dao
internal interface DiagnosticDao {
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(record: DiagnosticEntity)

    @Query("SELECT * FROM diagnostic_records WHERE namespaceDigest = :namespaceDigest ORDER BY terminalCompletedAtEpochMillis DESC, correlationId DESC LIMIT :limit")
    suspend fun newest(namespaceDigest: String, limit: Int): List<DiagnosticEntity>

    @Query("DELETE FROM diagnostic_records WHERE namespaceDigest = :namespaceDigest AND correlationId NOT IN (SELECT correlationId FROM diagnostic_records WHERE namespaceDigest = :namespaceDigest ORDER BY terminalCompletedAtEpochMillis DESC, correlationId DESC LIMIT :cap)")
    suspend fun trim(namespaceDigest: String, cap: Int)
}

@Database(entities = [DiagnosticEntity::class], version = 3, exportSchema = true)
internal abstract class DiagnosticHistoryDatabase : RoomDatabase() {
    abstract fun records(): DiagnosticDao

    companion object {
        const val LEGACY_NAMESPACE_DIGEST = "4e89ad14a20eb9ce3d303a21a3b11d3a68911e4d8a3a04271fd98a5c8a0a008d"

        val MIGRATION_1_3 = object : Migration(1, 3) {
            override fun migrate(db: SupportSQLiteDatabase) = migrateLegacy(db, hasHistorySequence = false)
        }
        val MIGRATION_2_3 = object : Migration(2, 3) {
            override fun migrate(db: SupportSQLiteDatabase) = migrateLegacy(db, hasHistorySequence = true)
        }

        private fun migrateLegacy(db: SupportSQLiteDatabase, hasHistorySequence: Boolean) {
            db.execSQL("ALTER TABLE diagnostic_records RENAME TO diagnostic_records_legacy")
            db.execSQL("CREATE TABLE IF NOT EXISTS diagnostic_records (correlationId TEXT NOT NULL, namespaceDigest TEXT NOT NULL, packageName TEXT NOT NULL, functionId TEXT NOT NULL, outcomeCategory TEXT NOT NULL, terminalCompletedAtEpochMillis INTEGER NOT NULL, diagnosticCode TEXT NOT NULL, diagnosticMessage TEXT NOT NULL, PRIMARY KEY(correlationId))")
            val legacyCode = if (hasHistorySequence) "outcomeCode" else "outcomeCode"
            db.execSQL("INSERT INTO diagnostic_records (correlationId, namespaceDigest, packageName, functionId, outcomeCategory, terminalCompletedAtEpochMillis, diagnosticCode, diagnosticMessage) SELECT recordId, '$LEGACY_NAMESPACE_DIGEST', packageName, functionId, outcomeCategory, terminalCompletedAtEpochMillis, $legacyCode, 'Legacy diagnostic record' FROM diagnostic_records_legacy")
            db.execSQL("DROP TABLE diagnostic_records_legacy")
            db.execSQL("CREATE INDEX IF NOT EXISTS index_diagnostic_records_namespaceDigest_terminalCompletedAtEpochMillis_correlationId ON diagnostic_records(namespaceDigest, terminalCompletedAtEpochMillis, correlationId)")
        }
    }
}
