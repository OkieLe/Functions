package io.github.ole.functions.android.internal.diagnostics

import androidx.room.Dao
import androidx.room.Database
import androidx.room.Entity
import androidx.room.Index
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.PrimaryKey
import androidx.room.Query
import androidx.room.RoomDatabase

@Entity(tableName = "diagnostic_records", indices = [Index(value = ["namespaceDigest", "terminalCompletedAtEpochMillis", "correlationId"])])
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
        WHERE namespaceDigest = :namespaceDigest AND (:packageName IS NULL OR packageName = :packageName)
            AND (:functionId IS NULL OR functionId = :functionId) AND (:outcomeCategory IS NULL OR outcomeCategory = :outcomeCategory)
            AND (:correlationId IS NULL OR correlationId = :correlationId) AND (:startCompletedAtEpochMillis IS NULL OR terminalCompletedAtEpochMillis >= :startCompletedAtEpochMillis)
            AND (:endCompletedAtEpochMillis IS NULL OR terminalCompletedAtEpochMillis <= :endCompletedAtEpochMillis)
            AND recordSequence <= :snapshotSequence AND (:seekCompletedAtEpochMillis IS NULL OR terminalCompletedAtEpochMillis < :seekCompletedAtEpochMillis
                OR (terminalCompletedAtEpochMillis = :seekCompletedAtEpochMillis AND recordSequence < :seekRecordSequence))
        ORDER BY terminalCompletedAtEpochMillis DESC, recordSequence DESC LIMIT :limit
    """)
    suspend fun newestInSnapshot(
        namespaceDigest: String, packageName: String?, functionId: String?, outcomeCategory: String?, correlationId: String?,
        startCompletedAtEpochMillis: Long?, endCompletedAtEpochMillis: Long?, snapshotSequence: Long,
        seekCompletedAtEpochMillis: Long?, seekRecordSequence: Long?, limit: Int
    ): List<DiagnosticEntity>
    @Query("SELECT COALESCE(MAX(recordSequence), 0) FROM diagnostic_records WHERE namespaceDigest = :namespaceDigest")
    suspend fun maxSequence(namespaceDigest: String): Long
    @Query("SELECT COUNT(*) FROM diagnostic_records WHERE namespaceDigest = :namespaceDigest")
    suspend fun count(namespaceDigest: String): Int
    @Query("""
        DELETE FROM diagnostic_records WHERE namespaceDigest = :namespaceDigest AND recordSequence NOT IN (
            SELECT recordSequence FROM diagnostic_records WHERE namespaceDigest = :namespaceDigest
            ORDER BY terminalCompletedAtEpochMillis DESC, recordSequence DESC LIMIT :cap
        )
    """)
    suspend fun trim(namespaceDigest: String, cap: Int)
}

@Database(entities = [DiagnosticEntity::class], version = 1, exportSchema = true)
internal abstract class DiagnosticHistoryDatabase : RoomDatabase() {
    abstract fun records(): DiagnosticDao
}
