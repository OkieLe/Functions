package io.github.ole.funcexplorer.invocation

import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performScrollToNode
import io.github.ole.funcexplorer.catalog.FunctionKey
import io.github.ole.funcexplorer.forms.ArgumentPresence
import io.github.ole.funcexplorer.forms.CanonicalArguments
import io.github.ole.funcexplorer.forms.CanonicalField
import io.github.ole.funcexplorer.forms.CanonicalValue
import io.github.ole.funcexplorer.readiness.ExplorerTheme
import org.junit.Rule
import org.junit.Test
import org.robolectric.RobolectricTestRunner
import org.junit.runner.RunWith
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class InvocationReviewScreenTest {
    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun reviewShowsExactTargetAndBoundedArgumentSummaries() {
        val request = ReviewedInvocation(
            FunctionKey("provider.example", "create"),
            CanonicalArguments(
                listOf(
                    CanonicalField("title", ArgumentPresence.Entered("Ship"), CanonicalValue.StringValue("Ship")),
                ),
            ),
            AuthorizationToken("token"),
        )
        composeRule.setContent {
            ExplorerTheme(dynamicColor = false) {
                InvocationReviewScreen(request, onBack = {}, onConfirm = {})
            }
        }
        composeRule.onNodeWithTag(INVOCATION_REVIEW_LIST_TAG).assertExists()
        composeRule.onNodeWithText("Package: provider.example").assertExists()
        composeRule.onNodeWithText("Function: create").assertExists()
        composeRule.onNodeWithText("Presence: entered").assertExists()
        composeRule.onNodeWithText("Shape: text(4 chars)").assertExists()
        composeRule.onNodeWithTag(INVOCATION_REVIEW_LIST_TAG)
            .performScrollToNode(hasTestTag(INVOCATION_REVIEW_CONFIRM_TAG))
        composeRule.onNodeWithTag(INVOCATION_REVIEW_CONFIRM_TAG).assertExists()
    }
}
