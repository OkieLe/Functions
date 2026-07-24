package io.github.ole.funcexplorer.readiness

import android.content.ClipboardManager
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.test.assert
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.unit.Density
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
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

@RunWith(AndroidJUnit4::class)
class ReadinessScreenTest {
    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun everyUnavailableDeniedFilteredMetadataMissingDisabledAndReadyFixtureShowsAllCards() {
        listOf(
            "unavailable",
            "denied",
            "filtered",
            "metadata-missing",
            "disabled",
            "ready",
        ).forEach { fixture ->
            setContent(state(fixture))

            composeRule.onAllNodes(hasTestTag(READINESS_CARD_TAG), useUnmergedTree = true)
                .assertCountEquals(ReadinessCardId.entries.size)
            ReadinessCardId.entries.forEach { id ->
                composeRule.onNodeWithTag(cardTag(id), useUnmergedTree = true).assertExists()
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

        composeRule.onNodeWithTag(copyTag(ReadinessCardId.EXECUTION_PERMISSION))
            .performScrollTo()
            .assertIsDisplayed()
            .performClick()

        val clipboard = ApplicationProvider.getApplicationContext<android.content.Context>()
            .getSystemService(ClipboardManager::class.java)
        assertEquals(expected, clipboard.primaryClip?.getItemAt(0)?.text?.toString())
    }

    @Test
    fun blockedFixturesExposeNoSmokeReviewActionAndReadyExposesExactlyOne() {
        listOf("unavailable", "denied", "filtered", "metadata-missing", "disabled")
            .forEach { fixture ->
                setContent(state(fixture))
                composeRule.onNodeWithTag(SMOKE_REVIEW_TAG).assertDoesNotExist()
            }

        setContent(state("ready"))

        composeRule.onNodeWithTag(SMOKE_REVIEW_TAG)
            .assertExists()
            .assert(hasClickAction())
    }

    @Test
    fun statusSemanticsAndLargeFontKeepLastCardReachableByScrolling() {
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
                        onOpenSmokeReview = {},
                        onAuthorizeSmoke = {},
                    )
                }
            }
        }

        composeRule.onNodeWithTag(cardTag(ReadinessCardId.ENABLED_STATE))
            .performScrollTo()
            .assertIsDisplayed()
        composeRule.onNodeWithTag(cardTag(ReadinessCardId.FIXTURE_VISIBILITY))
            .assertExists()
    }

    @Test
    fun dashboardRendersInLightAndDarkThemes() {
        listOf(false, true).forEach { dark ->
            composeRule.setContent {
                ExplorerTheme(darkTheme = dark, dynamicColor = false) {
                    ReadinessScreen(
                        uiState = state("ready"),
                        onRefresh = {},
                        onOpenSmokeReview = {},
                        onAuthorizeSmoke = {},
                    )
                }
            }
            composeRule.onNodeWithTag(READINESS_LIST_TAG).assertIsDisplayed()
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

        composeRule.onNodeWithTag(SMOKE_REVIEW_PANEL_TAG)
            .performScrollTo()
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
        setContent(state("ready").copy(smokeState = SmokeState.Ready))

        composeRule.onNodeWithTag(SMOKE_REVIEW_TAG).assertExists()
        composeRule.onNodeWithTag(SMOKE_AUTHORIZE_TAG).assertDoesNotExist()

        setContent(
            state("ready").copy(
                smokeState = SmokeState.Dispatching(SmokeReview()),
            ),
        )

        composeRule.onNodeWithTag(SMOKE_DISPATCH_TAG)
            .performScrollTo()
            .assertIsDisplayed()
        composeRule.onNodeWithTag(SMOKE_AUTHORIZE_TAG).assertIsNotEnabled()
    }

    @Test
    fun resultStagesShowBoundedPassAndFailureEvidenceWithoutProviderPayloads() {
        listOf(
            SmokeState.Passed to "Exact expected marker matched.",
            SmokeState.Failed(
                stage = SmokeStage.RESULT,
                category = SmokeFailure.UNEXPECTED_MARKER,
            ) to "Result did not match the expected marker.",
            SmokeState.Failed(
                stage = SmokeStage.DISPATCH,
                category = SmokeFailure.PROVIDER_ERROR,
            ) to "Provider rejected the fixed smoke call.",
        ).forEach { (smokeState, evidence) ->
            setContent(state("ready").copy(smokeState = smokeState))

            composeRule.onNodeWithTag(SMOKE_RESULT_STAGE_TAG)
                .performScrollTo()
                .assertIsDisplayed()
            composeRule.onNodeWithText(evidence).assertIsDisplayed()
            composeRule.onNodeWithText("WRONG_PROVIDER_VALUE").assertDoesNotExist()
            composeRule.onNodeWithText("provider exception detail").assertDoesNotExist()
        }
    }

    private fun setContent(state: ReadinessUiState) {
        composeRule.setContent {
            ExplorerTheme(dynamicColor = false) {
                ReadinessScreen(
                    uiState = state,
                    onRefresh = {},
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
            smokeReviewAction = if (fixture == "ready") {
                SmokeReviewAction("fixed.package", "fixed#function")
            } else {
                null
            },
            smokeState = if (fixture == "ready") SmokeState.Ready else SmokeState.Blocked,
        )
    }
}
