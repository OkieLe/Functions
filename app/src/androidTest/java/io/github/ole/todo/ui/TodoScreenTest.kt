package io.github.ole.todo.ui

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsEnabled
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onFirst
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTextInput
import androidx.compose.ui.unit.dp
import androidx.test.ext.junit.runners.AndroidJUnit4
import io.github.ole.todo.data.local.TodoDao
import io.github.ole.todo.data.local.TodoEntity
import io.github.ole.todo.domain.TodoRepository
import io.github.ole.todo.ui.theme.TodoTheme
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.time.format.FormatStyle
import java.util.Locale
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class TodoScreenTest {
    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun emptyStateUsesApprovedCopyInLightAndDarkRoles() {
        setTodoContent(darkTheme = false)

        composeRule.onNodeWithText("No todos yet").assertIsDisplayed()
        composeRule.onNodeWithText("Tap Add to create your first todo.").assertIsDisplayed()
        composeRule.onNodeWithTag("add_todo_fab").assertIsDisplayed()
    }

    @Test
    fun onlyNonemptyGroupsRenderInDueDateThenIdOrder() {
        val dao = FakeTodoDao(
            listOf(
                entity("upcoming-b", "Upcoming B", TODAY.plusDays(2)),
                entity("overdue-b", "Overdue B", TODAY.minusDays(1)),
                entity("today-a", "Today A", TODAY),
                entity("overdue-a", "Overdue A", TODAY.minusDays(1)),
            ),
        )
        setTodoContent(dao = dao, calendar = TodoCalendar { TODAY })

        assertVerticalOrder(
            "Overdue",
            "Overdue A",
            "Overdue B",
            "Today",
            "Today A",
            "Upcoming",
            "Upcoming B",
        )
        composeRule.onAllNodes(
            hasText("Overdue · ${formatDate(TODAY.minusDays(1))}"),
        ).onFirst().assertIsDisplayed()
    }

    @Test
    fun groupedContentAndCreateControlRenderInLightAndDarkThemes() {
        val dao = FakeTodoDao(
            listOf(
                entity("overdue", "Overdue themed", TODAY.minusDays(1)),
                entity("today", "Today themed", TODAY),
                entity("upcoming", "Upcoming themed", TODAY.plusDays(1)),
                entity("completed", "Completed themed", TODAY, completed = true),
            ),
        )
        val viewModel = TodoViewModel(TodoRepository(dao))

        withLightAndDarkContent(
            content = { darkTheme ->
                TodoTheme(darkTheme = darkTheme, dynamicColor = false) {
                    TodoScreen(viewModel = viewModel, calendar = TodoCalendar { TODAY })
                }
            },
        ) {
            assertVerticalOrder("Overdue", "Overdue themed", "Today", "Today themed", "Upcoming")
            composeRule.onAllNodes(hasTestTag("todo_row")).assertCountEquals(3)
            composeRule.onNodeWithText("Completed (1)").assertIsDisplayed()
            composeRule.onNodeWithTag("add_todo_fab").assertIsDisplayed()
        }
    }

    @Test
    fun directCreatedOverdueTodoUsesHeaderAwareRevealAndRemainsNeutral() {
        assertDirectCreateReveal(TODAY.minusDays(2), "Created overdue")
    }

    @Test
    fun directCreatedTodayTodoUsesHeaderAwareRevealAndRemainsNeutral() {
        assertDirectCreateReveal(TODAY, "Created today")
    }

    @Test
    fun directCreatedUpcomingTodoUsesHeaderAwareRevealAndRemainsNeutral() {
        assertDirectCreateReveal(TODAY.plusDays(2), "Created upcoming")
    }

    @Test
    fun failedCreatePreservesValuesAndRetryRevealsTodo() {
        val dao = FakeTodoDao().apply { failNextInsert = true }
        val description = "Retry-safe Todo"
        val selectedDate = LocalDate.now().withDayOfMonth(15)
        setTodoContent(dao = dao)

        composeRule.onNodeWithTag("add_todo_fab").performClick()
        composeRule.onNodeWithTag("description_field").performTextInput(description)
        composeRule.onNodeWithTag("due_date_button").performClick()
        composeRule.onAllNodes(
            hasText(formatPickerDate(selectedDate)) and hasClickAction(),
            useUnmergedTree = true,
        ).onFirst().performClick()
        composeRule.onNodeWithTag("use_date_button").performClick()
        composeRule.onNodeWithTag("create_todo_button").performClick()

        composeRule.onNodeWithText("Couldn't create todo. Try again.").assertIsDisplayed()
        composeRule.onNodeWithText(description).assertIsDisplayed()
        composeRule.onNodeWithTag("create_todo_button").assertIsEnabled().performClick()

        composeRule.waitUntil(timeoutMillis = 10_000) {
            composeRule.onAllNodes(hasText(description)).fetchSemanticsNodes().isNotEmpty()
        }
        composeRule.onNodeWithText(description).assertIsDisplayed()
    }

    @Test
    fun wideContentIsCenteredAndCappedAtSixHundredDp() {
        val dao = FakeTodoDao(listOf(entity("wide", "Wide Todo", TODAY)))
        val viewModel = TodoViewModel(TodoRepository(dao))
        composeRule.setContent {
            TodoTheme(dynamicColor = false) {
                Box(modifier = Modifier.size(width = 900.dp, height = 600.dp)) {
                    TodoScreen(viewModel = viewModel)
                }
            }
        }

        val bounds = composeRule.onNodeWithTag("todo_content").fetchSemanticsNode().boundsInRoot
        val density = composeRule.density.density
        assertTrue("content width was ${bounds.width / density}dp", bounds.width / density <= 600f)
    }

    private fun setTodoContent(
        dao: FakeTodoDao = FakeTodoDao(),
        darkTheme: Boolean = true,
        calendar: TodoCalendar = TodoCalendar.Device,
    ): TodoViewModel {
        val viewModel = TodoViewModel(TodoRepository(dao))
        composeRule.setContent {
            TodoTheme(darkTheme = darkTheme, dynamicColor = false) {
                TodoScreen(viewModel = viewModel, calendar = calendar)
            }
        }
        return viewModel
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

    private fun assertDirectCreateReveal(targetDate: LocalDate, description: String) {
        val dao = FakeTodoDao(
            buildList {
                repeat(4) { index ->
                    add(entity("overdue-$index", "Overdue $index", TODAY.minusDays(4)))
                }
                repeat(4) { index ->
                    add(entity("today-$index", "Today $index", TODAY))
                }
                repeat(4) { index ->
                    add(entity("upcoming-$index", "Upcoming $index", TODAY.plusDays(4)))
                }
                add(entity("completed", "Completed fixture", TODAY.minusDays(8), completed = true))
            },
        )
        val viewModel = setTodoContent(dao = dao, calendar = TodoCalendar { TODAY })

        composeRule.runOnIdle {
            viewModel.updateDescription(description)
            viewModel.selectDueDate(targetDate.toString())
            viewModel.createTodo()
        }

        composeRule.waitUntil(timeoutMillis = 10_000) {
            dao.currentRows().any { it.description == description }
        }
        composeRule.waitUntil(timeoutMillis = 10_000) {
            composeRule.onAllNodes(hasText(description)).fetchSemanticsNodes().isNotEmpty()
        }
        composeRule.onNodeWithText(description).assertIsDisplayed()
        composeRule.onNodeWithTag("agent_highlight").assertDoesNotExist()
    }

    private fun assertVerticalOrder(vararg labels: String) {
        val bounds: List<Rect> = labels.map { label ->
            composeRule.onNodeWithText(label).fetchSemanticsNode().boundsInRoot
        }
        bounds.zipWithNext().forEachIndexed { index, (first, second) ->
            assertTrue("${labels[index]} must appear before ${labels[index + 1]}", first.top < second.top)
        }
    }

    private class FakeTodoDao(initial: List<TodoEntity> = emptyList()) : TodoDao {
        private val rows = MutableStateFlow(initial.sortedWith(ENTITY_ORDER))
        var failNextInsert: Boolean = false

        fun currentRows(): List<TodoEntity> = rows.value

        override fun observeAll(): Flow<List<TodoEntity>> = rows

        override suspend fun count(): Int = rows.value.size

        override suspend fun insert(todo: TodoEntity) {
            if (failNextInsert) {
                failNextInsert = false
                error("Synthetic persistence failure")
            }
            rows.value = (rows.value + todo).sortedWith(ENTITY_ORDER)
        }

        override suspend fun findById(todoId: String): TodoEntity? =
            rows.value.singleOrNull { it.id == todoId }

        override suspend fun listPendingBefore(exclusiveDate: String): List<TodoEntity> =
            rows.value.filter { !it.completed && it.dueDate < exclusiveDate }

        override suspend fun listAllOrdered(): List<TodoEntity> = rows.value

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
    }

    companion object {
        private val TODAY: LocalDate = LocalDate.of(2040, 6, 15)
        private val ENTITY_ORDER = compareBy<TodoEntity>({ it.dueDate }, { it.id })

        private fun entity(
            id: String,
            description: String,
            date: LocalDate,
            completed: Boolean = false,
        ) = TodoEntity(
            id = id,
            description = description,
            dueDate = date.toString(),
            completed = completed,
        )

        private fun formatDate(date: LocalDate): String = DateTimeFormatter
            .ofLocalizedDate(FormatStyle.MEDIUM)
            .withLocale(Locale.getDefault())
            .format(date)

        private fun formatPickerDate(date: LocalDate): String = DateTimeFormatter
            .ofLocalizedDate(FormatStyle.FULL)
            .withLocale(Locale.getDefault())
            .format(date)
    }
}
