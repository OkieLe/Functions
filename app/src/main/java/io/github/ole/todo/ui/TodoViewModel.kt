package io.github.ole.todo.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import io.github.ole.todo.domain.Todo
import io.github.ole.todo.domain.TodoCreationOrigin
import io.github.ole.todo.domain.TodoDate
import io.github.ole.todo.domain.TodoRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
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
) {
    val descriptionValid: Boolean = description.trim().isNotEmpty()
    val createEnabled: Boolean = descriptionValid && dueDate != null && !isSubmitting
}

class TodoViewModel(
    private val repository: TodoRepository,
) : ViewModel() {
    private val description = MutableStateFlow("")
    private val descriptionInteracted = MutableStateFlow(false)
    private val dueDate = MutableStateFlow<TodoDate?>(null)
    private val submission = MutableStateFlow(SubmissionState())
    private val submissionMutex = Mutex()

    val uiState: StateFlow<TodoUiState> = combine(
        repository.observeTodos(),
        description,
        descriptionInteracted,
        dueDate,
        submission,
    ) { todos, currentDescription, interacted, currentDueDate, currentSubmission ->
        TodoUiState(
            todos = todos,
            description = currentDescription,
            descriptionInteracted = interacted,
            dueDate = currentDueDate,
            isSubmitting = currentSubmission.isSubmitting,
            createError = currentSubmission.createError,
            createdTodoId = currentSubmission.createdTodoId,
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = TodoUiState(),
    )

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

    private data class SubmissionState(
        val isSubmitting: Boolean = false,
        val createError: Boolean = false,
        val createdTodoId: String? = null,
    )
}
