package io.github.ole.funcexplorer.history

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction
import kotlinx.coroutines.flow.Flow

@Dao
interface HistoryDao {
    @Query("SELECT * FROM history_records ORDER BY capturedAtMillis DESC, recordId DESC")
    fun observeRecords(): Flow<List<HistoryRecordEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertRecord(record: HistoryRecordEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertArguments(arguments: List<HistoryArgumentSummaryEntity>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertResults(results: List<HistoryResultSummaryEntity>)

    @Query("SELECT * FROM history_argument_summaries WHERE recordId = :recordId ORDER BY ordinal")
    suspend fun arguments(recordId: String): List<HistoryArgumentSummaryEntity>

    @Query("SELECT * FROM history_result_summaries WHERE recordId = :recordId ORDER BY ordinal")
    suspend fun results(recordId: String): List<HistoryResultSummaryEntity>

    @Query("DELETE FROM history_records")
    suspend fun clearRecords()

    @Query("SELECT COUNT(*) FROM history_records")
    suspend fun countRecords(): Int

    @Query("SELECT recordId FROM history_records WHERE status = 'DISPATCHING'")
    suspend fun dispatchingIds(): List<String>

    @Query("UPDATE history_records SET status = 'UNKNOWN', outcomeCategory = 'TIMEOUT_OR_UNKNOWN' WHERE recordId IN (:recordIds)")
    suspend fun markUnknown(recordIds: List<String>)

    @Query("UPDATE history_records SET status = :status, outcomeCategory = :category WHERE recordId = :recordId AND status = 'DISPATCHING'")
    suspend fun completeDispatch(recordId: String, status: String, category: String?): Int

    @Query("DELETE FROM history_records WHERE recordId IN (SELECT recordId FROM history_records ORDER BY capturedAtMillis ASC, recordId ASC LIMIT :count)")
    suspend fun deleteOldest(count: Int)

    @Transaction
    suspend fun insertAggregate(
        record: HistoryRecordEntity,
        arguments: List<HistoryArgumentSummaryEntity>,
        results: List<HistoryResultSummaryEntity> = emptyList(),
    ) {
        insertRecord(record)
        insertArguments(arguments)
        insertResults(results)
    }
}
