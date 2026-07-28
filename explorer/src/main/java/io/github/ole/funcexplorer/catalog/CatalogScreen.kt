package io.github.ole.funcexplorer.catalog

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.sizeIn
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.unit.dp
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.Refresh
import androidx.lifecycle.compose.collectAsStateWithLifecycle

const val CATALOG_LIST_TAG = "catalog_list"
const val CATALOG_QUERY_TAG = "catalog_query"
const val CATALOG_REFRESH_TAG = "catalog_refresh"
const val CATALOG_RETRY_TAG = "catalog_retry"
const val CATALOG_CLEAR_TAG = "catalog_clear"
const val CATALOG_LOADING_TAG = "catalog_loading"
const val CATALOG_EMPTY_TAG = "catalog_empty"
const val CATALOG_EMPTY_REFRESH_TAG = "catalog_empty_refresh"
const val CATALOG_NO_MATCH_TAG = "catalog_no_match"
const val CATALOG_REFRESHING_TAG = "catalog_refreshing"
const val CATALOG_STALE_TAG = "catalog_stale"
const val CATALOG_DIFF_TAG = "catalog_diff"

fun catalogFailureTag(category: CatalogFailure): String =
    "catalog_failure_${category.name.lowercase()}"

fun applicationGroupTag(packageName: String): String = "catalog_group_$packageName"

fun functionRowTag(key: FunctionKey): String =
    "catalog_function_${key.packageName}_${key.functionId}"

