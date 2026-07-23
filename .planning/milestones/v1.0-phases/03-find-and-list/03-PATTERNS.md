# Phase 3: Find and List - Pattern Map

**Mapped:** 2026-07-21
**Files analyzed:** 14 new/modified files
**Analogs found:** 13 / 14

## File Classification

| New/Modified File | Role | Data Flow | Closest Analog | Match Quality |
|---|---|---|---|---|
| `app/src/main/java/io/github/ole/todo/data/local/TodoDao.kt` | store | request-response / read | same file, `observeAll` and bound ID queries | exact |
| `app/src/main/java/io/github/ole/todo/domain/Todo.kt` | model | event-driven | same file, mutation event model | exact |
| `app/src/main/java/io/github/ole/todo/domain/TodoSearchText.kt` | utility | transform | `TodoDate.kt` | role-match |
| `app/src/main/java/io/github/ole/todo/domain/TodoRepository.kt` | service | request-response / event-driven | same file, create and mutation methods | exact |
| `app/src/main/java/io/github/ole/todo/appfunctions/TodoQueryResult.kt` | model | transform / request-response | `TodoFunctionResult.kt` | exact |
| `app/src/main/java/io/github/ole/todo/appfunctions/BaseTodoAppFunctionService.kt` | provider | request-response | same file, create/reschedule functions | exact |
| `app/src/main/java/io/github/ole/todo/ui/TodoViewModel.kt` | store | event-driven | same file, mutation-effect collector | exact |
| `app/src/main/java/io/github/ole/todo/ui/TodoScreen.kt` | component | event-driven | same file, mutation snackbar effect | exact |
| `app/src/main/res/values/strings.xml` | config | transform | same file, Agent mutation messages | exact |
| `app/src/test/java/io/github/ole/todo/domain/TodoSearchTextTest.kt` | test | transform | `TodoDateTest.kt` | role-match |
| `app/src/test/java/io/github/ole/todo/domain/TodoQueryRepositoryTest.kt` | test | request-response / CRUD | `TodoMutationPersistenceTest.kt` | role-match |
| `app/src/test/java/io/github/ole/todo/appfunctions/QueryTodoAppFunctionTest.kt` | test | request-response | `ManageTodoAppFunctionTest.kt` | exact |
| `app/src/test/java/io/github/ole/todo/appfunctions/TodoQueryReactiveTest.kt` | test | event-driven | `TodoMutationReactiveTest.kt` | exact |
| `app/src/androidTest/java/io/github/ole/todo/ui/TodoManagementScreenTest.kt` | test | event-driven | same file, Agent mutation UI test and fake DAO | exact |

`TodoFunctionResult.kt` is a reuse dependency, not a proposed edit: both query functions should map each domain `Todo` through its existing `toFunctionResult()` extension.

## Pattern Assignments

### `data/local/TodoDao.kt` (store, request-response/read)

**Analog:** `app/src/main/java/io/github/ole/todo/data/local/TodoDao.kt`

**Imports and declaration pattern** (lines 1-14):

```kotlin
import androidx.room.Dao
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface TodoDao {
    @Query("SELECT * FROM todos ORDER BY dueDate ASC, id ASC")
    fun observeAll(): Flow<List<TodoEntity>>
```

**Bound one-shot read pattern** (lines 22-23):

```kotlin
@Query("SELECT * FROM todos WHERE id = :todoId LIMIT 1")
suspend fun findById(todoId: String): TodoEntity?
```

Add two `suspend` list reads beside the existing reads. Preserve the canonical `ORDER BY dueDate ASC, id ASC`; use a bound `:exclusiveDate` with `completed = 0 AND dueDate < :exclusiveDate`. The search candidate read should return every row in canonical order and must not use `LIKE` or `NOCASE`.

---

### `domain/Todo.kt` (model, event-driven)

**Analog:** `app/src/main/java/io/github/ole/todo/domain/Todo.kt`

**Closed operation plus event payload pattern** (lines 20-35):

```kotlin
enum class TodoMutationOperation {
    COMPLETE,
    RESCHEDULE,
    DELETE,
}

data class TodoMutationEvent(
    val operation: TodoMutationOperation,
    val todo: Todo,
    val origin: TodoMutationOrigin,
)
```

