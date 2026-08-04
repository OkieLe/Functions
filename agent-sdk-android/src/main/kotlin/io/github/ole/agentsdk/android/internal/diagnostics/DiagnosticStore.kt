package io.github.ole.agentsdk.android.internal.diagnostics

import android.content.Context
import androidx.room.Room
import androidx.room.withTransaction
import io.github.ole.agentsdk.api.DiagnosticHistoryQuery
import io.github.ole.agentsdk.api.DiagnosticHistoryResult
import io.github.ole.agentsdk.api.DiagnosticOutcomeCategory
import io.github.ole.agentsdk.api.DiagnosticRecord

/** Private Room adapter. It stores only the fixed-redacted diagnostic envelope. */
internal class DiagnosticStore private constructor(private val database: DiagnosticHistoryDatabase) {
    suspend fun append(namespaceDigest: String, terminal: TerminalDiagnostic) {
        database.withTransaction {
            database.records().insert(
                DiagnosticEntity(
                    correlationId = terminal.correlationId,
                    namespaceDigest = namespaceDigest,
                    packageName = terminal.packageName,
                    functionId = terminal.functionId,
                    outcomeCategory = terminal.outcomeCategory.name,
                    terminalCompletedAtEpochMillis = terminal.completedAtEpochMillis,
                    diagnosticCode = terminal.outcomeCode.name,
                    diagnosticMessage = fixedMessage(terminal.outcomeCode.name),
                ),
            )
            database.records().trim(namespaceDigest, RECORD_CAP)
        }
    }

    suspend fun history(namespaceDigest: String, requested: DiagnosticHistoryQuery): DiagnosticHistoryResult.Page {
        val query = requested.normalized()
        val records = database.records().newest(namespaceDigest, query.limit).asSequence()
            .filter { query.packageName == null || it.packageName == query.packageName }
            .filter { query.functionId == null || it.functionId == query.functionId }
            .filter { query.outcomeCategory == null || it.outcomeCategory == query.outcomeCategory.name }
            .filter { query.correlationId == null || it.correlationId == query.correlationId }
            .filter { query.startCompletedAtEpochMillis == null || it.terminalCompletedAtEpochMillis >= query.startCompletedAtEpochMillis }
            .filter { query.endCompletedAtEpochMillis == null || it.terminalCompletedAtEpochMillis <= query.endCompletedAtEpochMillis }
            .map { entity -> DiagnosticRecord(entity.correlationId, entity.packageName, entity.functionId,
                DiagnosticOutcomeCategory.valueOf(entity.outcomeCategory), entity.terminalCompletedAtEpochMillis,
                entity.diagnosticCode, entity.diagnosticMessage) }
            .toList()
        return DiagnosticHistoryResult.Page(records, query)
    }

    fun close() = database.close()

    companion object {
        const val DATABASE_NAME = "agent-sdk-diagnostic-history.db"
        const val LEGACY_DIAGNOSTICS_NAMESPACE = "legacy/agent-sdk-diagnostic-history"
        private const val RECORD_CAP = 64

        fun open(context: Context): DiagnosticStore = DiagnosticStore(
            Room.databaseBuilder(context.applicationContext, DiagnosticHistoryDatabase::class.java, DATABASE_NAME)
                .addMigrations(DiagnosticHistoryDatabase.MIGRATION_1_3, DiagnosticHistoryDatabase.MIGRATION_2_3)
                .build(),
        )

        private fun fixedMessage(code: String): String = "Terminal invocation recorded: $code"
    }
}
