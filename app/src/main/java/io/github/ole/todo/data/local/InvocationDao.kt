package io.github.ole.todo.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction
import kotlinx.coroutines.flow.Flow

@Dao
interface InvocationDao {
    @Insert(onConflict = OnConflictStrategy.ABORT)
    suspend fun insertInvocation(invocation: InvocationEntity)

    @Insert(onConflict = OnConflictStrategy.ABORT)
    suspend fun insertInputs(inputs: List<InvocationInputEntity>)

    @Insert(onConflict = OnConflictStrategy.ABORT)
    suspend fun insertResultTodos(todos: List<InvocationResultTodoEntity>)

    @Transaction
    suspend fun record(aggregate: InvocationAggregateEntity) {
        insertInvocation(aggregate.invocation)
        if (aggregate.inputs.isNotEmpty()) insertInputs(aggregate.inputs)
        if (aggregate.resultTodos.isNotEmpty()) insertResultTodos(aggregate.resultTodos)
    }

    @Transaction
    @Query(
        "SELECT * FROM app_function_invocations " +
            "ORDER BY capturedAtMillis DESC, invocationId DESC",
    )
    fun observeNewestFirst(): Flow<List<InvocationWithDetails>>
}
