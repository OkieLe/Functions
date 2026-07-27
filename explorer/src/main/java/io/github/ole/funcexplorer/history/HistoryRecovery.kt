package io.github.ole.funcexplorer.history

/** Converts interrupted local dispatch records to visible UNKNOWN evidence; never replays them. */
class HistoryRecovery(private val dao: HistoryDao) {
    suspend fun recoverInterrupted(): Int {
        val interrupted = dao.dispatchingIds()
        if (interrupted.isNotEmpty()) dao.markUnknown(interrupted)
        return interrupted.size
    }
}
