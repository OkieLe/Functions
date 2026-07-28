package io.github.ole.funcexplorer.invocation

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp

const val INVOCATION_REVIEW_LIST_TAG = "invocation_review_list"
const val INVOCATION_REVIEW_BACK_TAG = "invocation_review_back"
const val INVOCATION_REVIEW_CONFIRM_TAG = "invocation_review_confirm"
const val INVOCATION_REVIEW_FIELD_TAG = "invocation_review_field"

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun InvocationReviewScreen(
    request: ReviewedInvocation,
    onBack: () -> Unit,
    onConfirm: () -> Unit,
) {
    BackHandler(onBack = onBack)
    Scaffold(
        modifier = Modifier.safeDrawingPadding(),
        topBar = {
            TopAppBar(
                title = { Text("Review invocation") },
                navigationIcon = {
                    TextButton(
                        onClick = onBack,
                        modifier = Modifier.testTag(INVOCATION_REVIEW_BACK_TAG),
                    ) { Text("Back") }
                },
            )
        },
    ) { padding ->
        LazyColumn(
            modifier = Modifier.fillMaxSize().testTag(INVOCATION_REVIEW_LIST_TAG),
            contentPadding = PaddingValues(
                start = 16.dp,
                top = padding.calculateTopPadding() + 16.dp,
                end = 16.dp,
                bottom = padding.calculateBottomPadding() + 24.dp,
            ),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            item("target") {
                Card(Modifier.fillMaxWidth()) {
                    Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text("Exact target", style = MaterialTheme.typography.titleLarge)
                        Text("Package: ${request.functionKey.packageName}")
                        Text("Function: ${request.functionKey.functionId}")
                    }
                }
            }
            item("arguments-title") {
                Text("Canonical arguments", style = MaterialTheme.typography.titleLarge)
            }
            items(request.arguments.reviewSummaries(), key = ReviewFieldSummary::path) { summary ->
                Card(Modifier.fillMaxWidth().testTag(INVOCATION_REVIEW_FIELD_TAG)) {
                    Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text(summary.path, style = MaterialTheme.typography.titleMedium)
                        Text("Presence: ${summary.presence}")
                        Text("Type: ${summary.type}")
                        Text("Shape: ${summary.shape}")
                    }
                }
            }
            item("confirm") {
                Button(
                    onClick = onConfirm,
                    modifier = Modifier.fillMaxWidth().testTag(INVOCATION_REVIEW_CONFIRM_TAG),
                ) { Text("Confirm") }
            }
        }
    }
}
