package io.github.ole.todo.ui

import android.view.View
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.test.ext.junit.runners.AndroidJUnit4
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class MainActivityWindowChromeTest {
    @get:Rule
    val composeRule = createAndroidComposeRule<MainActivity>()

    @Test
    fun activityWindowDoesNotInstallAPlatformActionBar() {
        composeRule.runOnUiThread {
            val activity = composeRule.activity
            val windowAttributes = activity.obtainStyledAttributes(
                intArrayOf(android.R.attr.windowActionBar),
            )
            val requestsActionBar = try {
                windowAttributes.getBoolean(0, true)
            } finally {
                windowAttributes.recycle()
            }

            assertFalse("MainActivity theme must disable the platform action bar", requestsActionBar)
            assertNull("MainActivity must not own a framework ActionBar", activity.actionBar)

            val actionBarContainerId = activity.resources.getIdentifier(
                "action_bar_container",
                "id",
                "android",
            )
            val actionBarContainer = actionBarContainerId
                .takeIf { it != 0 }
                ?.let { activity.findViewById<View>(it) }
            assertNull(
                "MainActivity decor must not attach a platform action-bar container",
                actionBarContainer,
            )
        }
    }

    @Test
    fun composeAppBarRemainsVisibleAndOpensDiagnostics() {
        composeRule.onNodeWithText("Todo - AI").assertIsDisplayed()
        composeRule.onNodeWithTag("open_diagnostics").assertIsDisplayed().performClick()
        composeRule.onNodeWithText("Diagnostics").assertIsDisplayed()
    }
}
