package io.github.ole.agentsdk.android.internal.diagnostics

import android.content.Context
import androidx.room.Room
import androidx.room.withTransaction
import io.github.ole.agentsdk.api.DiagnosticHistoryQuery
import io.github.ole.agentsdk.api.DiagnosticHistoryResult
import io.github.ole.agentsdk.api.DiagnosticOutcomeCategory
import io.github.ole.agentsdk.api.DiagnosticRecord

/** Private Room adapter. It stores only the fixed-redacted diagnostic envelope. */
internal class DiagnosticStore private constructor(
    private val database: DiagnosticHistoryDatabase,
    private val cursorCodec: DiagnosticCursorCodec,
) {
    suspend fun append(namespaceDigest: String, terminal: TerminalDiagnostic) {
        database.withTransaction {
            database.records().insert(
                redactedEntity(namespaceDigest, terminal),
            )
            database.records().trim(namespaceDigest, RECORD_CAP)
        }
    }

    suspend fun history(namespaceDigest: String, requested: DiagnosticHistoryQuery): DiagnosticHistoryResult {
        val query = requested.normalized()
        val cursor = query.cursor?.let { cursorCodec.decode(it, namespaceDigest, query) }
            ?: if (query.cursor != null) return DiagnosticHistoryResult.InvalidCursor else null
        val snapshot = cursor?.snapshotSequence ?: database.records().maxSequence(namespaceDigest)
        val rows = database.records().newestInSnapshot(
            namespaceDigest, query.packageName, query.functionId, query.outcomeCategory?.name, query.correlationId,
            query.startCompletedAtEpochMillis, query.endCompletedAtEpochMillis, snapshot,
            cursor?.completedAtEpochMillis, cursor?.recordSequence, query.limit + 1,
        )
        val pageRows = rows.take(query.limit)
        val nextCursor = pageRows.lastOrNull()?.takeIf { rows.size > query.limit }?.let {
            cursorCodec.encode(namespaceDigest, query, snapshot, it.terminalCompletedAtEpochMillis, it.recordSequence)
        }
        return DiagnosticHistoryResult.Page(pageRows.map(::publicRecord), query, nextCursor)
    }

    fun close() = database.close()

    internal suspend fun retainedCountForTest(namespaceDigest: String): Int = database.records().count(namespaceDigest)

    companion object {
        const val DATABASE_NAME = "agent-sdk-diagnostic-history.db"
        const val LEGACY_DIAGNOSTICS_NAMESPACE = "legacy/agent-sdk-diagnostic-history"
        internal const val RECORD_CAP = 500

        fun open(context: Context, databaseName: String = DATABASE_NAME): DiagnosticStore = DiagnosticStore(
            database = Room.databaseBuilder(context.applicationContext, DiagnosticHistoryDatabase::class.java, databaseName)
                .addMigrations(DiagnosticHistoryDatabase.MIGRATION_1_3, DiagnosticHistoryDatabase.MIGRATION_2_3, DiagnosticHistoryDatabase.MIGRATION_3_4)
                .build(),
            cursorCodec = DiagnosticCursorCodec.open(context),
        )

        private fun redactedEntity(namespaceDigest: String, terminal: TerminalDiagnostic) = DiagnosticEntity(
            correlationId = terminal.correlationId, namespaceDigest = namespaceDigest,
            packageName = terminal.packageName, functionId = terminal.functionId,
            outcomeCategory = terminal.outcomeCategory.name,
            terminalCompletedAtEpochMillis = terminal.completedAtEpochMillis,
            diagnosticCode = terminal.outcomeCode.name, diagnosticMessage = fixedMessage(terminal.outcomeCode.name),
        )

        private fun publicRecord(entity: DiagnosticEntity) = DiagnosticRecord(
            correlationId = entity.correlationId, packageName = entity.packageName, functionId = entity.functionId,
            outcomeCategory = DiagnosticOutcomeCategory.valueOf(entity.outcomeCategory),
            terminalCompletedAtEpochMillis = entity.terminalCompletedAtEpochMillis,
            diagnosticCode = entity.diagnosticCode, diagnosticMessage = entity.diagnosticMessage,
        )

        private fun fixedMessage(code: String): String = "Terminal invocation recorded: $code"
    }
}
