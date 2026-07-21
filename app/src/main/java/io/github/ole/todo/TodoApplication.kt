package io.github.ole.todo

import android.app.Application
import io.github.ole.todo.data.local.TodoDatabase
import io.github.ole.todo.domain.TodoRepository

class TodoApplication : Application() {
    val database: TodoDatabase by lazy(LazyThreadSafetyMode.SYNCHRONIZED) {
        TodoDatabase.open(this)
    }

    val todoRepository: TodoRepository by lazy(LazyThreadSafetyMode.SYNCHRONIZED) {
        TodoRepository(database.todoDao())
    }
}
