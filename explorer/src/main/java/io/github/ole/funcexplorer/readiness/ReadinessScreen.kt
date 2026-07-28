package io.github.ole.funcexplorer.readiness

import android.content.ClipData
import android.content.ClipboardManager
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.sizeIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.colorResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.unit.dp
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Refresh
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import io.github.ole.funcexplorer.R
import io.github.ole.funcexplorer.smoke.SmokeFailure
import io.github.ole.funcexplorer.smoke.SmokeReview
import io.github.ole.funcexplorer.smoke.SmokeStage
import io.github.ole.funcexplorer.smoke.SmokeState

const val READINESS_LIST_TAG = "readiness_list"
const val READINESS_CARD_TAG = "readiness_card"
const val BROWSE_FUNCTIONS_TAG = "browse_functions"
const val HISTORY_BUTTON_TAG = "history_button"
const val SMOKE_REVIEW_TAG = "smoke_review"
const val SMOKE_REVIEW_PANEL_TAG = "smoke_review_panel"
const val SMOKE_AUTHORIZE_TAG = "smoke_authorize"
const val SMOKE_DISPATCH_TAG = "smoke_dispatch"
const val SMOKE_RESULT_STAGE_TAG = "smoke_stage_RESULT"

fun cardTag(id: ReadinessCardId): String = "readiness_card_${id.name}"

fun copyTag(id: ReadinessCardId): String = "copy_readiness_${id.name}"

