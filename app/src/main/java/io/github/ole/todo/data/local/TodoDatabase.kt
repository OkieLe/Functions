package io.github.ole.todo.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase

@Database(
    entities = [
        TodoEntity::class,
        InvocationEntity::class,
        InvocationInputEntity::class,
        InvocationResultTodoEntity::class,
    ],
    version = 2,
    exportSchema = true,
)
abstract class TodoDatabase : RoomDatabase() {
    abstract fun todoDao(): TodoDao

    abstract fun invocationDao(): InvocationDao

    companion object {
        const val DEFAULT_NAME = "todo.db"

        fun open(
            context: Context,
            name: String = DEFAULT_NAME,
        ): TodoDatabase = Room.databaseBuilder(
            context.applicationContext,
            TodoDatabase::class.java,
            name,
        ).build()
    }
}
