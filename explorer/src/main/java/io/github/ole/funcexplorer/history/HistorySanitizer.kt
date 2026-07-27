package io.github.ole.funcexplorer.history

import io.github.ole.funcexplorer.forms.CanonicalArguments
import io.github.ole.funcexplorer.invocation.InvocationResultNode
import io.github.ole.funcexplorer.invocation.reviewSummaries

/** Converts bounded Phase 8/9 projections into storage rows without raw cross-app values. */
object HistorySanitizer {
    fun arguments(recordId: String, arguments: CanonicalArguments): List<HistoryArgumentSummaryEntity> =
        arguments.reviewSummaries().mapIndexed { index, summary ->
            HistoryArgumentSummaryEntity(recordId, index, summary.path, summary.presence, summary.type, summary.shape)
        }

    fun results(recordId: String, result: InvocationResultNode): List<HistoryResultSummaryEntity> {
        val rows = mutableListOf<HistoryResultSummaryEntity>()
        fun visit(path: String, node: InvocationResultNode) {
            when (node) {
                is InvocationResultNode.Scalar -> rows += HistoryResultSummaryEntity(recordId, rows.size, path, "SCALAR", node.type, "bounded scalar")
                is InvocationResultNode.Unsupported -> rows += HistoryResultSummaryEntity(recordId, rows.size, path, "UNSUPPORTED", null, "reason category")
                is InvocationResultNode.Truncated -> rows += HistoryResultSummaryEntity(recordId, rows.size, path, "TRUNCATED", null, "bounded limit")
                is InvocationResultNode.Object -> node.fields.forEach { entry -> visit(entry.path, entry.value) }
            }
        }
        visit("result", result)
        return rows
    }
}
