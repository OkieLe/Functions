package io.github.ole.todo.ui

import android.content.ClipboardManager
import android.content.Context
import androidx.compose.runtime.Composable
import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.assert
import androidx.compose.ui.test.assertHasNoClickAction
import androidx.compose.ui.test.assertIsOff
import androidx.compose.ui.test.assertIsOn
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.isToggleable
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onFirst
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.unit.dp
import androidx.test.core.app.ApplicationProvider
import androidx.test.espresso.Espresso.pressBack
import androidx.test.ext.junit.runners.AndroidJUnit4
import io.github.ole.todo.data.local.TodoDao
import io.github.ole.todo.data.local.TodoEntity
import io.github.ole.todo.domain.TodoAppFunctionFailureEvent
import io.github.ole.todo.domain.TodoAppFunctionFailureOperation
import io.github.ole.todo.domain.TodoAppFunctionFailureReason
import io.github.ole.todo.domain.TodoRepository
import io.github.ole.todo.domain.TodoMutationOrigin
import io.github.ole.todo.ui.theme.TodoTheme
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.time.format.FormatStyle
import java.util.Locale
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.runBlocking
import org.junit.Rule
import org.junit.Test
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class TodoManagementScreenTest {
    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun pendingCheckboxCompletesExactCardAndCompletedGroupExpandsOnDemand() {
        val dao = FakeTodoDao(
            listOf(
                entity("target-id", "Duplicate"),
                entity("untouched-id", "Duplicate"),
            ),
        )
        setTodoContent(dao)

        val targetOrdinal = pendingOrdinal(dao, "target-id")
        composeRule.onAllNodes(isToggleable())
            .get(targetOrdinal)
            .assertIsOff()
            .performClick()

        composeRule.waitUntil(timeoutMillis = 10_000) {
            composeRule.onAllNodes(hasText("Completed (1)"))
                .fetchSemanticsNodes().isNotEmpty()
        }
        composeRule.onNodeWithText("Completed (1)").assertIsDisplayed()
        composeRule.onNode(hasContentDescription("Expand completed todos, 1 item"))
            .assertIsDisplayed()
        composeRule.onNodeWithText("Completed (1)").performClick()

        composeRule.onNode(hasContentDescription("Duplicate is completed"))
            .assertIsOn()
            .assertHasNoClickAction()
        composeRule.onNodeWithText("Due date", substring = true).assertIsDisplayed()
        composeRule.onAllNodes(hasTestTag(TODO_ROW_TAG)).assertCountEquals(2)
        assertEquals(true, dao.currentRows().single { it.id == "target-id" }.completed)
        assertEquals(false, dao.currentRows().single { it.id == "untouched-id" }.completed)
    }

    @Test
    fun completedGroupStartsCollapsedAndReportsAccurateCount() {
        val dao = FakeTodoDao(
            listOf(
                entity("pending-id", "Pending"),
                entity("completed-a", "Completed A", completed = true),
                entity("completed-b", "Completed B", completed = true),
            ),
        )
        setTodoContent(dao)

        composeRule.onNodeWithText("Completed (2)").assertIsDisplayed()
        composeRule.onNode(hasContentDescription("Expand completed todos, 2 items"))
            .assertIsDisplayed()
        composeRule.onNodeWithText("Completed A").assertDoesNotExist()
        composeRule.onNodeWithText("Completed B").assertDoesNotExist()

        composeRule.onNodeWithText("Completed (2)").performClick()
        composeRule.onNodeWithText("Completed A").assertIsDisplayed()
        composeRule.onNodeWithText("Completed B").assertIsDisplayed()
        composeRule.onNode(hasContentDescription("Completed A is completed")).assertIsOn()
        composeRule.onNode(hasContentDescription("Completed B is completed")).assertIsOn()

        composeRule.onNode(hasContentDescription("Mark Pending complete")).performClick()
        composeRule.waitUntil(timeoutMillis = 10_000) {
            composeRule.onAllNodes(hasText("Completed (3)"))
                .fetchSemanticsNodes().isNotEmpty()
        }
        composeRule.onNodeWithText("Completed A").assertIsDisplayed()
        composeRule.onNodeWithText("Completed B").assertIsDisplayed()
        composeRule.onNodeWithText("Pending").assertIsDisplayed()
        composeRule.onNode(hasContentDescription("Collapse completed todos, 3 items"))
            .assertIsDisplayed()
    }

    @Test
    fun completedHeaderAlignsWithPendingHeaderAndKeepsFullRowTarget() {
        val today = LocalDate.now()
        val dao = FakeTodoDao(
            listOf(
                entity("pending-alignment-id", "Pending alignment", dueDate = today),
                entity(
                    "completed-alignment-id",
                    "Completed alignment",
                    completed = true,
                    dueDate = today,
                ),
            ),
        )
        setTodoContent(dao)

        val ordinaryLabelBounds = composeRule
            .onNodeWithText("Today", useUnmergedTree = true)
            .fetchSemanticsNode()
            .boundsInRoot
        val completedLabelBounds = composeRule
            .onNodeWithText("Completed (1)", useUnmergedTree = true)
            .fetchSemanticsNode()
            .boundsInRoot
        val completedInset = completedLabelBounds.left - ordinaryLabelBounds.left
        val expectedMaterialInset = with(composeRule.density) { 12.dp.toPx() }
        val halfDp = with(composeRule.density) { 0.5.dp.toPx() }
        if (kotlin.math.abs(completedInset) > 0.5f) {
            assertEquals(
                "Pre-fix Completed inset must match Material TextButton padding",
                expectedMaterialInset,
                completedInset,
                halfDp,
            )
        }

        val completedAction = composeRule.onNode(
            hasContentDescription("Expand completed todos, 1 item"),
        )
        completedAction.assert(hasClickAction())
        val completedActionBounds = completedAction.fetchSemanticsNode().boundsInRoot
        val pendingCardBounds = composeRule
            .onAllNodes(hasTestTag(TODO_ROW_TAG))
            .get(pendingOrdinal(dao, "pending-alignment-id"))
            .fetchSemanticsNode()
            .boundsInRoot
        assertEquals(pendingCardBounds.left, completedActionBounds.left, 0.5f)
        assertEquals(pendingCardBounds.right, completedActionBounds.right, 0.5f)
        val minimumTargetHeight = with(composeRule.density) { 48.dp.toPx() }
        assertTrue(
            "Completed action must retain a minimum 48dp target",
            completedActionBounds.height >= minimumTargetHeight - 0.5f,
        )

        assertEquals(
            "Completed label horizontal inset",
            ordinaryLabelBounds.left,
            completedLabelBounds.left,
            0.5f,
        )
    }

    @Test
    fun rescheduleMenuRetainsTheSelectedStableId() {
        val dao = FakeTodoDao(
            listOf(
                entity("target-id", "Duplicate"),
                entity("untouched-id", "Duplicate"),
            ),
        )
        setTodoContent(dao)

        performRowAction(dao, "target-id", RESCHEDULE_TAG)
        composeRule.onNodeWithTag("date_picker").assertIsDisplayed()
        val selectedDate = LocalDate.of(2026, 7, 25)
        val pickerLabel = DateTimeFormatter.ofLocalizedDate(FormatStyle.FULL)
            .withLocale(Locale.getDefault())
            .format(selectedDate)
        composeRule.onAllNodes(hasText(pickerLabel) and hasClickAction(), useUnmergedTree = true)
            .onFirst()
            .performClick()
        composeRule.onNodeWithTag("use_date_button").performClick()

        composeRule.waitUntil(timeoutMillis = 10_000) {
            dao.currentRows().single { it.id == "target-id" }.dueDate == selectedDate.toString()
        }

        composeRule.onAllNodes(hasTestTag(TODO_ROW_TAG)).assertCountEquals(2)
        assertEquals(selectedDate.toString(), dao.currentRows().single { it.id == "target-id" }.dueDate)
        assertEquals("2026-07-21", dao.currentRows().single { it.id == "untouched-id" }.dueDate)
    }

    @Test
    fun deleteCancelIsInertAndConfirmDeletesOnlyTheNamedStableId() {
        val dao = FakeTodoDao(
            listOf(
                entity("target-id", "Duplicate"),
                entity("untouched-id", "Duplicate"),
            ),
        )
        setTodoContent(dao)

        performRowAction(dao, "target-id", DELETE_TAG)
        composeRule.onNodeWithText("Delete Duplicate?").assertIsDisplayed()
        composeRule.onNodeWithTag("cancel_delete_button").performClick()
        assertEquals(listOf("target-id", "untouched-id"), dao.currentRows().map(TodoEntity::id))

        performRowAction(dao, "target-id", DELETE_TAG)
        composeRule.onNodeWithTag("confirm_delete_button").performClick()
        composeRule.waitUntil(timeoutMillis = 10_000) {
            composeRule.onAllNodes(hasText("Completed (0)"))
                .fetchSemanticsNodes().isEmpty()
        }
        composeRule.onAllNodes(hasTestTag(TODO_ROW_TAG)).assertCountEquals(1)
        assertEquals(listOf("untouched-id"), dao.currentRows().map(TodoEntity::id))
    }

    @Test
    fun viewIdCopiesOnlyTheFullIdAndKeepsTheSheetOpen() {
        val todoId = "opaque-target-id-0123456789-abcdefghijklmnopqrstuvwxyz"
        val siblingId = "opaque-untouched-id-0123456789-abcdefghijklmnopqrstuvwxyz"
        val dao = FakeTodoDao(
            listOf(
                entity(todoId, "Duplicate"),
                entity(siblingId, "Duplicate"),
            ),
        )
        val clipboard = ApplicationProvider.getApplicationContext<Context>()
            .getSystemService(ClipboardManager::class.java)
        clipboard.clearPrimaryClip()
        setTodoContent(dao)

        performRowAction(dao, todoId, VIEW_ID_TAG)
        composeRule.onNodeWithTag("todo_id_sheet").assertIsDisplayed()
        composeRule.onNodeWithTag("todo_id_description").assertIsDisplayed()
        composeRule.onNodeWithText(todoId).assertIsDisplayed()
        composeRule.onNodeWithText(siblingId).assertDoesNotExist()

        composeRule.onNodeWithTag("copy_todo_id").performClick()
        composeRule.waitUntil(timeoutMillis = 10_000) {
            clipboard.primaryClip?.getItemAt(0)?.text?.toString() == todoId
        }
        composeRule.onNodeWithTag("todo_id_sheet").assertIsDisplayed()
        composeRule.onNodeWithText(todoId).assertIsDisplayed()
        composeRule.onNodeWithText("Todo ID copied").assertIsDisplayed()
    }

    @Test
    fun duplicateCompletionAndViewIdRemainExactInLightAndDarkThemes() {
        val dao = FakeTodoDao(
            listOf(
                entity("light-target-id", "Theme duplicate"),
                entity("light-sibling-id", "Theme duplicate"),
                entity("dark-target-id", "Theme duplicate"),
                entity("dark-sibling-id", "Theme duplicate"),
            ),
        )
        val viewModel = TodoViewModel(TodoRepository(dao))

        withLightAndDarkContent(
            content = { darkTheme ->
                TodoTheme(darkTheme = darkTheme, dynamicColor = false) {
                    TodoScreen(viewModel = viewModel)
                }
            },
        ) { darkTheme ->
            val prefix = if (darkTheme) "dark" else "light"
            val targetId = "$prefix-target-id"
            val siblingId = "$prefix-sibling-id"
            composeRule.onAllNodes(isToggleable())
                .get(pendingOrdinal(dao, targetId))
                .performClick()
            composeRule.waitUntil(timeoutMillis = 10_000) {
                dao.currentRows().single { it.id == targetId }.completed
            }
            assertEquals(false, dao.currentRows().single { it.id == siblingId }.completed)

            performRowAction(dao, siblingId, VIEW_ID_TAG)
            composeRule.onNodeWithText(siblingId).assertIsDisplayed()
            composeRule.onNodeWithText(targetId).assertDoesNotExist()
            pressBack()
        }
    }

    @Test
    fun agentRescheduleOfCompletedTodoExpandsRevealsHighlightsAndLeavesExpanded() {
        val dao = FakeTodoDao(
            listOf(entity("completed-agent-id", "Agent target", completed = true)),
        )
        val repository = TodoRepository(dao)
        setTodoContent(repository)

        composeRule.onNodeWithText("Completed (1)").assertIsDisplayed()
        composeRule.onNodeWithText("Agent target").assertDoesNotExist()

        runBlocking {
            repository.changeTodoDueDate(
                "completed-agent-id",
                "2026-07-25",
                TodoMutationOrigin.APP_FUNCTION,
            )
        }

        composeRule.waitUntil(timeoutMillis = 10_000) {
            composeRule.onAllNodes(hasText("Agent rescheduled Agent target"))
                .fetchSemanticsNodes().isNotEmpty()
        }
        composeRule.onNodeWithTag(AGENT_HIGHLIGHT_TAG).assertIsDisplayed()
        composeRule.onNode(hasContentDescription("Collapse completed todos, 1 item"))
            .assertIsDisplayed()
        composeRule.onNodeWithText("Agent rescheduled Agent target").assertIsDisplayed()
    }

    @Test
    fun agentDeadlineQueryShowsSanitizedCountWithoutChangingRows() {
        val rawDeadline = "2026-07-22"
        val dao = FakeTodoDao(
            listOf(
                entity(
                    id = "before-id",
                    description = "Before deadline",
                    dueDate = LocalDate.of(2026, 7, 20),
                ),
                entity(
                    id = "boundary-id",
                    description = "On boundary",
                    dueDate = LocalDate.of(2026, 7, 22),
                ),
            ),
        )
        val repository = TodoRepository(dao)
        setTodoContent(repository)

        runBlocking { repository.listTodosBefore(rawDeadline) }

        composeRule.onNodeWithText("Agent listTodosBefore found 1 Todo").assertIsDisplayed()
        composeRule.onNodeWithText(rawDeadline, substring = true).assertDoesNotExist()
        composeRule.onAllNodes(hasTestTag(TODO_ROW_TAG)).assertCountEquals(2)
        composeRule.onNodeWithTag(AGENT_HIGHLIGHT_TAG).assertDoesNotExist()
        assertEquals(listOf("before-id", "boundary-id"), dao.currentRows().map(TodoEntity::id))

    }

    @Test
    fun newScreenDoesNotReplayPriorDeadlineFeedback() {
        val dao = FakeTodoDao(listOf(entity("existing-id", "Existing")))
        val repository = TodoRepository(dao)
        runBlocking { repository.listTodosBefore("2026-07-22") }

        setTodoContent(repository)

        composeRule.onNodeWithText("Agent listTodosBefore found 1 Todo").assertDoesNotExist()
        composeRule.onAllNodes(hasTestTag(TODO_ROW_TAG)).assertCountEquals(1)
        composeRule.onNodeWithTag(AGENT_HIGHLIGHT_TAG).assertDoesNotExist()
    }

    @Test
    fun invalidAgentDeadlineShowsActionableInputFreeFeedbackWithoutRowEffects() {
        val invalidDeadline = "2026-02-30"
        val dao = FakeTodoDao(listOf(entity("existing-id", "Existing")))
        val repository = TodoRepository(dao)
        setTodoContent(repository)

        runBlocking {
            try {
                repository.listTodosBefore(invalidDeadline)
            } catch (_: IllegalArgumentException) {
                // The App Function boundary translates this domain failure for the caller.
            }
        }

        composeRule.onNodeWithText(
            "Agent listTodosBefore requires a valid ISO YYYY-MM-DD date",
        ).assertIsDisplayed()
        composeRule.onNodeWithText(invalidDeadline, substring = true).assertDoesNotExist()
        composeRule.onAllNodes(hasTestTag(TODO_ROW_TAG)).assertCountEquals(1)
        composeRule.onNodeWithTag(AGENT_HIGHLIGHT_TAG).assertDoesNotExist()
        assertEquals(listOf("existing-id"), dao.currentRows().map(TodoEntity::id))
    }

    @Test
    fun backToBackAgentDeadlineFeedbackRemainsSequential() {
        val repository = TodoRepository(
            FakeTodoDao(listOf(entity("existing-id", "Existing"))),
        )
        setTodoContent(repository)

        runBlocking {
            repository.listTodosBefore("2026-07-22")
            try {
                repository.listTodosBefore("2026-02-30")
            } catch (_: IllegalArgumentException) {
                // The invalid outcome is still delivered to the active UI.
            }
        }

        composeRule.onNodeWithText("Agent listTodosBefore found 1 Todo").assertIsDisplayed()
        composeRule.waitUntil(timeoutMillis = 10_000) {
            composeRule.onAllNodes(
                hasText("Agent listTodosBefore requires a valid ISO YYYY-MM-DD date"),
            ).fetchSemanticsNodes().isNotEmpty()
        }
        composeRule.onNodeWithText(
            "Agent listTodosBefore requires a valid ISO YYYY-MM-DD date",
        ).assertIsDisplayed()
        composeRule.onAllNodes(hasTestTag(TODO_ROW_TAG)).assertCountEquals(1)
        composeRule.onNodeWithTag(AGENT_HIGHLIGHT_TAG).assertDoesNotExist()
    }

    @Test
    fun agentSearchShowsSanitizedCountWithoutChangingPendingOrCompletedRows() {
        val rawQuery = "private needle"
        val dao = FakeTodoDao(
            listOf(
                entity("pending-search-id", "private needle pending"),
                entity("completed-search-id", "PRIVATE NEEDLE completed", completed = true),
            ),
        )
        val repository = TodoRepository(dao)
        setTodoContent(repository)

        runBlocking { repository.searchTodos(rawQuery) }

        composeRule.onNodeWithText("Agent searchTodos found 2 Todos").assertIsDisplayed()
        composeRule.onNodeWithText(rawQuery).assertDoesNotExist()
        composeRule.onAllNodes(hasTestTag(TODO_ROW_TAG)).assertCountEquals(1)
        composeRule.onNodeWithText("Completed (1)").assertIsDisplayed()
        composeRule.onNodeWithText("PRIVATE NEEDLE completed").assertDoesNotExist()
        composeRule.onNodeWithTag(AGENT_HIGHLIGHT_TAG).assertDoesNotExist()
        assertEquals(listOf("completed-search-id", "pending-search-id").sorted(), dao.currentRows().map(TodoEntity::id).sorted())
    }

    @Test
    fun invalidAgentSearchShowsActionableInputFreeFeedbackWithoutRowEffects() {
        val rawQuery = " \t\n "
        val dao = FakeTodoDao(listOf(entity("existing-search-id", "Existing")))
        val repository = TodoRepository(dao)
        setTodoContent(repository)

        runBlocking {
            try {
                repository.searchTodos(rawQuery)
            } catch (_: IllegalArgumentException) {
                // The App Function boundary translates this domain failure for the caller.
            }
        }

        composeRule.onNodeWithText("Agent searchTodos requires a nonblank query").assertIsDisplayed()
        composeRule.onAllNodes(hasTestTag(TODO_ROW_TAG)).assertCountEquals(1)
        composeRule.onNodeWithTag(AGENT_HIGHLIGHT_TAG).assertDoesNotExist()
        assertEquals(0, dao.searchReads)
    }

    @Test
    fun backToBackAgentSearchFeedbackRemainsSequential() {
        val repository = TodoRepository(FakeTodoDao(listOf(entity("search-id", "Needle"))))
        setTodoContent(repository)

        runBlocking {
            repository.searchTodos("needle")
            try {
                repository.searchTodos("  ")
            } catch (_: IllegalArgumentException) {
                // The invalid outcome is still delivered to the active UI.
            }
        }

        composeRule.onNodeWithText("Agent searchTodos found 1 Todo").assertIsDisplayed()
        composeRule.waitUntil(timeoutMillis = 10_000) {
            composeRule.onAllNodes(hasText("Agent searchTodos requires a nonblank query"))
                .fetchSemanticsNodes().isNotEmpty()
        }
        composeRule.onNodeWithText("Agent searchTodos requires a nonblank query").assertIsDisplayed()
        composeRule.onNodeWithTag(AGENT_HIGHLIGHT_TAG).assertDoesNotExist()
    }

    @Test
    fun newScreenDoesNotReplayPriorSearchFeedback() {
        val repository = TodoRepository(FakeTodoDao(listOf(entity("search-id", "Needle"))))
        runBlocking { repository.searchTodos("needle") }

        setTodoContent(repository)

        composeRule.onNodeWithText("Agent searchTodos found 1 Todo").assertDoesNotExist()
        composeRule.onAllNodes(hasTestTag(TODO_ROW_TAG)).assertCountEquals(1)
        composeRule.onNodeWithTag(AGENT_HIGHLIGHT_TAG).assertDoesNotExist()
    }

    @Test
    fun invalidAgentCreateShowsActionableInputFreeFeedbackWithoutRowEffects() {
        val rawInput = "private invalid description"
        val stableId = "private-stable-id"
        val dao = FakeTodoDao(listOf(entity(stableId, "Existing")))
        val repository = TodoRepository(dao)
        setTodoContent(repository)
        composeRule.waitForIdle()

        runBlocking {
            repository.publishAppFunctionFailure(
                TodoAppFunctionFailureEvent(
                    operation = TodoAppFunctionFailureOperation.CREATE,
                    reason = TodoAppFunctionFailureReason.INVALID_ARGUMENT,
                ),
            )
        }

        composeRule.onNodeWithText(
            "Agent couldn't create the Todo. Correct the description or date and retry.",
        ).assertIsDisplayed()
        composeRule.onNodeWithText(rawInput, substring = true).assertDoesNotExist()
        composeRule.onNodeWithText(stableId, substring = true).assertDoesNotExist()
        composeRule.onAllNodes(hasTestTag(TODO_ROW_TAG)).assertCountEquals(1)
        composeRule.onNodeWithTag(AGENT_HIGHLIGHT_TAG).assertDoesNotExist()
        assertEquals(listOf(stableId), dao.currentRows().map(TodoEntity::id))
    }

    @Test
    fun newScreenDoesNotReplayPriorInvalidCreateFeedback() {
        val repository = TodoRepository(
            FakeTodoDao(listOf(entity("existing-id", "Existing"))),
        )
        runBlocking {
            repository.publishAppFunctionFailure(
                TodoAppFunctionFailureEvent(
                    operation = TodoAppFunctionFailureOperation.CREATE,
                    reason = TodoAppFunctionFailureReason.INVALID_ARGUMENT,
                ),
            )
        }

        setTodoContent(repository)

        composeRule.onNodeWithText(
            "Agent couldn't create the Todo. Correct the description or date and retry.",
        ).assertDoesNotExist()
        composeRule.onAllNodes(hasTestTag(TODO_ROW_TAG)).assertCountEquals(1)
        composeRule.onNodeWithTag(AGENT_HIGHLIGHT_TAG).assertDoesNotExist()
    }

    private fun setTodoContent(dao: FakeTodoDao) {
        setTodoContent(TodoRepository(dao))
    }

    private fun setTodoContent(repository: TodoRepository) {
        val viewModel = TodoViewModel(repository)
        composeRule.setContent {
            TodoTheme(dynamicColor = false) {
                TodoScreen(viewModel)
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

    private fun pendingOrdinal(dao: FakeTodoDao, todoId: String): Int = dao.currentRows()
        .filterNot(TodoEntity::completed)
        .indexOfFirst { it.id == todoId }
        .also { check(it >= 0) { "Todo $todoId is not a rendered pending row" } }

    private fun performRowAction(dao: FakeTodoDao, todoId: String, actionTag: String) {
        composeRule.onAllNodes(hasTestTag(TODO_ACTIONS_TAG))
            .get(pendingOrdinal(dao, todoId))
            .performClick()
        composeRule.onNodeWithTag(actionTag).performClick()
    }

    private class FakeTodoDao(initial: List<TodoEntity>) : TodoDao {
        private val rows = MutableStateFlow(initial.sortedWith(ENTITY_ORDER))
        var searchReads: Int = 0
            private set

        override fun observeAll(): Flow<List<TodoEntity>> = rows

        override suspend fun count(): Int = rows.value.size

        override suspend fun insert(todo: TodoEntity) {
            rows.value = (rows.value + todo).sortedWith(ENTITY_ORDER)
        }

        override suspend fun findById(todoId: String): TodoEntity? =
            rows.value.singleOrNull { it.id == todoId }

        override suspend fun listPendingBefore(exclusiveDate: String): List<TodoEntity> =
            rows.value.filter { !it.completed && it.dueDate < exclusiveDate }

        override suspend fun listAllOrdered(): List<TodoEntity> {
            searchReads += 1
            return rows.value
        }

        override suspend fun update(todo: TodoEntity): Int {
            if (rows.value.none { it.id == todo.id }) return 0
            rows.value = rows.value
                .map { current -> if (current.id == todo.id) todo else current }
                .sortedWith(ENTITY_ORDER)
            return 1
        }

        override suspend fun deleteRowById(todoId: String): Int {
            if (rows.value.none { it.id == todoId }) return 0
            rows.value = rows.value.filterNot { it.id == todoId }
            return 1
        }

        fun currentRows(): List<TodoEntity> = rows.value
    }

    companion object {
        private const val TODO_ROW_TAG = "todo_row"
        private const val TODO_ACTIONS_TAG = "todo_actions"
        private const val RESCHEDULE_TAG = "todo_reschedule"
        private const val DELETE_TAG = "todo_delete"
        private const val VIEW_ID_TAG = "todo_view_id"
        private const val AGENT_HIGHLIGHT_TAG = "agent_highlight"
        private val ENTITY_ORDER = compareBy<TodoEntity>({ it.dueDate }, { it.id })

        private fun entity(
            id: String,
            description: String,
            completed: Boolean = false,
            dueDate: LocalDate = LocalDate.of(2026, 7, 21),
        ) = TodoEntity(
            id = id,
            description = description,
            dueDate = dueDate.toString(),
            completed = completed,
        )
    }
}
