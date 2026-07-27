package io.github.ole.funcexplorer.history

import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewmodel.compose.viewModel

@Composable
fun HistoryDestination(repository: HistoryRepository) {
    val historyViewModel: HistoryViewModel = viewModel(
        factory = object : ViewModelProvider.Factory {
            @Suppress("UNCHECKED_CAST")
            override fun <T : androidx.lifecycle.ViewModel> create(modelClass: Class<T>): T {
                require(modelClass.isAssignableFrom(HistoryViewModel::class.java))
                return HistoryViewModel(repository) as T
            }
        },
    )
    HistoryScreen(
        state = historyViewModel.uiState.collectAsState().value,
        onQueryChange = historyViewModel::updateQuery,
        onClear = historyViewModel::clear,
    )
}
