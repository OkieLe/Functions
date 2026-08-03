package io.github.ole.agentsdk.android

import androidx.test.core.app.ApplicationProvider
import io.github.ole.agentsdk.api.CaptureProvenance
import io.github.ole.agentsdk.api.DiagnosticHistoryQuery
import io.github.ole.agentsdk.api.DiagnosticHistoryResult
import io.github.ole.agentsdk.api.DiagnosticOutcomeCategory
import io.github.ole.agentsdk.api.DiagnosticRecord
import io.github.ole.agentsdk.api.FunctionScope
import io.github.ole.agentsdk.api.InvocationCode
import java.util.UUID
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/** Tests package-private persistence only from this module's test source. */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class DiagnosticHistoryStorageTest {
    private val databaseName = "java-diagnostic-history-${UUID.randomUUID()}.db"
    private val context get() = ApplicationProvider.getApplicationContext<android.content.Context>()

    @After fun tearDown() { context.deleteDatabase(databaseName) }

    @Test fun reopenPreservesNewestFirstRedactedBoundedHistory() = runBlocking {
        val initial = store()
        initial.enqueue(record("old", 1_000L))
        initial.enqueue(record("new", 2_000L).copy(
            captureProvenance = CaptureProvenance.SafelySkipped,
            requestPayloadJson = "secret-request",
            resultPayloadJson = "secret-result",
        ))
        initial.close()
        val reopened = store()
        try {
            val history = reopened.history(1)
            assertEquals(listOf("new"), history.records.map(DiagnosticRecord::recordId))
            assertNull(history.records.single().requestPayloadJson)
            assertNull(history.records.single().resultPayloadJson)
            assertEquals(CaptureProvenance.SafelySkipped, history.records.single().captureProvenance)
        } finally {
            reopened.close()
        }
    }

    @Test fun cursorBindsNormalizedQueryAndKeepsSnapshotStable() = runBlocking {
        val store = store()
        try {
            store.enqueue(record("old", 1_000L)); store.enqueue(record("middle", 2_000L)); store.enqueue(record("new", 3_000L))
            val query = DiagnosticHistoryQuery(packageName = "provider", limit = 1)
            val first = store.history(query) as DiagnosticHistoryResult.Page
            store.enqueue(record("late", 4_000L))
            val second = store.history(query.copy(cursor = first.nextCursor)) as DiagnosticHistoryResult.Page
            assertEquals(listOf("new"), first.records.map(DiagnosticRecord::recordId))
            assertEquals(listOf("middle"), second.records.map(DiagnosticRecord::recordId))
            assertEquals(DiagnosticHistoryResult.InvalidCursor, store.history(query.copy(functionId = "changed", cursor = first.nextCursor)))
            assertTrue(store.history(query.copy(cursor = "invalid")) === DiagnosticHistoryResult.InvalidCursor)
        } finally {
            store.close()
        }
    }

    private fun record(id: String, completedAt: Long) = DiagnosticRecord(
        recordId = id, packageName = "provider", functionId = "function", scope = FunctionScope.GLOBAL,
        outcomeCategory = DiagnosticOutcomeCategory.Success, outcomeCode = InvocationCode.SUCCESS,
        terminalCompletedAtEpochMillis = completedAt, captureProvenance = CaptureProvenance.Disabled,
        providerOrExceptionDetailAvailable = false,
    )

    private fun store(): JavaDiagnosticHistoryStore = JavaDiagnosticHistoryStore.open(context, databaseName)
}
