package io.github.ole.funcexplorer.invocation

import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.assert
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.hasScrollAction
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.swipeUp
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
        composeRule.onNodeWithText("Todo Id: todo_123").assertExists()
    }

    @Test
    fun longResultCanScrollToRevealTail() {
        val items = (0 until 40).map { index ->
            InvocationResultNode.Scalar("tail_$index", "string")
        }
        composeRule.setContent {
            ExplorerTheme(dynamicColor = false) {
                InvocationOutcomeScreen(
                    result = InvocationResultNode.List("result.todos", items),
                    failure = null,
                )
            }
        }

        composeRule.onNodeWithTag(INVOCATION_OUTCOME_SCROLL_TAG)
            .assert(hasScrollAction())
            .performTouchInput { swipeUp() }
        composeRule.onNodeWithText("Todos: tail_39").assertExists()
    }

    @Test
    fun rendersEachLeafPathOnce() {
        composeRule.setContent {
            ExplorerTheme(dynamicColor = false) {
                InvocationOutcomeScreen(
                    result = InvocationResultNode.Object(
                        listOf(
                            InvocationResultNode.Object.Entry(
                                "result.todoId",
                                InvocationResultNode.Unsupported("result.todoId", "unsupported"),
                            ),
                        ),
                    ),
                    failure = null,
                )
            }
        }
        composeRule.onAllNodesWithText("Todo Id: Unsupported — unsupported")
            .assertCountEquals(1)
    }

    @Test
    fun rendersReadableTodoFieldsAndListSections() {
        composeRule.setContent {
            ExplorerTheme(dynamicColor = false) {
                InvocationOutcomeScreen(
                    result = InvocationResultNode.List(
                        "result.todos",
                        listOf(
                            InvocationResultNode.Object(
                                listOf(
                                    InvocationResultNode.Object.Entry(
                                        "result.todos[0].description",
                                        InvocationResultNode.Scalar("Plan", "string"),
                                    ),
                                    InvocationResultNode.Object.Entry(
                                        "result.todos[0].completed",
                                        InvocationResultNode.Scalar("false", "boolean"),
                                    ),
                                ),
                            ),
                        ),
                    ),
                    failure = null,
                )
            }
        }
        composeRule.onNodeWithText("Todos").assertExists()
        composeRule.onNodeWithText("Item 1 — Plan").assertExists()
        composeRule.onNodeWithText("Description: Plan").assertDoesNotExist()
        composeRule.onNodeWithText("Completed: false").assertExists()
        composeRule.onNodeWithText("result.todos[0].description").assertDoesNotExist()
        composeRule.onNodeWithText("string: Plan").assertDoesNotExist()
    }

    @Test
    fun mergesSingletonListDescriptionIntoItemHeading() {
        composeRule.setContent {
            ExplorerTheme(dynamicColor = false) {
                InvocationOutcomeScreen(
                    result = InvocationResultNode.List(
                        "result.todos",
                        listOf(
                            InvocationResultNode.Object(
                                listOf(
                                    InvocationResultNode.Object.Entry(
                                        "result.todos[0].description",
                                        InvocationResultNode.List(
                                            "result.todos[0].description",
                                            listOf(InvocationResultNode.Scalar("Wrapped task", "string")),
                                        ),
                                    ),
                                ),
                            ),
                        ),
                    ),
                    failure = null,
                )
            }
        }
        composeRule.onNodeWithText("Item 1 — Wrapped task").assertExists()
        composeRule.onNodeWithText("Description: Wrapped task").assertDoesNotExist()
    }
}
