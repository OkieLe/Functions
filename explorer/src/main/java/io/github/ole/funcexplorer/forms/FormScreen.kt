package io.github.ole.funcexplorer.forms

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.RemoveCircleOutline

const val FORM_LIST_TAG = "form_list"
const val FORM_BLOCKED_TAG = "form_blocked"
const val FORM_BACK_TAG = "form_back"
const val FORM_ERROR_TAG = "form_error"
const val FORM_REVIEW_TAG = "form_review"

fun formFieldTag(path: String): String = "form_field_${path.replace(Regex("[^A-Za-z0-9_]"), "_")}"

@OptIn(androidx.compose.material3.ExperimentalMaterial3Api::class)
@Composable
fun FunctionInputScreen(
    uiState: FormUiState,
    onBack: () -> Unit,
    onSetPresence: (String, ArgumentPresence) -> Unit,
    onSetRaw: (String, String) -> Unit,
    onOpenReview: () -> Unit = {},
) {
    BackHandler(onBack = onBack)
    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Function form") },
                navigationIcon = {
                    IconButton(
                        onClick = onBack,
                        modifier = Modifier
                            .testTag(FORM_BACK_TAG)
                            .semantics { contentDescription = "Back to function details" },
                    ) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = null)
                    }
                },
            )
        },
    ) { padding ->
        when (val schema = uiState.schema) {
            is FormSchema.Unsupported -> UnsupportedForm(schema.issue, padding)
            is FormSchema.Supported -> SupportedForm(schema, uiState, padding, onSetPresence, onSetRaw, onOpenReview)
        }
    }
}

@Composable
private fun UnsupportedForm(issue: UnsupportedSchema, padding: PaddingValues) {
    Column(
        modifier = Modifier.fillMaxSize().padding(padding).padding(16.dp).testTag(FORM_BLOCKED_TAG),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Text("Unsupported form schema", style = MaterialTheme.typography.titleLarge)
        Text("Path: ${issue.path}")
        Text("Reason: ${issue.reason}")
        Text("This function is blocked until its advertised schema is supported.")
    }
}

@Composable
private fun SupportedForm(
    schema: FormSchema.Supported,
    state: FormUiState,
    padding: PaddingValues,
    onSetPresence: (String, ArgumentPresence) -> Unit,
    onSetRaw: (String, String) -> Unit,
    onOpenReview: () -> Unit,
) {
    val errors = (state.validation as? FormValidationResult.Invalid)?.errors.orEmpty()
    LazyColumn(
        modifier = Modifier.fillMaxSize().padding(padding).testTag(FORM_LIST_TAG),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        items(schema.fields, key = FormFieldSchema::path) { field ->
            FieldControl(field, state.draft, onSetPresence, onSetRaw)
        }
        if (errors.isNotEmpty()) {
            item {
                Card(modifier = Modifier.fillMaxWidth().testTag(FORM_ERROR_TAG)) {
                    Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text("Fix these values", style = MaterialTheme.typography.titleMedium)
                        errors.forEach { error -> Text("${error.path}: ${error.reason}") }
                    }
                }
            }
        }
        item {
            Button(
                onClick = onOpenReview,
                enabled = state.validation is FormValidationResult.Valid,
                modifier = Modifier.fillMaxWidth().testTag(FORM_REVIEW_TAG),
            ) { Text("Review invocation") }
        }
    }
}

@Composable
private fun FieldControl(
    field: FormFieldSchema,
    draft: ArgumentDraft,
    onSetPresence: (String, ArgumentPresence) -> Unit,
    onSetRaw: (String, String) -> Unit,
) {
    val presence = draft.presence(field.path)
    Card(modifier = Modifier.fillMaxWidth().testTag(formFieldTag(field.path))) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Text(
                    field.path,
                    modifier = Modifier.weight(1f),
                    style = MaterialTheme.typography.titleMedium,
                )
                IconButton(
                    onClick = { onSetPresence(field.path, ArgumentPresence.Omitted) },
                    modifier = Modifier.semantics {
                        contentDescription = "Omit ${field.path}"
                    },
                ) {
                    Icon(Icons.Default.RemoveCircleOutline, contentDescription = null)
                }
            }
            PresenceControls(field, presence, onSetPresence, onSetRaw)
            if (field.kind is FormFieldKind.Object && presence is ArgumentPresence.Entered && presence.raw.isEmpty()) {
                field.kind.children.forEach { child ->
                    FieldControl(child, draft, onSetPresence, onSetRaw)
                }
            }
        }
    }
}

@Composable
private fun PresenceControls(
    field: FormFieldSchema,
    presence: ArgumentPresence,
    onSetPresence: (String, ArgumentPresence) -> Unit,
    onSetRaw: (String, String) -> Unit,
) {
    Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
        if (field.nullable) {
            TextButton(onClick = { onSetPresence(field.path, ArgumentPresence.ExplicitNull) }) { Text("Null") }
        }
    }
    when (val kind = field.kind) {
        is FormFieldKind.Scalar -> ScalarControl(field, kind.kind, presence, onSetRaw)
        is FormFieldKind.StringEnum -> EnumControl(field, kind.values, presence, onSetRaw)
        is FormFieldKind.Object ->
            Button(onClick = { onSetRaw(field.path, "") }) { Text("Include object") }
    }
}

@Composable
private fun ScalarControl(
    field: FormFieldSchema,
    kind: FormScalarKind,
    presence: ArgumentPresence,
    onSetRaw: (String, String) -> Unit,
) {
    if (kind == FormScalarKind.BOOLEAN) {
        val checked = (presence as? ArgumentPresence.Entered)?.raw == "true"
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Switch(checked = checked, onCheckedChange = { onSetRaw(field.path, it.toString()) })
            Text(if (checked) "true" else "false")
        }
    } else {
        val raw = (presence as? ArgumentPresence.Entered)?.raw.orEmpty()
        OutlinedTextField(
            value = raw,
            onValueChange = { onSetRaw(field.path, it) },
            label = { Text(kind.name.lowercase()) },
            modifier = Modifier.fillMaxWidth(),
        )
    }
}

@OptIn(androidx.compose.material3.ExperimentalMaterial3Api::class)
@Composable
private fun EnumControl(
    field: FormFieldSchema,
    values: List<String>,
    presence: ArgumentPresence,
    onSetRaw: (String, String) -> Unit,
) {
    var expanded by remember(field.path) { mutableStateOf(false) }
    val selected = (presence as? ArgumentPresence.Entered)?.raw ?: "Select value"
    Button(onClick = { expanded = true }) { Text(selected) }
    DropdownMenu(expanded = expanded, onDismissRequest = { expanded = false }) {
        values.forEach { value ->
            DropdownMenuItem(
                text = { Text(value) },
                onClick = { expanded = false; onSetRaw(field.path, value) },
            )
        }
    }
}