@Composable
fun CatalogScreen(
    viewModel: CatalogViewModel,
    onOpenDetail: (FunctionKey) -> Unit,
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    CatalogScreen(
        uiState = uiState,
        onQueryChange = viewModel::updateQuery,
        onClearFilter = viewModel::clearFilter,
        onToggleApplication = viewModel::toggleApplication,
        onOpenDetail = onOpenDetail,
        onRefresh = viewModel::refresh,
        onRetry = viewModel::retry,
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CatalogScreen(
    uiState: CatalogUiState,
    onQueryChange: (String) -> Unit,
    onClearFilter: () -> Unit,
    onToggleApplication: (String) -> Unit,
    onOpenDetail: (FunctionKey) -> Unit,
    onRefresh: () -> Unit,
    onRetry: () -> Unit,
) {
    val ready = uiState.content as? CatalogContent.Ready
    Scaffold(
        contentWindowInsets = WindowInsets.safeDrawing.only(
            WindowInsetsSides.Top + WindowInsetsSides.Horizontal,
        ),
        topBar = {
            TopAppBar(
                title = { Text("Function catalog") },
                actions = {
                    IconButton(
                        onClick = onRefresh,
                        enabled = ready?.isRefreshing != true,
                        modifier = Modifier
                            .testTag(CATALOG_REFRESH_TAG)
                            .semantics {
                                contentDescription = if (ready?.isRefreshing == true) {
                                    "Refreshing function catalog"
                                } else {
                                    "Refresh function catalog"
                                }
                            },
                    ) {
                        Icon(Icons.Default.Refresh, contentDescription = null)
                    }
                },
            )
        },
    ) { scaffoldPadding ->
        val layoutDirection = LocalLayoutDirection.current
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .testTag(CATALOG_LIST_TAG),
            contentPadding = PaddingValues(
                start = scaffoldPadding.calculateLeftPadding(layoutDirection) + 16.dp,
                top = scaffoldPadding.calculateTopPadding() + 12.dp,
                end = scaffoldPadding.calculateRightPadding(layoutDirection) + 16.dp,
                bottom = scaffoldPadding.calculateBottomPadding() + 24.dp,
            ),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            when (val content = uiState.content) {
                CatalogContent.Loading -> item("loading") {
                    StateCard(
                        tag = CATALOG_LOADING_TAG,
                        title = "Loading function catalog",
                        body = "Reading the current App Functions snapshot.",
                    )
                }

                is CatalogContent.Failed -> item("failure") {
                    FailureCard(content.failure, onRetry)
                }

                is CatalogContent.Ready -> {
                    item("search") {
                        OutlinedTextField(
                            value = content.query,
                            onValueChange = onQueryChange,
                            label = { Text("Filter functions") },
                            singleLine = true,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag(CATALOG_QUERY_TAG),
                        )
                    }
                    if (content.isRefreshing) {
                        item("refreshing") {
                            StateCard(
                                tag = CATALOG_REFRESHING_TAG,
                                title = "Refreshing catalog",
                                body = "Current snapshot remains available while discovery runs.",
                            )
                        }
                    }
                    content.staleFailure?.let { failure ->
                        item("stale") {
                            StaleCard(failure, onRetry)
                        }
                    }
                    content.changeSummary?.let { diff ->
                        item("diff") {
                            StateCard(
                                tag = CATALOG_DIFF_TAG,
                                title = "Catalog updated",
                                body = "${diff.added.size} added, ${diff.removed.size} removed, " +
                                    "${diff.updated.size} updated",
                            )
                        }
                    }
                    val projection = uiState.projection ?: return@LazyColumn
                    when {
                        projection.isEmptyCatalog -> item("empty") {
                            StateCard(
                                tag = CATALOG_EMPTY_TAG,
                                title = "No App Functions discovered",
                                body = "The current discovery completed successfully with an empty catalog.",
                                actionLabel = "Refresh",
                                actionTag = CATALOG_EMPTY_REFRESH_TAG,
                                onAction = onRefresh,
                            )
                        }

                        projection.hasNoMatches -> item("no_match") {
                            StateCard(
                                tag = CATALOG_NO_MATCH_TAG,
                                title = "No matching functions",
                                body = "Query: ${projection.query}\n" +
                                    "${projection.totalFunctionCount} functions in the full catalog.",
                                actionLabel = "Clear",
                                actionTag = CATALOG_CLEAR_TAG,
                                onAction = onClearFilter,
                            )
                        }

                        else -> projection.applications.forEach { projected ->
                            val application = projected.application
                            item(key = "group:${application.packageName}") {
                                ApplicationHeader(
                                    application = application,
                                    isExpanded = projected.isExpanded,
                                    onToggle = {
                                        onToggleApplication(application.packageName)
                                    },
                                )
                            }
                            if (projected.isExpanded) {
                                items(
                                    items = application.functions,
                                    key = { function ->
                                        "${function.key.packageName}:${function.key.functionId}"
                                    },
                                ) { function ->
                                    FunctionRow(function, onOpenDetail)
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ApplicationHeader(
    application: CatalogApplication,
    isExpanded: Boolean,
    onToggle: () -> Unit,
) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .sizeIn(minHeight = 48.dp)
            .testTag(applicationGroupTag(application.packageName))
            .semantics {
                stateDescription = if (isExpanded) "Expanded" else "Collapsed"
                contentDescription = "Application group ${application.packageName}"
            }
            .clickable(onClick = onToggle),
    ) {
        SelectionContainer {
            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                Text(application.label, style = MaterialTheme.typography.titleMedium)
                Text(application.packageName, style = MaterialTheme.typography.bodyMedium)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Text(
                        "${application.functions.size} functions",
                        style = MaterialTheme.typography.labelLarge,
                    )
                    IconButton(
                        onClick = onToggle,
                        modifier = Modifier.semantics {
                            contentDescription = if (isExpanded) {
                                "Collapse ${application.functions.size} functions"
                            } else {
                                "Expand ${application.functions.size} functions"
                            }
                        },
                    ) {
                        Icon(
                            imageVector = if (isExpanded) Icons.Default.ExpandLess else Icons.Default.ExpandMore,
                            contentDescription = null,
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun FunctionRow(
    function: CatalogFunction,
    onOpenDetail: (FunctionKey) -> Unit,
) {
    val enabledLabel = if (function.metadata.enabled) "Enabled" else "Disabled"
    Card(
        onClick = { onOpenDetail(function.key) },
        modifier = Modifier
            .fillMaxWidth()
            .sizeIn(minHeight = 48.dp)
            .testTag(functionRowTag(function.key))
            .semantics { stateDescription = enabledLabel },
    ) {
        SelectionContainer {
            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                Text(function.key.functionId, style = MaterialTheme.typography.titleMedium)
                Text(function.metadata.description.displayText())
                Text(enabledLabel, style = MaterialTheme.typography.labelLarge)
            }
        }
    }
}

@Composable
private fun FailureCard(
    failure: CatalogLoadFailure,
    onRetry: () -> Unit,
) {
    val title = when (failure.category) {
        CatalogFailure.PERMISSION -> "Permission denied"
        CatalogFailure.VISIBILITY -> "No visible App Function services"
        CatalogFailure.STALE_METADATA -> "App Function metadata is stale"
        CatalogFailure.PLATFORM_ERROR -> "App Functions platform unavailable"
    }
    StateCard(
        tag = catalogFailureTag(failure.category),
        title = title,
        body = failure.remediation,
        actionLabel = "Retry",
        actionTag = CATALOG_RETRY_TAG,
        onAction = onRetry,
    )
}

@Composable
private fun StaleCard(
    failure: CatalogLoadFailure,
    onRetry: () -> Unit,
) {
    StateCard(
        tag = CATALOG_STALE_TAG,
        title = "Showing a stale catalog snapshot",
        body = failure.remediation,
        actionLabel = "Retry",
        actionTag = CATALOG_RETRY_TAG,
        onAction = onRetry,
    )
}

@Composable
private fun StateCard(
    tag: String,
    title: String,
    body: String,
    actionLabel: String? = null,
    actionTag: String? = null,
    onAction: (() -> Unit)? = null,
) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .testTag(tag),
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Text(title, style = MaterialTheme.typography.titleMedium)
            SelectionContainer {
                Text(body, style = MaterialTheme.typography.bodyMedium)
            }
            if (actionLabel != null && onAction != null) {
                if (actionLabel == "Refresh") {
                    IconButton(
                        onClick = onAction,
                        modifier = Modifier
                            .then(if (actionTag == null) Modifier else Modifier.testTag(actionTag))
                            .semantics { contentDescription = "Refresh function catalog" },
                    ) {
                        Icon(Icons.Default.Refresh, contentDescription = null)
                    }
                } else {
                    FilledTonalButton(
                        onClick = onAction,
                        modifier = Modifier
                            .fillMaxWidth()
                            .sizeIn(minHeight = 48.dp)
                            .then(
                                if (actionTag == null) Modifier else Modifier.testTag(actionTag),
                            ),
                    ) {
                        Text(actionLabel)
                    }
                }
            }
        }
    }
}

internal fun AdvertisedText.displayText(): String = when (this) {
    is AdvertisedText.Value -> text
    AdvertisedText.NotAdvertised -> "Not advertised"
}
