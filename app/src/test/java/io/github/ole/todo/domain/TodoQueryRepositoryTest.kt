package io.github.ole.todo.domain

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import io.github.ole.todo.data.local.TodoDao
import io.github.ole.todo.data.local.TodoDatabase
import io.github.ole.todo.data.local.TodoEntity
import java.util.UUID
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertThrows
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class TodoQueryRepositoryTest {
    private lateinit var context: Context
    private val databaseNames = mutableSetOf<String>()

    @Before
    fun setUp() {
        context = ApplicationProvider.getApplicationContext()
    }

    @After
    fun tearDown() {
        databaseNames.forEach(context::deleteDatabase)
    }

    @Test
    fun `deadline query is pending only exclusive and ordered by due date then id`() = withDatabase { database ->
        val dao = database.todoDao()
        listOf(
            entity("before-b", "Second tie", "2026-07-20"),
            entity("on-boundary", "Boundary", "2026-07-22"),
            entity("after", "After", "2026-07-23"),
            entity("completed-before", "Completed", "2026-07-19", completed = true),
            entity("before-a", "First tie", "2026-07-20"),
        ).forEach { dao.insert(it) }
        val repository = TodoRepository(dao)

        val matches = repository.listTodosBefore("2026-07-22")

        assertEquals(listOf("before-a", "before-b"), matches.map(Todo::id))
        assertEquals(listOf("First tie", "Second tie"), matches.map(Todo::description))
        assertEquals(listOf("2026-07-20", "2026-07-20"), matches.map { it.dueDate.toString() })
        assertEquals(listOf(false, false), matches.map(Todo::completed))
        assertEquals(5, dao.count())
    }

    @Test
    fun `deadline query returns an empty successful domain list when nothing matches`() = withDatabase { database ->
        val dao = database.todoDao()
        dao.insert(entity("later", "Later", "2026-07-22"))

        assertEquals(emptyList<Todo>(), TodoRepository(dao).listTodosBefore("2026-07-22"))
        assertEquals(1, dao.count())
    }

    @Test
    fun `invalid deadline is rejected before DAO access and preserves rows`() = runBlocking {
        val dao = RecordingTodoDao(listOf(entity("existing", "Existing", "2026-07-21")))
        val repository = TodoRepository(dao)

        assertThrows(InvalidDueDate::class.java) {
            runBlocking { repository.listTodosBefore("2026-02-30") }
        }

        assertEquals(0, dao.deadlineReads)
        assertEquals(listOf("existing"), dao.currentRows().map(TodoEntity::id))
    }

    @Test
    fun `search includes both states duplicates and preserves canonical order`() = withDatabase { database ->
        val dao = database.todoDao()
        listOf(
            entity("later", "Plan RELEASE notes", "2026-07-23"),
            entity("same-b", "release duplicate", "2026-07-20", completed = true),
            entity("same-a", "Release duplicate", "2026-07-20"),
            entity("unmatched", "Something else", "2026-07-19"),
        ).forEach { dao.insert(it) }

        val matches = TodoRepository(dao).searchTodos("  ReLeAsE  ")

        assertEquals(listOf("same-a", "same-b", "later"), matches.map(Todo::id))
        assertEquals(listOf(false, true, false), matches.map(Todo::completed))
        assertEquals(4, dao.count())
    }

    @Test
    fun `search returns empty success and treats internal whitespace and symbols literally`() =
        withDatabase { database ->
            val dao = database.todoDao()
            dao.insert(entity("literal", "Keep  50%_\\\tline\nnext", "2026-07-21"))
            val repository = TodoRepository(dao)

            assertEquals(listOf("literal"), repository.searchTodos("  50%_\\\tline\nnext  ").map(Todo::id))
            assertEquals(emptyList<Todo>(), repository.searchTodos("50X"))
            assertEquals(1, dao.count())
        }

    @Test
    fun `blank search is rejected before candidate read and preserves rows`() = runBlocking {
        val dao = RecordingTodoDao(listOf(entity("existing", "Existing", "2026-07-21")))
        val repository = TodoRepository(dao)

        assertThrows(InvalidSearchQuery::class.java) {
            runBlocking { repository.searchTodos(" \t\n ") }
        }

        assertEquals(0, dao.searchReads)
        assertEquals(listOf("existing"), dao.currentRows().map(TodoEntity::id))
    }

    private fun withDatabase(block: suspend (TodoDatabase) -> Unit) = runBlocking {
        val database = TodoDatabase.open(context, newDatabaseName())
        try {
            block(database)
        } finally {
            database.close()
        }
    }

    private fun newDatabaseName(): String = "todo-query-${UUID.randomUUID()}.db".also {
        databaseNames += it
    }

    private class RecordingTodoDao(initial: List<TodoEntity>) : TodoDao {
        private val rows = MutableStateFlow(initial.sortedWith(ENTITY_ORDER))
        var deadlineReads: Int = 0
            private set
        var searchReads: Int = 0
            private set

        override fun observeAll(): Flow<List<TodoEntity>> = rows

        override suspend fun count(): Int = rows.value.size

        override suspend fun insert(todo: TodoEntity) {
            rows.value = (rows.value + todo).sortedWith(ENTITY_ORDER)
        }

        override suspend fun findById(todoId: String): TodoEntity? =
            rows.value.singleOrNull { it.id == todoId }

        override suspend fun listPendingBefore(exclusiveDate: String): List<TodoEntity> {
            deadlineReads += 1
            return rows.value.filter { !it.completed && it.dueDate < exclusiveDate }
        }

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

    private companion object {
        val ENTITY_ORDER = compareBy<TodoEntity>({ it.dueDate }, { it.id })

        fun entity(
            id: String,
            description: String,
            dueDate: String,
            completed: Boolean = false,
        ) = TodoEntity(id, description, dueDate, completed)
    }
}
