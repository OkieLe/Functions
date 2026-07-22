package io.github.ole.todo.data.local

import androidx.room.Embedded
import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.Relation

@Entity(
    tableName = "app_function_invocations",
    indices = [Index(value = ["capturedAtMillis"])],
)
data class InvocationEntity(
    @androidx.room.PrimaryKey
    val invocationId: String,
    val functionName: String,
    val status: String,
    val capturedAtMillis: Long,
    val errorCategory: String?,
    val errorMessage: String?,
    val resultCount: Int?,
)

@Entity(
    tableName = "app_function_invocation_inputs",
    primaryKeys = ["invocationId", "ordinal"],
    foreignKeys = [
        ForeignKey(
            entity = InvocationEntity::class,
            parentColumns = ["invocationId"],
            childColumns = ["invocationId"],
            onDelete = ForeignKey.CASCADE,
        ),
    ],
    indices = [Index(value = ["invocationId"])],
)
data class InvocationInputEntity(
    val invocationId: String,
    val ordinal: Int,
    val name: String,
    val value: String,
)

@Entity(
    tableName = "app_function_invocation_todos",
    primaryKeys = ["invocationId", "ordinal"],
    foreignKeys = [
        ForeignKey(
            entity = InvocationEntity::class,
            parentColumns = ["invocationId"],
            childColumns = ["invocationId"],
            onDelete = ForeignKey.CASCADE,
        ),
    ],
    indices = [Index(value = ["invocationId"])],
)
data class InvocationResultTodoEntity(
    val invocationId: String,
    val ordinal: Int,
    val todoId: String,
    val description: String,
    val dueDate: String,
    val completed: Boolean,
)

data class InvocationWithDetails(
    @Embedded
    val invocation: InvocationEntity,
    @Relation(
        parentColumn = "invocationId",
        entityColumn = "invocationId",
    )
    val inputs: List<InvocationInputEntity>,
    @Relation(
        parentColumn = "invocationId",
        entityColumn = "invocationId",
    )
    val resultTodos: List<InvocationResultTodoEntity>,
)

data class InvocationAggregateEntity(
    val invocation: InvocationEntity,
    val inputs: List<InvocationInputEntity>,
    val resultTodos: List<InvocationResultTodoEntity>,
)
