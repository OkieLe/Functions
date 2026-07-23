package io.github.ole.todo.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import io.github.ole.todo.domain.Todo
import io.github.ole.todo.domain.TodoAppFunctionFailureOperation
import io.github.ole.todo.domain.TodoAppFunctionFailureReason
import io.github.ole.todo.domain.TodoCreationOrigin
import io.github.ole.todo.domain.TodoDate
import io.github.ole.todo.domain.TodoMutationOrigin
import io.github.ole.todo.domain.TodoMutationOperation
import io.github.ole.todo.domain.TodoQueryOperation
import io.github.ole.todo.domain.TodoQueryOutcome
import io.github.ole.todo.domain.TodoRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.collect
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.filter
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.sync.Mutex

data class TodoUiState(
    val todos: List<Todo> = emptyList(),
    val description: String = "",
    val descriptionInteracted: Boolean = false,
    val dueDate: TodoDate? = null,
    val isSubmitting: Boolean = false,
    val createError: Boolean = false,
    val createdTodoId: String? = null,
    val agentHighlightedTodoId: String? = null,
    val agentMutationEffect: AgentMutationEffect? = null,
    val agentQueryEffect: AgentQueryEffect? = null,
    val agentAppFunctionFailureEffect: AgentAppFunctionFailureEffect? = null,
    val mutationError: Boolean = false,
    val isMutating: Boolean = false,
) {
    val descriptionValid: Boolean = description.trim().isNotEmpty()
    val createEnabled: Boolean = descriptionValid && dueDate != null && !isSubmitting
}

data class AgentMutationEffect(
    val operation: TodoMutationOperation,
    val todo: Todo,
)

data class AgentQueryEffect(
    val operation: TodoQueryOperation,
    val outcome: TodoQueryOutcome,
)

data class AgentAppFunctionFailureEffect(
    val operation: TodoAppFunctionFailureOperation,
    val reason: TodoAppFunctionFailureReason,
)