Model query feedback as closed operations/outcomes carrying only the function identity, count, or invalid-input category. Do not carry the raw query/date or a Todo ID, because query feedback is input-free and must not drive row highlighting.

---

### `domain/TodoSearchText.kt` (utility, transform)

**Closest analog:** `app/src/main/java/io/github/ole/todo/domain/TodoDate.kt`

**Small domain boundary utility pattern** (lines 19-42):

```kotlin
@JvmInline
value class TodoDate private constructor(val value: LocalDate) {
    companion object {
        fun parse(raw: String): TodoDate {
            if (!EXACT_ISO_DATE.matches(raw)) {
                throw InvalidDueDate()
            }
            return try {
                TodoDate(LocalDate.parse(raw, FORMATTER))
            } catch (error: DateTimeParseException) {
                throw InvalidDueDate(error)
            }
        }
    }
}
```

There is no existing Unicode matcher analog. Keep this as a package-internal domain utility, but use the researched platform implementation: `Normalizer2.getNFCInstance()`, `CaseMap.fold()`, then `NFC -> full fold -> NFC -> String.contains`. Do not use locale-sensitive lowercase, compatibility normalization, mark stripping, regex, or SQL wildcard matching.

---

### `domain/TodoRepository.kt` (service, request-response/event-driven)

**Analog:** `app/src/main/java/io/github/ole/todo/domain/TodoRepository.kt`

**Replay-zero stream pattern** (lines 16-26):

```kotlin
private val mutableMutationEvents = MutableSharedFlow<TodoMutationEvent>(
    replay = 0,
    extraBufferCapacity = 1,
)

val mutationEvents = mutableMutationEvents.asSharedFlow()
```

**Validate before DAO work** (lines 32-52):

```kotlin
val canonicalDescription = description.trim()
if (canonicalDescription.isBlank()) {
    throw InvalidDescription()
}

val canonicalDueDate = TodoDate.parse(dueDate)
// construct and persist only after validation
todoDao.create(todo.toEntity())
mutableCreatedEvents.emit(TodoCreatedEvent(todo.id, origin))
return todo
```

**Post-operation event and domain mapping pattern** (lines 55-67):

```kotlin
val completed = todoDao.completeById(todoId)?.toDomain() ?: throw TodoNotFound(todoId)
mutableMutationEvents.emit(
    TodoMutationEvent(
        operation = TodoMutationOperation.COMPLETE,
        todo = completed,
        origin = origin,
    ),
)
return completed
```

For `listTodosBefore`, parse with `TodoDate.parse` before the DAO call, map entities with `toDomain()`, then emit success(count). For `searchTodos`, trim only the ends, reject blank before any DAO access, filter the already ordered candidates with `TodoSearchText`, and emit success(count) after filtering. Emit sanitized invalid feedback immediately before rethrowing validation failures. Add a separate replay-0 query stream rather than overloading mutation events.

---

### `appfunctions/TodoQueryResult.kt` (model, transform/request-response)

**Analog:** `app/src/main/java/io/github/ole/todo/appfunctions/TodoFunctionResult.kt`

**Serializable DTO and mapping style** (lines 3-25):

```kotlin
import androidx.appfunctions.AppFunctionInstruction
import androidx.appfunctions.AppFunctionSerializable

@AppFunctionSerializable
@AppFunctionInstruction("A persisted Todo snapshot returned after creation or mutation.")
data class TodoFunctionResult(
    @param:AppFunctionInstruction("Opaque stable ID used to address this Todo.")
    val todoId: String,
    // ...
)

internal fun Todo.toFunctionResult(): TodoFunctionResult = TodoFunctionResult(
    todoId = id,
    description = description,
    dueDate = dueDate.toString(),
    completed = completed,
)
```

Create one public `@AppFunctionSerializable` wrapper with non-null `List<TodoFunctionResult>` and `Int count`. Follow the parameter-targeted instruction annotations. An internal `List<Todo>.toQueryResult()` helper may enforce `count = size`; do not duplicate snapshot conversion.

---

### `appfunctions/BaseTodoAppFunctionService.kt` (provider, request-response)

**Analog:** `app/src/main/java/io/github/ole/todo/appfunctions/BaseTodoAppFunctionService.kt`

