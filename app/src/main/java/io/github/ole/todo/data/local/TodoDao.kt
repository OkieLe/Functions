package io.github.ole.todo.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

@Dao
interface TodoDao {
    @Query("SELECT * FROM todos ORDER BY dueDate ASC, id ASC")
    fun observeAll(): Flow<List<TodoEntity>>

    @Query("SELECT COUNT(*) FROM todos")
    suspend fun count(): Int

    @Insert(onConflict = OnConflictStrategy.ABORT)
    suspend fun insert(todo: TodoEntity)

    @Query("SELECT * FROM todos WHERE id = :todoId LIMIT 1")
    suspend fun findById(todoId: String): TodoEntity?

    @Query(
        "SELECT * FROM todos " +
            "WHERE completed = 0 AND dueDate < :exclusiveDate " +
            "ORDER BY dueDate ASC, id ASC",
    )
    suspend fun listPendingBefore(exclusiveDate: String): List<TodoEntity>

    @Query("SELECT * FROM todos ORDER BY dueDate ASC, id ASC")
    suspend fun listAllOrdered(): List<TodoEntity>

    @Update
    suspend fun update(todo: TodoEntity): Int

    @Query("DELETE FROM todos WHERE id = :todoId")
    suspend fun deleteRowById(todoId: String): Int

    @Transaction
    suspend fun create(todo: TodoEntity) {
        insert(todo)
    }

    @Transaction
    suspend fun completeById(todoId: String): TodoEntity? {
        val current = findById(todoId) ?: return null
        if (current.completed) return current

        val completed = current.copy(completed = true)
        check(update(completed) == 1) { "Completion must update exactly one Todo" }
        return completed
    }

    @Transaction
    suspend fun rescheduleById(todoId: String, dueDate: String): TodoEntity? {
        val current = findById(todoId) ?: return null
        if (current.dueDate == dueDate) return current

        val rescheduled = current.copy(dueDate = dueDate)
        check(update(rescheduled) == 1) { "Reschedule must update exactly one Todo" }
        return rescheduled
    }

    @Transaction
    suspend fun deleteById(todoId: String): TodoEntity? {
        val current = findById(todoId) ?: return null
        check(deleteRowById(todoId) == 1) { "Deletion must remove exactly one Todo" }
        return current
    }
}
