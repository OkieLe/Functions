package io.github.ole.funcexplorer.history

import io.github.ole.agentsdk.api.AppFunctionSdkClient
import io.github.ole.agentsdk.api.diagnostics.DiagnosticHistoryQuery
import io.github.ole.agentsdk.api.diagnostics.DiagnosticHistoryResult
import io.github.ole.agentsdk.api.diagnostics.DiagnosticOutcomeCategory
import io.github.ole.agentsdk.api.diagnostics.DiagnosticRecord
import io.github.ole.agentsdk.api.diagnostics.DiagnosticsConfiguration
import io.github.ole.agentsdk.api.discovery.DiscoveryOutcome
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class SdkDiagnosticHistoryViewModelTest {
    private val dispatcher = StandardTestDispatcher()

    @Before fun setUp() = Dispatchers.setMain(dispatcher)
    @After fun tearDown() = Dispatchers.resetMain()

    @Test
    fun `loads bounded newest first page then appends its next page`() = runTest(dispatcher) {
        val client = HistoryClient(
            listOf(
                record("older", 1),
                record("newer", 2),
                record("oldest", 0),
            ),
        )
        val viewModel = SdkDiagnosticHistoryViewModel(client, dispatcher, pageLimit = 2)

        viewModel.refresh()
        advanceUntilIdle()
        val first = viewModel.state.value as SdkDiagnosticHistoryState.Page
        assertEquals(listOf("newer", "older"), first.records.map(DiagnosticRecord::correlationId))
        assertEquals("next", first.nextCursor)
        assertEquals(2, client.queries.single().limit)
        assertEquals(null, client.queries.single().cursor)

        viewModel.nextPage()
        advanceUntilIdle()
        val second = viewModel.state.value as SdkDiagnosticHistoryState.Page
        assertEquals(listOf("newer", "older", "oldest"), second.records.map(DiagnosticRecord::correlationId))
        assertEquals(null, second.nextCursor)
        assertEquals("next", client.queries.last().cursor)
    }

    @Test
    fun `empty unavailable and invalid cursor stay distinct and invalid cursor refreshes`() = runTest(dispatcher) {
        val empty = SdkDiagnosticHistoryViewModel(HistoryClient(emptyList()), dispatcher)
        empty.refresh(); advanceUntilIdle()
        assertTrue(empty.state.value is SdkDiagnosticHistoryState.Empty)

        val unavailable = SdkDiagnosticHistoryViewModel(HistoryClient(unavailable = true), dispatcher)
        unavailable.refresh(); advanceUntilIdle()
        assertTrue(unavailable.state.value is SdkDiagnosticHistoryState.Unavailable)

        val invalidClient = HistoryClient(invalidCursor = true)
        val invalid = SdkDiagnosticHistoryViewModel(invalidClient, dispatcher)
        invalid.refresh(); advanceUntilIdle()
        assertTrue(invalid.state.value is SdkDiagnosticHistoryState.InvalidCursor)
        invalid.refresh(); advanceUntilIdle()
        assertEquals(listOf(null, null), invalidClient.queries.map(DiagnosticHistoryQuery::cursor))
    }

    private fun record(id: String, completedAt: Long) = DiagnosticRecord(
        correlationId = id,
        packageName = "io.github.ole.todo",
        functionId = "createTodo",
        outcomeCategory = DiagnosticOutcomeCategory.Success,
        terminalCompletedAtEpochMillis = completedAt,
        diagnosticCode = "SUCCESS",
        diagnosticMessage = "fixed-redacted",
    )
}

private class HistoryClient(
    private val records: List<DiagnosticRecord> = emptyList(),
    private val unavailable: Boolean = false,
    private val invalidCursor: Boolean = false,
) : AppFunctionSdkClient {
    val queries = mutableListOf<DiagnosticHistoryQuery>()

    override suspend fun discover(packageName: String): DiscoveryOutcome = error("not used")
    override fun updateDiagnosticsConfiguration(configuration: DiagnosticsConfiguration) = Unit
    override suspend fun diagnosticHistory(query: DiagnosticHistoryQuery): DiagnosticHistoryResult {
        queries += query
        if (unavailable) return DiagnosticHistoryResult.Unavailable
        if (invalidCursor) return DiagnosticHistoryResult.InvalidCursor
        val ordered = records.sortedByDescending(DiagnosticRecord::terminalCompletedAtEpochMillis)
        return if (query.cursor == null) {
            DiagnosticHistoryResult.Page(ordered.take(2), query.normalized(), nextCursor = ordered.drop(2).takeIf { it.isNotEmpty() }?.let { "next" })
        } else {
            DiagnosticHistoryResult.Page(ordered.drop(2), query.normalized())
        }
    }
    override suspend fun close() = Unit
}
