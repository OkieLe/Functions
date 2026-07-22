package io.github.ole.todo.data

import android.content.Context
import androidx.room.testing.MigrationTestHelper
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import io.github.ole.todo.data.local.TodoDatabase
import io.github.ole.todo.diagnostics.InvocationHistoryRepository
import io.github.ole.todo.domain.TodoRepository
import java.io.IOException
import java.util.UUID
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class TodoDatabaseMigrationTest {
    private val context: Context = ApplicationProvider.getApplicationContext()
    private val databaseName = "todo-migration-${UUID.randomUUID()}.db"

    @get:Rule
    val migrationHelper = MigrationTestHelper(
        InstrumentationRegistry.getInstrumentation(),
        TodoDatabase::class.java,
    )

    @After
    fun tearDown() {
        context.deleteDatabase(databaseName)
    }

    @Test
    @Throws(IOException::class)
    fun schemaOneTodoSurvivesProductionMigrationWithEmptyHistory() = runBlocking {
        migrationHelper.createDatabase(databaseName, 1).apply {
            execSQL(
                "INSERT INTO todos (id, description, dueDate, completed) VALUES (?, ?, ?, ?)",
                arrayOf<Any>("stable-v1-id", "Preserve this exactly", "2026-08-17", 1),
            )
            close()
        }

        migrationHelper.runMigrationsAndValidate(
            databaseName,
            2,
            true,
            TodoDatabase.MIGRATION_1_2,
        ).close()

        val reopened = TodoDatabase.open(context, databaseName)
        try {
            val todos = TodoRepository(reopened.todoDao()).observeTodos().first()
            val history = InvocationHistoryRepository(reopened.invocationDao())
                .observeNewestFirst()
                .first()

            assertEquals(1, todos.size)
            assertEquals("stable-v1-id", todos.single().id)
            assertEquals("Preserve this exactly", todos.single().description)
            assertEquals("2026-08-17", todos.single().dueDate.toString())
            assertTrue(todos.single().completed)
            assertTrue(history.isEmpty())
        } finally {
            reopened.close()
        }
    }
}
