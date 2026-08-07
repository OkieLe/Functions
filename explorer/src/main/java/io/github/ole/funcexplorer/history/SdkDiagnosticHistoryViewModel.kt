package io.github.ole.funcexplorer.history

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import io.github.ole.agentsdk.api.AppFunctionSdkClient
import io.github.ole.agentsdk.api.diagnostics.DEFAULT_DIAGNOSTIC_HISTORY_LIMIT
import io.github.ole.agentsdk.api.diagnostics.DiagnosticHistoryQuery
import io.github.ole.agentsdk.api.diagnostics.DiagnosticHistoryResult
import io.github.ole.agentsdk.api.diagnostics.DiagnosticRecord
import io.github.ole.agentsdk.api.diagnostics.normalizeDiagnosticHistoryLimit
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

sealed interface SdkDiagnosticHistoryState {
    data object Loading : SdkDiagnosticHistoryState
    data class Page(val records: List<DiagnosticRecord>, val nextCursor: String?) : SdkDiagnosticHistoryState
    data object Empty : SdkDiagnosticHistoryState
    data object Unavailable : SdkDiagnosticHistoryState
    data object InvalidCursor : SdkDiagnosticHistoryState
}

/** Presents SDK-owned diagnostic pages only; Explorer retains no history cache or filters. */
class SdkDiagnosticHistoryViewModel(
    private val client: AppFunctionSdkClient,
    private val workerDispatcher: CoroutineDispatcher = Dispatchers.IO,
    pageLimit: Int = DEFAULT_DIAGNOSTIC_HISTORY_LIMIT,
) : ViewModel() {
    private val limit = normalizeDiagnosticHistoryLimit(pageLimit)
    private val mutableState = MutableStateFlow<SdkDiagnosticHistoryState>(SdkDiagnosticHistoryState.Loading)
    val state: StateFlow<SdkDiagnosticHistoryState> = mutableState.asStateFlow()

    fun refresh() = load(cursor = null, replace = true)

    fun nextPage() {
        val page = state.value as? SdkDiagnosticHistoryState.Page ?: return
        page.nextCursor?.let { load(cursor = it, replace = false) }
    }

    private fun load(cursor: String?, replace: Boolean) {
        val priorRecords = (state.value as? SdkDiagnosticHistoryState.Page)?.records.orEmpty()
        mutableState.value = SdkDiagnosticHistoryState.Loading
        viewModelScope.launch {
            try {
                when (val result = withContext(workerDispatcher) {
                    client.diagnosticHistory(DiagnosticHistoryQuery(limit = limit, cursor = cursor))
                }) {
                    is DiagnosticHistoryResult.Page -> {
                        val records = if (replace) result.records else priorRecords + result.records
                        mutableState.value = if (records.isEmpty()) SdkDiagnosticHistoryState.Empty
                        else SdkDiagnosticHistoryState.Page(records, result.nextCursor)
                    }
                    DiagnosticHistoryResult.Unavailable -> mutableState.value = SdkDiagnosticHistoryState.Unavailable
                    DiagnosticHistoryResult.InvalidCursor -> mutableState.value = SdkDiagnosticHistoryState.InvalidCursor
                }
            } catch (cancelled: CancellationException) {
                throw cancelled
            }
        }
    }
}
