package io.github.ole.todo.data.local

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey
import io.github.ole.todo.domain.Todo
import io.github.ole.todo.domain.TodoDate

@Entity(
    tableName = "todos",
    indices = [Index(value = ["dueDate", "id"])],
)
data class TodoEntity(
    @PrimaryKey val id: String,
    val description: String,
    val dueDate: String,
    val completed: Boolean,
)

internal fun TodoEntity.toDomain(): Todo = Todo(
    id = id,
    description = description,
    dueDate = TodoDate.parse(dueDate),
    completed = completed,
)

internal fun Todo.toEntity(): TodoEntity = TodoEntity(
    id = id,
    description = description,
    dueDate = dueDate.toString(),
    completed = completed,
)
