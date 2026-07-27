package io.github.ole.funcexplorer.verification

import java.nio.file.Files
import java.nio.file.Path
import kotlin.io.path.readText
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/** Local-only acceptance contract; provider names stay out of Explorer production code. */
class IndependentTodoContractTest {
    @Test
    fun sixFunctionAcceptanceInventoryIsCompleteAndDeterministic() {
        assertEquals(
            listOf(
                "changeTodoDueDate",
                "completeTodo",
                "createTodo",
                "deleteTodo",
                "listTodosBefore",
                "searchTodos",
            ),
            TODO_FUNCTIONS.sorted(),
        )
        assertEquals(TODO_FUNCTIONS.size, TODO_FUNCTIONS.toSet().size)
    }

    @Test
    fun explorerProductionSourcesContainNoProviderSpecificTodoKnowledge() {
        val sourceRoot = repositoryRoot().resolve("explorer/src/main/java")
        val forbidden = listOf(
            Regex("io\\.github\\.ole\\.todo"),
            Regex("\\bTodo[A-Za-z0-9_]*\\b"),
            Regex("\\b(?:createTodo|completeTodo|deleteTodo|changeTodoDueDate|listTodosBefore|searchTodos)\\b"),
        )
        Files.walk(sourceRoot).use { paths ->
            paths.filter { Files.isRegularFile(it) && it.toString().endsWith(".kt") }.forEach { source ->
                val text = source.readText()
                forbidden.forEach { pattern ->
                    assertTrue("$source contains ${pattern.pattern}", !pattern.containsMatchIn(text))
                }
            }
        }
    }

    private fun repositoryRoot(): Path {
        var candidate = Path.of(System.getProperty("user.dir")).toAbsolutePath().normalize()
        while (candidate.parent != null) {
            if (Files.exists(candidate.resolve("settings.gradle.kts"))) return candidate
            candidate = candidate.parent
        }
        error("Unable to locate repository root")
    }

    private companion object {
        val TODO_FUNCTIONS = listOf(
            "createTodo",
            "completeTodo",
            "deleteTodo",
            "changeTodoDueDate",
            "listTodosBefore",
            "searchTodos",
        )
    }
}
