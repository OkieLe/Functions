package io.github.ole.todo.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.sizeIn
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.PrimaryTabRow
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Tab
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import io.github.ole.todo.R
import kotlinx.coroutines.delay

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DiagnosticsScreen(
    viewModel: DiagnosticsViewModel,
    onBack: () -> Unit,
    contractContent: @Composable () -> Unit = { ContractReference() },
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    var selectedTab by remember { mutableIntStateOf(HISTORY_TAB) }
    var selectedInvocation by remember { mutableStateOf<InvocationPresentation?>(null) }
    val snackbarHostState = remember { SnackbarHostState() }
    val copiedMessage = androidx.compose.ui.res.stringResource(R.string.todo_id_copied)

    LaunchedEffect(Unit) {
        while (true) {
            viewModel.refreshTime()
            delay(TIME_REFRESH_MILLIS)
        }
    }

    Scaffold(
        snackbarHost = {
            SnackbarHost(
                hostState = snackbarHostState,
                modifier = Modifier.semantics { liveRegion = LiveRegionMode.Polite },
            )
        },
        topBar = {
            Column {
                TopAppBar(
                    title = {
                        Text(
                            text = androidx.compose.ui.res.stringResource(R.string.diagnostics),
                            style = MaterialTheme.typography.titleLarge,
                        )
                    },
                    navigationIcon = {
                        val backLabel = androidx.compose.ui.res.stringResource(R.string.back_to_todos)
                        IconButton(
                            onClick = onBack,
                            modifier = Modifier
                                .sizeIn(minWidth = 48.dp, minHeight = 48.dp)
                                .semantics { contentDescription = backLabel }
                                .testTag("diagnostics_up"),
                        ) {
                            Text("‹", style = MaterialTheme.typography.headlineMedium)
                        }
                    },
                )
                PrimaryTabRow(selectedTabIndex = selectedTab) {
                    DiagnosticsTab(
                        title = androidx.compose.ui.res.stringResource(R.string.history),
                        selected = selectedTab == HISTORY_TAB,
                        onClick = { selectedTab = HISTORY_TAB },
                        testTag = "history_tab",
                    )
                    DiagnosticsTab(
                        title = androidx.compose.ui.res.stringResource(R.string.contract),
                        selected = selectedTab == CONTRACT_TAB,
                        onClick = { selectedTab = CONTRACT_TAB },
                        testTag = "contract_tab",
                    )
                }
            }
        },
    ) { scaffoldPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(scaffoldPadding),
            contentAlignment = Alignment.TopCenter,
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .fillMaxHeight()
                    .widthIn(max = 600.dp),
            ) {
                when (selectedTab) {
                    HISTORY_TAB -> InvocationHistory(
                        state = state,
                        onOpenInvocation = { selectedInvocation = it },
                    )
                    else -> Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .testTag("contract_tab_content"),
                    ) {
                        contractContent()
                    }
                }
            }
        }
    }

    selectedInvocation?.let { invocation ->
        InvocationDetailSheet(
            invocation = invocation,
            onCopy = {
                snackbarHostState.currentSnackbarData?.dismiss()
                snackbarHostState.showSnackbar(copiedMessage)
            },
            onDismiss = { selectedInvocation = null },
        )
    }
}

@Composable
private fun DiagnosticsTab(
    title: String,
    selected: Boolean,
    onClick: () -> Unit,
    testTag: String,
) {
    Tab(
        selected = selected,
        onClick = onClick,
        modifier = Modifier
            .sizeIn(minHeight = 48.dp)
            .testTag(testTag),
        text = { Text(title) },
    )
}

@Composable
private fun InvocationHistory(
    state: DiagnosticsUiState,
    onOpenInvocation: (InvocationPresentation) -> Unit,
) {
    if (state.invocations.isEmpty()) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .testTag("empty_history"),
            contentAlignment = Alignment.Center,
        ) {
            Column(
                modifier = Modifier.padding(32.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(16.dp),
            ) {
                Text(
                    text = androidx.compose.ui.res.stringResource(R.string.no_app_function_calls),
                    style = MaterialTheme.typography.headlineSmall,
                )
                Text(
                    text = androidx.compose.ui.res.stringResource(R.string.empty_history_guidance),
                    style = MaterialTheme.typography.bodyLarge,
                )
            }
        }
        return
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .testTag("history_list"),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 16.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        items(
            items = state.invocations,
            key = InvocationPresentation::invocationId,
        ) { invocation ->
            InvocationRow(invocation, onClick = { onOpenInvocation(invocation) })
        }
    }
}

@Composable
private fun InvocationRow(
    invocation: InvocationPresentation,
    onClick: () -> Unit,
) {
    val statusColor = when (invocation.status.role) {
        InvocationStatusRole.SUCCESS -> MaterialTheme.colorScheme.primary
        InvocationStatusRole.FAILURE -> MaterialTheme.colorScheme.error
    }
    Card(
        onClick = onClick,
        modifier = Modifier
            .fillMaxWidth()
            .testTag("invocation_${invocation.invocationId}"),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
        ),
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Text(
                    text = invocation.functionName,
                    modifier = Modifier.weight(1f),
                    style = MaterialTheme.typography.titleMedium,
                )
                Text(
                    text = invocation.relativeTime,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    style = MaterialTheme.typography.labelMedium,
                )
            }
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                modifier = Modifier.semantics {
                    contentDescription = invocation.status.label
                },
            ) {
                Text(invocation.status.icon, color = statusColor)
                Text(
                    text = invocation.status.label,
                    color = statusColor,
                    style = MaterialTheme.typography.labelLarge,
                )
            }
            Text(
                text = invocation.inputSummary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                style = MaterialTheme.typography.bodyMedium,
            )
        }
    }
}

private const val HISTORY_TAB = 0
private const val CONTRACT_TAB = 1
private const val TIME_REFRESH_MILLIS = 60_000L
