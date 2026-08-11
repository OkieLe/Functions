package io.github.ole.funcexplorer.workflow

import io.github.ole.functions.api.AppFunctionSdkClient
import io.github.ole.functions.api.selection.ChosenFunction
import io.github.ole.functions.api.preparation.ConfirmationSnapshot
import io.github.ole.functions.api.discovery.DiscoveryOutcome
import io.github.ole.functions.api.discovery.DiscoveryOutcomeCode
import io.github.ole.functions.api.discovery.DiscoverySession
import io.github.ole.functions.api.discovery.FunctionDescriptor
import io.github.ole.functions.api.preparation.PreparedInvocation
import io.github.ole.functions.api.preparation.PreparationOutcome
import io.github.ole.functions.api.selection.SelectionOutcome
import io.github.ole.functions.api.discovery.isValidPackageName
import io.github.ole.funcexplorer.forms.PublicMetadataForm
import io.github.ole.funcexplorer.invocation.PublicInvocationOutcome
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

sealed interface WorkflowState {
    data class Entry(val packageName: String = "", val error: String? = null) : WorkflowState
    data class Discovering(val packageName: String) : WorkflowState
    data class Discovered(val packageName: String, val functions: List<FunctionDescriptor>) : WorkflowState
    data class Empty(val packageName: String) : WorkflowState
    data class Editing(val descriptor: FunctionDescriptor, val form: PublicMetadataForm.Available, val error: String? = null) : WorkflowState
    data class UnavailableForm(val descriptor: FunctionDescriptor, val reason: String) : WorkflowState
    data class Review(val confirmation: ConfirmationSnapshot, val confirming: Boolean = false) : WorkflowState
    data class Terminal(val presentation: PublicInvocationOutcome) : WorkflowState
    data class Failure(val packageName: String, val code: DiscoveryOutcomeCode, val message: String) : WorkflowState
}

/** Holds only short-lived public SDK witnesses. It never persists or reconstructs authority. */
class WorkflowViewModel(
    private val client: AppFunctionSdkClient,
    private val workerDispatcher: CoroutineDispatcher = Dispatchers.IO,
) : ViewModel() {
    private val mutableState = MutableStateFlow<WorkflowState>(WorkflowState.Entry())
    val state: StateFlow<WorkflowState> = mutableState.asStateFlow()

    private var session: DiscoverySession? = null
    private var chosen: ChosenFunction? = null
    private var prepared: PreparedInvocation? = null

    val canPrepare: Boolean
        get() = (state.value as? WorkflowState.Editing)?.form?.isValid == true

    fun updatePackageName(value: String) {
        clearWitnesses()
        mutableState.value = WorkflowState.Entry(packageName = value)
    }

    fun discover() {
        val entry = state.value as? WorkflowState.Entry ?: return
        val packageName = entry.packageName.trim()
        if (!isValidPackageName(packageName)) {
            mutableState.value = entry.copy(error = "Enter one exact Android package name")
            return
        }
        clearWitnesses()
        mutableState.value = WorkflowState.Discovering(packageName)
        viewModelScope.launch {
            try {
                when (val outcome = withContext(workerDispatcher) { client.discover(packageName) }) {
                    is DiscoveryOutcome.Discovered -> {
                        session = outcome.session
                        mutableState.value = outcome.session.snapshot.functions.takeIf { it.isNotEmpty() }?.let {
                            WorkflowState.Discovered(packageName, it)
                        } ?: WorkflowState.Empty(packageName)
                    }
                    is DiscoveryOutcome.Problem -> mutableState.value = WorkflowState.Failure(packageName, outcome.code, outcome.summary)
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
                    is PublicMetadataForm.Available -> mutableState.value = WorkflowState.Editing(selected.function.descriptor, form)
                    is PublicMetadataForm.Unavailable -> mutableState.value = WorkflowState.UnavailableForm(selected.function.descriptor, form.reason)
                }
            }
            is SelectionOutcome.Problem -> {
                clearWitnesses()
                mutableState.value = WorkflowState.Failure(descriptor.packageName, DiscoveryOutcomeCode.PACKAGE_UNAVAILABLE, selected.summary)
            }
        }
    }

    fun updateField(path: String, value: String) {
        val editing = state.value as? WorkflowState.Editing ?: return
        prepared = null
        mutableState.value = editing.copy(form = editing.form.update(path, value), error = null)
    }

    fun prepare() {
        val editing = state.value as? WorkflowState.Editing ?: return
        val arguments = editing.form.arguments
        if (arguments == null) {
            mutableState.value = editing.copy(error = "Complete all required supported fields")
            return
        }
        val activeChoice = chosen ?: return
        when (val result = activeChoice.prepare(arguments)) {
            is PreparationOutcome.Prepared -> {
                prepared = result.invocation
                mutableState.value = WorkflowState.Review(result.invocation.confirmation)
            }
            is PreparationOutcome.Problem -> mutableState.value = editing.copy(error = result.summary)
        }
    }

    fun backFromReview() {
        val review = state.value as? WorkflowState.Review ?: return
        if (review.confirming) return
        prepared = null
        val descriptor = review.confirmation.descriptor
        when (val form = PublicMetadataForm.create(descriptor.metadata)) {
            is PublicMetadataForm.Available -> mutableState.value = WorkflowState.Editing(descriptor, form)
            is PublicMetadataForm.Unavailable -> mutableState.value = WorkflowState.UnavailableForm(descriptor, form.reason)
        }
    }

    /** Returns through the current public workflow without retaining issued SDK witnesses. */
    fun navigateUp() {
        when (val current = state.value) {
            is WorkflowState.Entry -> Unit
            is WorkflowState.Review -> backFromReview()
            is WorkflowState.Editing,
            is WorkflowState.UnavailableForm -> returnToDiscovered()
            is WorkflowState.Discovering,
            is WorkflowState.Discovered,
            is WorkflowState.Empty,
            is WorkflowState.Terminal,
            is WorkflowState.Failure -> returnToEntry()
        }
    }

    fun confirm() {
        val review = state.value as? WorkflowState.Review ?: return
        if (review.confirming) return
        val invocation = prepared ?: return
        // Clear the only invocation authority synchronously before any coroutine can be scheduled.
        prepared = null
        mutableState.value = review.copy(confirming = true)
        viewModelScope.launch {
            try {
                mutableState.value = WorkflowState.Terminal(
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
            mutableState.value = WorkflowState.Discovered(activeSession.snapshot.packageName, functions)
        }
    }

    fun retryDiscovery() {
        val failed = state.value as? WorkflowState.Failure ?: return
        mutableState.value = WorkflowState.Entry(failed.packageName)
        discover()
    }

    fun editArguments() {
        val terminal = state.value as? WorkflowState.Terminal ?: return
        if (terminal.presentation.recovery != PublicInvocationOutcome.Recovery.EDIT_ARGUMENTS) return
        val descriptor = chosen?.descriptor ?: run {
            returnToEntry()
            return
        }
        when (val form = PublicMetadataForm.create(descriptor.metadata)) {
            is PublicMetadataForm.Available -> mutableState.value = WorkflowState.Editing(descriptor, form)
            is PublicMetadataForm.Unavailable -> mutableState.value = WorkflowState.UnavailableForm(descriptor, form.reason)
        }
    }

    private fun clearWitnesses() {
        session = null
        chosen = null
        prepared = null
    }
}
