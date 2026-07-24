package io.github.ole.funcexplorer.readiness

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import io.github.ole.funcexplorer.platform.ReadinessRepository
import io.github.ole.funcexplorer.smoke.SmokeDispatcher
import io.github.ole.funcexplorer.smoke.SmokeFailure
import io.github.ole.funcexplorer.smoke.SmokeGatewayOutcome
import io.github.ole.funcexplorer.smoke.SmokeState
import io.github.ole.funcexplorer.smoke.SmokeStateMachine
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.launch

enum class ReadinessCardId(val stage: ReadinessStage? = null) {
    PACKAGE_IDENTITY,
    API_BUILD_IDENTITY,
    SUPPORT(ReadinessStage.SUPPORT),
    EXECUTION_PERMISSION(ReadinessStage.EXECUTION_PERMISSION),
    SERVICE_QUERY(ReadinessStage.SERVICE_QUERY),
    FIXTURE_VISIBILITY(ReadinessStage.FIXTURE_VISIBILITY),
    TARGETED_METADATA(ReadinessStage.TARGETED_METADATA),
    ENABLED_STATE(ReadinessStage.ENABLED_STATE),
}

data class ReadinessCardPresentation(
    val id: ReadinessCardId,
    val title: String,
    val statusLabel: String,
    val evidence: String,
    val remediation: String,
    val copyPayload: String = copyPayload(title, statusLabel, evidence, remediation),
)

data class ReadinessUiState(
    val cards: List<ReadinessCardPresentation> = loadingCards(),
    val isRefreshing: Boolean = true,
    val errorMessage: String? = null,
    val smokeState: SmokeState = SmokeState.Blocked,
)

class ReadinessViewModel(
    private val refreshSnapshot: suspend () -> ReadinessSnapshot,
    private val workerDispatcher: CoroutineDispatcher = Dispatchers.IO,
    smokeDispatcher: SmokeDispatcher = SmokeDispatcher {
        SmokeGatewayOutcome.Error(SmokeFailure.UNSUPPORTED)
    },
) : ViewModel() {
    constructor(
        repository: ReadinessRepository,
        smokeDispatcher: SmokeDispatcher,
        workerDispatcher: CoroutineDispatcher = Dispatchers.IO,
    ) : this(repository::refresh, workerDispatcher, smokeDispatcher)

    private val smokeStateMachine = SmokeStateMachine(smokeDispatcher)
    private val mutableUiState = MutableStateFlow(ReadinessUiState())
    val uiState: StateFlow<ReadinessUiState> = mutableUiState.asStateFlow()
    private var refreshJob: Job? = null

    init {
        viewModelScope.launch {
            smokeStateMachine.state.collectLatest { smokeState ->
                mutableUiState.value = mutableUiState.value.copy(smokeState = smokeState)
            }
        }
        refresh()
    }

    fun refresh() {
        refreshJob?.cancel()
        mutableUiState.value = mutableUiState.value.copy(
            isRefreshing = true,
            errorMessage = null,
            smokeState = smokeStateMachine.state.value,
        )
        smokeStateMachine.updateReadiness(isReady = false)
        mutableUiState.value = mutableUiState.value.copy(smokeState = smokeStateMachine.state.value)
        refreshJob = viewModelScope.launch(workerDispatcher) {
            try {
                val snapshot = refreshSnapshot()
                smokeStateMachine.updateReadiness(snapshot.isReady)
                mutableUiState.value = snapshot.toPresentation(
                    smokeState = smokeStateMachine.state.value,
                )
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (_: Exception) {
                mutableUiState.value = ReadinessUiState(
                    cards = unavailableCards(),
                    isRefreshing = false,
                    errorMessage = REFRESH_FAILED,
                )
            }
        }
    }

    fun openSmokeReview() {
        smokeStateMachine.openReview()
        mutableUiState.value = mutableUiState.value.copy(
            smokeState = smokeStateMachine.state.value,
        )
    }

    fun authorizeSmoke() {
        val reviewing = smokeStateMachine.state.value as? SmokeState.Reviewing ?: return
        viewModelScope.launch(workerDispatcher) {
            smokeStateMachine.authorize(reviewing.token)
        }
    }

    fun resetSmokeToReady() {
        if (!mutableUiState.value.isRefreshing) {
            smokeStateMachine.updateReadiness(isReady = true)
            mutableUiState.value = mutableUiState.value.copy(
                smokeState = smokeStateMachine.state.value,
            )
        }
    }
}

private fun ReadinessSnapshot.toPresentation(smokeState: SmokeState): ReadinessUiState {
    val identityCards = listOf(
        ReadinessCardPresentation(
            id = ReadinessCardId.PACKAGE_IDENTITY,
            title = "Package identity",
            statusLabel = "Observed locally",
            evidence = "Explorer package: ${identity.packageName}.",
            remediation = PRODUCT_ACCEPTANCE_NOTE,
        ),
        ReadinessCardPresentation(
            id = ReadinessCardId.API_BUILD_IDENTITY,
            title = "API and build identity",
            statusLabel = "Observed locally",
            evidence = "API ${identity.apiLevel}; build fingerprint: ${identity.buildFingerprint}.",
            remediation = PRODUCT_ACCEPTANCE_NOTE,
        ),
    )
    val probeCards = probes.map { probe ->
        ReadinessCardPresentation(
            id = checkNotNull(ReadinessCardId.entries.single { it.stage == probe.stage }),
            title = probe.stage.displayName,
            statusLabel = when (probe.status) {
                ProbeStatus.PASSED -> "Local probe passed"
                ProbeStatus.FAILED -> "Failed"
                ProbeStatus.BLOCKED -> "Blocked"
            },
            evidence = probe.evidence,
            remediation = probe.remediation.ifBlank {
                if (probe.status == ProbeStatus.PASSED) {
                    PRODUCT_ACCEPTANCE_NOTE
                } else {
                    "Resolve this readiness gate before continuing."
                }
            },
        )
    }
    return ReadinessUiState(
        cards = identityCards + probeCards,
        isRefreshing = false,
        smokeState = smokeState,
    )
}

private fun loadingCards(): List<ReadinessCardPresentation> =
    ReadinessCardId.entries.map { id ->
        ReadinessCardPresentation(
            id = id,
            title = id.title,
            statusLabel = "Checking",
            evidence = "Readiness check in progress.",
            remediation = "Wait for the local readiness check to complete.",
        )
    }

private fun unavailableCards(): List<ReadinessCardPresentation> =
    ReadinessCardId.entries.map { id ->
        ReadinessCardPresentation(
            id = id,
            title = id.title,
            statusLabel = "Unavailable",
            evidence = REFRESH_FAILED,
            remediation = "Refresh the dashboard. If the failure persists, inspect the product integration.",
        )
    }

private val ReadinessCardId.title: String
    get() = when (this) {
        ReadinessCardId.PACKAGE_IDENTITY -> "Package identity"
        ReadinessCardId.API_BUILD_IDENTITY -> "API and build identity"
        else -> checkNotNull(stage).displayName
    }

private fun copyPayload(
    title: String,
    status: String,
    evidence: String,
    remediation: String,
): String = buildString {
    appendLine(title)
    appendLine("Status: $status")
    appendLine("Evidence: $evidence")
    append("Remediation: $remediation")
}

private const val REFRESH_FAILED = "Readiness refresh failed."
private const val PRODUCT_ACCEPTANCE_NOTE =
    "Clean-image installed acceptance is still required; this local diagnostic is not product proof."
