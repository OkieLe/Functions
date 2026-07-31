package io.github.ole.agentsdk.android

import androidx.test.core.app.ApplicationProvider
import io.github.ole.agentsdk.android.internal.DiagnosticHistoryStorage
import io.github.ole.agentsdk.api.CaptureProvenance
import io.github.ole.agentsdk.api.DiagnosticOutcomeCategory
import io.github.ole.agentsdk.api.DiagnosticHistoryQuery
import io.github.ole.agentsdk.api.DiagnosticHistoryResult
import io.github.ole.agentsdk.api.DiagnosticRecord
import io.github.ole.agentsdk.api.FunctionScope
import io.github.ole.agentsdk.api.InvocationCode
import java.util.UUID
import kotlinx.coroutines.runBlocking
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
    private val databaseName = "diagnostic-history-${UUID.randomUUID()}.db"

    @After
    fun tearDown() {
        ApplicationProvider.getApplicationContext<android.content.Context>().deleteDatabase(databaseName)
    }

    @Test
    fun reopenReturnsNewestFirstSafeRecordsWithAllScopesAndAvailabilityStates() = runBlocking {
        val context = ApplicationProvider.getApplicationContext<android.content.Context>()
        val initial = DiagnosticHistoryStorage.open(context, databaseName)
        try {
            FunctionScope.entries.forEachIndexed { index, scope ->
                initial.enqueue(record("record-$index", 1_000L, scope, index % 2 == 0))
            }
            initial.enqueue(record("same-time-a", 2_000L, FunctionScope.GLOBAL, false))
            initial.enqueue(record("same-time-z", 2_000L, FunctionScope.ACTIVITY, true))
        } finally {
            initial.close()
        }

        val reopened = DiagnosticHistoryStorage.open(context, databaseName)
        try {
            val records = reopened.history(100).records

            assertEquals(listOf("same-time-z", "same-time-a", "record-2", "record-1", "record-0"), records.map(DiagnosticRecord::recordId))
            assertEquals(FunctionScope.ACTIVITY, records.first().scope)
            assertTrue(records.first().providerOrExceptionDetailAvailable)
            assertEquals(FunctionScope.entries.toSet(), records.map(DiagnosticRecord::scope).toSet())
            assertEquals(setOf(true, false), records.map(DiagnosticRecord::providerOrExceptionDetailAvailable).toSet())
        } finally {
            reopened.close()
        }
    }

    @Test
    fun historyNormalizesBoundsWithoutRetainingRequestedLimit() = runBlocking {
        val storage = DiagnosticHistoryStorage.open(
            ApplicationProvider.getApplicationContext(),
            databaseName,
        )
        try {
            repeat(101) { index -> storage.enqueue(record("record-$index", index.toLong(), FunctionScope.GLOBAL, false)) }

            assertEquals(20, storage.history(0).limit)
            assertEquals(20, storage.history(-7).limit)
            assertEquals(1, storage.history(1).limit)
            assertEquals(100, storage.history(999).limit)
            assertEquals(100, storage.history(999).records.size)
        } finally {
            storage.close()
        }
    }

    @Test
    fun capturedPayloadsSurviveReopenOnlyAsAnAllOrNothingPair() = runBlocking {
        val context = ApplicationProvider.getApplicationContext<android.content.Context>()
        val initial = DiagnosticHistoryStorage.open(context, databaseName)
        try {
            initial.enqueue(
                record("captured", 1_000L, FunctionScope.GLOBAL, false).copy(
                    captureProvenance = CaptureProvenance.Captured,
                    requestPayloadJson = "{\"name\":\"request\"}",
                    resultPayloadJson = "{\"name\":\"result\"}",
                ),
            )
            initial.enqueue(
                record("skipped", 2_000L, FunctionScope.GLOBAL, false).copy(
                    captureProvenance = CaptureProvenance.SafelySkipped,
                    requestPayloadJson = "must-not-persist",
                    resultPayloadJson = "must-not-persist",
                ),
            )
        } finally {
            initial.close()
        }

        val reopened = DiagnosticHistoryStorage.open(context, databaseName)
        try {
            val records = reopened.history(10).records.associateBy(DiagnosticRecord::recordId)
            assertEquals("{\"name\":\"request\"}", records.getValue("captured").requestPayloadJson)
            assertEquals("{\"name\":\"result\"}", records.getValue("captured").resultPayloadJson)
            assertEquals(CaptureProvenance.Captured, records.getValue("captured").captureProvenance)
            assertEquals(null, records.getValue("skipped").requestPayloadJson)
            assertEquals(null, records.getValue("skipped").resultPayloadJson)
            assertEquals(CaptureProvenance.SafelySkipped, records.getValue("skipped").captureProvenance)
        } finally {
            reopened.close()
        }
    }

    @Test
    fun packageFilteredCursorSequenceIsNewestFirstAndExcludesLateWrites() = runBlocking {
        val storage = DiagnosticHistoryStorage.open(
            ApplicationProvider.getApplicationContext(),
            databaseName,
        )
        try {
            storage.enqueue(record("other", 500L, FunctionScope.GLOBAL, false).copy(packageName = "com.example.other"))
            storage.enqueue(record("oldest", 1_000L, FunctionScope.GLOBAL, false))
            storage.enqueue(record("middle", 2_000L, FunctionScope.GLOBAL, false))
            storage.enqueue(record("newest", 3_000L, FunctionScope.GLOBAL, false))

            val query = DiagnosticHistoryQuery(packageName = "com.example.provider", limit = 2)
            val first = storage.history(query) as DiagnosticHistoryResult.Page
            assertEquals(listOf("newest", "middle"), first.records.map(DiagnosticRecord::recordId))
            assertTrue(first.nextCursor != null)

            storage.enqueue(record("late-but-old", 1L, FunctionScope.GLOBAL, false))

            val second = storage.history(query.copy(cursor = first.nextCursor)) as DiagnosticHistoryResult.Page
            assertEquals(listOf("oldest"), second.records.map(DiagnosticRecord::recordId))
            assertEquals(null, second.nextCursor)
        } finally {
            storage.close()
        }
    }

    @Test
    fun exactMetadataFiltersComposeWithInclusiveTimeBounds() = runBlocking {
        val storage = DiagnosticHistoryStorage.open(
            ApplicationProvider.getApplicationContext(),
            databaseName,
        )
        try {
            storage.enqueue(record("start", 1_000L, FunctionScope.GLOBAL, false))
            storage.enqueue(record("end", 2_000L, FunctionScope.GLOBAL, false))
            storage.enqueue(record("wrong-function", 1_500L, FunctionScope.GLOBAL, false).copy(functionId = "other"))
            storage.enqueue(record("wrong-package", 1_500L, FunctionScope.GLOBAL, false).copy(packageName = "com.example.other"))
            storage.enqueue(record("wrong-outcome", 1_500L, FunctionScope.GLOBAL, false).copy(
                outcomeCategory = DiagnosticOutcomeCategory.ProviderFailure,
                outcomeCode = InvocationCode.PROVIDER_ERROR_UNKNOWN,
            ))
            storage.enqueue(record("too-early", 999L, FunctionScope.GLOBAL, false))
            storage.enqueue(record("too-late", 2_001L, FunctionScope.GLOBAL, false))

            val result = storage.history(
                DiagnosticHistoryQuery(
                    packageName = "com.example.provider",
                    functionId = "function",
                    outcomeCategory = DiagnosticOutcomeCategory.Success,
                    startCompletedAtEpochMillis = 1_000L,
                    endCompletedAtEpochMillis = 2_000L,
                    limit = 10,
                ),
            ) as DiagnosticHistoryResult.Page

            assertEquals(listOf("end", "start"), result.records.map(DiagnosticRecord::recordId))
        } finally {
            storage.close()
        }
    }

    @Test
    fun cursorRejectsChangedNormalizedQueryMalformedAndTamperedTokens() = runBlocking {
        val storage = DiagnosticHistoryStorage.open(
            ApplicationProvider.getApplicationContext(),
            databaseName,
        )
        try {
            listOf("same-time-a", "same-time-m", "same-time-z").forEach { recordId ->
                storage.enqueue(record(recordId, 1_000L, FunctionScope.GLOBAL, false))
            }
            val query = DiagnosticHistoryQuery(packageName = "com.example.provider", limit = 1)
            val first = storage.history(query) as DiagnosticHistoryResult.Page
            val cursor = requireNotNull(first.nextCursor)

            assertEquals(
                DiagnosticHistoryResult.InvalidCursor,
                storage.history(query.copy(functionId = "changed", cursor = cursor)),
            )
            assertEquals(
                DiagnosticHistoryResult.InvalidCursor,
                storage.history(query.copy(limit = 2, cursor = cursor)),
            )
            assertEquals(
                DiagnosticHistoryResult.InvalidCursor,
                storage.history(query.copy(cursor = "not-a-cursor")),
            )
            assertEquals(
                DiagnosticHistoryResult.InvalidCursor,
                storage.history(query.copy(cursor = cursor.dropLast(1) + "A")),
            )
        } finally {
            storage.close()
        }
    }

    @Test
    fun cursorSurvivesStorageRecreationAndCoversTimestampTiesExactlyOnce() = runBlocking {
        val context = ApplicationProvider.getApplicationContext<android.content.Context>()
        val initial = DiagnosticHistoryStorage.open(context, databaseName)
        val query = DiagnosticHistoryQuery(packageName = "com.example.provider", limit = 1)
        val cursor: String
        try {
            listOf("same-time-a", "same-time-m", "same-time-z").forEach { recordId ->
                initial.enqueue(record(recordId, 1_000L, FunctionScope.GLOBAL, false))
            }
            val first = initial.history(query) as DiagnosticHistoryResult.Page
            assertEquals(listOf("same-time-z"), first.records.map(DiagnosticRecord::recordId))
            cursor = requireNotNull(first.nextCursor)
        } finally {
            initial.close()
        }

        val reopened = DiagnosticHistoryStorage.open(context, databaseName)
        try {
            val second = reopened.history(query.copy(cursor = cursor)) as DiagnosticHistoryResult.Page
            val third = reopened.history(query.copy(cursor = requireNotNull(second.nextCursor))) as DiagnosticHistoryResult.Page

            assertEquals(listOf("same-time-m"), second.records.map(DiagnosticRecord::recordId))
            assertEquals(listOf("same-time-a"), third.records.map(DiagnosticRecord::recordId))
            assertEquals(null, third.nextCursor)
        } finally {
            reopened.close()
        }
    }

    private fun record(
        recordId: String,
        completedAt: Long,
        scope: FunctionScope,
        detailAvailable: Boolean,
    ) = DiagnosticRecord(
        recordId = recordId,
        packageName = "com.example.provider",
        functionId = "function",
        scope = scope,
        outcomeCategory = DiagnosticOutcomeCategory.Success,
        outcomeCode = InvocationCode.SUCCESS,
        terminalCompletedAtEpochMillis = completedAt,
        captureProvenance = CaptureProvenance.Disabled,
        providerOrExceptionDetailAvailable = detailAvailable,
    )
}
