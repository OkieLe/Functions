package io.github.ole.todo.appfunctions

data class ContractField(
    val name: String,
    val type: String,
    val description: String,
)

data class ContractError(
    val category: String,
    val description: String,
)

data class ContractExampleValue(
    val name: String,
    val value: String,
)

data class ContractExample(
    val input: List<ContractExampleValue>,
    val abbreviatedResult: List<ContractExampleValue>,
)

data class FunctionContract(
    val name: String,
    val purpose: String,
    val signature: String,
    val parameters: List<ContractField>,
    val resultType: String,
    val resultDescription: String,
    val resultFields: List<ContractField>,
    val errors: List<ContractError>,
    val rules: List<String>,
    val example: ContractExample,
)

object TodoFunctionContract {
    const val OPAQUE_STABLE_ID_RULE =
        "Use the exact opaque stable Todo ID returned by createTodo, listTodosBefore, or " +
            "searchTodos; descriptions are not identifiers."
    const val ISO_CALENDAR_DATE_RULE =
        "Dates are calendar-only values in strict ISO YYYY-MM-DD format with no time or time zone."
    const val EXCLUSIVE_PENDING_DEADLINE_RULE =
        "The deadline is exclusive and only pending Todos with dueDate strictly before it are returned."
    const val COMPLETED_INCLUSIVE_LITERAL_SEARCH_RULE =
        "Search is a literal, case-insensitive partial-description match across pending and completed " +
            "Todos; it is accent-sensitive and locale-independent."

    const val DESCRIPTION_PARAMETER_DESCRIPTION =
        "Nonblank Todo description; leading and trailing whitespace is removed before persistence."
    const val TODO_ID_PARAMETER_DESCRIPTION =
        "Opaque stable Todo ID returned by createTodo, listTodosBefore, or searchTodos."
    const val DUE_DATE_PARAMETER_DESCRIPTION =
        "Valid calendar date in strict ISO YYYY-MM-DD format with no time or time zone."
    const val DEADLINE_PARAMETER_DESCRIPTION =
        "Exclusive calendar boundary in strict ISO YYYY-MM-DD format with no time or time zone."
    const val QUERY_PARAMETER_DESCRIPTION =
        "Nonblank literal partial-description query; only leading and trailing whitespace is ignored."

    const val TODO_RESULT_TYPE_DESCRIPTION =
        "A complete persisted Todo snapshot with its opaque stable ID, description, ISO calendar due " +
            "date, and completion state."
    const val TODO_ID_FIELD_DESCRIPTION =
        "Opaque stable ID used to address exactly this Todo in later mutation calls."
    const val DESCRIPTION_FIELD_DESCRIPTION = "The complete persisted Todo description."
    const val DUE_DATE_FIELD_DESCRIPTION =
        "Persisted calendar due date in strict ISO YYYY-MM-DD format."
    const val COMPLETED_FIELD_DESCRIPTION = "Whether the persisted Todo is completed."

    const val QUERY_RESULT_TYPE_DESCRIPTION =
        "A deterministic ordered Todo query result containing complete snapshots and their exact count."
    const val TODOS_FIELD_DESCRIPTION =
        "Full matching Todo snapshots in due-date-then-ID order; empty when nothing matches."
    const val COUNT_FIELD_DESCRIPTION =
        "Number of matching Todo snapshots; always equal to todos.size."

    const val CREATE_RESULT_DESCRIPTION =
        "The newly persisted complete Todo snapshot, including its opaque stable ID."
    const val COMPLETE_RESULT_DESCRIPTION =
        "The committed complete Todo snapshot with completed true and its opaque stable ID."
    const val DELETE_RESULT_DESCRIPTION =
        "The complete Todo snapshot captured immediately before deletion."
    const val CHANGE_DUE_DATE_RESULT_DESCRIPTION =
        "The committed complete Todo snapshot with its new due date and opaque stable ID."
    const val QUERY_RESULT_DESCRIPTION =
        "Complete matching Todo snapshots in due-date-then-ID order and their exact count."

    const val CREATE_INVALID_ARGUMENT_ERROR =
        "INVALID_ARGUMENT when description is blank or dueDate is not a valid strict ISO calendar date."
    const val TODO_NOT_FOUND_ERROR =
        "ELEMENT_NOT_FOUND when no Todo exists for the supplied opaque stable ID."
    const val CHANGE_DUE_DATE_INVALID_ARGUMENT_ERROR =
        "INVALID_ARGUMENT when dueDate is not a valid strict ISO calendar date."
    const val LIST_INVALID_ARGUMENT_ERROR =
        "INVALID_ARGUMENT when date is not a valid strict ISO calendar date."
    const val SEARCH_INVALID_ARGUMENT_ERROR =
        "INVALID_ARGUMENT when query is blank after trimming leading and trailing whitespace."

