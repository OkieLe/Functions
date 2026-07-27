package io.github.ole.funcexplorer.history

import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.flow.first
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class HistoryRecoveryTest {
    @Test
    fun dispatchingRowsBecomeUnknownAndCannotCompleteTwice() = runTest {
        val database = Room.inMemoryDatabaseBuilder(
            ApplicationProvider.getApplicationContext(), HistoryDatabase::class.java,
        ).allowMainThreadQueries().build()
        val dao = database.historyDao()
        dao.insertAggregate(HistoryRecordEntity("pending", "p", "f", 1, "DISPATCHING", null), emptyList())
        dao.insertAggregate(HistoryRecordEntity("done", "p", "f", 2, "SUCCEEDED", null), emptyList())
        assertEquals(1, HistoryRecovery(dao).recoverInterrupted())
        val pending = dao.observeRecords().first().first { it.recordId == "pending" }
        assertEquals("UNKNOWN", pending.status)
        assertEquals("TIMEOUT_OR_UNKNOWN", pending.outcomeCategory)
        assertFalse(dao.completeDispatch("pending", "SUCCEEDED", null) == 1)
        assertTrue(dao.completeDispatch("done", "SUCCEEDED", null) == 0)
        database.close()
    }
}