class TodoViewModel(
    private val repository: TodoRepository,
) : ViewModel() {
    private val description = MutableStateFlow("")
    private val descriptionInteracted = MutableStateFlow(false)
    private val dueDate = MutableStateFlow<TodoDate?>(null)
    private val submission = MutableStateFlow(SubmissionState())
    private val agentHighlightedTodoId = MutableStateFlow<String?>(null)
    private val agentMutationEffect = MutableStateFlow<AgentMutationEffect?>(null)
    private val agentQueryEffect = MutableStateFlow<AgentQueryEffect?>(null)
    private val agentAppFunctionFailureEffect =
        MutableStateFlow<AgentAppFunctionFailureEffect?>(null)
    private val submissionMutex = Mutex()
    private val mutationMutex = Mutex()

    private val todoPresentation = combine(
        repository.observeTodos(),
        agentHighlightedTodoId,
        agentMutationEffect,
        agentQueryEffect,
        agentAppFunctionFailureEffect,
    ) { todos, highlightedId, mutationEffect, queryEffect, failureEffect ->
        TodoPresentation(todos, highlightedId, mutationEffect, queryEffect, failureEffect)
    }

    val uiState: StateFlow<TodoUiState> = combine(
        todoPresentation,
        description,
        descriptionInteracted,
        dueDate,
        submission,
    ) { presentation, currentDescription, interacted, currentDueDate, currentSubmission ->
        TodoUiState(
            todos = presentation.todos,
            description = currentDescription,
            descriptionInteracted = interacted,
            dueDate = currentDueDate,
            isSubmitting = currentSubmission.isSubmitting,
            createError = currentSubmission.createError,
            createdTodoId = currentSubmission.createdTodoId,
            agentHighlightedTodoId = presentation.agentHighlightedTodoId,
            agentMutationEffect = presentation.agentMutationEffect,
            agentQueryEffect = presentation.agentQueryEffect,
            agentAppFunctionFailureEffect = presentation.agentAppFunctionFailureEffect,
            mutationError = currentSubmission.mutationError,
            isMutating = currentSubmission.isMutating,
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = TodoUiState(),
    )

    init {
        viewModelScope.launch {
            repository.createdEvents
                .filter { it.origin == TodoCreationOrigin.APP_FUNCTION }
                .collectLatest { event ->
                    repository.observeTodos().first { todos ->
                        todos.any { todo -> todo.id == event.todoId }
                    }
                    agentHighlightedTodoId.value = event.todoId
                }
        }
        viewModelScope.launch {
            repository.mutationEvents
                .filter { it.origin == TodoMutationOrigin.APP_FUNCTION }
                .collect { event ->
                    repository.observeTodos().first { todos ->
                        when (event.operation) {
                            TodoMutationOperation.COMPLETE -> todos.any { todo ->
                                todo.id == event.todo.id && todo.completed
                            }
                            TodoMutationOperation.RESCHEDULE -> todos.any { todo ->
                                todo.id == event.todo.id && todo.dueDate == event.todo.dueDate
                            }
                            TodoMutationOperation.DELETE -> todos.none { todo ->
                                todo.id == event.todo.id
                            }
                        }
                    }
                    if (event.operation != TodoMutationOperation.DELETE) {
                        agentHighlightedTodoId.value = event.todo.id
                    }
                    agentMutationEffect.value = AgentMutationEffect(event.operation, event.todo)
                    agentMutationEffect.first { it == null }
                }
        }
        viewModelScope.launch {
            repository.queryEvents.collect { event ->
                val effect = AgentQueryEffect(event.operation, event.outcome)
                agentQueryEffect.value = effect
                agentQueryEffect.first { it == null }
            }
        }
        viewModelScope.launch {
            repository.appFunctionFailureEvents.collect { event ->
                val effect = AgentAppFunctionFailureEffect(event.operation, event.reason)
                agentAppFunctionFailureEffect.value = effect
                agentAppFunctionFailureEffect.first { it == null }
            }
        }
    }

    fun updateDescription(value: String) {
        description.value = value
        descriptionInteracted.value = true
        submission.value = submission.value.copy(createError = false)
    }

    fun selectDueDate(isoDate: String) {
        dueDate.value = TodoDate.parse(isoDate)
        submission.value = submission.value.copy(createError = false)
    }

    fun createTodo() {
        val requestedDescription = description.value
        val requestedDueDate = dueDate.value ?: return
        if (requestedDescription.trim().isEmpty() || !submissionMutex.tryLock()) return

        submission.value = SubmissionState(isSubmitting = true)
        viewModelScope.launch {
            try {
                val created = repository.createTodo(
                    description = requestedDescription,
                    dueDate = requestedDueDate.toString(),
                    origin = TodoCreationOrigin.USER,
                )
                description.value = ""
                descriptionInteracted.value = false
                dueDate.value = null
                submission.value = SubmissionState(createdTodoId = created.id)
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (_: Exception) {
                submission.value = SubmissionState(createError = true)
            } finally {
                submissionMutex.unlock()
            }
        }
    }

    fun consumeCreatedTodo(id: String) {
        if (submission.value.createdTodoId == id) {
            submission.value = submission.value.copy(createdTodoId = null)
        }
    }

    fun consumeAgentHighlight(id: String) {
        if (agentHighlightedTodoId.value == id) {
            agentHighlightedTodoId.value = null
        }
    }

    fun consumeAgentMutationEffect(effect: AgentMutationEffect) {
        if (agentMutationEffect.value == effect) {
            agentMutationEffect.value = null
        }
    }

    fun consumeAgentQueryEffect(effect: AgentQueryEffect) {
        if (agentQueryEffect.value == effect) {
            agentQueryEffect.value = null
        }
    }

    fun consumeAgentAppFunctionFailureEffect(effect: AgentAppFunctionFailureEffect) {
        if (agentAppFunctionFailureEffect.value == effect) {
            agentAppFunctionFailureEffect.value = null
        }
    }

    fun completeTodo(id: String) {
        mutate { repository.completeTodo(id, TodoMutationOrigin.USER) }
    }

    fun changeTodoDueDate(id: String, isoDate: String) {
        mutate { repository.changeTodoDueDate(id, isoDate, TodoMutationOrigin.USER) }
    }

    fun deleteTodo(id: String) {
        mutate { repository.deleteTodo(id, TodoMutationOrigin.USER) }
    }

    private fun mutate(block: suspend () -> Unit) {
        if (!mutationMutex.tryLock()) return
        submission.value = submission.value.copy(mutationError = false)
        submission.value = submission.value.copy(isMutating = true)
        viewModelScope.launch {
            try {
                block()
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (_: Exception) {
                submission.value = submission.value.copy(mutationError = true)
            } finally {
                submission.value = submission.value.copy(isMutating = false)
                mutationMutex.unlock()
            }
        }
    }

    fun consumeMutationError() {
        submission.value = submission.value.copy(mutationError = false)
    }

    private data class TodoPresentation(
        val todos: List<Todo>,
        val agentHighlightedTodoId: String?,
        val agentMutationEffect: AgentMutationEffect?,
        val agentQueryEffect: AgentQueryEffect?,
        val agentAppFunctionFailureEffect: AgentAppFunctionFailureEffect?,
    )

    private data class SubmissionState(
        val isSubmitting: Boolean = false,
        val createError: Boolean = false,
        val createdTodoId: String? = null,
        val mutationError: Boolean = false,
        val isMutating: Boolean = false,
    )
}