@Composable
fun ReadinessScreen(
    viewModel: ReadinessViewModel,
    onBrowseFunctions: () -> Unit,
    onOpenHistory: () -> Unit = {},
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    ReadinessScreen(
        uiState = uiState,
        onRefresh = viewModel::refresh,
        onBrowseFunctions = onBrowseFunctions,
        onOpenHistory = onOpenHistory,
        onOpenSmokeReview = viewModel::openSmokeReview,
        onAuthorizeSmoke = viewModel::authorizeSmoke,
        onResetSmoke = viewModel::resetSmokeToReady,
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ReadinessScreen(
    uiState: ReadinessUiState,
    onRefresh: () -> Unit,
    onBrowseFunctions: () -> Unit,
    onOpenSmokeReview: () -> Unit,
    onAuthorizeSmoke: () -> Unit,
    onResetSmoke: () -> Unit = {},
    onOpenHistory: () -> Unit = {},
) {
    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(text = "App Functions Explorer") },
                actions = {
                    IconButton(
                        onClick = onRefresh,
                        enabled = !uiState.isRefreshing,
                        modifier = Modifier.semantics {
                            contentDescription = if (uiState.isRefreshing) "Checking readiness" else "Refresh readiness"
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
                .testTag(READINESS_LIST_TAG),
            contentPadding = PaddingValues(
                start = scaffoldPadding.calculateLeftPadding(layoutDirection) + 16.dp,
                top = scaffoldPadding.calculateTopPadding() + 12.dp,
                end = scaffoldPadding.calculateRightPadding(layoutDirection) + 16.dp,
                bottom = scaffoldPadding.calculateBottomPadding() + 24.dp,
            ),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            item(key = "readiness_intro") {
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(
                        text = "Readiness",
                        style = MaterialTheme.typography.headlineMedium,
                    )
                    Text(
                        text = "Local diagnostics only. Clean-image installed acceptance " +
                            "remains the authority for product integration.",
                        style = MaterialTheme.typography.bodyMedium,
                    )
                    uiState.errorMessage?.let { message ->
                        Text(
                            text = message,
                            color = MaterialTheme.colorScheme.error,
                            style = MaterialTheme.typography.bodyMedium,
                        )
                    }
                }
            }
            items(
                items = uiState.cards,
                key = ReadinessCardPresentation::id,
            ) { card ->
                ReadinessCard(card)
            }
            if (uiState.smokeState != SmokeState.Blocked) {
                item(key = "smoke_stage_evidence") {
                    SmokeStageEvidence(uiState.smokeState)
                }
                item(key = "browse_functions") {
                    FilledTonalButton(
                        onClick = onBrowseFunctions,
                        modifier = Modifier
                            .fillMaxWidth()
                            .sizeIn(minHeight = 48.dp)
                            .testTag(BROWSE_FUNCTIONS_TAG),
                    ) {
                        Text("Browse functions")
                    }
                }
                item(key = "history") {
                    TextButton(
                        onClick = onOpenHistory,
                        modifier = Modifier.fillMaxWidth().testTag(HISTORY_BUTTON_TAG),
                    ) { Text("Invocation history") }
                }
            }
            when (val smokeState = uiState.smokeState) {
                SmokeState.Blocked -> Unit
                SmokeState.Ready -> {
                    item(key = "fixed_smoke_review") {
                        Button(
                            onClick = onOpenSmokeReview,
                            modifier = Modifier
                                .fillMaxWidth()
                                .sizeIn(minHeight = 48.dp)
                                .testTag(SMOKE_REVIEW_TAG),
                        ) {
                            Text("Review fixed smoke call")
                        }
                    }
                }
                is SmokeState.Reviewing -> {
                    item(key = "fixed_smoke_review_panel") {
                        SmokeReviewPanel(
                            review = smokeState.request,
                            isDispatching = false,
                            onAuthorize = onAuthorizeSmoke,
                        )
                    }
                }
                is SmokeState.Dispatching -> {
                    item(key = "fixed_smoke_dispatch") {
                        SmokeReviewPanel(
                            review = smokeState.request,
                            isDispatching = true,
                            onAuthorize = onAuthorizeSmoke,
                        )
                    }
                }
                SmokeState.Passed,
                is SmokeState.Failed,
                -> {
                    item(key = "reset_smoke") {
                        FilledTonalButton(
                            onClick = onResetSmoke,
                            modifier = Modifier
                                .fillMaxWidth()
                                .sizeIn(minHeight = 48.dp),
                        ) {
                            Text("Return to ready")
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun SmokeReviewPanel(
    review: SmokeReview,
    isDispatching: Boolean,
    onAuthorize: () -> Unit,
) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .testTag(if (isDispatching) SMOKE_DISPATCH_TAG else SMOKE_REVIEW_PANEL_TAG),
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Text("Fixed smoke review", style = MaterialTheme.typography.titleLarge)
            EvidenceSection("Target package", review.packageName)
            EvidenceSection("Function", review.functionId)
            Text("Arguments: zero", style = MaterialTheme.typography.bodyMedium)
            EvidenceSection("Harmless behavior", review.harmlessBehavior)
            EvidenceSection("Expected marker", review.expectedMarker)
            Button(
                onClick = onAuthorize,
                enabled = !isDispatching,
                modifier = Modifier
                    .fillMaxWidth()
                    .sizeIn(minHeight = 48.dp)
                    .testTag(SMOKE_AUTHORIZE_TAG),
            ) {
                Text(if (isDispatching) "Dispatching…" else "Authorize one call")
            }
        }
    }
}

@Composable
private fun SmokeStageEvidence(state: SmokeState) {
    Card(modifier = Modifier.fillMaxWidth()) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Text("Smoke stages", style = MaterialTheme.typography.titleLarge)
            smokeStagePresentations(state).forEach { stage ->
                Column(
                    modifier = Modifier.testTag("smoke_stage_${stage.stage.name}"),
                    verticalArrangement = Arrangement.spacedBy(2.dp),
                ) {
                    Text("${stage.stage.name.lowercase().replaceFirstChar(Char::uppercase)} stage")
                    Text(stage.status, style = MaterialTheme.typography.labelLarge)
                    Text(stage.evidence, style = MaterialTheme.typography.bodyMedium)
                }
            }
        }
    }
}

private data class SmokeStagePresentation(
    val stage: SmokeStage,
    val status: String,
    val evidence: String,
)

private fun smokeStagePresentations(state: SmokeState): List<SmokeStagePresentation> =
    SmokeStage.entries.map { stage ->
        val reached = when (state) {
            SmokeState.Blocked -> SmokeStage.DISCOVERY
            SmokeState.Ready -> SmokeStage.READINESS
            is SmokeState.Reviewing -> SmokeStage.REVIEW
            is SmokeState.Dispatching -> SmokeStage.DISPATCH
            SmokeState.Passed -> SmokeStage.RESULT
            is SmokeState.Failed -> state.stage
        }
        val failed = state as? SmokeState.Failed
        val status = when {
            failed?.stage == stage -> "Failed"
            stage.ordinal < reached.ordinal -> "Passed"
            state == SmokeState.Passed && stage == SmokeStage.RESULT -> "Passed"
            stage == reached && state is SmokeState.Dispatching -> "In progress"
            stage == reached && state is SmokeState.Reviewing -> "Awaiting authorization"
            stage.ordinal <= reached.ordinal -> "Passed"
            else -> "Not started"
        }
        SmokeStagePresentation(
            stage = stage,
            status = status,
            evidence = when {
                failed?.stage == stage -> failureEvidence(failed.category)
                stage == SmokeStage.DISCOVERY && stage.ordinal <= reached.ordinal ->
                    "Fixed smoke function discovered."
                stage == SmokeStage.READINESS && stage.ordinal <= reached.ordinal ->
                    "All readiness gates passed."
                stage == SmokeStage.REVIEW && stage.ordinal <= reached.ordinal ->
                    "Fixed request reviewed without editable inputs."
                stage == SmokeStage.DISPATCH && state is SmokeState.Dispatching ->
                    "One authorization consumed before dispatch."
                stage == SmokeStage.DISPATCH && stage.ordinal < reached.ordinal ->
                    "Exactly one fixed call dispatched."
                stage == SmokeStage.RESULT && state == SmokeState.Passed ->
                    "Exact expected marker matched."
                else -> "No evidence yet."
            },
        )
    }

private fun failureEvidence(failure: SmokeFailure): String = when (failure) {
    SmokeFailure.PROVIDER_ERROR -> "Provider rejected the fixed smoke call."
    SmokeFailure.SECURITY_ERROR -> "Platform authorization rejected the fixed smoke call."
    SmokeFailure.UNSUPPORTED -> "App Functions execution is unsupported."
    SmokeFailure.PLATFORM_ERROR -> "Platform execution failed."
    SmokeFailure.UNEXPECTED_MARKER -> "Result did not match the expected marker."
    SmokeFailure.NOT_READY -> "Readiness no longer permits review or dispatch."
}

@Composable
private fun ReadinessCard(card: ReadinessCardPresentation) {
    val context = LocalContext.current
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .testTag(cardTag(card.id))
            .semantics {
                stateDescription = card.statusLabel
            },
    ) {
        Column(
            modifier = Modifier
                .padding(16.dp)
                .testTag(READINESS_CARD_TAG),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .padding(end = 12.dp),
                    verticalArrangement = Arrangement.spacedBy(2.dp),
                ) {
                    Text(
                        text = card.title,
                        style = MaterialTheme.typography.titleMedium,
                    )
                    Text(
                        text = card.statusLabel,
                        color = statusColor(card.statusLabel),
                        style = MaterialTheme.typography.labelLarge,
                    )
                }
                IconButton(
                    onClick = {
                        val clipboard = context.getSystemService(ClipboardManager::class.java)
                        clipboard.setPrimaryClip(
                            ClipData.newPlainText(card.title, card.copyPayload),
                        )
                    },
                    modifier = Modifier
                        .testTag(copyTag(card.id))
                        .semantics {
                            contentDescription = "Copy ${card.title} evidence and remediation"
                        },
                ) {
                    Icon(Icons.Default.ContentCopy, contentDescription = null)
                }
            }
            EvidenceSection(label = "Evidence", value = card.evidence)
            EvidenceSection(label = "Remediation", value = card.remediation)
        }
    }
}

@Composable
private fun EvidenceSection(label: String, value: String) {
    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
        Text(text = label, style = MaterialTheme.typography.labelMedium)
        Text(text = value, style = MaterialTheme.typography.bodyMedium)
    }
}

@Composable
private fun statusColor(status: String): Color = when (status) {
    "Failed", "Unavailable" -> MaterialTheme.colorScheme.error
    "Blocked" -> MaterialTheme.colorScheme.tertiary
    else -> MaterialTheme.colorScheme.primary
}

@Composable
fun ExplorerTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    @Suppress("UNUSED_PARAMETER") dynamicColor: Boolean = false,
    content: @Composable () -> Unit,
) {
    val colorScheme = if (darkTheme) {
        darkColorScheme(
            primary = colorResource(R.color.explorer_primary_dark),
            secondary = colorResource(R.color.explorer_secondary_dark),
            tertiary = colorResource(R.color.explorer_tertiary_dark),
        )
    } else {
        lightColorScheme(
            primary = colorResource(R.color.explorer_primary),
            secondary = colorResource(R.color.explorer_secondary),
            tertiary = colorResource(R.color.explorer_tertiary),
        )
    }
    MaterialTheme(colorScheme = colorScheme, content = content)
}