**Provider declaration/dependency pattern** (lines 16-22):

```kotlin
@AppFunctionServiceEntryPoint(
    serviceName = "TodoAppFunctionService",
    appFunctionXmlFileName = "todo_app_functions",
)
abstract class BaseTodoAppFunctionService : AppFunctionService() {
    private val repository: TodoRepository
        get() = (application as TodoApplication).todoRepository
```

**Thin delegation and typed validation mapping** (lines 24-45):

```kotlin
@AppFunction
@AppFunctionInstruction("Creates one pending Todo. ...")
suspend fun createTodo(...): TodoFunctionResult = try {
    repository.createTodo(
        description = description,
        dueDate = dueDate,
        origin = TodoCreationOrigin.APP_FUNCTION,
    ).toFunctionResult()
} catch (error: TodoValidationException) {
    throw AppFunctionInvalidArgumentException(
        error.message ?: "Invalid Todo input",
    )
}
```

Add both functions to this same global entry point. Keep validation and matching in the repository; the service only delegates, maps snapshots to `TodoQueryResult`, and translates `TodoValidationException` to `AppFunctionInvalidArgumentException`. Metadata must state exclusive/pending deadline semantics, literal Unicode partial search, both completion states, full snapshot fields, ordering, and empty success. No new component, permission, or authentication path is needed.

---

### `ui/TodoViewModel.kt` (store, event-driven)

**Analog:** `app/src/main/java/io/github/ole/todo/ui/TodoViewModel.kt`

**Sequential acknowledged effect pattern** (lines 103-125):

```kotlin
repository.mutationEvents
    .filter { it.origin == TodoMutationOrigin.APP_FUNCTION }
    .collect { event ->
        // wait until durable UI state reflects the mutation
        agentMutationEffect.value = AgentMutationEffect(event.operation, event.todo)
        agentMutationEffect.first { it == null }
    }
```

**Conditional consumption pattern** (lines 179-183):

```kotlin
fun consumeAgentMutationEffect(effect: AgentMutationEffect) {
    if (agentMutationEffect.value == effect) {
        agentMutationEffect.value = null
    }
}
```

Add an `AgentQueryEffect?` to UI state, collect query events sequentially, expose one effect at a time, and wait for screen acknowledgement before advancing. Unlike mutation handling, do not wait for Todo-row state and never assign `agentHighlightedTodoId`.

---

### `ui/TodoScreen.kt` and `res/values/strings.xml` (component/config, event-driven/transform)

**Analogs:** `TodoScreen.kt` and `strings.xml`

**Accessible single-host snackbar pattern** (`TodoScreen.kt` lines 98-125):

```kotlin
LaunchedEffect(state.agentMutationEffect) {
    val effect = state.agentMutationEffect ?: return@LaunchedEffect
    val message = when (effect.operation) {
        TodoMutationOperation.COMPLETE -> checkNotNull(agentCompletedMessage)
        TodoMutationOperation.RESCHEDULE -> checkNotNull(agentRescheduledMessage)
        TodoMutationOperation.DELETE -> checkNotNull(agentDeletedMessage)
    }
    snackbarHostState.showSnackbar(message)
    viewModel.consumeAgentMutationEffect(effect)
}

SnackbarHost(
    hostState = snackbarHostState,
    modifier = Modifier.semantics { liveRegion = LiveRegionMode.Polite },
)
```

**Resource formatting pattern** (`strings.xml` lines 44-46):

```xml
<string name="agent_completed_todo">Agent completed %1$s</string>
<string name="agent_rescheduled_todo">Agent rescheduled %1$s</string>
<string name="agent_deleted_todo">Agent deleted %1$s</string>
```

Use the existing single `SnackbarHostState` and polite live region. Resolve messages from resources, call `showSnackbar`, then acknowledge. Success strings name `searchTodos`/deadline query and format only the count; invalid strings name the function and actionable input category. Do not interpolate query/date text and do not pass the effect into `GroupedTodoList` or card/highlight logic.

---

### `domain/TodoSearchTextTest.kt` (test, transform)

**Analog:** `app/src/test/java/io/github/ole/todo/domain/TodoDateTest.kt`

