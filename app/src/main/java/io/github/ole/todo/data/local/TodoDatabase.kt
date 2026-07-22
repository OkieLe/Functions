package io.github.ole.todo.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.migration.Migration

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

        val MIGRATION_1_2 = Migration(1, 2) { database ->
            database.execSQL(
                "CREATE TABLE IF NOT EXISTS `app_function_invocations` (" +
                    "`invocationId` TEXT NOT NULL, " +
                    "`functionName` TEXT NOT NULL, " +
                    "`status` TEXT NOT NULL, " +
                    "`capturedAtMillis` INTEGER NOT NULL, " +
                    "`errorCategory` TEXT, " +
                    "`errorMessage` TEXT, " +
                    "`resultCount` INTEGER, " +
                    "PRIMARY KEY(`invocationId`))",
            )
            database.execSQL(
                "CREATE INDEX IF NOT EXISTS " +
                    "`index_app_function_invocations_capturedAtMillis` " +
                    "ON `app_function_invocations` (`capturedAtMillis`)",
            )
            database.execSQL(
                "CREATE TABLE IF NOT EXISTS `app_function_invocation_inputs` (" +
                    "`invocationId` TEXT NOT NULL, " +
                    "`ordinal` INTEGER NOT NULL, " +
                    "`name` TEXT NOT NULL, " +
                    "`value` TEXT NOT NULL, " +
                    "PRIMARY KEY(`invocationId`, `ordinal`), " +
                    "FOREIGN KEY(`invocationId`) " +
                    "REFERENCES `app_function_invocations`(`invocationId`) " +
                    "ON UPDATE NO ACTION ON DELETE CASCADE)",
            )
            database.execSQL(
                "CREATE INDEX IF NOT EXISTS " +
                    "`index_app_function_invocation_inputs_invocationId` " +
                    "ON `app_function_invocation_inputs` (`invocationId`)",
            )
            database.execSQL(
                "CREATE TABLE IF NOT EXISTS `app_function_invocation_todos` (" +
                    "`invocationId` TEXT NOT NULL, " +
                    "`ordinal` INTEGER NOT NULL, " +
                    "`todoId` TEXT NOT NULL, " +
                    "`description` TEXT NOT NULL, " +
                    "`dueDate` TEXT NOT NULL, " +
                    "`completed` INTEGER NOT NULL, " +
                    "PRIMARY KEY(`invocationId`, `ordinal`), " +
                    "FOREIGN KEY(`invocationId`) " +
                    "REFERENCES `app_function_invocations`(`invocationId`) " +
                    "ON UPDATE NO ACTION ON DELETE CASCADE)",
            )
            database.execSQL(
                "CREATE INDEX IF NOT EXISTS " +
                    "`index_app_function_invocation_todos_invocationId` " +
                    "ON `app_function_invocation_todos` (`invocationId`)",
            )
        }

        fun open(
            context: Context,
            name: String = DEFAULT_NAME,
        ): TodoDatabase = Room.databaseBuilder(
            context.applicationContext,
            TodoDatabase::class.java,
            name,
        ).addMigrations(MIGRATION_1_2)
            .build()
    }
}
