package io.github.ole.funcexplorer.history

import io.github.ole.functions.api.AppFunctionSdkClient
import io.github.ole.functions.api.diagnostics.DEFAULT_DIAGNOSTIC_HISTORY_LIMIT
import io.github.ole.functions.api.diagnostics.DiagnosticHistoryQuery
import io.github.ole.functions.api.diagnostics.DiagnosticHistoryResult
import io.github.ole.functions.api.diagnostics.DiagnosticRecord
import io.github.ole.functions.api.diagnostics.normalizeDiagnosticHistoryLimit
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

sealed interface DiagnosticHistoryState {
    data object Loading : DiagnosticHistoryState
    data class Page(val records: List<DiagnosticRecord>, val nextCursor: String?) : DiagnosticHistoryState
    data object Empty : DiagnosticHistoryState
    data object Unavailable : DiagnosticHistoryState
    data object InvalidCursor : DiagnosticHistoryState
}

/** Presents SDK-owned diagnostic pages only; Host retains no history cache or filters. */
class HistoryViewModel(
    private val client: AppFunctionSdkClient,
    private val workerDispatcher: CoroutineDispatcher = Dispatchers.IO,
    pageLimit: Int = DEFAULT_DIAGNOSTIC_HISTORY_LIMIT,
) : ViewModel() {
    private val limit = normalizeDiagnosticHistoryLimit(pageLimit)
    private val mutableState = MutableStateFlow<DiagnosticHistoryState>(DiagnosticHistoryState.Loading)
    val state: StateFlow<DiagnosticHistoryState> = mutableState.asStateFlow()

    fun refresh() = load(cursor = null, replace = true)

    fun nextPage() {
        val page = state.value as? DiagnosticHistoryState.Page ?: return
        page.nextCursor?.let { load(cursor = it, replace = false) }
    }

    private fun load(cursor: String?, replace: Boolean) {
        val priorRecords = (state.value as? DiagnosticHistoryState.Page)?.records.orEmpty()
        mutableState.value = DiagnosticHistoryState.Loading
        viewModelScope.launch {
            try {
                when (val result = withContext(workerDispatcher) {
                    client.diagnosticHistory(DiagnosticHistoryQuery(limit = limit, cursor = cursor))
                }) {
                    is DiagnosticHistoryResult.Page -> {
                        val records = if (replace) result.records else priorRecords + result.records
                        mutableState.value = if (records.isEmpty()) DiagnosticHistoryState.Empty
                        else DiagnosticHistoryState.Page(records, result.nextCursor)
                    }
                    DiagnosticHistoryResult.Unavailable -> mutableState.value = DiagnosticHistoryState.Unavailable
                    DiagnosticHistoryResult.InvalidCursor -> mutableState.value = DiagnosticHistoryState.InvalidCursor
                }
            } catch (cancelled: CancellationException) {
                throw cancelled
            }
        }
    }
}
