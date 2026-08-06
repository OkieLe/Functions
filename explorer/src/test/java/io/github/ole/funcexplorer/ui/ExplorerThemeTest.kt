package io.github.ole.funcexplorer.ui

import androidx.compose.material3.Text
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class ExplorerThemeTest {
    @get:Rule val composeRule = createComposeRule()

    @Test
    fun standaloneThemeWrapsThePublicWorkflowPresentation() {
        composeRule.setContent {
            ExplorerTheme(darkTheme = false, dynamicColor = false) {
                Text("Public SDK workflow")
            }
        }

        composeRule.onNodeWithText("Public SDK workflow").assertIsDisplayed()
    }
}
