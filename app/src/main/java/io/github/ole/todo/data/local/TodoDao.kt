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

    @Update
    suspend fun update(todo: TodoEntity): Int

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
}
