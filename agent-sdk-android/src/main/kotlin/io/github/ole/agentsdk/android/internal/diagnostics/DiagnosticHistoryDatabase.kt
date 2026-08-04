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
    @PrimaryKey(autoGenerate = true)
    val recordSequence: Long = 0,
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
    suspend fun insert(record: DiagnosticEntity): Long

    @Query("""
        SELECT * FROM diagnostic_records
        WHERE namespaceDigest = :namespaceDigest
          AND (:packageName IS NULL OR packageName = :packageName)
          AND (:functionId IS NULL OR functionId = :functionId)
          AND (:outcomeCategory IS NULL OR outcomeCategory = :outcomeCategory)
          AND (:correlationId IS NULL OR correlationId = :correlationId)
          AND (:startCompletedAtEpochMillis IS NULL OR terminalCompletedAtEpochMillis >= :startCompletedAtEpochMillis)
          AND (:endCompletedAtEpochMillis IS NULL OR terminalCompletedAtEpochMillis <= :endCompletedAtEpochMillis)
          AND recordSequence <= :snapshotSequence
          AND (:seekCompletedAtEpochMillis IS NULL
               OR terminalCompletedAtEpochMillis < :seekCompletedAtEpochMillis
               OR (terminalCompletedAtEpochMillis = :seekCompletedAtEpochMillis AND recordSequence < :seekRecordSequence))
        ORDER BY terminalCompletedAtEpochMillis DESC, recordSequence DESC
        LIMIT :limit
    """)
    suspend fun newestInSnapshot(
        namespaceDigest: String, packageName: String?, functionId: String?, outcomeCategory: String?, correlationId: String?,
        startCompletedAtEpochMillis: Long?, endCompletedAtEpochMillis: Long?, snapshotSequence: Long,
        seekCompletedAtEpochMillis: Long?, seekRecordSequence: Long?, limit: Int,
    ): List<DiagnosticEntity>

    @Query("SELECT COALESCE(MAX(recordSequence), 0) FROM diagnostic_records WHERE namespaceDigest = :namespaceDigest")
    suspend fun maxSequence(namespaceDigest: String): Long

    @Query("SELECT COUNT(*) FROM diagnostic_records WHERE namespaceDigest = :namespaceDigest")
    suspend fun count(namespaceDigest: String): Int

    @Query("DELETE FROM diagnostic_records WHERE namespaceDigest = :namespaceDigest AND recordSequence NOT IN (SELECT recordSequence FROM diagnostic_records WHERE namespaceDigest = :namespaceDigest ORDER BY terminalCompletedAtEpochMillis DESC, recordSequence DESC LIMIT :cap)")
    suspend fun trim(namespaceDigest: String, cap: Int)
}

@Database(entities = [DiagnosticEntity::class], version = 4, exportSchema = true)
internal abstract class DiagnosticHistoryDatabase : RoomDatabase() {
    abstract fun records(): DiagnosticDao

    companion object {
        const val LEGACY_NAMESPACE_DIGEST = "4e89ad14a20eb9ce3d303a21a3b11d3a68911e4d8a3a04271fd98a5c8a0a008d"

        /** Every shipped legacy database is migrated directly to the current safe envelope. */
        val MIGRATION_1_4 = object : Migration(1, 4) {
            override fun migrate(db: SupportSQLiteDatabase) = migrateLegacy(db)
        }
        val MIGRATION_2_4 = object : Migration(2, 4) {
            override fun migrate(db: SupportSQLiteDatabase) = migrateLegacy(db)
        }
        val MIGRATION_3_4 = object : Migration(3, 4) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE diagnostic_records RENAME TO diagnostic_records_v3")
                db.execSQL("CREATE TABLE IF NOT EXISTS diagnostic_records (recordSequence INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, correlationId TEXT NOT NULL, namespaceDigest TEXT NOT NULL, packageName TEXT NOT NULL, functionId TEXT NOT NULL, outcomeCategory TEXT NOT NULL, terminalCompletedAtEpochMillis INTEGER NOT NULL, diagnosticCode TEXT NOT NULL, diagnosticMessage TEXT NOT NULL)")
                db.execSQL("INSERT INTO diagnostic_records (recordSequence, correlationId, namespaceDigest, packageName, functionId, outcomeCategory, terminalCompletedAtEpochMillis, diagnosticCode, diagnosticMessage) SELECT rowid, correlationId, namespaceDigest, packageName, functionId, outcomeCategory, terminalCompletedAtEpochMillis, diagnosticCode, diagnosticMessage FROM diagnostic_records_v3")
                db.execSQL("DROP TABLE diagnostic_records_v3")
                db.execSQL("CREATE INDEX IF NOT EXISTS index_diagnostic_records_namespaceDigest_terminalCompletedAtEpochMillis_correlationId ON diagnostic_records(namespaceDigest, terminalCompletedAtEpochMillis, correlationId)")
            }
        }

        val ALL_MIGRATIONS: Array<Migration> = arrayOf(MIGRATION_1_4, MIGRATION_2_4, MIGRATION_3_4)

        private fun migrateLegacy(db: SupportSQLiteDatabase) {
            db.execSQL("ALTER TABLE diagnostic_records RENAME TO diagnostic_records_legacy")
            db.execSQL("CREATE TABLE IF NOT EXISTS diagnostic_records (recordSequence INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, correlationId TEXT NOT NULL, namespaceDigest TEXT NOT NULL, packageName TEXT NOT NULL, functionId TEXT NOT NULL, outcomeCategory TEXT NOT NULL, terminalCompletedAtEpochMillis INTEGER NOT NULL, diagnosticCode TEXT NOT NULL, diagnosticMessage TEXT NOT NULL)")
            db.execSQL("INSERT INTO diagnostic_records (correlationId, namespaceDigest, packageName, functionId, outcomeCategory, terminalCompletedAtEpochMillis, diagnosticCode, diagnosticMessage) SELECT recordId, '$LEGACY_NAMESPACE_DIGEST', packageName, functionId, outcomeCategory, terminalCompletedAtEpochMillis, outcomeCode, 'Legacy diagnostic record' FROM diagnostic_records_legacy")
            db.execSQL("DROP TABLE diagnostic_records_legacy")
            db.execSQL("CREATE INDEX IF NOT EXISTS index_diagnostic_records_namespaceDigest_terminalCompletedAtEpochMillis_correlationId ON diagnostic_records(namespaceDigest, terminalCompletedAtEpochMillis, correlationId)")
        }
    }
}
