package io.github.ole.todo.domain

import java.util.Locale
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class TodoSearchTextTest {
    @Test
    fun `matches ASCII non-ASCII and full-fold case pairs`() {
        listOf(
            "Write TODO list" to "todo",
            "Ärenden" to "äREN",
            "Straße" to "STRASSE",
        ).forEach { (description, query) ->
            assertTrue("Expected $query in $description", TodoSearchText.contains(description, query))
        }
    }

    @Test
    fun `matches canonically equivalent forms in both directions`() {
        assertTrue(TodoSearchText.contains("Order café beans", "cafe\u0301"))
        assertTrue(TodoSearchText.contains("Order cafe\u0301 beans", "café"))
    }

    @Test
    fun `matching remains accent sensitive`() {
        assertFalse(TodoSearchText.contains("Order café beans", "cafe"))
        assertFalse(TodoSearchText.contains("Order cafe beans", "café"))
    }

    @Test
    fun `matching is independent of the default locale`() {
        val original = Locale.getDefault()
        try {
            val results = listOf(Locale.ENGLISH, Locale.forLanguageTag("tr-TR")).map { locale ->
                Locale.setDefault(locale)
                listOf(
                    TodoSearchText.contains("FILE TODO", "file"),
                    TodoSearchText.contains("Straße", "STRASSE"),
                    TodoSearchText.contains("Ärenden", "äREN"),
                )
            }
            assertTrue(results.all { it == listOf(true, true, true) })
            assertTrue(results.distinct().size == 1)
        } finally {
            Locale.setDefault(original)
        }
    }

    @Test
    fun `wildcards backslash and internal whitespace are literal`() {
        listOf(
            "Progress 50% done" to "50%",
            "Field_name" to "_name",
            "Folder \\ archive" to "\\ archive",
            "Keep  two spaces" to "  two",
            "Keep\ta tab" to "\ta",
            "Keep\na line" to "\na",
        ).forEach { (description, query) ->
            assertTrue("Expected literal $query in $description", TodoSearchText.contains(description, query))
        }
        assertFalse(TodoSearchText.contains("Progress 500 done", "%"))
        assertFalse(TodoSearchText.contains("FieldXname", "_"))
        assertFalse(TodoSearchText.contains("Keep two spaces", "  "))
        assertFalse(TodoSearchText.contains("Keep a tab", "\t"))
        assertFalse(TodoSearchText.contains("Keep a line", "\n"))
    }
}