**Compact table-driven domain test style** (lines 15-33):

```kotlin
@Test
fun `parse rejects malformed and non-padded dates`() {
    listOf(
        "",
        "2026-7-21",
        "2026/07/21",
    ).forEach { raw ->
        assertThrows(InvalidDueDate::class.java) { TodoDate.parse(raw) }
    }
}
```

Use named JUnit tests and compact case tables for ASCII/non-ASCII case pairs, `Straße`/`STRASSE`, canonical equivalence both directions, accent sensitivity, `%`/`_`/backslash, and exact internal whitespace. For locale independence, change the default locale in `try` and restore it in `finally`.

---

### `domain/TodoQueryRepositoryTest.kt` (test, request-response/CRUD)

**Closest analog:** `app/src/androidTest/java/io/github/ole/todo/data/TodoMutationPersistenceTest.kt`

**Real database repository fixture pattern** (lines 35-66):

```kotlin
val databaseName = newDatabaseName()
val firstDatabase = TodoDatabase.open(context, databaseName)
try {
    val ids = listOf("target-id", "untouched-id").iterator()
    val repository = TodoRepository(firstDatabase.todoDao()) { ids.next() }
    // seed through repository and assert domain results
} finally {
    firstDatabase.close()
}
```

The new file belongs in host tests and should adapt this pattern to Robolectric SDK 36 (matching the App Function tests), clearing/closing Room in setup/teardown. Seed stable IDs, assert exclusive deadline, pending-only behavior, both-state search, empty lists, duplicate descriptions, and due-date-then-ID ordering. A spy/fake DAO may supplement the real-Room tests solely to prove blank input performs no DAO read.

---

### `appfunctions/QueryTodoAppFunctionTest.kt` (test, request-response)

**Analog:** `app/src/test/java/io/github/ole/todo/appfunctions/ManageTodoAppFunctionTest.kt`

**Generated inventory and service fixture** (lines 32-43):

```kotlin
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36], application = TodoApplication::class)
class ManageTodoAppFunctionTest {
    private val application: TodoApplication = ApplicationProvider.getApplicationContext()
    private val inventory = `$BaseTodoAppFunctionService_AppFunctionInventory`()
    private lateinit var serviceController: ServiceController<TodoAppFunctionService>
```

**Execute through generated dispatch** (lines 161-176):

```kotlin
val metadata = requiredMetadata(functionId)
val builder = AppFunctionData.Builder(metadata.parameters, inventory.componentsMetadata)
values.forEach(builder::setString)
serviceController.get().onExecuteFunction(
    ExecuteAppFunctionRequest(application.packageName, functionId, builder.build()),
    CancellationSignal(),
) { response = it }
```

**Decode typed return data** (lines 184-197):

```kotlin
private fun success(response: ExecuteAppFunctionResponse): AppFunctionData =
    checkNotNull(
        (response as ExecuteAppFunctionResponse.Success).returnValue
            .getAppFunctionData(ExecuteAppFunctionResponse.Success.PROPERTY_RETURN_VALUE),
    )

private fun AppFunctionData.toResult() = TodoFunctionResult(
    todoId = checkNotNull(getStringOrNull("todoId")),
    description = checkNotNull(getStringOrNull("description")),
    dueDate = checkNotNull(getStringOrNull("dueDate")),
    completed = getBoolean("completed"),
)
```

Inspect both function metadata and the wrapper schema, including array item reference to `TodoFunctionResult`, required `todos`/`count`, and parameter descriptions. Execute the generated service, decode `getAppFunctionDataList("todos")`, and assert `count == todos.size`, full snapshots, order, empty wrapper, and typed invalid-argument errors.

---

### `appfunctions/TodoQueryReactiveTest.kt` (test, event-driven)

**Analog:** `app/src/test/java/io/github/ole/todo/appfunctions/TodoMutationReactiveTest.kt`

**Sequential collection pattern** (lines 43-68):

```kotlin
val dispatcher = UnconfinedTestDispatcher(testScheduler)
val events = async(dispatcher) { application.todoRepository.mutationEvents.take(3).toList() }

// invoke operations

val delivered = events.await()
assertEquals(expectedOperations, delivered.map { it.operation })
```

**Replay-zero assertion** (lines 102-111):

