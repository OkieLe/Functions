package io.github.ole.funcexplorer.readiness

import io.github.ole.funcexplorer.ui.ExplorerTheme
import android.content.ClipboardManager
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.test.assert
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollToNode
import androidx.compose.ui.unit.Density
import androidx.test.core.app.ApplicationProvider
import io.github.ole.funcexplorer.smoke.SmokeAuthorizationToken
import io.github.ole.funcexplorer.smoke.SmokeContract
import io.github.ole.funcexplorer.smoke.SmokeFailure
import io.github.ole.funcexplorer.smoke.SmokeReview
import io.github.ole.funcexplorer.smoke.SmokeStage
import io.github.ole.funcexplorer.smoke.SmokeState
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class ReadinessScreenTest {
    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun everyUnavailableDeniedFilteredMetadataMissingDisabledAndReadyFixtureShowsAllCards() {
        val updateState = setMutableContent(state("unavailable"))
        listOf(
            "unavailable",
            "denied",
            "filtered",
            "metadata-missing",
            "disabled",
            "ready",
        ).forEach { fixture ->
            updateState(state(fixture))

            ReadinessCardId.entries.forEach { id ->
                scrollToTag(cardTag(id))
                composeRule.onNodeWithTag(cardTag(id), useUnmergedTree = true)
                    .assertExists()
            }
        }
    }

    @Test
    fun copyActionCopiesExactEvidenceAndRemediationPayload() {
        val state = state("denied")
        val expected = state.cards.single {
            it.id == ReadinessCardId.EXECUTION_PERMISSION
        }.copyPayload
        setContent(state)

        scrollToTag(copyTag(ReadinessCardId.EXECUTION_PERMISSION))
        composeRule.onNodeWithTag(copyTag(ReadinessCardId.EXECUTION_PERMISSION))
            .assertIsDisplayed()
            .performClick()

        val clipboard = ApplicationProvider.getApplicationContext<android.content.Context>()
            .getSystemService(ClipboardManager::class.java)
        assertEquals(expected, clipboard.primaryClip?.getItemAt(0)?.text?.toString())
    }

    @Test
    fun blockedFixturesExposeNoReadyActionsAndReadinessHasNoDuplicateNavigationActions() {
        val updateState = setMutableContent(state("unavailable"))
        listOf("unavailable", "denied", "filtered", "metadata-missing", "disabled")
            .forEach { fixture ->
                updateState(state(fixture))
                composeRule.onNodeWithTag(SMOKE_REVIEW_TAG).assertDoesNotExist()
                composeRule.onNodeWithTag(BROWSE_FUNCTIONS_TAG).assertDoesNotExist()
        }

        updateState(state("ready"))
        scrollToTag(SMOKE_REVIEW_TAG)
        composeRule.onNodeWithTag(SMOKE_REVIEW_TAG)
            .assertExists()
            .assert(hasClickAction())
        composeRule.onNodeWithTag(BROWSE_FUNCTIONS_TAG)
            .assertDoesNotExist()
        composeRule.onNodeWithTag(HISTORY_BUTTON_TAG)
            .assertDoesNotExist()
    }

    @Test
    fun removedBrowseActionDoesNotInvokeItsLegacyCallback() {
        var browseCalls = 0
        var reviewCalls = 0
        composeRule.setContent {
            ExplorerTheme(dynamicColor = false) {
                ReadinessScreen(
                    uiState = state("ready"),
                    onRefresh = {},
                    onBrowseFunctions = { browseCalls += 1 },
                    onOpenSmokeReview = { reviewCalls += 1 },
                    onAuthorizeSmoke = {},
                )
            }
        }

        composeRule.onNodeWithTag(BROWSE_FUNCTIONS_TAG)
            .assertDoesNotExist()
        assertEquals(0, browseCalls)
        assertEquals(0, reviewCalls)

        scrollToTag(SMOKE_REVIEW_TAG)
        composeRule.onNodeWithTag(SMOKE_REVIEW_TAG).performClick()
        assertEquals(0, browseCalls)
        assertEquals(1, reviewCalls)
    }

    @Test
    fun statusSemanticsAndLargeFontKeepLastCardReachableByScrollingWithSideInset() {
        val state = state("filtered")
        composeRule.setContent {
            val density = LocalDensity.current
            CompositionLocalProvider(
                LocalDensity provides Density(density.density, fontScale = 2f),
            ) {
                ExplorerTheme(dynamicColor = false) {
                    ReadinessScreen(
                        uiState = state,
                        onRefresh = {},
                        onBrowseFunctions = {},
                        onOpenSmokeReview = {},
                        onAuthorizeSmoke = {},
                    )
                }
            }
        }

        scrollToTag(cardTag(ReadinessCardId.ENABLED_STATE))
        composeRule.onNodeWithTag(cardTag(ReadinessCardId.ENABLED_STATE)).assertIsDisplayed()
        scrollToTag(cardTag(ReadinessCardId.FIXTURE_VISIBILITY))
        composeRule.onNodeWithTag(cardTag(ReadinessCardId.FIXTURE_VISIBILITY))
            .assertExists()
    }

    @Test
    fun dashboardRendersInLightAndDarkThemes() {
        var darkTheme by mutableStateOf(false)
        composeRule.setContent {
            ExplorerTheme(darkTheme = darkTheme, dynamicColor = false) {
                ReadinessScreen(
                    uiState = state("ready"),
                    onRefresh = {},
                    onBrowseFunctions = {},
                    onOpenSmokeReview = {},
                    onAuthorizeSmoke = {},
                )
            }
        }
        listOf(false, true).forEach { dark ->
            composeRule.runOnIdle { darkTheme = dark }
            composeRule.onNodeWithTag(READINESS_LIST_TAG).assertIsDisplayed()
            scrollToTag(SMOKE_REVIEW_TAG)
            composeRule.onNodeWithTag(SMOKE_REVIEW_TAG).assertExists()
        }
    }

    @Test
    fun reviewIsNonEditableAndShowsTheExactFixedHarmlessCallBeforeAuthorization() {
        setContent(
            state("ready").copy(
                smokeState = SmokeState.Reviewing(
                    request = SmokeReview(),
                    token = SmokeAuthorizationToken("test-review"),
                ),
            ),
        )

        scrollToTag(SMOKE_REVIEW_PANEL_TAG)
        composeRule.onNodeWithTag(SMOKE_REVIEW_PANEL_TAG)
            .assertIsDisplayed()
        composeRule.onNodeWithText(SmokeContract.PACKAGE_NAME).assertIsDisplayed()
        composeRule.onNodeWithText(SmokeContract.FUNCTION_ID).assertIsDisplayed()
        composeRule.onNodeWithText("Arguments: zero").assertIsDisplayed()
        composeRule.onNodeWithText(SmokeContract.HARMLESS_BEHAVIOR).assertIsDisplayed()
        composeRule.onNodeWithTag(SMOKE_AUTHORIZE_TAG)
            .assertIsDisplayed()
            .assert(hasClickAction())
    }

    @Test
    fun reviewAndAuthorizationAreSeparateActionsAndDispatchDisablesAuthorization() {
        val updateState = setMutableContent(
            state("ready").copy(smokeState = SmokeState.Ready),
        )

        scrollToTag(SMOKE_REVIEW_TAG)
        composeRule.onNodeWithTag(SMOKE_REVIEW_TAG).assertExists()
        composeRule.onNodeWithTag(SMOKE_AUTHORIZE_TAG).assertDoesNotExist()

        updateState(
            state("ready").copy(
                smokeState = SmokeState.Dispatching(SmokeReview()),
            ),
        )

        scrollToTag(SMOKE_DISPATCH_TAG)
        composeRule.onNodeWithTag(SMOKE_DISPATCH_TAG)
            .assertIsDisplayed()
        composeRule.onNodeWithTag(SMOKE_AUTHORIZE_TAG).assertIsNotEnabled()
    }

    @Test
    fun resultStagesShowBoundedPassAndFailureEvidenceWithoutProviderPayloads() {
        val outcomes = listOf(
            SmokeState.Passed to "Exact expected marker matched.",
            SmokeState.Failed(
                stage = SmokeStage.RESULT,
                category = SmokeFailure.UNEXPECTED_MARKER,
            ) to "Result did not match the expected marker.",
            SmokeState.Failed(
                stage = SmokeStage.DISPATCH,
                category = SmokeFailure.PROVIDER_ERROR,
            ) to "Provider rejected the fixed smoke call.",
        )
        val updateState = setMutableContent(state("ready").copy(smokeState = outcomes.first().first))
        outcomes.forEach { (smokeState, evidence) ->
            updateState(state("ready").copy(smokeState = smokeState))

            scrollToTag(SMOKE_RESULT_STAGE_TAG)
            composeRule.onNodeWithTag(SMOKE_RESULT_STAGE_TAG)
                .assertIsDisplayed()
            composeRule.onNodeWithText(evidence).assertIsDisplayed()
            composeRule.onNodeWithText("WRONG_PROVIDER_VALUE").assertDoesNotExist()
            composeRule.onNodeWithText("provider exception detail").assertDoesNotExist()
        }
    }

    private fun setMutableContent(initialState: ReadinessUiState): (ReadinessUiState) -> Unit {
        var currentState by mutableStateOf(initialState)
        composeRule.setContent {
            ExplorerTheme(dynamicColor = false) {
                ReadinessScreen(
                    uiState = currentState,
                    onRefresh = {},
                    onBrowseFunctions = {},
                    onOpenSmokeReview = {},
                    onAuthorizeSmoke = {},
                )
            }
        }
        return { updated ->
            composeRule.runOnIdle { currentState = updated }
        }
    }

    private fun scrollToTag(tag: String) {
        composeRule.onNodeWithTag(READINESS_LIST_TAG)
            .performScrollToNode(hasTestTag(tag))
    }

    private fun setContent(state: ReadinessUiState) {
        composeRule.setContent {
            ExplorerTheme(dynamicColor = false) {
                ReadinessScreen(
                    uiState = state,
                    onRefresh = {},
                    onBrowseFunctions = {},
                    onOpenSmokeReview = {},
                    onAuthorizeSmoke = {},
                )
            }
        }
    }

    private fun state(fixture: String): ReadinessUiState {
        val failure = when (fixture) {
            "unavailable" -> ReadinessCardId.SUPPORT
            "denied" -> ReadinessCardId.EXECUTION_PERMISSION
            "filtered" -> ReadinessCardId.FIXTURE_VISIBILITY
            "metadata-missing" -> ReadinessCardId.TARGETED_METADATA
            "disabled" -> ReadinessCardId.ENABLED_STATE
            "ready" -> null
            else -> error("Unknown fixture")
        }
        val failedIndex = failure?.let(ReadinessCardId.entries::indexOf) ?: Int.MAX_VALUE
        val cards = ReadinessCardId.entries.mapIndexed { index, id ->
            val status = when {
                index < failedIndex || failure == null -> "Local probe passed"
                index == failedIndex -> "Failed"
                else -> "Blocked"
            }
            val evidence = "$fixture exact evidence for ${id.name}."
            val remediation = "$fixture exact remediation for ${id.name}."
            ReadinessCardPresentation(
                id = id,
                title = id.name.replace('_', ' '),
                statusLabel = status,
                evidence = evidence,
                remediation = remediation,
            )
        }
        return ReadinessUiState(
            cards = cards,
            isRefreshing = false,
            smokeState = if (fixture == "ready") SmokeState.Ready else SmokeState.Blocked,
        )
    }
}
