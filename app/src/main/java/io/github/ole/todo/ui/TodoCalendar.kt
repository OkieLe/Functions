package io.github.ole.todo.ui

import java.time.LocalDate

fun interface TodoCalendar {
    fun today(): LocalDate

    companion object {
        val Device: TodoCalendar = TodoCalendar { LocalDate.now() }
    }
}
