package io.github.ole.agentsdk.android

import androidx.test.core.app.ApplicationProvider
import io.github.ole.agentsdk.api.DiagnosticHistoryQuery
import io.github.ole.agentsdk.api.DiagnosticHistoryResult
import io.github.ole.agentsdk.api.DiagnosticOutcomeCategory
import io.github.ole.agentsdk.api.InvocationCode
import io.github.ole.agentsdk.android.internal.diagnostics.DiagnosticStore
import io.github.ole.agentsdk.android.internal.diagnostics.TerminalDiagnostic
import java.util.UUID
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class DiagnosticHistoryStorageTest {
    private val context get() = ApplicationProvider.getApplicationContext<android.content.Context>()
    private val databaseName = "diagnostic-history-${UUID.randomUUID()}.db"

    @After fun tearDown() { context.deleteDatabase(databaseName) }

    @Test fun retentionIsPerNamespaceNewestFirstAndBounded() = runTest {
        val store = DiagnosticStore.open(context, databaseName)
        repeat(501) { index -> store.append("first", terminal("first-$index", index.toLong())) }
        store.append("second", terminal("second", 1_000L))

        val first = page(store.history("first", DiagnosticHistoryQuery(limit = 500)))
        assertEquals(100, first.records.size)
        assertEquals("first-500", first.records.first().correlationId)
        assertEquals("first-401", first.records.last().correlationId)
        assertEquals(500, store.retainedCountForTest("first"))
        assertTrue(page(store.history("second", DiagnosticHistoryQuery())).records.map { it.correlationId } == listOf("second"))
        store.close()
    }

    @Test fun filteredSnapshotPagesAreStableAndCursorIsQueryBound() = runTest {
        val store = DiagnosticStore.open(context, databaseName)
        store.append("scope", terminal("one", 100, functionId = "find", category = DiagnosticOutcomeCategory.Success))
        store.append("scope", terminal("two", 100, functionId = "find", category = DiagnosticOutcomeCategory.Success))
        store.append("scope", terminal("three", 99, functionId = "other", category = DiagnosticOutcomeCategory.ProviderFailure))
        val query = DiagnosticHistoryQuery(functionId = "find", outcomeCategory = DiagnosticOutcomeCategory.Success, limit = 1)
        val first = page(store.history("scope", query))
        store.append("scope", terminal("later", 101, functionId = "find", category = DiagnosticOutcomeCategory.Success))
        val second = page(store.history("scope", query.copy(cursor = requireNotNull(first.nextCursor))))

        assertEquals(listOf("two", "one"), listOf(first.records.single().correlationId, second.records.single().correlationId))
        assertEquals(DiagnosticHistoryResult.InvalidCursor, store.history("scope", query.copy(functionId = "other", cursor = first.nextCursor)))
        assertEquals(DiagnosticHistoryResult.InvalidCursor, store.history("other-scope", query.copy(cursor = first.nextCursor)))
        store.close()
    }

    @Test fun combinedFiltersAndMalformedCursorAreTyped() = runTest {
        val store = DiagnosticStore.open(context, databaseName)
        store.append("scope", terminal("wanted", 10, functionId = "find", category = DiagnosticOutcomeCategory.Success))
        store.append("scope", terminal("other", 11, functionId = "find", category = DiagnosticOutcomeCategory.ProviderFailure))
        val result = page(store.history("scope", DiagnosticHistoryQuery(
            functionId = "find", outcomeCategory = DiagnosticOutcomeCategory.Success,
            correlationId = "wanted", startCompletedAtEpochMillis = 10, endCompletedAtEpochMillis = 10,
        )))
        assertEquals(listOf("wanted"), result.records.map { it.correlationId })
        assertEquals(DiagnosticHistoryResult.InvalidCursor, store.history("scope", DiagnosticHistoryQuery(cursor = "invalid")))
        store.close()
    }

    private fun terminal(
        correlationId: String,
        timestamp: Long,
        functionId: String = "create",
        category: DiagnosticOutcomeCategory = DiagnosticOutcomeCategory.Success,
    ) = TerminalDiagnostic(correlationId, "pkg", functionId, InvocationCode.SUCCESS, timestamp, category)

    private fun page(result: DiagnosticHistoryResult): DiagnosticHistoryResult.Page = result as DiagnosticHistoryResult.Page
}
