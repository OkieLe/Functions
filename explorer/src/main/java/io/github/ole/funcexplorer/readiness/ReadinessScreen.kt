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
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.colorResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import io.github.ole.funcexplorer.R

const val READINESS_LIST_TAG = "readiness_list"
const val READINESS_CARD_TAG = "readiness_card"
const val SMOKE_REVIEW_TAG = "smoke_review"

fun cardTag(id: ReadinessCardId): String = "readiness_card_${id.name}"

fun copyTag(id: ReadinessCardId): String = "copy_readiness_${id.name}"

@Composable
fun ReadinessScreen(
    viewModel: ReadinessViewModel,
    onSmokeReview: (SmokeReviewAction) -> Unit,
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    ReadinessScreen(
        uiState = uiState,
        onRefresh = viewModel::refresh,
        onSmokeReview = onSmokeReview,
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ReadinessScreen(
    uiState: ReadinessUiState,
    onRefresh: () -> Unit,
    onSmokeReview: (SmokeReviewAction) -> Unit,
) {
    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(text = "App Functions Explorer") },
                actions = {
                    TextButton(
                        onClick = onRefresh,
                        modifier = Modifier.sizeIn(minWidth = 48.dp, minHeight = 48.dp),
                    ) {
                        Text(if (uiState.isRefreshing) "Checking…" else "Refresh")
                    }
                },
            )
        },
    ) { scaffoldPadding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .testTag(READINESS_LIST_TAG),
            contentPadding = PaddingValues(
                start = 16.dp,
                top = scaffoldPadding.calculateTopPadding() + 12.dp,
                end = 16.dp,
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
            uiState.smokeReviewAction?.let { action ->
                item(key = "fixed_smoke_review") {
                    Button(
                        onClick = { onSmokeReview(action) },
                        modifier = Modifier
                            .fillMaxWidth()
                            .sizeIn(minHeight = 48.dp)
                            .testTag(SMOKE_REVIEW_TAG),
                    ) {
                        Text("Review fixed smoke call")
                    }
                }
            }
        }
    }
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
                FilledTonalButton(
                    onClick = {
                        val clipboard = context.getSystemService(ClipboardManager::class.java)
                        clipboard.setPrimaryClip(
                            ClipData.newPlainText(card.title, card.copyPayload),
                        )
                    },
                    modifier = Modifier
                        .sizeIn(minWidth = 48.dp, minHeight = 48.dp)
                        .testTag(copyTag(card.id))
                        .semantics {
                            contentDescription = "Copy ${card.title} evidence and remediation"
                        },
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                ) {
                    Text("Copy")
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
