package io.github.ole.todo.ui

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.unit.dp
import io.github.ole.todo.R
import io.github.ole.todo.appfunctions.ContractExampleValue
import io.github.ole.todo.appfunctions.ContractField
import io.github.ole.todo.appfunctions.FunctionContract
import io.github.ole.todo.appfunctions.TodoFunctionContract

@Composable
fun ContractReference(modifier: Modifier = Modifier) {
    val expandedFunctions = remember { mutableStateMapOf<String, Boolean>() }
    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp, vertical = 16.dp)
            .testTag("contract_list"),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        TodoFunctionContract.functions.forEach { function ->
            Box(modifier = Modifier.testTag("contract_card")) {
                ContractCard(
                    function = function,
                    expanded = expandedFunctions[function.name] == true,
                    onToggle = {
                        expandedFunctions[function.name] =
                            expandedFunctions[function.name] != true
                    },
                )
            }
        }
    }
}

@Composable
private fun ContractCard(
    function: FunctionContract,
    expanded: Boolean,
    onToggle: () -> Unit,
) {
    val expansionState = androidx.compose.ui.res.stringResource(
        if (expanded) R.string.contract_expanded else R.string.contract_collapsed,
    )
    Card(
        onClick = onToggle,
        modifier = Modifier
            .fillMaxWidth()
            .semantics { stateDescription = expansionState }
            .testTag("contract_card_${function.name}"),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
        ),
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = function.name,
                    modifier = Modifier.weight(1f),
                    style = MaterialTheme.typography.titleMedium,
                )
                ExpansionIndicator(
                    expanded = expanded,
                    modifier = Modifier.testTag(
                        "contract_expand_indicator_${function.name}",
                    ),
                )
            }
            Text(
                text = function.purpose,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                style = MaterialTheme.typography.bodyMedium,
            )
            if (expanded) {
                HorizontalDivider()
                ContractSection(androidx.compose.ui.res.stringResource(R.string.signature)) {
                    Text(
                        text = function.signature,
                        modifier = Modifier.testTag("contract_signature_${function.name}"),
                        fontFamily = FontFamily.Monospace,
                        style = MaterialTheme.typography.bodyMedium,
                    )
                }
                ContractSection(androidx.compose.ui.res.stringResource(R.string.parameters)) {
                    function.parameters.forEachIndexed { index, field ->
                        ContractFieldValue(
                            field = field,
                            modifier = Modifier.testTag(
                                "contract_parameter_${function.name}_$index",
                            ),
                        )
                    }
                }
                ContractSection(androidx.compose.ui.res.stringResource(R.string.returns)) {
                    Text(
                        text = function.resultType,
                        fontFamily = FontFamily.Monospace,
                        style = MaterialTheme.typography.bodyMedium,
                    )
                    Text(
                        text = function.resultDescription,
                        style = MaterialTheme.typography.bodyMedium,
                    )
                }
                ContractSection(androidx.compose.ui.res.stringResource(R.string.result_fields)) {
                    function.resultFields.forEachIndexed { index, field ->
                        ContractFieldValue(
                            field = field,
                            modifier = Modifier.testTag("contract_result_${function.name}_$index"),
                        )
                    }
                }
                ContractSection(androidx.compose.ui.res.stringResource(R.string.possible_errors)) {
                    function.errors.forEachIndexed { index, error ->
                        Column(
                            modifier = Modifier.testTag(
                                "contract_error_${function.name}_$index",
                            ),
                            verticalArrangement = Arrangement.spacedBy(4.dp),
                        ) {
                            Text(
                                text = error.category,
                                fontFamily = FontFamily.Monospace,
                                style = MaterialTheme.typography.labelLarge,
                            )
                            Text(error.description, style = MaterialTheme.typography.bodyMedium)
                        }
                    }
                }
                ContractSection(androidx.compose.ui.res.stringResource(R.string.rules)) {
                    function.rules.forEach { rule ->
                        Text(text = rule, style = MaterialTheme.typography.bodyMedium)
                    }
                }
                ContractSection(androidx.compose.ui.res.stringResource(R.string.example_input)) {
                    function.example.input.forEach { value -> ContractExampleLine(value) }
                }
                ContractSection(androidx.compose.ui.res.stringResource(R.string.example_result)) {
                    function.example.abbreviatedResult.forEach { value ->
                        ContractExampleLine(value)
                    }
                }
            }
        }
    }
}

@Composable
private fun ExpansionIndicator(
    expanded: Boolean,
    modifier: Modifier = Modifier,
) {
    val color = MaterialTheme.colorScheme.onSurfaceVariant
    Canvas(modifier = modifier.size(width = 32.dp, height = 24.dp)) {
        val strokeWidth = 2.dp.toPx()
        val horizontalInset = 3.dp.toPx()
        val edgeY = if (expanded) 16.dp.toPx() else 8.dp.toPx()
        val centerY = if (expanded) 8.dp.toPx() else 16.dp.toPx()
        val center = Offset(size.width / 2f, centerY)

        drawLine(
            color = color,
            start = Offset(horizontalInset, edgeY),
            end = center,
            strokeWidth = strokeWidth,
            cap = StrokeCap.Round,
        )
        drawLine(
            color = color,
            start = center,
            end = Offset(size.width - horizontalInset, edgeY),
            strokeWidth = strokeWidth,
            cap = StrokeCap.Round,
        )
    }
}

@Composable
private fun ContractSection(title: String, content: @Composable () -> Unit) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(text = title, style = MaterialTheme.typography.titleSmall)
        content()
    }
}

@Composable
private fun ContractFieldValue(field: ContractField, modifier: Modifier = Modifier) {
    Column(
        modifier = modifier,
        verticalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        Text(
            text = "${field.name}: ${field.type}",
            fontFamily = FontFamily.Monospace,
            style = MaterialTheme.typography.labelLarge,
        )
        Text(text = field.description, style = MaterialTheme.typography.bodyMedium)
    }
}

@Composable
private fun ContractExampleLine(value: ContractExampleValue) {
    Text(
        text = "${value.name}: ${value.value}",
        fontFamily = FontFamily.Monospace,
        style = MaterialTheme.typography.bodyMedium,
    )
}
