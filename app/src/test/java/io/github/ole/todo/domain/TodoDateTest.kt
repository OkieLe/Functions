package io.github.ole.todo.domain

import java.time.LocalDate
import org.junit.Assert.assertEquals
import org.junit.Assert.assertThrows
import org.junit.Test

class TodoDateTest {
    @Test
    fun `parse accepts exact ISO calendar dates`() {
        assertEquals(LocalDate.of(2026, 7, 21), TodoDate.parse("2026-07-21").value)
        assertEquals(LocalDate.of(2024, 2, 29), TodoDate.parse("2024-02-29").value)
    }

    @Test
    fun `parse rejects malformed and non-padded dates`() {
        listOf(
            "",
            "2026-7-21",
            "26-07-21",
            "2026/07/21",
            " 2026-07-21 ",
            "2026-07-21T00:00:00",
        ).forEach { raw ->
            assertThrows(InvalidDueDate::class.java) { TodoDate.parse(raw) }
        }
    }

    @Test
    fun `parse rejects impossible calendar dates`() {
        listOf("2023-02-29", "2026-02-30", "2026-13-01", "2026-00-01").forEach { raw ->
            assertThrows(InvalidDueDate::class.java) { TodoDate.parse(raw) }
        }
    }

    @Test
    fun `canonical form preserves exact ISO date`() {
        assertEquals("2026-07-21", TodoDate.parse("2026-07-21").toString())
    }
}
