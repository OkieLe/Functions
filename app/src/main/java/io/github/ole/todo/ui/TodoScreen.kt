package io.github.ole.todo.ui

import android.provider.Settings
import androidx.compose.animation.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import io.github.ole.todo.R
import io.github.ole.todo.domain.Todo
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.time.format.FormatStyle
import java.util.Locale
import kotlinx.coroutines.delay
import kotlin.math.roundToLong

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TodoScreen(viewModel: TodoViewModel) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val listState = rememberLazyListState()
    var showAddSheet by remember { mutableStateOf(false) }

    LaunchedEffect(state.createdTodoId, state.todos) {
        val createdId = state.createdTodoId ?: return@LaunchedEffect
        val index = state.todos.indexOfFirst { it.id == createdId }
        if (index >= 0) {
            showAddSheet = false
            listState.animateScrollToItem(index)
            viewModel.consumeCreatedTodo(createdId)
        }
    }

    val addTodoLabel = androidx.compose.ui.res.stringResource(R.string.add_todo)
    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        text = androidx.compose.ui.res.stringResource(R.string.app_name),
                        style = MaterialTheme.typography.titleLarge,
                    )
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
                        listState = listState,
                        agentHighlightedTodoId = state.agentHighlightedTodoId,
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
    listState: LazyListState,
    agentHighlightedTodoId: String?,
    onAgentHighlightFinished: (String) -> Unit,
) {
    val today = LocalDate.now()
    val groups = listOf(
        R.string.overdue to todos.filter { it.dueDate.value.isBefore(today) },
        R.string.today to todos.filter { it.dueDate.value == today },
        R.string.upcoming to todos.filter { it.dueDate.value.isAfter(today) },
    ).filter { (_, groupTodos) -> groupTodos.isNotEmpty() }

    LazyColumn(
        state = listState,
        modifier = Modifier
            .fillMaxSize()
            .testTag("todo_list"),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 16.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        groups.forEach { (headingRes, groupTodos) ->
            item(key = "heading_$headingRes") {
                Text(
                    text = androidx.compose.ui.res.stringResource(headingRes),
                    style = MaterialTheme.typography.labelLarge,
                    modifier = Modifier.padding(top = 8.dp, bottom = 4.dp),
                )
            }
            items(
                items = groupTodos,
                key = { todo -> todo.id },
            ) { todo ->
                TodoCard(
                    todo = todo,
                    overdue = todo.dueDate.value.isBefore(today),
                    agentHighlighted = todo.id == agentHighlightedTodoId,
                    onAgentHighlightFinished = onAgentHighlightFinished,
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
    onAgentHighlightFinished: (String) -> Unit,
) {
    val formatter = remember(Locale.getDefault()) {
        DateTimeFormatter.ofLocalizedDate(FormatStyle.MEDIUM).withLocale(Locale.getDefault())
    }
    val formattedDate = formatter.format(todo.dueDate.value)
    val dueDate = if (overdue) {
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
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 64.dp)
            .testTag("todo_${todo.id}"),
        colors = CardDefaults.cardColors(containerColor = cardColor.value),
        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp),
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            Text(
                text = todo.description,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                style = MaterialTheme.typography.bodyLarge,
            )
            Text(
                text = dueDate,
                color = if (overdue) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurfaceVariant,
                style = MaterialTheme.typography.labelMedium,
                modifier = Modifier.testTag("todo_due_date"),
            )
        }
    }
}

private const val AGENT_HIGHLIGHT_HOLD_MILLIS = 400L
private const val AGENT_HIGHLIGHT_FADE_MILLIS = 800