    const val CREATE_INSTRUCTION =
        "Use createTodo to persist one new pending Todo and receive its complete snapshot. " +
            "Duplicate descriptions are allowed. " + ISO_CALENDAR_DATE_RULE + " " +
            CREATE_INVALID_ARGUMENT_ERROR
    const val COMPLETE_INSTRUCTION =
        "Use completeTodo to mark exactly one Todo completed and receive its committed complete " +
            "snapshot; an already-completed Todo succeeds unchanged. " + OPAQUE_STABLE_ID_RULE + " " +
            TODO_NOT_FOUND_ERROR
    const val DELETE_INSTRUCTION =
        "Use deleteTodo to immediately delete exactly one Todo and receive the complete pre-deletion " +
            "snapshot; an authorized App Function call does not use the UI confirmation dialog. " +
            OPAQUE_STABLE_ID_RULE + " " + TODO_NOT_FOUND_ERROR
    const val CHANGE_DUE_DATE_INSTRUCTION =
        "Use changeTodoDueDate to change exactly one Todo calendar due date and receive its committed " +
            "complete snapshot; setting the same date succeeds unchanged. " + OPAQUE_STABLE_ID_RULE + " " +
            ISO_CALENDAR_DATE_RULE + " " + TODO_NOT_FOUND_ERROR + " " +
            CHANGE_DUE_DATE_INVALID_ARGUMENT_ERROR
    const val LIST_BEFORE_INSTRUCTION =
        "Lists pending Todos due strictly before an exclusive calendar deadline. Use listTodosBefore " +
            "to recover full Todo details including stable IDs in due date then ID order; no matches " +
            "is a successful empty result. " + ISO_CALENDAR_DATE_RULE + " " +
            EXCLUSIVE_PENDING_DEADLINE_RULE + " " + LIST_INVALID_ARGUMENT_ERROR
    const val SEARCH_INSTRUCTION =
        "Searches pending and completed Todos by literal Unicode-aware partial description. Use " +
            "searchTodos to recover full Todo details including stable IDs in due date then ID order; " +
            "no matches is a successful empty result. " + COMPLETED_INCLUSIVE_LITERAL_SEARCH_RULE +
            " " + SEARCH_INVALID_ARGUMENT_ERROR

    val todoResultFields = listOf(
        ContractField("todoId", "String", TODO_ID_FIELD_DESCRIPTION),
        ContractField("description", "String", DESCRIPTION_FIELD_DESCRIPTION),
        ContractField("dueDate", "String", DUE_DATE_FIELD_DESCRIPTION),
        ContractField("completed", "Boolean", COMPLETED_FIELD_DESCRIPTION),
    )

    val queryResultFields = listOf(
        ContractField("todos", "List<TodoFunctionResult>", TODOS_FIELD_DESCRIPTION),
        ContractField("count", "Int", COUNT_FIELD_DESCRIPTION),
    )

    private val todoIdParameter = ContractField("todoId", "String", TODO_ID_PARAMETER_DESCRIPTION)
    private val dueDateParameter = ContractField("dueDate", "String", DUE_DATE_PARAMETER_DESCRIPTION)
    private val todoNotFound = ContractError("ELEMENT_NOT_FOUND", TODO_NOT_FOUND_ERROR)

