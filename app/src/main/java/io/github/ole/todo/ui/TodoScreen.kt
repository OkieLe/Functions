package io.github.ole.todo.ui

import android.provider.Settings
import androidx.compose.animation.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.sizeIn
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.toggleableState
import androidx.compose.ui.state.ToggleableState
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import io.github.ole.todo.R
import io.github.ole.todo.domain.Todo
import io.github.ole.todo.domain.TodoAppFunctionFailureOperation
import io.github.ole.todo.domain.TodoAppFunctionFailureReason
import io.github.ole.todo.domain.TodoMutationOperation
import io.github.ole.todo.domain.TodoQueryOperation
import io.github.ole.todo.domain.TodoQueryOutcome
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.time.format.FormatStyle
import java.util.Locale
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.math.roundToLong

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TodoScreen(
    viewModel: TodoViewModel,
    onOpenDiagnostics: () -> Unit = {},
    calendar: TodoCalendar = TodoCalendar.Device,
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val today = calendar.today()
    val listState = rememberLazyListState()
    val snackbarHostState = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()
    val completionFailedMessage = androidx.compose.ui.res.stringResource(R.string.mutation_failed)
    val idCopiedMessage = androidx.compose.ui.res.stringResource(R.string.todo_id_copied)
    val agentCompletedMessage = state.agentMutationEffect?.todo?.let {
        androidx.compose.ui.res.stringResource(R.string.agent_completed_todo, it.description)
    }
    val agentRescheduledMessage = state.agentMutationEffect?.todo?.let {
        androidx.compose.ui.res.stringResource(R.string.agent_rescheduled_todo, it.description)
    }
    val agentDeletedMessage = state.agentMutationEffect?.todo?.let {
        androidx.compose.ui.res.stringResource(R.string.agent_deleted_todo, it.description)
    }
    val agentQueryMessage = state.agentQueryEffect?.let { effect ->
        when (effect.operation) {
            TodoQueryOperation.LIST_TODOS_BEFORE -> when (val outcome = effect.outcome) {
                is TodoQueryOutcome.Success -> androidx.compose.ui.res.pluralStringResource(
                    R.plurals.agent_list_todos_before_found,
                    outcome.count,
                    outcome.count,
                )
                TodoQueryOutcome.InvalidDate -> androidx.compose.ui.res.stringResource(
                    R.string.agent_list_todos_before_invalid_date,
                )
                TodoQueryOutcome.InvalidQuery -> null
            }
            TodoQueryOperation.SEARCH_TODOS -> when (val outcome = effect.outcome) {
                is TodoQueryOutcome.Success -> androidx.compose.ui.res.pluralStringResource(
                    R.plurals.agent_search_todos_found,
                    outcome.count,
                    outcome.count,
                )
                TodoQueryOutcome.InvalidQuery -> androidx.compose.ui.res.stringResource(
                    R.string.agent_search_todos_invalid_query,
                )
                TodoQueryOutcome.InvalidDate -> null
            }
        }
    }
    val agentAppFunctionFailureMessage = state.agentAppFunctionFailureEffect?.let { effect ->
        when {
            effect.operation == TodoAppFunctionFailureOperation.CREATE &&
                effect.reason == TodoAppFunctionFailureReason.INVALID_ARGUMENT ->
                androidx.compose.ui.res.stringResource(
                    R.string.agent_create_todo_invalid_argument,
                )
            else -> androidx.compose.ui.res.stringResource(R.string.agent_todo_mutation_failed)
        }
    }
    var showAddSheet by remember { mutableStateOf(false) }
    var rescheduleTodo by remember { mutableStateOf<Todo?>(null) }
    var deleteTodo by remember { mutableStateOf<Todo?>(null) }
    var idTodo by remember { mutableStateOf<Todo?>(null) }

    LaunchedEffect(state.mutationError) {
        if (state.mutationError) {
            snackbarHostState.showSnackbar(
                message = completionFailedMessage,
            )
            viewModel.consumeMutationError()
        }
    }

    LaunchedEffect(state.agentMutationEffect) {
        val effect = state.agentMutationEffect ?: return@LaunchedEffect
        val message = when (effect.operation) {
            TodoMutationOperation.COMPLETE -> checkNotNull(agentCompletedMessage)
            TodoMutationOperation.RESCHEDULE -> checkNotNull(agentRescheduledMessage)
            TodoMutationOperation.DELETE -> checkNotNull(agentDeletedMessage)
        }
        snackbarHostState.showSnackbar(message)
        viewModel.consumeAgentMutationEffect(effect)
    }

    LaunchedEffect(state.agentQueryEffect) {
        val effect = state.agentQueryEffect ?: return@LaunchedEffect
        snackbarHostState.showSnackbar(checkNotNull(agentQueryMessage))
        viewModel.consumeAgentQueryEffect(effect)
    }

    LaunchedEffect(state.agentAppFunctionFailureEffect) {
        val effect = state.agentAppFunctionFailureEffect ?: return@LaunchedEffect
        snackbarHostState.showSnackbar(checkNotNull(agentAppFunctionFailureMessage))
        viewModel.consumeAgentAppFunctionFailureEffect(effect)
    }

    val addTodoLabel = androidx.compose.ui.res.stringResource(R.string.add_todo)
    Scaffold(
        snackbarHost = {
            SnackbarHost(
                hostState = snackbarHostState,
                modifier = Modifier.semantics { liveRegion = LiveRegionMode.Polite },
            )
        },
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        text = androidx.compose.ui.res.stringResource(R.string.app_name),
                        style = MaterialTheme.typography.titleLarge,
                    )
                },
                actions = {
                    val diagnosticsLabel = androidx.compose.ui.res.stringResource(
                        R.string.open_diagnostics,
                    )
                    IconButton(
                        onClick = onOpenDiagnostics,
                        modifier = Modifier
                            .sizeIn(minWidth = 48.dp, minHeight = 48.dp)
                            .semantics { contentDescription = diagnosticsLabel }
                            .testTag("open_diagnostics"),
                    ) {
                        Text("ⓘ", style = MaterialTheme.typography.titleLarge)
                    }
                },
            )
        },
        floatingActionButton = {
            ExtendedFloatingActionButton(
                onClick = { showAddSheet = true },
                modifier = Modifier
                    .semantics { contentDescription = addTodoLabel }
                    .testTag("add_todo_fab"),
                icon = { Text("✓✦") },
                text = { Text(addTodoLabel) },
            )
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
                    .widthIn(max = 600.dp)
                    .fillMaxWidth()
                    .fillMaxHeight()
                    .testTag("todo_content"),
            ) {
                if (state.todos.isEmpty()) {
                    EmptyTodoState()
                } else {
                    GroupedTodoList(
                        todos = state.todos,
                        today = today,
                        listState = listState,
                        agentHighlightedTodoId = state.agentHighlightedTodoId,
                        agentMutationEffect = state.agentMutationEffect,
                        createdTodoId = state.createdTodoId,
                        onCreatedTodoConsumed = { id ->
                            showAddSheet = false
                            viewModel.consumeCreatedTodo(id)
                        },
                        onComplete = viewModel::completeTodo,
                        actionsEnabled = !state.isMutating,
                        onReschedule = { rescheduleTodo = it },
                        onDelete = { deleteTodo = it },
                        onViewId = { idTodo = it },
                        onAgentHighlightFinished = viewModel::consumeAgentHighlight,
                    )
                }
            }
        }
    }

    if (showAddSheet) {
        AddTodoSheet(
            state = state,
            onDescriptionChange = viewModel::updateDescription,
            onDueDateSelected = viewModel::selectDueDate,
            onCreate = viewModel::createTodo,
            onDismiss = { if (!state.isSubmitting) showAddSheet = false },
        )
    }

    idTodo?.let { selectedTodo ->
        TodoIdSheet(
            todo = selectedTodo,
            onCopy = {
                scope.launch { snackbarHostState.showSnackbar(idCopiedMessage) }
            },
            onDismiss = { idTodo = null },
        )
    }

    rescheduleTodo?.let { selectedTodo ->
        TodoDatePickerDialog(
            initialDate = selectedTodo.dueDate.value,
            onDismiss = { rescheduleTodo = null },
            onDateSelected = { isoDate ->
                rescheduleTodo = null
                viewModel.changeTodoDueDate(selectedTodo.id, isoDate)
            },
        )
    }

    deleteTodo?.let { selectedTodo ->
        AlertDialog(
            onDismissRequest = { if (!state.isMutating) deleteTodo = null },
            title = {
                Text(androidx.compose.ui.res.stringResource(R.string.delete_todo_title, selectedTodo.description))
            },
            text = { Text(androidx.compose.ui.res.stringResource(R.string.delete_todo_message)) },
            confirmButton = {
                TextButton(
                    onClick = {
                        deleteTodo = null
                        viewModel.deleteTodo(selectedTodo.id)
                    },
                    enabled = !state.isMutating,
                    modifier = Modifier.testTag("confirm_delete_button"),
                ) {
                    Text(androidx.compose.ui.res.stringResource(R.string.delete_todo))
                }
            },
            dismissButton = {
                TextButton(
                    onClick = { deleteTodo = null },
                    enabled = !state.isMutating,
                    modifier = Modifier.testTag("cancel_delete_button"),
                ) {
                    Text(androidx.compose.ui.res.stringResource(R.string.cancel))
                }
            },
        )
    }
}

