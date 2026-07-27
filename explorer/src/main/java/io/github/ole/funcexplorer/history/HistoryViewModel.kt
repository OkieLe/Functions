package io.github.ole.funcexplorer.history

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class HistoryFilter(
    val query: String = "",
    val category: String? = null,
)

data class HistoryUiState(
    val records: List<HistoryRecordEntity> = emptyList(),
    val filter: HistoryFilter = HistoryFilter(),
    val isClearing: Boolean = false,
) {
    val visibleRecords: List<HistoryRecordEntity>
        get() = records.filter { record ->
            (filter.category == null || record.outcomeCategory == filter.category) &&
                (filter.query.isBlank() ||
                    record.packageName.contains(filter.query, ignoreCase = true) ||
                    record.functionId.contains(filter.query, ignoreCase = true))
        }
}

class HistoryViewModel(private val repository: HistoryRepository) : ViewModel() {
    private val filter = MutableStateFlow(HistoryFilter())
    val uiState: StateFlow<HistoryUiState> = combine(repository.observeRecords(), filter) { records, current ->
        HistoryUiState(records, current)
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), HistoryUiState())

    fun updateQuery(query: String) { filter.value = filter.value.copy(query = query) }

    fun updateCategory(category: String?) { filter.value = filter.value.copy(category = category) }

    fun clear() {
        viewModelScope.launch { repository.clear() }
    }
}
