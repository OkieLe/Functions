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
        val limit = normalizeDiagnosticHistoryLimit(requestedLimit)
        return try {
            val records = dao?.newestFirst(limit).orEmpty().map(DiagnosticRecordEntity::toRecord)
            DiagnosticHistoryViewport(records, limit)
        } catch (_: Throwable) {
            DiagnosticHistoryViewport.empty(limit)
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
            DiagnosticHistoryStorage(database, database.diagnosticRecordDao())
        } catch (_: Throwable) {
            DiagnosticHistoryStorage(database = null, dao = null)
        }
    }
}

@Entity(
    tableName = "diagnostic_records",
    indices = [Index(value = ["terminalCompletedAtEpochMillis", "recordId"])],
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

    @Query(
        "SELECT * FROM diagnostic_records " +
            "ORDER BY terminalCompletedAtEpochMillis DESC, recordId DESC LIMIT :limit",
    )
    suspend fun newestFirst(limit: Int): List<DiagnosticRecordEntity>
}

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