@Composable
private fun EmptyTodoState(modifier: Modifier = Modifier) {
    Box(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState()),
        contentAlignment = Alignment.Center,
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(16.dp),
            modifier = Modifier.padding(32.dp),
        ) {
            Text(
                text = "✓ ✦",
                color = MaterialTheme.colorScheme.primary,
                style = MaterialTheme.typography.headlineMedium,
                modifier = Modifier.clearAndSetSemantics { },
            )
            Text(
                text = androidx.compose.ui.res.stringResource(R.string.no_todos_yet),
                style = MaterialTheme.typography.headlineMedium,
            )
            Text(
                text = androidx.compose.ui.res.stringResource(R.string.empty_todo_guidance),
                style = MaterialTheme.typography.bodyLarge,
            )
        }
    }
}

@Composable
private fun GroupedTodoList(
    todos: List<Todo>,
    today: LocalDate,
    listState: LazyListState,
    agentHighlightedTodoId: String?,
    agentMutationEffect: AgentMutationEffect?,
    createdTodoId: String?,
    onCreatedTodoConsumed: (String) -> Unit,
    onComplete: (String) -> Unit,
    actionsEnabled: Boolean,
    onReschedule: (Todo) -> Unit,
    onDelete: (Todo) -> Unit,
    onViewId: (Todo) -> Unit,
    onAgentHighlightFinished: (String) -> Unit,
) {
    var completedExpanded by remember { mutableStateOf(false) }
    val entries = buildTodoEntries(todos, today, completedExpanded)

    LaunchedEffect(createdTodoId, entries) {
        val createdId = createdTodoId ?: return@LaunchedEffect
        val index = entries.indexOfFirst { entry ->
            entry is TodoListEntry.Item && entry.todo.id == createdId
        }
        if (index >= 0) {
            listState.animateScrollToItem(index)
            onCreatedTodoConsumed(createdId)
        }
    }


    LaunchedEffect(agentMutationEffect, completedExpanded, entries) {
        val effect = agentMutationEffect ?: return@LaunchedEffect
        val needsCompletedExpansion = effect.todo.completed &&
            effect.operation != TodoMutationOperation.DELETE
        if (needsCompletedExpansion && !completedExpanded) {
            completedExpanded = true
            return@LaunchedEffect
        }
        if (effect.operation == TodoMutationOperation.DELETE) return@LaunchedEffect
        val index = entries.indexOfFirst { entry ->
            entry is TodoListEntry.Item && entry.todo.id == effect.todo.id
        }
        if (index >= 0) listState.animateScrollToItem(index)
    }

    LazyColumn(
        state = listState,
        modifier = Modifier
            .fillMaxSize()
            .testTag("todo_list"),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 16.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        items(items = entries, key = { entry -> entry.key }) { entry ->
            when (entry) {
                is TodoListEntry.PendingHeader -> Text(
                    text = androidx.compose.ui.res.stringResource(entry.label),
                    style = MaterialTheme.typography.labelLarge,
                    modifier = Modifier.padding(top = 8.dp, bottom = 4.dp),
                )
                is TodoListEntry.CompletedHeader -> {
                    val actionLabel = androidx.compose.ui.res.pluralStringResource(
                        if (completedExpanded) R.plurals.collapse_completed else R.plurals.expand_completed,
                        entry.count,
                        entry.count,
                    )
                    TextButton(
                        onClick = { completedExpanded = !completedExpanded },
                        contentPadding = PaddingValues(0.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .sizeIn(minHeight = 48.dp)
                            .semantics {
                                contentDescription = actionLabel
                                stateDescription = actionLabel
                            },
                    ) {
                        Text(
                            text = androidx.compose.ui.res.stringResource(
                                R.string.completed_group,
                                entry.count,
                            ),
                            modifier = Modifier.fillMaxWidth(),
                            style = MaterialTheme.typography.labelLarge,
                        )
                    }
                }
                is TodoListEntry.Item -> TodoCard(
                    todo = entry.todo,
                    overdue = !entry.todo.completed && entry.todo.dueDate.value.isBefore(today),
                    agentHighlighted = entry.todo.id == agentHighlightedTodoId,
                    onComplete = onComplete,
                    actionsEnabled = actionsEnabled,
                    onReschedule = onReschedule,
                    onDelete = onDelete,
                    onViewId = onViewId,
                    onAgentHighlightFinished = onAgentHighlightFinished,
                    modifier = Modifier.animateItem(),
                )
            }
        }
    }
}

@Composable
private fun TodoCard(
    todo: Todo,
    overdue: Boolean,
    agentHighlighted: Boolean,
    onComplete: (String) -> Unit,
    actionsEnabled: Boolean,
    onReschedule: (Todo) -> Unit,
    onDelete: (Todo) -> Unit,
    onViewId: (Todo) -> Unit,
    onAgentHighlightFinished: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    var menuExpanded by remember(todo.id) { mutableStateOf(false) }
    val formatter = remember(Locale.getDefault()) {
        DateTimeFormatter.ofLocalizedDate(FormatStyle.MEDIUM).withLocale(Locale.getDefault())
    }
    val formattedDate = formatter.format(todo.dueDate.value)
    val dueDate = if (todo.completed) {
        androidx.compose.ui.res.stringResource(R.string.due_date_value, formattedDate)
    } else if (overdue) {
        androidx.compose.ui.res.stringResource(R.string.overdue_date, formattedDate)
    } else {
        formattedDate
    }
    val neutralColor = MaterialTheme.colorScheme.surfaceContainerLow
    val highlightColor = MaterialTheme.colorScheme.primaryContainer
    val context = LocalContext.current
    val motionScale = remember(context) {
        Settings.Global.getFloat(
            context.contentResolver,
            Settings.Global.ANIMATOR_DURATION_SCALE,
            1f,
        ).coerceAtLeast(0f)
    }
    val cardColor = remember(todo.id, neutralColor) {
        Animatable(
            if (agentHighlighted && motionScale > 0f) highlightColor else neutralColor,
        )
    }

    LaunchedEffect(agentHighlighted, highlightColor, neutralColor, motionScale) {
        if (!agentHighlighted) {
            cardColor.snapTo(neutralColor)
            return@LaunchedEffect
        }
        if (motionScale == 0f) {
            cardColor.snapTo(neutralColor)
            onAgentHighlightFinished(todo.id)
            return@LaunchedEffect
        }

        cardColor.snapTo(highlightColor)
        delay((AGENT_HIGHLIGHT_HOLD_MILLIS * motionScale).roundToLong())
        cardColor.animateTo(
            targetValue = neutralColor,
            animationSpec = tween(
                durationMillis = AGENT_HIGHLIGHT_FADE_MILLIS,
                easing = FastOutSlowInEasing,
            ),
        )
        onAgentHighlightFinished(todo.id)
    }
    Card(
        modifier = modifier
            .fillMaxWidth()
            .heightIn(min = 64.dp)
            .testTag("todo_row"),
        colors = CardDefaults.cardColors(containerColor = cardColor.value),
        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp),
    ) {
        Row(
            modifier = Modifier
                .padding(horizontal = 16.dp, vertical = 8.dp)
                .then(if (agentHighlighted) Modifier.testTag("agent_highlight") else Modifier),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            val checkboxLabel = androidx.compose.ui.res.stringResource(
                if (todo.completed) R.string.todo_completed else R.string.mark_todo_complete,
                todo.description,
            )
            Checkbox(
                checked = todo.completed,
                onCheckedChange = if (todo.completed) null else { _ -> onComplete(todo.id) },
                modifier = Modifier
                    .sizeIn(minWidth = 48.dp, minHeight = 48.dp)
                    .semantics {
                        contentDescription = checkboxLabel
                        stateDescription = checkboxLabel
                        if (todo.completed) toggleableState = ToggleableState.On
                    },
            )
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                Text(
                    text = todo.description,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    color = if (todo.completed) {
                        MaterialTheme.colorScheme.onSurfaceVariant
                    } else {
                        MaterialTheme.colorScheme.onSurface
                    },
                    textDecoration = if (todo.completed) TextDecoration.LineThrough else null,
                    style = MaterialTheme.typography.bodyLarge,
                )
                Text(
                    text = dueDate,
                    color = if (overdue) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurfaceVariant,
                    style = MaterialTheme.typography.labelMedium,
                    modifier = Modifier.testTag("todo_due_date"),
                )
            }
            Box {
                val menuLabel = androidx.compose.ui.res.stringResource(
                    R.string.todo_actions,
                    todo.description,
                )
                IconButton(
                    onClick = { menuExpanded = true },
                    enabled = actionsEnabled,
                    modifier = Modifier
                        .semantics { contentDescription = menuLabel }
                        .testTag("todo_actions"),
                ) {
                    Text("⋮", style = MaterialTheme.typography.titleLarge)
                }
                DropdownMenu(
                    expanded = menuExpanded,
                    onDismissRequest = { menuExpanded = false },
                ) {
                    DropdownMenuItem(
                        text = { Text(androidx.compose.ui.res.stringResource(R.string.reschedule_todo)) },
                        onClick = {
                            menuExpanded = false
                            onReschedule(todo)
                        },
                        modifier = Modifier.testTag("todo_reschedule"),
                    )
                    DropdownMenuItem(
                        text = { Text(androidx.compose.ui.res.stringResource(R.string.delete_todo)) },
                        onClick = {
                            menuExpanded = false
                            onDelete(todo)
                        },
                        modifier = Modifier.testTag("todo_delete"),
                    )
                    DropdownMenuItem(
                        text = { Text(androidx.compose.ui.res.stringResource(R.string.view_todo_id)) },
                        onClick = {
                            menuExpanded = false
                            onViewId(todo)
                        },
                        modifier = Modifier.testTag("todo_view_id"),
                    )
                }
            }
        }
    }
}

