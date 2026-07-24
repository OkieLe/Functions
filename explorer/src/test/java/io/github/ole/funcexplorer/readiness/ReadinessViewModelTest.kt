package io.github.ole.funcexplorer.readiness

import io.github.ole.funcexplorer.platform.DeviceIdentity
import io.github.ole.funcexplorer.platform.FixtureVisibility
import io.github.ole.funcexplorer.platform.ReadinessRepository
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.TestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class ReadinessViewModelTest {
    private val dispatcher: TestDispatcher = StandardTestDispatcher()

    @Before
    fun setUp() {
        Dispatchers.setMain(dispatcher)
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    @Test
    fun loadingRetainsEveryDashboardCardAndNoCallableAction() = runTest(dispatcher) {
        val viewModel = ReadinessViewModel(
            refreshSnapshot = { readySnapshot() },
            workerDispatcher = dispatcher,
        )

        assertTrue(viewModel.uiState.value.isRefreshing)
        assertEquals(ReadinessCardId.entries, viewModel.uiState.value.cards.map { it.id })
        assertTrue(viewModel.uiState.value.cards.all { it.statusLabel == "Checking" })
        assertNull(viewModel.uiState.value.smokeReviewAction)
    }

    @Test
    fun everyBlockedStagePublishesAllEvidenceAndNeverExposesSmokeReview() =
        runTest(dispatcher) {
            ReadinessStage.entries.forEach { failedStage ->
                val viewModel = ReadinessViewModel(
                    refreshSnapshot = { blockedSnapshot(failedStage) },
                    workerDispatcher = dispatcher,
                )

                testScheduler.runCurrent()

                val state = viewModel.uiState.value
                assertFalse(state.isRefreshing)
                assertEquals(ReadinessCardId.entries, state.cards.map { it.id })
                assertNull("Blocked at $failedStage", state.smokeReviewAction)
                assertEquals(
                    blockedSnapshot(failedStage).probe(failedStage).evidence,
                    state.cards.single { it.id.stage == failedStage }.evidence,
                )
                assertTrue(state.cards.all { it.copyPayload.contains(it.evidence) })
            }
        }

    @Test
    fun refreshReplacesTheWholeSnapshotWithoutDroppingCards() = runTest(dispatcher) {
        val snapshots = ArrayDeque(
            listOf(
                blockedSnapshot(ReadinessStage.EXECUTION_PERMISSION),
                readySnapshot(),
            ),
        )
        val viewModel = ReadinessViewModel(
            refreshSnapshot = { snapshots.removeFirst() },
            workerDispatcher = dispatcher,
        )
        testScheduler.runCurrent()
        val blockedCards = viewModel.uiState.value.cards

        viewModel.refresh()

        assertTrue(viewModel.uiState.value.isRefreshing)
        assertEquals(blockedCards, viewModel.uiState.value.cards)
        assertNull(viewModel.uiState.value.smokeReviewAction)
        testScheduler.runCurrent()
        assertFalse(viewModel.uiState.value.isRefreshing)
        assertEquals(ReadinessCardId.entries, viewModel.uiState.value.cards.map { it.id })
        assertEquals(
            SmokeReviewAction(
                packageName = ReadinessRepository.FIXTURE_PACKAGE,
                functionId = ReadinessRepository.FIXTURE_FUNCTION,
            ),
            viewModel.uiState.value.smokeReviewAction,
        )
    }

    @Test
    fun refreshFailureKeepsCardsVisibleAndFailClosed() = runTest(dispatcher) {
        val viewModel = ReadinessViewModel(
            refreshSnapshot = { error("local refresh failure") },
            workerDispatcher = dispatcher,
        )

        testScheduler.runCurrent()

        assertFalse(viewModel.uiState.value.isRefreshing)
        assertEquals(ReadinessCardId.entries, viewModel.uiState.value.cards.map { it.id })
        assertEquals("Readiness refresh failed.", viewModel.uiState.value.errorMessage)
        assertNull(viewModel.uiState.value.smokeReviewAction)
        assertTrue(viewModel.uiState.value.cards.all { it.statusLabel == "Unavailable" })
    }

    @Test
    fun recreationRechecksReadinessAndNeverRestoresAnArmedAuthorization() =
        runTest(dispatcher) {
            var refreshes = 0
            val refresh: suspend () -> ReadinessSnapshot = {
                refreshes += 1
                readySnapshot()
            }

            val first = ReadinessViewModel(refresh, dispatcher)
            testScheduler.runCurrent()
            assertEquals(1, refreshes)
            assertTrue(first.uiState.value.smokeReviewAction != null)

            val recreated = ReadinessViewModel(refresh, dispatcher)

            assertTrue(recreated.uiState.value.isRefreshing)
            assertNull(recreated.uiState.value.smokeReviewAction)
            testScheduler.runCurrent()
            assertEquals(2, refreshes)
            assertTrue(recreated.uiState.value.smokeReviewAction != null)
        }

    private fun readySnapshot(): ReadinessSnapshot = snapshot()

    private fun blockedSnapshot(failedStage: ReadinessStage): ReadinessSnapshot =
        snapshot(failedStage)

    private fun snapshot(failedStage: ReadinessStage? = null): ReadinessSnapshot {
        val failedIndex = failedStage?.let(ReadinessStage.entries::indexOf) ?: Int.MAX_VALUE
        return ReadinessSnapshot(
            identity = DeviceIdentity(
                packageName = "io.github.ole.funcexplorer",
                apiLevel = 36,
                buildFingerprint = "test/fingerprint",
                permissionName = "android.permission.EXECUTE_APP_FUNCTIONS",
                permissionGranted = failedStage != ReadinessStage.EXECUTION_PERMISSION,
                visibleServicePackages = setOf(ReadinessRepository.FIXTURE_PACKAGE),
                fixtureVisibility = FixtureVisibility.VISIBLE,
            ),
            probes = ReadinessStage.entries.mapIndexed { index, stage ->
                when {
                    index < failedIndex || failedStage == null -> ReadinessProbe(
                        stage = stage,
                        status = ProbeStatus.PASSED,
                        evidence = "$stage passed evidence.",
                    )
                    index == failedIndex -> ReadinessProbe(
                        stage = stage,
                        status = ProbeStatus.FAILED,
                        evidence = "$stage failed evidence.",
                        remediation = "Remediate $stage.",
                        failure = ProbeFailure.PLATFORM_ERROR,
                    )
                    else -> ReadinessProbe(
                        stage = stage,
                        status = ProbeStatus.BLOCKED,
                        evidence = "Blocked by ${failedStage?.displayName}.",
                        remediation = "Resolve ${failedStage?.displayName}.",
                    )
                }
            },
        )
    }
}