    val functions: List<FunctionContract> = listOf(
        FunctionContract(
            name = "createTodo",
            purpose = CREATE_INSTRUCTION,
            signature = "createTodo(description: String, dueDate: String): TodoFunctionResult",
            parameters = listOf(
                ContractField("description", "String", DESCRIPTION_PARAMETER_DESCRIPTION),
                dueDateParameter,
            ),
            resultType = "TodoFunctionResult",
            resultDescription = CREATE_RESULT_DESCRIPTION,
            resultFields = todoResultFields,
            errors = listOf(ContractError("INVALID_ARGUMENT", CREATE_INVALID_ARGUMENT_ERROR)),
            rules = listOf(ISO_CALENDAR_DATE_RULE),
            example = todoExample(
                input = listOf("description" to "Buy milk", "dueDate" to "2026-08-04"),
                completed = "false",
            ),
        ),
        FunctionContract(
            name = "completeTodo",
            purpose = COMPLETE_INSTRUCTION,
            signature = "completeTodo(todoId: String): TodoFunctionResult",
            parameters = listOf(todoIdParameter),
            resultType = "TodoFunctionResult",
            resultDescription = COMPLETE_RESULT_DESCRIPTION,
            resultFields = todoResultFields,
            errors = listOf(todoNotFound),
            rules = listOf(OPAQUE_STABLE_ID_RULE),
            example = todoExample(listOf("todoId" to "todo_7f2a"), completed = "true"),
        ),
        FunctionContract(
            name = "deleteTodo",
            purpose = DELETE_INSTRUCTION,
            signature = "deleteTodo(todoId: String): TodoFunctionResult",
            parameters = listOf(todoIdParameter),
            resultType = "TodoFunctionResult",
            resultDescription = DELETE_RESULT_DESCRIPTION,
            resultFields = todoResultFields,
            errors = listOf(todoNotFound),
            rules = listOf(OPAQUE_STABLE_ID_RULE),
            example = todoExample(listOf("todoId" to "todo_7f2a"), completed = "false"),
        ),
        FunctionContract(
            name = "changeTodoDueDate",
            purpose = CHANGE_DUE_DATE_INSTRUCTION,
            signature =
                "changeTodoDueDate(todoId: String, dueDate: String): TodoFunctionResult",
            parameters = listOf(todoIdParameter, dueDateParameter),
            resultType = "TodoFunctionResult",
            resultDescription = CHANGE_DUE_DATE_RESULT_DESCRIPTION,
            resultFields = todoResultFields,
            errors = listOf(
                todoNotFound,
                ContractError("INVALID_ARGUMENT", CHANGE_DUE_DATE_INVALID_ARGUMENT_ERROR),
            ),
            rules = listOf(OPAQUE_STABLE_ID_RULE, ISO_CALENDAR_DATE_RULE),
            example = todoExample(
                listOf("todoId" to "todo_7f2a", "dueDate" to "2026-08-10"),
                completed = "false",
            ),
        ),
        FunctionContract(
            name = "listTodosBefore",
            purpose = LIST_BEFORE_INSTRUCTION,
            signature = "listTodosBefore(date: String): TodoQueryResult",
            parameters = listOf(ContractField("date", "String", DEADLINE_PARAMETER_DESCRIPTION)),
            resultType = "TodoQueryResult",
            resultDescription = QUERY_RESULT_DESCRIPTION,
            resultFields = queryResultFields,
            errors = listOf(ContractError("INVALID_ARGUMENT", LIST_INVALID_ARGUMENT_ERROR)),
            rules = listOf(ISO_CALENDAR_DATE_RULE, EXCLUSIVE_PENDING_DEADLINE_RULE),
            example = queryExample("date", "2026-08-10"),
        ),
        FunctionContract(
            name = "searchTodos",
            purpose = SEARCH_INSTRUCTION,
            signature = "searchTodos(query: String): TodoQueryResult",
            parameters = listOf(ContractField("query", "String", QUERY_PARAMETER_DESCRIPTION)),
            resultType = "TodoQueryResult",
            resultDescription = QUERY_RESULT_DESCRIPTION,
            resultFields = queryResultFields,
            errors = listOf(ContractError("INVALID_ARGUMENT", SEARCH_INVALID_ARGUMENT_ERROR)),
            rules = listOf(COMPLETED_INCLUSIVE_LITERAL_SEARCH_RULE),
            example = queryExample("query", "milk"),
        ),
    )

    private fun todoExample(
        input: List<Pair<String, String>>,
        completed: String,
    ) = ContractExample(
        input = input.map { ContractExampleValue(it.first, it.second) },
        abbreviatedResult = listOf(
            ContractExampleValue("todoId", "todo_7f2a"),
            ContractExampleValue("description", "Buy milk"),
            ContractExampleValue("dueDate", "2026-08-04"),
            ContractExampleValue("completed", completed),
        ),
    )

    private fun queryExample(name: String, value: String) = ContractExample(
        input = listOf(ContractExampleValue(name, value)),
        abbreviatedResult = listOf(
            ContractExampleValue("todos", "[{todoId: todo_7f2a, ...}]"),
            ContractExampleValue("count", "1"),
        ),
    )
}
