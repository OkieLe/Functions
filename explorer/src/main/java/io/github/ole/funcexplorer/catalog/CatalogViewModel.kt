package io.github.ole.funcexplorer.catalog

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

sealed interface CatalogContent {
    data object Loading : CatalogContent

    data class Ready(
        val snapshot: CatalogSnapshot,
        val query: String = "",
        val collapsedPackages: Set<String> = emptySet(),
        val isRefreshing: Boolean = false,
        val staleFailure: CatalogLoadFailure? = null,
        val changeSummary: CatalogDiff? = null,
    ) : CatalogContent

    data class Failed(val failure: CatalogLoadFailure) : CatalogContent
}

data class CatalogUiState(
    val content: CatalogContent = CatalogContent.Loading,
) {
    val projection: CatalogProjection?
        get() = (content as? CatalogContent.Ready)?.let { ready ->
            CatalogReducer.project(
                snapshot = ready.snapshot,
                query = ready.query,
                collapsedPackages = ready.collapsedPackages,
            )
        }
}

sealed interface CatalogDetailLookup {
    data class Present(val function: CatalogFunction) : CatalogDetailLookup

    data object NotPresent : CatalogDetailLookup
}

/**
 * Owns one automatic discovery followed only by developer-authorized refresh or retry events.
 *
 * Query, collapse, and detail operations are synchronous projections over the last complete
 * snapshot. Refresh generations prevent cancelled or otherwise superseded loads from publishing.
 */
class CatalogViewModel(
    private val loadCatalog: suspend () -> CatalogLoadResult,
    private val workerDispatcher: CoroutineDispatcher = Dispatchers.IO,
) : ViewModel() {
    constructor(
        repository: CatalogRepository,
        workerDispatcher: CoroutineDispatcher = Dispatchers.IO,
    ) : this(repository::load, workerDispatcher)

    private val mutableUiState = MutableStateFlow(CatalogUiState())
    val uiState: StateFlow<CatalogUiState> = mutableUiState.asStateFlow()
    private var loadJob: Job? = null
    private var loadGeneration: Long = 0

    init {
        startLoad()
    }

    fun updateQuery(query: String) {
        updateReady { ready -> ready.copy(query = query) }
    }

    fun clearFilter() {
        updateQuery("")
    }

    fun toggleApplication(packageName: String) {
        updateReady { ready ->
            val collapsed = ready.collapsedPackages.toMutableSet()
            if (!collapsed.add(packageName)) collapsed.remove(packageName)
            ready.copy(collapsedPackages = collapsed)
        }
    }

    fun detail(functionKey: FunctionKey): CatalogDetailLookup {
        val ready = mutableUiState.value.content as? CatalogContent.Ready
            ?: return CatalogDetailLookup.NotPresent
        val function = ready.snapshot.applications
            .asSequence()
            .flatMap { it.functions.asSequence() }
            .firstOrNull { it.key == functionKey }
        return function?.let(CatalogDetailLookup::Present) ?: CatalogDetailLookup.NotPresent
    }

    fun refresh() {
        startLoad()
    }

    fun retry() {
        startLoad()
    }

    private fun startLoad() {
        loadJob?.cancel()
        val generation = ++loadGeneration
        val contentAtStart = mutableUiState.value.content
        val previousSnapshot = (contentAtStart as? CatalogContent.Ready)?.snapshot
        mutableUiState.value = when (contentAtStart) {
            is CatalogContent.Ready -> CatalogUiState(
                contentAtStart.copy(
                    isRefreshing = true,
                    staleFailure = null,
                    changeSummary = null,
                ),
            )
            else -> CatalogUiState(CatalogContent.Loading)
        }
        loadJob = viewModelScope.launch(workerDispatcher) {
            val result = try {
                loadCatalog()
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (_: Exception) {
                CatalogLoadResult.Failure(platformFailure())
            }
            if (generation != loadGeneration) return@launch
            publish(result, previousSnapshot)
        }
    }

    private fun publish(
        result: CatalogLoadResult,
        previousSnapshot: CatalogSnapshot?,
    ) {
        when (result) {
            is CatalogLoadResult.Success -> {
                val latestReady = mutableUiState.value.content as? CatalogContent.Ready
                mutableUiState.value = CatalogUiState(
                    CatalogContent.Ready(
                        snapshot = result.snapshot,
                        query = latestReady?.query.orEmpty(),
                        collapsedPackages = latestReady?.collapsedPackages.orEmpty(),
                        isRefreshing = false,
                        staleFailure = null,
                        changeSummary = previousSnapshot?.let {
                            CatalogReducer.diff(it, result.snapshot)
                        },
                    ),
                )
            }
            is CatalogLoadResult.Failure -> {
                val latestReady = mutableUiState.value.content as? CatalogContent.Ready
                mutableUiState.value = if (latestReady == null || previousSnapshot == null) {
                    CatalogUiState(CatalogContent.Failed(result.failure))
                } else {
                    CatalogUiState(
                        latestReady.copy(
                            isRefreshing = false,
                            staleFailure = result.failure,
                            changeSummary = null,
                        ),
                    )
                }
            }
        }
    }

    private inline fun updateReady(transform: (CatalogContent.Ready) -> CatalogContent.Ready) {
        val ready = mutableUiState.value.content as? CatalogContent.Ready ?: return
        mutableUiState.value = CatalogUiState(transform(ready))
    }

    private fun platformFailure(): CatalogLoadFailure = CatalogLoadFailure(
        category = CatalogFailure.PLATFORM_ERROR,
        remediation = "Verify Android 16 App Functions support and retry discovery.",
    )
}
