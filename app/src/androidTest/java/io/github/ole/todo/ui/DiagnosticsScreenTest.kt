package io.github.ole.todo.ui

import android.content.ClipboardManager
import android.content.Context
import androidx.compose.runtime.Composable
import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assert
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.assertHasClickAction
import androidx.compose.ui.test.assertHasNoClickAction
import androidx.compose.ui.test.assertHeightIsEqualTo
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.assertWidthIsEqualTo
import androidx.compose.ui.test.hasStateDescription
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onFirst
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.click
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.unit.dp
import androidx.test.core.app.ApplicationProvider
import androidx.test.espresso.Espresso.pressBack
import androidx.test.ext.junit.runners.AndroidJUnit4
import io.github.ole.todo.appfunctions.TodoFunctionContract
import io.github.ole.todo.data.local.InvocationAggregateEntity
import io.github.ole.todo.data.local.InvocationDao
import io.github.ole.todo.data.local.InvocationEntity
import io.github.ole.todo.data.local.InvocationInputEntity
import io.github.ole.todo.data.local.InvocationResultTodoEntity
import io.github.ole.todo.data.local.InvocationWithDetails
import io.github.ole.todo.data.local.TodoDao
import io.github.ole.todo.data.local.TodoEntity
import io.github.ole.todo.diagnostics.InvocationHistoryRepository
import io.github.ole.todo.domain.TodoRepository
import io.github.ole.todo.ui.theme.TodoTheme
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class DiagnosticsScreenTest {
    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun todoActionUpSystemBackAndReentryAlwaysStartOnExactEmptyHistory() {
        setTodoAppContent(invocations = emptyList())

        composeRule.onNodeWithTag("open_diagnostics").performClick()
        assertEmptyHistoryIsSelected()
        composeRule.onNodeWithText("No App Function calls yet").assertIsDisplayed()
        composeRule.onNodeWithText(
            "Invoke a function through an authorized Agent to see its result here.",
        ).assertIsDisplayed()
        composeRule.onAllNodes(hasTestTag("invocation_row")).assertCountEquals(0)

        composeRule.onNodeWithTag("contract_tab").performClick()
        composeRule.onNodeWithTag("contract_tab").assertIsSelected()
        composeRule.onNodeWithTag("diagnostics_up").performClick()
        composeRule.onNodeWithTag("open_diagnostics").assertIsDisplayed().performClick()
        assertEmptyHistoryIsSelected()

        pressBack()
        composeRule.onNodeWithTag("open_diagnostics").assertIsDisplayed().performClick()
        assertEmptyHistoryIsSelected()
    }

    @Test
    fun newestFirstRowsExposeStatusCompleteDetailsErrorsAndIndependentCopy() {
        val fullInputId = "opaque-input-id-0123456789-abcdefghijklmnopqrstuvwxyz"
        val fullResultId = "opaque-result-id-0123456789-abcdefghijklmnopqrstuvwxyz"
        val rows = listOf(
            invocation(
                id = "newest-failure",
                function = "changeTodoDueDate",
                status = "FAILURE",
                capturedAtMillis = NOW_MILLIS - 30_000,
                inputs = listOf("todoId" to fullInputId, "dueDate" to "not-a-date"),
                errorCategory = "INVALID_ARGUMENT",
                errorMessage = "Due date must be a valid ISO YYYY-MM-DD calendar date",
            ),
            invocation(
                id = "older-success",
                function = "listTodosBefore",
                status = "SUCCESS",
                capturedAtMillis = NOW_MILLIS - 120_000,
                inputs = listOf("date" to "2026-08-10"),
                resultCount = 1,
                resultTodos = listOf(
                    ResultTodoFixture(
                        todoId = fullResultId,
                        description = "Buy milk",
                        dueDate = "2026-08-04",
                        completed = false,
                    ),
                ),
            ),
        )
        setDiagnosticsContent(rows)

        assertVerticalOrder("changeTodoDueDate", "listTodosBefore")
        composeRule.onNodeWithText("Failed").assertIsDisplayed()
        composeRule.onNodeWithText("Success").assertIsDisplayed()
        composeRule.onNodeWithText("todoId: $fullInputId · dueDate: not-a-date")
            .assertIsDisplayed()

        composeRule.onAllNodes(hasTestTag("invocation_row")).get(1).performClick()
        composeRule.onNodeWithTag("invocation_detail_sheet").assertIsDisplayed()
        composeRule.onNodeWithText("Count").assertIsDisplayed()
        composeRule.onNodeWithText("1").assertIsDisplayed()
        composeRule.onNodeWithText("Buy milk").assertExists()
        composeRule.onNodeWithTag("full_todo_id_result_0").assertExists()
        copyAndAssert(fullResultId, "copy_todo_id_result_0")
        pressBack()

        composeRule.onAllNodes(hasTestTag("invocation_row")).get(0).performClick()
        composeRule.onNodeWithTag("invocation_detail_sheet").assertIsDisplayed()
        composeRule.onNodeWithText("Category").assertExists()
        composeRule.onNodeWithText("INVALID_ARGUMENT").assertExists()
        composeRule.onNodeWithText("Message").assertExists()
        composeRule.onNodeWithText("Due date must be a valid ISO YYYY-MM-DD calendar date")
            .assertExists()
        composeRule.onNodeWithTag("full_todo_id_input_0").assertExists()
        copyAndAssert(fullInputId, "copy_todo_id_input_0")
        composeRule.onNodeWithTag("full_todo_id_result_0").assertDoesNotExist()
    }

    @Test
    fun contractRendersExactlySixCollapsedSharedDescriptorsAndCompleteExpansions() {
        setDiagnosticsContent(emptyList())
        composeRule.onNodeWithTag("contract_tab").performClick()

        composeRule.onAllNodes(hasTestTag(CONTRACT_CARD_TAG), useUnmergedTree = true)
            .assertCountEquals(TodoFunctionContract.functions.size)
        TodoFunctionContract.functions.forEach { function ->
            composeRule.onNodeWithTag("contract_card_${function.name}")
                .performScrollTo()
                .assertIsDisplayed()
            composeRule.onNodeWithTag(
                "contract_signature_${function.name}",
                useUnmergedTree = true,
            ).assertDoesNotExist()
            composeRule.onNodeWithTag("contract_card_${function.name}").performClick()

            composeRule.onNodeWithTag(
                "contract_signature_${function.name}",
                useUnmergedTree = true,
            )
                .performScrollTo()
                .assertIsDisplayed()
            assertUnmergedTextExists(function.signature)
            function.parameters.forEachIndexed { index, parameter ->
                composeRule.onNodeWithTag(
                    "contract_parameter_${function.name}_$index",
                    useUnmergedTree = true,
                )
                    .performScrollTo()
                    .assertIsDisplayed()
                assertUnmergedTextExists("${parameter.name}: ${parameter.type}")
                assertUnmergedTextExists(parameter.description)
            }
            assertUnmergedTextExists(function.resultDescription)
            function.resultFields.forEachIndexed { index, field ->
                composeRule.onNodeWithTag(
                    "contract_result_${function.name}_$index",
                    useUnmergedTree = true,
                )
                    .performScrollTo()
                    .assertIsDisplayed()
                assertUnmergedTextExists("${field.name}: ${field.type}")
                assertUnmergedTextExists(field.description)
            }
            function.errors.forEachIndexed { index, error ->
                composeRule.onNodeWithTag(
                    "contract_error_${function.name}_$index",
                    useUnmergedTree = true,
                )
                    .performScrollTo()
                    .assertIsDisplayed()
                assertUnmergedTextExists(error.category)
                assertUnmergedTextExists(error.description)
            }
            function.rules.forEach { rule ->
                assertUnmergedTextExists(rule)
            }
            function.example.input.forEach { value ->
                assertUnmergedTextExists("${value.name}: ${value.value}")
            }
            function.example.abbreviatedResult.forEach { value ->
                assertUnmergedTextExists("${value.name}: ${value.value}")
            }

            composeRule.onNodeWithTag("contract_card_${function.name}").performClick()
        }
    }

    @Test
    fun contractExpansionIndicatorHasStableGeometryAndDelegatesTouchAndSemanticsToCard() {
        val function = TodoFunctionContract.functions.first()
        val card = composeRule.onNodeWithTag("contract_card_${function.name}")
        val indicator = composeRule.onNodeWithTag(
            "contract_expand_indicator_${function.name}",
            useUnmergedTree = true,
        )
        val icon = composeRule.onNodeWithTag(
            "contract_expand_icon_${function.name}",
            useUnmergedTree = true,
        )

        setDiagnosticsContent(emptyList())
        composeRule.onNodeWithTag("contract_tab").performClick()
        card.performScrollTo().assertIsDisplayed()
            .assertHasClickAction()
            .assert(hasStateDescription("Collapsed"))
        indicator.assertIsDisplayed()
            .assertWidthIsEqualTo(32.dp)
            .assertHeightIsEqualTo(24.dp)
            .assertHasNoClickAction()
            .assert(SemanticsMatcher.keyNotDefined(SemanticsProperties.ContentDescription))
            .assert(SemanticsMatcher.keyNotDefined(SemanticsProperties.StateDescription))
        icon.assertIsDisplayed()
            .assertWidthIsEqualTo(24.dp)
            .assertHeightIsEqualTo(24.dp)
            .assertHasNoClickAction()
            .assert(SemanticsMatcher.keyNotDefined(SemanticsProperties.ContentDescription))
            .assert(SemanticsMatcher.keyNotDefined(SemanticsProperties.StateDescription))

        indicator.performTouchInput { click(center) }

        card.assertHasClickAction()
            .assert(hasStateDescription("Expanded"))
        composeRule.onNodeWithTag(
            "contract_signature_${function.name}",
            useUnmergedTree = true,
        ).assertExists()
        indicator.assertWidthIsEqualTo(32.dp)
            .assertHeightIsEqualTo(24.dp)
            .assertHasNoClickAction()
            .assert(SemanticsMatcher.keyNotDefined(SemanticsProperties.ContentDescription))
            .assert(SemanticsMatcher.keyNotDefined(SemanticsProperties.StateDescription))
        icon.assertIsDisplayed()
            .assertWidthIsEqualTo(24.dp)
            .assertHeightIsEqualTo(24.dp)
            .assertHasNoClickAction()
            .assert(SemanticsMatcher.keyNotDefined(SemanticsProperties.ContentDescription))
            .assert(SemanticsMatcher.keyNotDefined(SemanticsProperties.StateDescription))
    }

    @Test
    fun historyDetailAndContractControlsRenderInLightAndDarkThemes() {
        val rows = listOf(
            invocation(
                id = "theme-invocation",
                function = "createTodo",
                status = "SUCCESS",
                capturedAtMillis = NOW_MILLIS,
                inputs = listOf("description" to "Theme Todo", "dueDate" to "2026-08-04"),
                resultCount = 1,
            ),
        )
        val viewModel = diagnosticsViewModel(rows)

        withLightAndDarkContent(
            content = { darkTheme ->
                TodoTheme(darkTheme = darkTheme, dynamicColor = false) {
                    DiagnosticsScreen(viewModel = viewModel, onBack = {})
                }
            },
        ) {
            composeRule.onAllNodes(hasTestTag("invocation_row")).assertCountEquals(1)
            composeRule.onAllNodes(hasTestTag("invocation_row")).get(0).performClick()
            composeRule.onNodeWithTag("invocation_detail_sheet").assertIsDisplayed()
            pressBack()
            composeRule.onNodeWithTag("contract_tab").performClick()
            composeRule.onAllNodes(hasTestTag(CONTRACT_CARD_TAG), useUnmergedTree = true)
                .assertCountEquals(TodoFunctionContract.functions.size)
            composeRule.onNodeWithTag("history_tab").performClick()
        }
    }

    private fun assertEmptyHistoryIsSelected() {
        composeRule.onNodeWithTag("history_tab").assertIsSelected()
        composeRule.onNodeWithTag("empty_history").assertIsDisplayed()
        composeRule.onNodeWithTag("contract_tab_content").assertDoesNotExist()
    }

    private fun assertUnmergedTextExists(text: String) {
        composeRule.onAllNodes(hasText(text), useUnmergedTree = true).onFirst().assertExists()
    }

    private fun setDiagnosticsContent(invocations: List<InvocationWithDetails>) {
        val viewModel = diagnosticsViewModel(invocations)
        composeRule.setContent {
            TodoTheme(dynamicColor = false) {
                DiagnosticsScreen(viewModel = viewModel, onBack = {})
            }
        }
    }

    private fun setTodoAppContent(invocations: List<InvocationWithDetails>) {
        composeRule.setContent {
            TodoTheme(dynamicColor = false) {
                TodoApp(
                    todoViewModel = TodoViewModel(TodoRepository(FakeTodoDao())),
                    diagnosticsViewModel = diagnosticsViewModel(invocations),
                )
            }
        }
    }

    private fun withLightAndDarkContent(
        content: @Composable (Boolean) -> Unit,
        assertions: (Boolean) -> Unit,
    ) {
        val darkTheme = mutableStateOf(false)
        composeRule.setContent { content(darkTheme.value) }
        listOf(false, true).forEach { theme ->
            composeRule.runOnIdle { darkTheme.value = theme }
            composeRule.waitForIdle()
            assertions(theme)
        }
    }

    private fun diagnosticsViewModel(invocations: List<InvocationWithDetails>) =
        DiagnosticsViewModel(
            repository = InvocationHistoryRepository(FakeInvocationDao(invocations)),
            clockMillis = { NOW_MILLIS },
        )

    private fun copyAndAssert(expected: String, buttonTag: String) {
        val clipboard = ApplicationProvider.getApplicationContext<Context>()
            .getSystemService(ClipboardManager::class.java)
        clipboard.clearPrimaryClip()
        composeRule.onNodeWithTag(buttonTag).performClick()
        composeRule.waitUntil(timeoutMillis = 10_000) {
            clipboard.primaryClip?.getItemAt(0)?.text?.toString() == expected
        }
        assertEquals(expected, clipboard.primaryClip?.getItemAt(0)?.text?.toString())
        composeRule.onNodeWithTag("invocation_detail_sheet").assertIsDisplayed()
        composeRule.onNodeWithText("Todo ID copied").assertIsDisplayed()
    }

    private fun assertVerticalOrder(first: String, second: String) {
        val bounds: List<Rect> = listOf(first, second).map { label ->
            composeRule.onNodeWithText(label).fetchSemanticsNode().boundsInRoot
        }
        assertTrue("$first must appear before $second", bounds[0].top < bounds[1].top)
    }

    private class FakeInvocationDao(initial: List<InvocationWithDetails>) : InvocationDao {
        private val rows = MutableStateFlow(initial)

        override suspend fun insertInvocation(invocation: InvocationEntity) = Unit
        override suspend fun insertInputs(inputs: List<InvocationInputEntity>) = Unit
        override suspend fun insertResultTodos(todos: List<InvocationResultTodoEntity>) = Unit
        override suspend fun record(aggregate: InvocationAggregateEntity) = Unit
        override fun observeNewestFirst(): Flow<List<InvocationWithDetails>> = rows
    }

    private class FakeTodoDao : TodoDao {
        private val rows = MutableStateFlow<List<TodoEntity>>(emptyList())

        override fun observeAll(): Flow<List<TodoEntity>> = rows
        override suspend fun count(): Int = 0
        override suspend fun insert(todo: TodoEntity) = Unit
        override suspend fun findById(todoId: String): TodoEntity? = null
        override suspend fun listPendingBefore(exclusiveDate: String): List<TodoEntity> = emptyList()
        override suspend fun listAllOrdered(): List<TodoEntity> = emptyList()
        override suspend fun update(todo: TodoEntity): Int = 0
        override suspend fun deleteRowById(todoId: String): Int = 0
    }

    private data class ResultTodoFixture(
        val todoId: String,
        val description: String,
        val dueDate: String,
        val completed: Boolean,
    )

    companion object {
        private const val NOW_MILLIS = 1_783_000_000_000L
        private const val CONTRACT_CARD_TAG = "contract_card"

        private fun invocation(
            id: String,
            function: String,
            status: String,
            capturedAtMillis: Long,
            inputs: List<Pair<String, String>>,
            resultTodos: List<ResultTodoFixture> = emptyList(),
            resultCount: Int? = null,
            errorCategory: String? = null,
            errorMessage: String? = null,
        ) = InvocationWithDetails(
            invocation = InvocationEntity(
                invocationId = id,
                functionName = function,
                status = status,
                capturedAtMillis = capturedAtMillis,
                errorCategory = errorCategory,
                errorMessage = errorMessage,
                resultCount = resultCount,
            ),
            inputs = inputs.mapIndexed { index, (name, value) ->
                InvocationInputEntity(id, index, name, value)
            },
            resultTodos = resultTodos.mapIndexed { index, todo ->
                InvocationResultTodoEntity(
                    invocationId = id,
                    ordinal = index,
                    todoId = todo.todoId,
                    description = todo.description,
                    dueDate = todo.dueDate,
                    completed = todo.completed,
                )
            },
        )
    }
}
