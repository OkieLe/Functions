package io.github.ole.todo.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.sizeIn
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.ui.unit.dp
import io.github.ole.todo.R
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneOffset
import java.time.format.DateTimeFormatter
import java.time.format.FormatStyle
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AddTodoSheet(
    state: TodoUiState,
    onDescriptionChange: (String) -> Unit,
    onDueDateSelected: (String) -> Unit,
    onCreate: () -> Unit,
    onDismiss: () -> Unit,
) {
    var showDatePicker by remember { mutableStateOf(false) }
    val focusRequester = remember { FocusRequester() }
    val keyboard = LocalSoftwareKeyboardController.current

    ModalBottomSheet(onDismissRequest = onDismiss) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding(),
            contentAlignment = Alignment.TopCenter,
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 600.dp)
                    .imePadding()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 24.dp, vertical = 8.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp),
            ) {
                Text(
                    text = androidx.compose.ui.res.stringResource(R.string.add_todo),
                    style = androidx.compose.material3.MaterialTheme.typography.titleLarge,
                )
                val descriptionError = state.descriptionInteracted && !state.descriptionValid
                OutlinedTextField(
                    value = state.description,
                    onValueChange = onDescriptionChange,
                    modifier = Modifier
                        .fillMaxWidth()
                        .focusRequester(focusRequester)
                        .testTag("description_field"),
                    label = { Text(androidx.compose.ui.res.stringResource(R.string.description)) },
                    singleLine = true,
                    isError = descriptionError,
                    supportingText = if (descriptionError) {
                        { Text(androidx.compose.ui.res.stringResource(R.string.description_required)) }
                    } else {
                        null
                    },
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Next),
                    keyboardActions = KeyboardActions(onNext = {
                        keyboard?.hide()
                        showDatePicker = true
                    }),
                    enabled = !state.isSubmitting,
                )

                val dateFormatter = remember(Locale.getDefault()) {
                    DateTimeFormatter.ofLocalizedDate(FormatStyle.MEDIUM).withLocale(Locale.getDefault())
                }
                val dueDateText = state.dueDate?.value?.let(dateFormatter::format)
                    ?: androidx.compose.ui.res.stringResource(R.string.choose_a_date)
                val dueDateLabel = androidx.compose.ui.res.stringResource(R.string.due_date_value, dueDateText)
                val chooseDueDate = androidx.compose.ui.res.stringResource(R.string.choose_due_date)
                OutlinedButton(
                    onClick = {
                        keyboard?.hide()
                        showDatePicker = true
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .sizeIn(minHeight = 48.dp)
                        .semantics {
                            contentDescription = if (state.dueDate == null) chooseDueDate else dueDateLabel
                        }
                        .testTag("due_date_button"),
                    enabled = !state.isSubmitting,
                ) {
                    Text(dueDateLabel)
                }

                if (state.createError) {
                    val createFailed = androidx.compose.ui.res.stringResource(R.string.create_failed)
                    Text(
                        text = createFailed,
                        color = androidx.compose.material3.MaterialTheme.colorScheme.error,
                        modifier = Modifier.semantics {
                            liveRegion = LiveRegionMode.Assertive
                            contentDescription = createFailed
                        },
                    )
                }

                Button(
                    onClick = onCreate,
                    enabled = state.createEnabled,
                    modifier = Modifier
                        .fillMaxWidth()
                        .sizeIn(minHeight = 48.dp)
                        .testTag("create_todo_button"),
                ) {
                    if (state.isSubmitting) {
                        CircularProgressIndicator(
                            modifier = Modifier.padding(2.dp),
                            strokeWidth = 2.dp,
                        )
                    } else {
                        Text(androidx.compose.ui.res.stringResource(R.string.create_todo))
                    }
                }
            }
        }
    }

    LaunchedEffect(Unit) {
        focusRequester.requestFocus()
        keyboard?.show()
    }

    if (showDatePicker) {
        TodoDatePickerDialog(
            onDismiss = { showDatePicker = false },
            onDateSelected = { isoDate ->
                onDueDateSelected(isoDate)
                showDatePicker = false
            },
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun TodoDatePickerDialog(
    initialDate: LocalDate? = null,
    onDismiss: () -> Unit,
    onDateSelected: (String) -> Unit,
) {
    val pickerState = rememberDatePickerState(
        initialSelectedDateMillis = initialDate
            ?.atStartOfDay(ZoneOffset.UTC)
            ?.toInstant()
            ?.toEpochMilli(),
    )
    DatePickerDialog(
        onDismissRequest = onDismiss,
        confirmButton = {
            TextButton(
                onClick = {
                    val millis = pickerState.selectedDateMillis ?: return@TextButton
                    val selectedDate = Instant.ofEpochMilli(millis)
                        .atZone(ZoneOffset.UTC)
                        .toLocalDate()
                    onDateSelected(selectedDate.toString())
                },
                enabled = pickerState.selectedDateMillis != null,
                modifier = Modifier.testTag("use_date_button"),
            ) {
                Text(androidx.compose.ui.res.stringResource(R.string.use_date))
            }
        },
        dismissButton = {
            TextButton(
                onClick = onDismiss,
                modifier = Modifier.testTag("keep_current_date_button"),
            ) {
                Text(androidx.compose.ui.res.stringResource(R.string.keep_current_date))
            }
        },
    ) {
        DatePicker(
            state = pickerState,
            modifier = Modifier.testTag("date_picker"),
        )
    }
}
