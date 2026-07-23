package io.github.ole.todo.diagnostics

fun interface AuditWriteFault {
    fun beforeWrite(
        function: InvocationFunction,
        status: InvocationStatus,
    )

    companion object {
        val None = AuditWriteFault { _, _ -> }
    }
}
