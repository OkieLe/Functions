package io.github.ole.todo.ui

import android.icu.text.RelativeDateTimeFormatter
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import io.github.ole.todo.diagnostics.InvocationErrorCategory
import io.github.ole.todo.diagnostics.InvocationHistoryRepository
import io.github.ole.todo.diagnostics.InvocationInput
import io.github.ole.todo.diagnostics.InvocationRecord
import io.github.ole.todo.diagnostics.InvocationStatus
import io.github.ole.todo.diagnostics.InvocationTodo
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.time.format.FormatStyle
import java.util.Locale
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlin.math.abs

data class DiagnosticsUiState(
    val invocations: List<InvocationPresentation> = emptyList(),
)

data class InvocationPresentation(
    val invocationId: String,
    val functionName: String,
    val status: InvocationStatusPresentation,
    val capturedAtMillis: Long,
    val relativeTime: String,
    val exactTime: String,
    val inputSummary: String,
    val inputs: List<InvocationInput>,
    val resultTodos: List<InvocationTodo>,
    val resultCount: Int?,
    val errorCategory: InvocationErrorCategory?,
    val errorMessage: String?,
)

data class InvocationStatusPresentation(
    val label: String,
    val icon: String,
    val role: InvocationStatusRole,
)

enum class InvocationStatusRole {
    SUCCESS,
    FAILURE,
}

class InvocationPresentationFormatter(
    locale: Locale,
    zoneId: ZoneId,
) {
    private val relativeFormatter = RelativeDateTimeFormatter.getInstance(locale)
    private val exactFormatter = DateTimeFormatter
        .ofLocalizedDateTime(FormatStyle.MEDIUM)
        .withLocale(locale)
        .withZone(zoneId)

    fun present(record: InvocationRecord, nowMillis: Long): InvocationPresentation =
        InvocationPresentation(
            invocationId = record.invocationId,
            functionName = record.functionName,
            status = when (record.status) {
                InvocationStatus.SUCCESS -> InvocationStatusPresentation(
                    label = "Success",
                    icon = "✓",
                    role = InvocationStatusRole.SUCCESS,
                )
                InvocationStatus.FAILURE -> InvocationStatusPresentation(
                    label = "Failed",
                    icon = "!",
                    role = InvocationStatusRole.FAILURE,
                )
            },
            capturedAtMillis = record.capturedAtMillis,
            relativeTime = relativeTime(record.capturedAtMillis, nowMillis),
            exactTime = exactTime(record.capturedAtMillis),
            inputSummary = record.inputs.joinToString(separator = " · ") { input ->
                "${input.name}: ${input.value}"
            },
            inputs = record.inputs.toList(),
            resultTodos = record.resultTodos.toList(),
            resultCount = record.resultCount,
            errorCategory = record.errorCategory,
            errorMessage = record.errorMessage,
        )

    fun relativeTime(capturedAtMillis: Long, nowMillis: Long): String {
        val elapsedMillis = (nowMillis - capturedAtMillis).coerceAtLeast(0L)
        val (quantity, unit) = when {
            elapsedMillis < MINUTE_MILLIS ->
                elapsedMillis / SECOND_MILLIS to RelativeDateTimeFormatter.RelativeUnit.SECONDS
            elapsedMillis < HOUR_MILLIS ->
                elapsedMillis / MINUTE_MILLIS to RelativeDateTimeFormatter.RelativeUnit.MINUTES
            elapsedMillis < DAY_MILLIS ->
                elapsedMillis / HOUR_MILLIS to RelativeDateTimeFormatter.RelativeUnit.HOURS
            else -> elapsedMillis / DAY_MILLIS to RelativeDateTimeFormatter.RelativeUnit.DAYS
        }
        return relativeFormatter.format(
            abs(quantity.toDouble()),
            RelativeDateTimeFormatter.Direction.LAST,
            unit,
        )
    }

    fun exactTime(capturedAtMillis: Long): String = exactFormatter.format(
        Instant.ofEpochMilli(capturedAtMillis),
    )

    private companion object {
        const val SECOND_MILLIS = 1_000L
        const val MINUTE_MILLIS = 60 * SECOND_MILLIS
        const val HOUR_MILLIS = 60 * MINUTE_MILLIS
        const val DAY_MILLIS = 24 * HOUR_MILLIS
    }
}

internal fun presentInvocationHistory(
    records: List<InvocationRecord>,
    nowMillis: Long,
    formatter: InvocationPresentationFormatter,
): DiagnosticsUiState = DiagnosticsUiState(
    invocations = records.map { formatter.present(it, nowMillis) },
)

class DiagnosticsViewModel(
    repository: InvocationHistoryRepository,
    private val clockMillis: () -> Long = System::currentTimeMillis,
    locale: Locale = Locale.getDefault(),
    zoneId: ZoneId = ZoneId.systemDefault(),
) : ViewModel() {
    private val nowMillis = MutableStateFlow(clockMillis())
    private val formatter = InvocationPresentationFormatter(locale, zoneId)

    val uiState: StateFlow<DiagnosticsUiState> = combine(
        repository.observeNewestFirst(),
        nowMillis,
    ) { records, now ->
        presentInvocationHistory(records, now, formatter)
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = DiagnosticsUiState(),
    )

    fun refreshTime() {
        nowMillis.value = clockMillis()
    }
}
