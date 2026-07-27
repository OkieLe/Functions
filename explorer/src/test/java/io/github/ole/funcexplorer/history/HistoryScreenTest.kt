package io.github.ole.funcexplorer.history

import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import io.github.ole.funcexplorer.readiness.ExplorerTheme
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class HistoryScreenTest {
    @get:Rule val composeRule = createComposeRule()

    @Test
    fun newestFirstRowsAndClearControlRender() {
        val state = HistoryUiState(
            records = listOf(
                HistoryRecordEntity("new", "provider", "newFn", 2, "SUCCEEDED", null),
                HistoryRecordEntity("old", "provider", "oldFn", 1, "UNKNOWN", "TIMEOUT_OR_UNKNOWN"),
            ),
        )
        composeRule.setContent {
            ExplorerTheme(dynamicColor = false) {
                HistoryScreen(state, onQueryChange = {}, onClear = {})
            }
        }
        composeRule.onNodeWithTag(HISTORY_LIST_TAG).assertExists()
        composeRule.onNodeWithText("provider/newFn · SUCCEEDED").assertExists()
        composeRule.onNodeWithText("provider/oldFn · UNKNOWN").assertExists()
        composeRule.onNodeWithTag(HISTORY_CLEAR_TAG).assertExists()
    }
}
