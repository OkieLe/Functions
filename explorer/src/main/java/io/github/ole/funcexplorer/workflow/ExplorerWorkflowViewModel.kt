package io.github.ole.funcexplorer.workflow

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import io.github.ole.agentsdk.api.AppFunctionSdkClient
import io.github.ole.agentsdk.api.ChosenFunction
import io.github.ole.agentsdk.api.ConfirmationSnapshot
import io.github.ole.agentsdk.api.DiscoveryOutcome
import io.github.ole.agentsdk.api.DiscoverySession
import io.github.ole.agentsdk.api.FunctionDescriptor
import io.github.ole.agentsdk.api.InvocationOutcome
import io.github.ole.agentsdk.api.PortableValue
import io.github.ole.agentsdk.api.PreparedInvocation
import io.github.ole.agentsdk.api.PreparationOutcome
import io.github.ole.agentsdk.api.SelectionOutcome
import io.github.ole.agentsdk.api.isValidPackageName
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

sealed interface ExplorerWorkflowState {
    data class Entry(val packageName: String = "", val error: String? = null) : ExplorerWorkflowState
    data class Discovering(val packageName: String) : ExplorerWorkflowState
    data class Discovered(val packageName: String, val functions: List<FunctionDescriptor>) : ExplorerWorkflowState
    data class Editing(val descriptor: FunctionDescriptor, val tracerValue: String = "", val error: String? = null) : ExplorerWorkflowState
    data class Review(val confirmation: ConfirmationSnapshot, val confirming: Boolean = false) : ExplorerWorkflowState
    data class Terminal(val outcome: InvocationOutcome) : ExplorerWorkflowState
    data class Failure(val packageName: String, val message: String) : ExplorerWorkflowState
}

/** Holds only short-lived public SDK witnesses. It never persists or reconstructs authority. */
class ExplorerWorkflowViewModel(
    private val client: AppFunctionSdkClient,
    private val workerDispatcher: CoroutineDispatcher = Dispatchers.IO,
) : ViewModel() {
    private val mutableState = MutableStateFlow<ExplorerWorkflowState>(ExplorerWorkflowState.Entry())
    val state: StateFlow<ExplorerWorkflowState> = mutableState.asStateFlow()

    private var session: DiscoverySession? = null
    private var chosen: ChosenFunction? = null
    private var prepared: PreparedInvocation? = null

    val canPrepare: Boolean
        get() = (state.value as? ExplorerWorkflowState.Editing)?.tracerValue?.isNotBlank() == true

    fun updatePackageName(value: String) {
        clearWitnesses()
        mutableState.value = ExplorerWorkflowState.Entry(packageName = value)
    }

    fun discover() {
        val entry = state.value as? ExplorerWorkflowState.Entry ?: return
        val packageName = entry.packageName.trim()
        if (!isValidPackageName(packageName)) {
            mutableState.value = entry.copy(error = "Enter one exact Android package name")
            return
        }
        clearWitnesses()
        mutableState.value = ExplorerWorkflowState.Discovering(packageName)
        viewModelScope.launch {
            try {
                when (val outcome = withContext(workerDispatcher) { client.discover(packageName) }) {
                    is DiscoveryOutcome.Discovered -> {
                        session = outcome.session
                        mutableState.value = ExplorerWorkflowState.Discovered(
                            packageName = packageName,
                            functions = outcome.session.snapshot.functions,
                        )
                    }
                    is DiscoveryOutcome.Problem -> mutableState.value = ExplorerWorkflowState.Failure(packageName, outcome.summary)
                }
            } catch (cancelled: CancellationException) {
                throw cancelled
            }
        }
    }

    fun select(descriptor: FunctionDescriptor) {
        val activeSession = session ?: return
        when (val selected = activeSession.choose(descriptor)) {
            is SelectionOutcome.Chosen -> {
                chosen = selected.function
                prepared = null
                mutableState.value = ExplorerWorkflowState.Editing(selected.function.descriptor)
            }
            is SelectionOutcome.Problem -> {
                clearWitnesses()
                mutableState.value = ExplorerWorkflowState.Failure(descriptor.packageName, selected.summary)
            }
        }
    }

    fun updateTracerValue(value: String) {
        val editing = state.value as? ExplorerWorkflowState.Editing ?: return
        prepared = null
        mutableState.value = editing.copy(tracerValue = value, error = null)
    }

    fun prepare() {
        val editing = state.value as? ExplorerWorkflowState.Editing ?: return
        if (editing.tracerValue.isBlank()) {
            mutableState.value = editing.copy(error = "A tracer value is required")
            return
        }
        val activeChoice = chosen ?: return
        when (val result = activeChoice.prepare(PortableValue.Object(mapOf("title" to PortableValue.StringValue(editing.tracerValue.trim()))))) {
            is PreparationOutcome.Prepared -> {
                prepared = result.invocation
                mutableState.value = ExplorerWorkflowState.Review(result.invocation.confirmation)
            }
            is PreparationOutcome.Problem -> mutableState.value = editing.copy(error = result.summary)
        }
    }

    fun backFromReview() {
        val review = state.value as? ExplorerWorkflowState.Review ?: return
        if (review.confirming) return
        prepared = null
        val descriptor = review.confirmation.descriptor
        mutableState.value = ExplorerWorkflowState.Editing(descriptor = descriptor)
    }

    fun confirm() {
        val review = state.value as? ExplorerWorkflowState.Review ?: return
        if (review.confirming) return
        val invocation = prepared ?: return
        // Clear the only invocation authority synchronously before any coroutine can be scheduled.
        prepared = null
        mutableState.value = review.copy(confirming = true)
        viewModelScope.launch {
            try {
                mutableState.value = ExplorerWorkflowState.Terminal(withContext(workerDispatcher) { invocation.invoke() })
            } catch (cancelled: CancellationException) {
                throw cancelled
            }
        }
    }

    fun returnToEntry() = updatePackageName("")

    private fun clearWitnesses() {
        session = null
        chosen = null
        prepared = null
    }
}
