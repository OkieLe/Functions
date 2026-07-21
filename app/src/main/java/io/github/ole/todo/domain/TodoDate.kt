package io.github.ole.todo.domain

import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.time.format.DateTimeFormatterBuilder
import java.time.format.DateTimeParseException
import java.time.format.ResolverStyle
import java.util.Locale

sealed class TodoValidationException(
    message: String,
    cause: Throwable? = null,
) : IllegalArgumentException(message, cause)

class InvalidDueDate internal constructor(
    cause: Throwable? = null,
) : TodoValidationException("Due date must be a valid calendar date in YYYY-MM-DD format", cause)

@JvmInline
value class TodoDate private constructor(val value: LocalDate) : Comparable<TodoDate> {
    override fun compareTo(other: TodoDate): Int = value.compareTo(other.value)

    override fun toString(): String = FORMATTER.format(value)

    companion object {
        private val EXACT_ISO_DATE = Regex("""\d{4}-\d{2}-\d{2}""")
        private val FORMATTER: DateTimeFormatter = DateTimeFormatterBuilder()
            .appendPattern("uuuu-MM-dd")
            .toFormatter(Locale.ROOT)
            .withResolverStyle(ResolverStyle.STRICT)

        fun parse(raw: String): TodoDate {
            if (!EXACT_ISO_DATE.matches(raw)) {
                throw InvalidDueDate()
            }

            return try {
                TodoDate(LocalDate.parse(raw, FORMATTER))
            } catch (error: DateTimeParseException) {
                throw InvalidDueDate(error)
            }
        }
    }
}
