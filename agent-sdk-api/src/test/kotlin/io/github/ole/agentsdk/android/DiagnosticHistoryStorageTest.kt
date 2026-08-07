package io.github.ole.agentsdk.android

import androidx.test.core.app.ApplicationProvider
import io.github.ole.agentsdk.api.diagnostics.DiagnosticHistoryQuery
import io.github.ole.agentsdk.api.diagnostics.DiagnosticHistoryResult
import io.github.ole.agentsdk.api.diagnostics.DiagnosticOutcomeCategory
import io.github.ole.agentsdk.api.invocation.InvocationCode
import io.github.ole.agentsdk.android.internal.diagnostics.DiagnosticStore
import io.github.ole.agentsdk.android.internal.diagnostics.TerminalDiagnostic
import java.util.UUID
import javax.crypto.Mac
import javax.crypto.spec.SecretKeySpec
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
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

    @Test fun concurrentSameNamespaceWritersKeepOnlyNewestFiveHundred() = runTest {
        val first = DiagnosticStore.open(context, databaseName)
        val second = DiagnosticStore.open(context, databaseName)
        coroutineScope {
            listOf(
                async { repeat(300) { first.append("shared", terminal("first-$it", it.toLong())) } },
                async { repeat(300) { second.append("shared", terminal("second-$it", (it + 300).toLong())) } },
            ).awaitAll()
        }
        assertEquals(500, first.retainedCountForTest("shared"))
        assertEquals("second-299", page(first.history("shared", DiagnosticHistoryQuery())).records.first().correlationId)
        first.close(); second.close()
    }

    @Test fun everyCursorRejectionCategoryIsTyped() = runTest {
        val store = DiagnosticStore.open(context, databaseName)
        store.append("scope", terminal("first", 1)); store.append("scope", terminal("second", 2))
        val query = DiagnosticHistoryQuery(limit = 1)
        val valid = requireNotNull(page(store.history("scope", query)).nextCursor)
        assertEquals(DiagnosticHistoryResult.InvalidCursor, store.history("scope", query.copy(cursor = "not.a.cursor")))
        assertEquals(DiagnosticHistoryResult.InvalidCursor, store.history("scope", query.copy(cursor = valid + "x")))
        assertEquals(DiagnosticHistoryResult.InvalidCursor, store.history("scope", query.copy(cursor = rewriteCursor(valid) { it[3] = 1 })))
        assertEquals(DiagnosticHistoryResult.InvalidCursor, store.history("scope", query.copy(cursor = rewriteCursor(valid) { java.util.Arrays.fill(it, 4, 12, 0) })))
        assertEquals(DiagnosticHistoryResult.InvalidCursor, store.history("other", query.copy(cursor = valid)))
        assertEquals(DiagnosticHistoryResult.InvalidCursor, store.history("scope", query.copy(functionId = "changed", cursor = valid)))
        store.close()
    }

    @Test fun cleanV1StoreReopensWithRetainedRedactedHistory() = runTest {
        assertEquals("agent-sdk-diagnostic-history-v1.db", DiagnosticStore.DATABASE_NAME)
        val store = DiagnosticStore.open(context, databaseName)
        try {
            store.append("scope", terminal("retained", 42))
        } finally {
            store.close()
        }

        val reopened = DiagnosticStore.open(context, databaseName)
        try {
            val record = page(reopened.history("scope", DiagnosticHistoryQuery())).records.single()
            assertEquals("retained", record.correlationId)
            assertEquals("Terminal invocation recorded: SUCCESS", record.diagnosticMessage)
        } finally {
            reopened.close()
        }
    }

    private fun terminal(
        correlationId: String,
        timestamp: Long,
        functionId: String = "create",
        category: DiagnosticOutcomeCategory = DiagnosticOutcomeCategory.Success,
    ) = TerminalDiagnostic(correlationId, "pkg", functionId, InvocationCode.SUCCESS, timestamp, category)

    private fun page(result: DiagnosticHistoryResult): DiagnosticHistoryResult.Page = result as DiagnosticHistoryResult.Page

    private fun rewriteCursor(cursor: String, mutate: (ByteArray) -> Unit): String {
        val payload = android.util.Base64.decode(cursor.substringBefore('.'), android.util.Base64.URL_SAFE or android.util.Base64.NO_WRAP)
        mutate(payload)
        val encodedKey = requireNotNull(context.getSharedPreferences("agent-sdk-diagnostics-v1", android.content.Context.MODE_PRIVATE)
            .getString("diagnostic.cursor.hmac.key.v1", null))
        val key = android.util.Base64.decode(encodedKey, android.util.Base64.NO_WRAP)
        val signature = Mac.getInstance("HmacSHA256").run { init(SecretKeySpec(key, "HmacSHA256")); doFinal(payload) }
        return android.util.Base64.encodeToString(payload, android.util.Base64.URL_SAFE or android.util.Base64.NO_WRAP) + "." +
            android.util.Base64.encodeToString(signature, android.util.Base64.URL_SAFE or android.util.Base64.NO_WRAP)
    }
}
