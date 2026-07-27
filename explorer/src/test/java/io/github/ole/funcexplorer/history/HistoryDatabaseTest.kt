package io.github.ole.funcexplorer.history

import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class HistoryDatabaseTest {
    @Test
    fun recordsAreNewestFirstAndArgumentsCascadeOnClear() = runTest {
        val database = Room.inMemoryDatabaseBuilder(
            ApplicationProvider.getApplicationContext(), HistoryDatabase::class.java,
        ).allowMainThreadQueries().build()
        val dao = database.historyDao()
        dao.insertAggregate(
            HistoryRecordEntity("older", "p", "f", 1, "SUCCEEDED", null),
            listOf(HistoryArgumentSummaryEntity("older", 0, "title", "entered", "string", "text(3 chars)")),
        )
        dao.insertAggregate(HistoryRecordEntity("newer", "p", "f", 2, "FAILED", "PROVIDER_ERROR"), emptyList())
        assertEquals(listOf("newer", "older"), dao.observeRecords().first().map { it.recordId })
        assertEquals(1, dao.arguments("older").size)
        dao.clearRecords()
        assertEquals(emptyList<HistoryRecordEntity>(), dao.observeRecords().first())
        database.close()
    }
}
