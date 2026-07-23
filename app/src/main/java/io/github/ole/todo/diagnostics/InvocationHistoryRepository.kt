package io.github.ole.todo.diagnostics

import io.github.ole.todo.data.local.InvocationAggregateEntity
import io.github.ole.todo.data.local.InvocationDao
import io.github.ole.todo.data.local.InvocationEntity
import io.github.ole.todo.data.local.InvocationInputEntity
import io.github.ole.todo.data.local.InvocationResultTodoEntity
import io.github.ole.todo.data.local.InvocationWithDetails
import java.util.UUID
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

class InvocationHistoryRepository(
    private val invocationDao: InvocationDao,
    private val idFactory: () -> String = { UUID.randomUUID().toString() },
    private val clockMillis: () -> Long = System::currentTimeMillis,
    private val auditWriteFault: AuditWriteFault = AuditWriteFault.None,
) {
    fun beginInvocation(
        function: InvocationFunction,
        inputs: List<InvocationInput>,
    ): InvocationDraft = InvocationDraft(
        invocationId = idFactory(),
        function = function,
        capturedAtMillis = clockMillis(),
        inputs = inputs.toList(),
    )

    suspend fun recordSuccess(
        draft: InvocationDraft,
        resultTodos: List<InvocationTodo>,
        resultCount: Int? = null,
    ) {
        record(
            draft = draft,
            status = InvocationStatus.SUCCESS,
            resultTodos = resultTodos,
            resultCount = resultCount,
            errorCategory = null,
            errorMessage = null,
        )
    }

    suspend fun recordFailure(
        draft: InvocationDraft,
        errorCategory: InvocationErrorCategory,
        errorMessage: String,
    ) {
        record(
            draft = draft,
            status = InvocationStatus.FAILURE,
            resultTodos = emptyList(),
            resultCount = null,
            errorCategory = errorCategory,
            errorMessage = errorMessage,
        )
    }

    fun observeNewestFirst(): Flow<List<InvocationRecord>> =
        invocationDao.observeNewestFirst().map { aggregates -> aggregates.map(::toDomain) }

    private suspend fun record(
        draft: InvocationDraft,
        status: InvocationStatus,
        resultTodos: List<InvocationTodo>,
        resultCount: Int?,
        errorCategory: InvocationErrorCategory?,
        errorMessage: String?,
    ) {
        auditWriteFault.beforeWrite(draft.function, status)
        invocationDao.record(
            InvocationAggregateEntity(
                invocation = InvocationEntity(
                    invocationId = draft.invocationId,
                    functionName = draft.function.functionName,
                    status = status.name,
                    capturedAtMillis = draft.capturedAtMillis,
                    errorCategory = errorCategory?.name,
                    errorMessage = errorMessage,
                    resultCount = resultCount,
                ),
                inputs = draft.inputs.mapIndexed { ordinal, input ->
                    InvocationInputEntity(
                        invocationId = draft.invocationId,
                        ordinal = ordinal,
                        name = input.name,
                        value = input.value,
                    )
                },
                resultTodos = resultTodos.mapIndexed { ordinal, todo ->
                    InvocationResultTodoEntity(
                        invocationId = draft.invocationId,
                        ordinal = ordinal,
                        todoId = todo.todoId,
                        description = todo.description,
                        dueDate = todo.dueDate,
                        completed = todo.completed,
                    )
                },
            ),
        )
    }

    private fun toDomain(aggregate: InvocationWithDetails): InvocationRecord = InvocationRecord(
        invocationId = aggregate.invocation.invocationId,
        function = InvocationFunction.fromFunctionName(aggregate.invocation.functionName),
        status = InvocationStatus.valueOf(aggregate.invocation.status),
        capturedAtMillis = aggregate.invocation.capturedAtMillis,
        inputs = aggregate.inputs.sortedBy { it.ordinal }.map { input ->
            InvocationInput(name = input.name, value = input.value)
        },
        resultTodos = aggregate.resultTodos.sortedBy { it.ordinal }.map { todo ->
            InvocationTodo(
                todoId = todo.todoId,
                description = todo.description,
                dueDate = todo.dueDate,
                completed = todo.completed,
            )
        },
        resultCount = aggregate.invocation.resultCount,
        errorCategory = aggregate.invocation.errorCategory?.let(InvocationErrorCategory::valueOf),
        errorMessage = aggregate.invocation.errorMessage,
    )
}
