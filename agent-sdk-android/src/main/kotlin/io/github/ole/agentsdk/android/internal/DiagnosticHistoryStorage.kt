package io.github.ole.agentsdk.android.internal

import android.content.Context
import androidx.room.Dao
import androidx.room.Entity
import androidx.room.Index
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.PrimaryKey
import androidx.room.Query
import androidx.room.withTransaction
import io.github.ole.agentsdk.api.CaptureProvenance
import io.github.ole.agentsdk.api.DiagnosticHistoryViewport
import io.github.ole.agentsdk.api.DiagnosticHistoryQuery
import io.github.ole.agentsdk.api.DiagnosticHistoryResult
import io.github.ole.agentsdk.api.DiagnosticOutcomeCategory
import io.github.ole.agentsdk.api.DiagnosticRecord
import io.github.ole.agentsdk.api.FunctionScope
import io.github.ole.agentsdk.api.InvocationCode
import io.github.ole.agentsdk.api.normalizeDiagnosticHistoryLimit

/**
 * Private, fail-open persistence for the fixed diagnostic envelope. Storage failures are
 * deliberately diagnostic-only: they never affect dispatch and never emit unsafe diagnostics.
 */
internal class DiagnosticHistoryStorage private constructor(
    private val database: DiagnosticHistoryDatabase?,
    private val dao: DiagnosticRecordDao?,
    private val cursorCodec: DiagnosticCursorCodec?,
) {
    suspend fun enqueue(record: DiagnosticRecord) {
        try {
            database?.withTransaction {
                val safeRecord = record.safeForPersistence()
                dao?.insert(safeRecord.toEntity(dao.nextHistorySequence()))
            }
        } catch (_: Throwable) {
            // Diagnostics are optional and must never affect invocation behavior.
        }
    }

    suspend fun history(requestedLimit: Int): DiagnosticHistoryViewport {
        val normalizedLimit = normalizeDiagnosticHistoryLimit(requestedLimit)
        return when (val result = history(DiagnosticHistoryQuery(limit = normalizedLimit))) {
            is DiagnosticHistoryResult.Page -> DiagnosticHistoryViewport(result.records, result.query.limit)
            DiagnosticHistoryResult.InvalidCursor -> DiagnosticHistoryViewport.empty(normalizedLimit)
        }
    }

    suspend fun history(request: DiagnosticHistoryQuery): DiagnosticHistoryResult {
        val query = request.normalized()
        return try {
            val codec = cursorCodec
            val cursor = query.cursor?.let { token -> codec?.decode(token, query) ?: return DiagnosticHistoryResult.InvalidCursor }
            val snapshotSequence = cursor?.snapshotSequence ?: dao?.maxHistorySequence().orZero()
            val records = dao?.newestFirstInSnapshot(
                packageName = query.packageName,
                functionId = query.functionId,
                outcomeCategory = query.outcomeCategory?.name,
                startCompletedAtEpochMillis = query.startCompletedAtEpochMillis,
                endCompletedAtEpochMillis = query.endCompletedAtEpochMillis,
                snapshotSequence = snapshotSequence,
                seekCompletedAtEpochMillis = cursor?.seekCompletedAtEpochMillis,
                seekRecordId = cursor?.seekRecordId,
                limit = query.limit + 1,
            ).orEmpty()
            val pageRows = records.take(query.limit)
            val nextCursor = if (records.size > query.limit && codec != null) {
                pageRows.lastOrNull()?.let { row ->
                    codec.encode(query, snapshotSequence, row.terminalCompletedAtEpochMillis, row.recordId)
                }
            } else {
                null
            }
            DiagnosticHistoryResult.Page(pageRows.map(DiagnosticRecordEntity::toRecord), query, nextCursor)
        } catch (_: Throwable) {
            DiagnosticHistoryResult.Page(emptyList(), query)
        }
    }

    fun close() {
        try {
            database?.close()
        } catch (_: Throwable) {
            // Closing diagnostics storage must remain invisible to SDK callers.
        }
    }

    companion object {
        const val DEFAULT_DATABASE_NAME = "agent-sdk-diagnostic-history.db"

        fun open(context: Context, name: String = DEFAULT_DATABASE_NAME): DiagnosticHistoryStorage = try {
            val database = DiagnosticHistoryDatabase.open(context, name)
            DiagnosticHistoryStorage(database, database.diagnosticRecordDao(), DiagnosticCursorCodec.open(context))
        } catch (_: Throwable) {
            DiagnosticHistoryStorage(database = null, dao = null, cursorCodec = null)
        }
    }
}