private sealed interface TodoListEntry {
    val key: String

    data class PendingHeader(val label: Int) : TodoListEntry {
        override val key: String = "heading_$label"
    }

    data class CompletedHeader(val count: Int) : TodoListEntry {
        override val key: String = "heading_completed"
    }

    data class Item(val todo: Todo) : TodoListEntry {
        override val key: String = todo.id
    }
}

private fun buildTodoEntries(
    todos: List<Todo>,
    today: LocalDate,
    completedExpanded: Boolean,
): List<TodoListEntry> = buildList {
    val pending = todos.filterNot(Todo::completed)
    listOf(
        R.string.overdue to pending.filter { it.dueDate.value.isBefore(today) },
        R.string.today to pending.filter { it.dueDate.value == today },
        R.string.upcoming to pending.filter { it.dueDate.value.isAfter(today) },
    ).forEach { (label, groupTodos) ->
        if (groupTodos.isNotEmpty()) {
            add(TodoListEntry.PendingHeader(label))
            groupTodos.forEach { add(TodoListEntry.Item(it)) }
        }
    }

    val completed = todos.filter(Todo::completed)
    if (completed.isNotEmpty()) {
        add(TodoListEntry.CompletedHeader(completed.size))
        if (completedExpanded) completed.forEach { add(TodoListEntry.Item(it)) }
    }
}

private const val AGENT_HIGHLIGHT_HOLD_MILLIS = 400L
private const val AGENT_HIGHLIGHT_FADE_MILLIS = 800