```kotlin
application.todoRepository.completeTodo(todo.id, TodoMutationOrigin.APP_FUNCTION)
val replayed = withTimeoutOrNull(1) { application.todoRepository.mutationEvents.first() }
assertNull(replayed)
```

Cover success and invalid events, input sanitization, sequential back-to-back delivery, post-result counts, and replay zero. Assert event values cannot expose raw query/date input.

---

### `androidTest/.../TodoManagementScreenTest.kt` (test, event-driven)

**Analog:** same file

**App Function-origin UI trigger/assertion** (lines 257-283):

```kotlin
val repository = TodoRepository(dao)
setTodoContent(repository)

runBlocking {
    repository.changeTodoDueDate(
        "completed-agent-id",
        "2026-07-25",
        TodoMutationOrigin.APP_FUNCTION,
    )
}

composeRule.waitUntil(timeoutMillis = 10_000) {
    composeRule.onAllNodes(hasText("Agent rescheduled Agent target"))
        .fetchSemanticsNodes().isNotEmpty()
}
```

**Fake DAO ordering pattern** (lines 299-331):

```kotlin
private class FakeTodoDao(initial: List<TodoEntity>) : TodoDao {
    private val rows = MutableStateFlow(initial.sortedWith(ENTITY_ORDER))
    override fun observeAll(): Flow<List<TodoEntity>> = rows
    // ...
}

private val ENTITY_ORDER = compareBy<TodoEntity>({ it.dueDate }, { it.id })
```

Extend the fake with both new suspend reads in canonical order. Add success/invalid snackbar tests, sequential delivery, recreation non-replay, no query/date echo, and explicit assertions that row tags/highlighting/expanded state do not change.

## Shared Patterns

### Deterministic Room Ordering

**Source:** `TodoDao.kt` lines 13-14  
**Apply to:** DAO reads, repository tests, UI fake

```kotlin
@Query("SELECT * FROM todos ORDER BY dueDate ASC, id ASC")
fun observeAll(): Flow<List<TodoEntity>>
```

Database/fake ordering is due date then stable ID. Repository filtering preserves this order; service and UI do not sort.

### Strict Date Validation and Typed Errors

**Sources:** `TodoDate.kt` lines 25-42; `BaseTodoAppFunctionService.kt` lines 41-45  
**Apply to:** deadline repository method and both service functions

```kotlin
val canonicalDueDate = TodoDate.parse(dueDate)
```

```kotlin
catch (error: TodoValidationException) {
    throw AppFunctionInvalidArgumentException(error.message ?: "Invalid Todo input")
}
```

Domain validates; provider translates. Invalid input must be rejected before storage access.

### Transport Mapping

**Source:** `TodoFunctionResult.kt` lines 20-25  
**Apply to:** both query responses

```kotlin
internal fun Todo.toFunctionResult(): TodoFunctionResult = TodoFunctionResult(
    todoId = id,
    description = description,
    dueDate = dueDate.toString(),
    completed = completed,
)
```

### Live-only Sequential Feedback

**Sources:** `TodoRepository.kt` lines 20-26; `TodoViewModel.kt` lines 103-125; `TodoScreen.kt` lines 107-125  
**Apply to:** repository events, ViewModel effects, query snackbar

Use `MutableSharedFlow(replay = 0)`, collect (not `collectLatest`) for sequential events, wait for effect acknowledgement, then show through the existing polite snackbar host. Query effects contain no Todo ID or raw input and never enter persistence/saved state.

### Authentication / Authorization Boundary

The existing `@AppFunctionServiceEntryPoint` is the only provider boundary. Phase 3 adds functions to it and does not add exported components, routes, permissions, or custom auth logic.

## No Analog Found

| File | Role | Data Flow | Reason / Research Pattern |
|---|---|---|---|
| `domain/TodoSearchText.kt` | utility | transform | No Unicode search helper exists. Use Android ICU `Normalizer2` + `CaseMap.fold()` per `03-RESEARCH.md`. |

## Metadata

**Analog search scope:** `app/src/main`, `app/src/test`, `app/src/androidTest`  
**Files scanned:** 32 source/resource files; 13 closest analog files read  
**Pattern extraction date:** 2026-07-21