@Entity(
    tableName = "diagnostic_records",
    indices = [Index(value = ["terminalCompletedAtEpochMillis", "recordId"]), Index(value = ["historySequence"])],
)
internal data class DiagnosticRecordEntity(
    @PrimaryKey val recordId: String,
    val packageName: String,
    val functionId: String,
    val scope: String,
    val outcomeCategory: String,
    val outcomeCode: String,
    val terminalCompletedAtEpochMillis: Long,
    val captureProvenance: String,
    val requestPayloadJson: String?,
    val resultPayloadJson: String?,
    val historySequence: Long,
    val providerOrExceptionDetailAvailable: Boolean,
)

@Dao
internal interface DiagnosticRecordDao {
    @Insert(onConflict = OnConflictStrategy.ABORT)
    suspend fun insert(record: DiagnosticRecordEntity)

    @Query("SELECT COALESCE(MAX(historySequence), 0) + 1 FROM diagnostic_records")
    suspend fun nextHistorySequence(): Long

    @Query("SELECT COALESCE(MAX(historySequence), 0) FROM diagnostic_records")
    suspend fun maxHistorySequence(): Long?

    @Query(
        "SELECT * FROM diagnostic_records WHERE historySequence <= :snapshotSequence " +
            "AND (:packageName IS NULL OR packageName = :packageName) " +
            "AND (:functionId IS NULL OR functionId = :functionId) " +
            "AND (:outcomeCategory IS NULL OR outcomeCategory = :outcomeCategory) " +
            "AND (:startCompletedAtEpochMillis IS NULL OR terminalCompletedAtEpochMillis >= :startCompletedAtEpochMillis) " +
            "AND (:endCompletedAtEpochMillis IS NULL OR terminalCompletedAtEpochMillis <= :endCompletedAtEpochMillis) " +
            "AND (:seekCompletedAtEpochMillis IS NULL OR terminalCompletedAtEpochMillis < :seekCompletedAtEpochMillis " +
            "OR (terminalCompletedAtEpochMillis = :seekCompletedAtEpochMillis AND recordId < :seekRecordId)) " +
            "ORDER BY terminalCompletedAtEpochMillis DESC, recordId DESC LIMIT :limit",
    )
    suspend fun newestFirstInSnapshot(
        packageName: String?,
        functionId: String?,
        outcomeCategory: String?,
        startCompletedAtEpochMillis: Long?,
        endCompletedAtEpochMillis: Long?,
        snapshotSequence: Long,
        seekCompletedAtEpochMillis: Long?,
        seekRecordId: String?,
        limit: Int,
    ): List<DiagnosticRecordEntity>
}

private fun Long?.orZero(): Long = this ?: 0L

private fun DiagnosticRecord.safeForPersistence(): DiagnosticRecord = when {
    captureProvenance == CaptureProvenance.Captured && requestPayloadJson != null && resultPayloadJson != null -> this
    captureProvenance == CaptureProvenance.Disabled -> copy(requestPayloadJson = null, resultPayloadJson = null)
    else -> copy(
        captureProvenance = CaptureProvenance.SafelySkipped,
        requestPayloadJson = null,
        resultPayloadJson = null,
    )
}

private fun DiagnosticRecord.toEntity(historySequence: Long) = DiagnosticRecordEntity(
    recordId = recordId,
    packageName = packageName,
    functionId = functionId,
    scope = scope.name,
    outcomeCategory = outcomeCategory.name,
    outcomeCode = outcomeCode.name,
    terminalCompletedAtEpochMillis = terminalCompletedAtEpochMillis,
    captureProvenance = captureProvenance.name,
    requestPayloadJson = requestPayloadJson,
    resultPayloadJson = resultPayloadJson,
    historySequence = historySequence,
    providerOrExceptionDetailAvailable = providerOrExceptionDetailAvailable,
)

private fun DiagnosticRecordEntity.toRecord() = DiagnosticRecord(
    recordId = recordId,
    packageName = packageName,
    functionId = functionId,
    scope = FunctionScope.valueOf(scope),
    outcomeCategory = DiagnosticOutcomeCategory.valueOf(outcomeCategory),
    outcomeCode = InvocationCode.valueOf(outcomeCode),
    terminalCompletedAtEpochMillis = terminalCompletedAtEpochMillis,
    captureProvenance = CaptureProvenance.valueOf(captureProvenance),
    requestPayloadJson = requestPayloadJson,
    resultPayloadJson = resultPayloadJson,
    providerOrExceptionDetailAvailable = providerOrExceptionDetailAvailable,
)
