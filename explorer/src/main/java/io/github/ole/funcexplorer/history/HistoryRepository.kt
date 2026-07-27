package io.github.ole.funcexplorer.history

import android.content.Context
import kotlinx.coroutines.flow.Flow

data class SanitizedHistoryRecord(
    val recordId: String,
    val packageName: String,
    val functionId: String,
    val capturedAtMillis: Long,
    val status: String,
    val outcomeCategory: String?,
    val arguments: List<HistoryArgumentSummaryEntity> = emptyList(),
    val results: List<HistoryResultSummaryEntity> = emptyList(),
)

class HistoryRepository(private val dao: HistoryDao) {
    fun observeRecords(): Flow<List<HistoryRecordEntity>> = dao.observeRecords()

    suspend fun record(value: SanitizedHistoryRecord) {
        dao.insertAggregate(
            HistoryRecordEntity(
                value.recordId, value.packageName, value.functionId,
                value.capturedAtMillis, value.status, value.outcomeCategory,
            ),
            value.arguments,
            value.results,
        )
    }

    suspend fun arguments(recordId: String): List<HistoryArgumentSummaryEntity> = dao.arguments(recordId)

    suspend fun clear() = dao.clearRecords()

    suspend fun recoverInterrupted(): Int = HistoryRecovery(dao).recoverInterrupted()

    suspend fun complete(
        recordId: String,
        status: String,
        category: String?,
        results: List<HistoryResultSummaryEntity> = emptyList(),
    ): Boolean {
        val updated = dao.completeDispatch(recordId, status, category) == 1
        if (updated && results.isNotEmpty()) dao.insertResults(results)
        return updated
    }

    suspend fun enforceRetention(maxRecords: Int) {
        require(maxRecords > 0)
        val excess = dao.countRecords() - maxRecords
        if (excess > 0) dao.deleteOldest(excess)
    }

    companion object {
        fun open(context: Context): HistoryRepository = HistoryRepository(HistoryDatabase.open(context).historyDao())
    }
}
