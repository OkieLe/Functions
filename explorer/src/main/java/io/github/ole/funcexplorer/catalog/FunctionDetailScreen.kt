package io.github.ole.funcexplorer.catalog

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.sizeIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.material3.Card
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack

const val DETAIL_LIST_TAG = "function_detail_list"
const val DETAIL_BACK_TAG = "function_detail_back"
const val DETAIL_NOT_PRESENT_TAG = "function_detail_not_present"
const val DETAIL_SUMMARY_TAG = "function_detail_section_summary"
const val DETAIL_IDENTITY_TAG = "function_detail_section_identity"
const val DETAIL_PARAMETERS_TAG = "function_detail_section_parameters"
const val DETAIL_RESPONSE_TAG = "function_detail_section_response"
const val DETAIL_SCOPE_TAG = "function_detail_section_scope"
const val DETAIL_DEPRECATION_TAG = "function_detail_deprecation"
const val DETAIL_OPEN_FORM_TAG = "function_detail_open_form"

fun parameterRowTag(index: Int): String = "function_detail_parameter_$index"

fun responseRowTag(index: Int): String = "function_detail_response_$index"

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun FunctionDetailScreen(
    detail: CatalogDetailLookup,
    onBack: () -> Unit,
    onOpenForm: () -> Unit = {},
) {
    BackHandler(onBack = onBack)
    val function = (detail as? CatalogDetailLookup.Present)?.function
    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Function details") },
                navigationIcon = {
                    IconButton(
                        onClick = onBack,
                        modifier = Modifier
                            .testTag(DETAIL_BACK_TAG)
                            .semantics { contentDescription = "Back to function catalog" },
                    ) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = null)
                    }
                },
            )
        },
    ) { scaffoldPadding ->
        val layoutDirection = LocalLayoutDirection.current
        if (function == null) {
            NotPresentContent(scaffoldPadding)
        } else {
            DetailContent(function, scaffoldPadding, onOpenForm, layoutDirection)
        }
    }
}

@Composable
private fun NotPresentContent(scaffoldPadding: PaddingValues) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(scaffoldPadding)
            .padding(16.dp)
            .testTag(DETAIL_NOT_PRESENT_TAG),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Text(
            "Function no longer present in the current snapshot",
            style = MaterialTheme.typography.titleLarge,
        )
        Text(
            "Return to the catalog to inspect the current metadata.",
            style = MaterialTheme.typography.bodyMedium,
        )
    }
}

@Composable
private fun DetailContent(
    function: CatalogFunction,
    scaffoldPadding: PaddingValues,
    onOpenForm: () -> Unit,
    layoutDirection: LayoutDirection,
) {
    val metadata = function.metadata
    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .testTag(DETAIL_LIST_TAG),
        contentPadding = PaddingValues(
            start = scaffoldPadding.calculateLeftPadding(layoutDirection) + 16.dp,
            top = scaffoldPadding.calculateTopPadding() + 12.dp,
            end = scaffoldPadding.calculateRightPadding(layoutDirection) + 16.dp,
            bottom = scaffoldPadding.calculateBottomPadding() + 24.dp,
        ),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        item("summary") {
            DetailSection(
                tag = DETAIL_SUMMARY_TAG,
                order = 1,
                title = "Summary",
            ) {
                MetadataValue("Description", metadata.description.displayText())
            }
        }
        item("identity") {
            DetailSection(
                tag = DETAIL_IDENTITY_TAG,
                order = 2,
                title = "Identity and current status",
            ) {
                MetadataValue("Application", metadata.applicationLabel)
                MetadataValue("Package", function.key.packageName)
                MetadataValue("Function", function.key.functionId)
                MetadataValue("Enabled state", if (metadata.enabled) "Enabled" else "Disabled")
            }
        }
        item("parameters") {
            DetailSection(
                tag = DETAIL_PARAMETERS_TAG,
                order = 3,
                title = "Parameters",
            ) {
                if (metadata.parameters.isEmpty()) {
                    Text("Not advertised")
                }
            }
            TextButton(
                onClick = onOpenForm,
                modifier = Modifier.testTag(DETAIL_OPEN_FORM_TAG),
            ) { Text("Open form") }
        }
        itemsIndexed(
            items = metadata.parameters,
            key = { index, row -> "parameter:$index:${row.path}" },
        ) { index, row ->
            SchemaRowCard(row, parameterRowTag(index))
        }
        item("response") {
            DetailSection(
                tag = DETAIL_RESPONSE_TAG,
                order = 4,
                title = "Response schema",
            ) {
                MetadataValue("Schema", metadata.schema.displayText())
                MetadataValue("Description", metadata.responseDescription.displayText())
                if (metadata.response.isEmpty()) {
                    Text("Not advertised")
                }
            }
        }
        itemsIndexed(
            items = metadata.response,
            key = { index, row -> "response:$index:${row.path}" },
        ) { index, row ->
            SchemaRowCard(row, responseRowTag(index))
        }
        item("scope") {
            DetailSection(
                tag = DETAIL_SCOPE_TAG,
                order = 5,
                title = "Scope and deprecation",
            ) {
                MetadataValue("Scope", metadata.scope.displayText())
                DeprecationCard(metadata.deprecation)
            }
        }
    }
}

@Composable
private fun DetailSection(
    tag: String,
    order: Int,
    title: String,
    content: @Composable () -> Unit,
) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .testTag(tag)
            .semantics {
                contentDescription = "Detail section $order: $title"
            },
    ) {
        SelectionContainer {
            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Text(title, style = MaterialTheme.typography.titleLarge)
                content()
            }
        }
    }
}

@Composable
private fun SchemaRowCard(row: SchemaRow, tag: String) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .padding(start = (row.depth.coerceAtLeast(0) * 16).dp)
            .testTag(tag),
    ) {
        SelectionContainer {
            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                Text(row.path, style = MaterialTheme.typography.titleMedium)
                MetadataValue("Type", row.type)
                MetadataValue(
                    "Presence",
                    when (row.required) {
                        true -> "Required"
                        false -> "Optional"
                        null -> "Not advertised"
                    },
                )
                MetadataValue("Nullability", if (row.nullable) "Nullable" else "Not nullable")
                MetadataValue("Depth", row.depth.toString())
                MetadataValue("Children", row.note ?: "Not advertised")
                MetadataValue("Description", row.description.displayText())
            }
        }
    }
}

@Composable
private fun DeprecationCard(deprecation: AdvertisedText) {
    val advertised = deprecation is AdvertisedText.Value
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .testTag(DETAIL_DEPRECATION_TAG)
            .semantics {
                stateDescription =
                    if (advertised) "Deprecation advertised" else "Deprecation not advertised"
            },
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            Text(
                if (advertised) "Deprecated" else "Deprecation",
                color = if (advertised) {
                    MaterialTheme.colorScheme.error
                } else {
                    MaterialTheme.colorScheme.onSurface
                },
                style = MaterialTheme.typography.titleMedium,
            )
            Text(deprecation.displayText())
        }
    }
}

@Composable
private fun MetadataValue(label: String, value: String) {
    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
        Text(label, style = MaterialTheme.typography.labelMedium)
        Text(value, style = MaterialTheme.typography.bodyMedium)
    }
}
