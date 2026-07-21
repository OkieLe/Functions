package io.github.ole.todo.ui

import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsEnabled
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.onFirst
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTextInput
import androidx.test.ext.junit.runners.AndroidJUnit4
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.time.format.FormatStyle
import java.util.Locale
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class TodoWalkingSkeletonTest {
    @get:Rule
    val composeRule = createAndroidComposeRule<MainActivity>()

    @Test
    fun validTodoIsRevealedAndSurvivesActivityRecreation() {
        val description = "Walking skeleton ${System.nanoTime()}"
        val selectedDate = LocalDate.now().withDayOfMonth(15)
        val pickerDate = DateTimeFormatter.ofLocalizedDate(FormatStyle.FULL)
            .withLocale(Locale.getDefault())
            .format(selectedDate)
        val localizedDate = DateTimeFormatter.ofLocalizedDate(FormatStyle.MEDIUM)
            .withLocale(Locale.getDefault())
            .format(selectedDate)

        composeRule.onNodeWithTag("add_todo_fab").performClick()
        composeRule.onNodeWithTag("create_todo_button").assertIsNotEnabled()

        composeRule.onNodeWithTag("description_field").performTextInput(description)
        composeRule.onNodeWithTag("create_todo_button").assertIsNotEnabled()

        composeRule.onNodeWithTag("due_date_button").performClick()
        composeRule.onAllNodes(
            hasText(pickerDate) and hasClickAction(),
            useUnmergedTree = true,
        ).onFirst().performClick()
        composeRule.onNodeWithTag("use_date_button").performClick()
        composeRule.onNodeWithTag("create_todo_button").assertIsEnabled()
        composeRule.onNodeWithTag("create_todo_button").performClick()

        composeRule.waitUntil(timeoutMillis = 10_000) {
            composeRule.onAllNodes(hasText(description)).fetchSemanticsNodes().isNotEmpty()
        }
        composeRule.onAllNodes(hasTestTag("description_field")).assertCountEquals(0)
        assertTodoDisplayed(description, localizedDate)

        composeRule.activityRule.scenario.recreate()

        assertTodoDisplayed(description, localizedDate)
    }

    private fun assertTodoDisplayed(description: String, localizedDate: String) {
        composeRule.onNodeWithText(description).assertIsDisplayed()
        composeRule.onAllNodes(
            hasText(localizedDate, substring = true) and hasTestTag("todo_due_date"),
            useUnmergedTree = true,
        ).onFirst().assertIsDisplayed()
    }
}
