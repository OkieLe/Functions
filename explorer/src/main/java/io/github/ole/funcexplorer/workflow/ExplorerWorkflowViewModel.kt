package io.github.ole.funcexplorer.workflow

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import io.github.ole.agentsdk.api.AppFunctionSdkClient
import io.github.ole.agentsdk.api.selection.ChosenFunction
import io.github.ole.agentsdk.api.preparation.ConfirmationSnapshot
import io.github.ole.agentsdk.api.discovery.DiscoveryOutcome
import io.github.ole.agentsdk.api.discovery.DiscoveryOutcomeCode
import io.github.ole.agentsdk.api.discovery.DiscoverySession
import io.github.ole.agentsdk.api.discovery.FunctionDescriptor
import io.github.ole.agentsdk.api.invocation.InvocationOutcome
import io.github.ole.agentsdk.api.value.PortableValue
import io.github.ole.agentsdk.api.preparation.PreparedInvocation
import io.github.ole.agentsdk.api.preparation.PreparationOutcome
import io.github.ole.agentsdk.api.selection.SelectionOutcome
import io.github.ole.agentsdk.api.discovery.isValidPackageName
import io.github.ole.funcexplorer.forms.PublicMetadataForm
import io.github.ole.funcexplorer.invocation.PublicInvocationOutcome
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
    data class Empty(val packageName: String) : ExplorerWorkflowState
    data class Editing(val descriptor: FunctionDescriptor, val form: PublicMetadataForm.Available, val error: String? = null) : ExplorerWorkflowState
    data class UnavailableForm(val descriptor: FunctionDescriptor, val reason: String) : ExplorerWorkflowState
    data class Review(val confirmation: ConfirmationSnapshot, val confirming: Boolean = false) : ExplorerWorkflowState
    data class Terminal(val presentation: PublicInvocationOutcome) : ExplorerWorkflowState
    data class Failure(val packageName: String, val code: DiscoveryOutcomeCode, val message: String) : ExplorerWorkflowState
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
        get() = (state.value as? ExplorerWorkflowState.Editing)?.form?.isValid == true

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
                        mutableState.value = outcome.session.snapshot.functions.takeIf { it.isNotEmpty() }?.let {
                            ExplorerWorkflowState.Discovered(packageName, it)
                        } ?: ExplorerWorkflowState.Empty(packageName)
                    }
                    is DiscoveryOutcome.Problem -> mutableState.value = ExplorerWorkflowState.Failure(packageName, outcome.code, outcome.summary)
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
                when (val form = PublicMetadataForm.create(selected.function.descriptor.metadata)) {
                    is PublicMetadataForm.Available -> mutableState.value = ExplorerWorkflowState.Editing(selected.function.descriptor, form)
                    is PublicMetadataForm.Unavailable -> mutableState.value = ExplorerWorkflowState.UnavailableForm(selected.function.descriptor, form.reason)
                }
            }
            is SelectionOutcome.Problem -> {
                clearWitnesses()
                mutableState.value = ExplorerWorkflowState.Failure(descriptor.packageName, DiscoveryOutcomeCode.PACKAGE_UNAVAILABLE, selected.summary)
            }
        }
    }

    fun updateField(path: String, value: String) {
        val editing = state.value as? ExplorerWorkflowState.Editing ?: return
        prepared = null
        mutableState.value = editing.copy(form = editing.form.update(path, value), error = null)
    }

    fun prepare() {
        val editing = state.value as? ExplorerWorkflowState.Editing ?: return
        val arguments = editing.form.arguments
        if (arguments == null) {
            mutableState.value = editing.copy(error = "Complete all required supported fields")
            return
        }
        val activeChoice = chosen ?: return
        when (val result = activeChoice.prepare(arguments)) {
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
        when (val form = PublicMetadataForm.create(descriptor.metadata)) {
            is PublicMetadataForm.Available -> mutableState.value = ExplorerWorkflowState.Editing(descriptor, form)
            is PublicMetadataForm.Unavailable -> mutableState.value = ExplorerWorkflowState.UnavailableForm(descriptor, form.reason)
        }
    }

    /** Returns through the current public workflow without retaining issued SDK witnesses. */
    fun navigateUp() {
        when (val current = state.value) {
            is ExplorerWorkflowState.Entry -> Unit
            is ExplorerWorkflowState.Review -> backFromReview()
            is ExplorerWorkflowState.Editing,
            is ExplorerWorkflowState.UnavailableForm -> returnToDiscovered()
            is ExplorerWorkflowState.Discovering,
            is ExplorerWorkflowState.Discovered,
            is ExplorerWorkflowState.Empty,
            is ExplorerWorkflowState.Terminal,
            is ExplorerWorkflowState.Failure -> returnToEntry()
        }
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
                mutableState.value = ExplorerWorkflowState.Terminal(
                    PublicInvocationOutcome.present(
                        outcome = withContext(workerDispatcher) { invocation.invoke() },
                        approvedArguments = review.confirmation.arguments,
                    ),
                )
            } catch (cancelled: CancellationException) {
                throw cancelled
            }
        }
    }

    fun returnToEntry() = updatePackageName("")

    private fun returnToDiscovered() {
        val activeSession = session
        val functions = activeSession?.snapshot?.functions
        if (activeSession == null || functions == null) {
            returnToEntry()
        } else {
            chosen = null
            prepared = null
            mutableState.value = ExplorerWorkflowState.Discovered(activeSession.snapshot.packageName, functions)
        }
    }

    fun retryDiscovery() {
        val failed = state.value as? ExplorerWorkflowState.Failure ?: return
        mutableState.value = ExplorerWorkflowState.Entry(failed.packageName)
        discover()
    }

    fun editArguments() {
        val terminal = state.value as? ExplorerWorkflowState.Terminal ?: return
        if (terminal.presentation.recovery != PublicInvocationOutcome.Recovery.EDIT_ARGUMENTS) return
        val descriptor = chosen?.descriptor ?: run {
            returnToEntry()
            return
        }
        when (val form = PublicMetadataForm.create(descriptor.metadata)) {
            is PublicMetadataForm.Available -> mutableState.value = ExplorerWorkflowState.Editing(descriptor, form)
            is PublicMetadataForm.Unavailable -> mutableState.value = ExplorerWorkflowState.UnavailableForm(descriptor, form.reason)
        }
    }

    private fun clearWitnesses() {
        session = null
        chosen = null
        prepared = null
    }
}
