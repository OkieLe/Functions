package io.github.ole.funcexplorer.invocation

import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import io.github.ole.funcexplorer.readiness.ExplorerTheme
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class InvocationOutcomeScreenTest {
    @get:Rule val composeRule = createComposeRule()

    @Test
    fun rendersQueryListStableTodoIdWithoutHistoryValues() {
        composeRule.setContent {
            ExplorerTheme(dynamicColor = false) {
                InvocationOutcomeScreen(
                    result = InvocationResultNode.List(
                        "result.todos",
                        listOf(
                            InvocationResultNode.Object(
                                listOf(
                                    InvocationResultNode.Object.Entry(
                                        "result.todos[0].todoId",
                                        InvocationResultNode.Scalar("todo_123", "string"),
                                    ),
                                ),
                            ),
                        ),
                    ),
                    failure = null,
                )
            }
        }
        composeRule.onNodeWithText("string: todo_123").assertExists()
    }
}
