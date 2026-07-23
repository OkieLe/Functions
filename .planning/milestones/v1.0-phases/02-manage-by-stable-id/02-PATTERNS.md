# Phase 2: Manage by Stable ID - Pattern Map

**Mapped:** 2026-07-21
**Files analyzed:** 14 new/modified files
**Analog families found:** 5 / 5

## Scope Extracted from Context and Research

Phase 2 primarily extends existing files. The only optional production extraction is `TodoIdSheet.kt`; keeping it private in `TodoScreen.kt` is also consistent with the current small-screen structure. Research explicitly identifies four Wave 0 test files and two existing tests/fakes that must change.

Generated KSP inventory, dispatcher, XML, and serializable factories are verification outputs, not edit targets. The Room schema stays at version 1 because `TodoEntity` already contains stable ID, due date, and completion state.

## File Classification

| New/Modified File | Change | Role | Data Flow | Closest Existing Analog | Match Quality |
|---|---|---|---|---|---|
| `app/src/main/java/io/github/ole/todo/data/local/TodoDao.kt` | modify | store/provider | transactional CRUD + streaming | same file, create transaction and ordered `Flow` | exact extension |
| `app/src/main/java/io/github/ole/todo/domain/Todo.kt` | modify | model | event-driven + error transform | same file, creation origin/event and validation error | exact extension |
| `app/src/main/java/io/github/ole/todo/domain/TodoRepository.kt` | modify | service | CRUD + streaming + event-driven | same file, validated create followed by replay-0 event | exact extension |
| `app/src/main/java/io/github/ole/todo/ui/TodoViewModel.kt` | modify | controller/store | streaming + event-driven | same file, combined Room state and stable-ID highlight | exact extension |
| `app/src/main/java/io/github/ole/todo/ui/TodoScreen.kt` | modify | component | event-driven presentation | same file, grouped keyed list, scroll, highlight, sheet host | exact extension |
| `app/src/main/java/io/github/ole/todo/ui/TodoIdSheet.kt` | optional create | component | request-response + clipboard | `AddTodoSheet.kt` modal/accessibility structure | role/data-flow match |
| `app/src/main/java/io/github/ole/todo/appfunctions/BaseTodoAppFunctionService.kt` | modify | service/provider | request-response + CRUD | same file, thin annotated create boundary | exact extension |
| `app/src/main/java/io/github/ole/todo/appfunctions/TodoFunctionResult.kt` | modify if wording/generalization is needed | transport model | transform | same file, `Todo` to serializable DTO mapper | exact extension |
| `app/src/main/res/values/strings.xml` | modify | config/resource | presentation transform | existing Phase 1 string-resource usage in `TodoScreen.kt` and `AddTodoSheet.kt` | exact extension |
| `app/src/androidTest/java/io/github/ole/todo/data/TodoMutationPersistenceTest.kt` | create | test | transactional CRUD | `TodoPersistenceTest.kt` | exact role/data-flow |
| `app/src/androidTest/java/io/github/ole/todo/ui/TodoManagementScreenTest.kt` | create | test | event-driven UI | `TodoScreenTest.kt` | exact role/data-flow |
| `app/src/test/java/io/github/ole/todo/appfunctions/ManageTodoAppFunctionTest.kt` | create | test | generated request-response | `CreateTodoAppFunctionTest.kt` | exact role/data-flow |
| `app/src/test/java/io/github/ole/todo/appfunctions/TodoMutationReactiveTest.kt` | create | test | streaming + event-driven | `CreateTodoReactiveTest.kt` | exact role/data-flow |
| `app/src/test/java/io/github/ole/todo/appfunctions/CreateTodoAppFunctionTest.kt` and `app/src/androidTest/java/io/github/ole/todo/ui/TodoScreenTest.kt` | modify | tests/test fake | generated contract + in-memory CRUD | their current metadata assertion and `FakeTodoDao` | exact extension |

## Five Strongest Analog Families

### 1. Atomic persistence and domain mutation seam

**Applies to:** `TodoDao.kt`, `Todo.kt`, `TodoRepository.kt`, `TodoMutationPersistenceTest.kt`

The current DAO establishes Room annotations, deterministic ordering, and a default-interface transaction wrapper:

**Source:** `app/src/main/java/io/github/ole/todo/data/local/TodoDao.kt:3-24`

```kotlin
import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction
import kotlinx.coroutines.flow.Flow

@Dao
interface TodoDao {
    @Query("SELECT * FROM todos ORDER BY dueDate ASC, id ASC")
    fun observeAll(): Flow<List<TodoEntity>>

    @Insert(onConflict = OnConflictStrategy.ABORT)
    suspend fun insert(todo: TodoEntity)

    @Transaction
    suspend fun create(todo: TodoEntity) {
        insert(todo)
    }
}
```

Copy this shape for `findById`, update/delete primitives returning affected-row counts, and `@Transaction` default methods. Each transaction must select by `id`, return `null` before any write for a missing row, skip the write on an idempotent value, and return the exact updated or pre-delete entity. Keep `observeAll()` as the authoritative ordered stream.

The repository owns validation, domain conversion, origin, and post-commit event emission:

**Source:** `app/src/main/java/io/github/ole/todo/domain/TodoRepository.kt:12-25,27-47`

```kotlin
class TodoRepository(
    private val todoDao: TodoDao,
    private val idFactory: () -> String = { UUID.randomUUID().toString() },
) {
    private val mutableCreatedEvents = MutableSharedFlow<TodoCreatedEvent>(
        replay = 0,
        extraBufferCapacity = 1,
    )

    val createdEvents = mutableCreatedEvents.asSharedFlow()

    fun observeTodos(): Flow<List<Todo>> = todoDao.observeAll().map { entities ->
        entities.map { it.toDomain() }
    }

    suspend fun createTodo(
        description: String,
        dueDate: String,
        origin: TodoCreationOrigin = TodoCreationOrigin.USER,
    ): Todo {
        val canonicalDueDate = TodoDate.parse(dueDate)
        // construct and persist
        todoDao.create(todo.toEntity())
        mutableCreatedEvents.emit(TodoCreatedEvent(todo.id, origin))
        return todo
    }
}
```

For Phase 2, generalize origin/event naming to mutations (operation + returned snapshot is the useful payload). Parse reschedule dates before invoking the DAO. Translate DAO `null` to a domain `TodoNotFound(todoId)`. Emit only after the transaction returns successfully, including idempotent successful Agent calls, and keep `replay = 0`.

The existing model co-locates the domain row with origin/event types:

**Source:** `app/src/main/java/io/github/ole/todo/domain/Todo.kt:3-20`

```kotlin
data class Todo(
    val id: String,
    val description: String,
    val dueDate: TodoDate,
    val completed: Boolean,
)

enum class TodoCreationOrigin { USER, APP_FUNCTION }

data class TodoCreatedEvent(
    val todoId: String,
    val origin: TodoCreationOrigin,
)
```

Preserve the small value/event style. A mutation event should carry stable ID, origin, operation kind, and enough committed/deleted snapshot data for snackbar text and postcondition correlation. Do not add origin or effect fields to `TodoEntity`.

Persistence-test fixture/lifecycle pattern:

**Source:** `app/src/androidTest/java/io/github/ole/todo/data/TodoPersistenceTest.kt:22-35,103-125`

```kotlin
@RunWith(AndroidJUnit4::class)
class TodoPersistenceTest {
    private lateinit var context: Context
    private val databaseNames = mutableSetOf<String>()

    @After
    fun tearDown() {
        databaseNames.forEach(context::deleteDatabase)
    }

    private fun withDatabase(block: suspend (TodoDatabase) -> Unit) = runBlocking {
        val database = TodoDatabase.open(context, newDatabaseName())
        try {
            block(database)
        } finally {
            database.close()
        }
    }
}
```

Use a real file-backed Room database for exact-row, idempotence, invalid-date preservation, affected-row safety, and persistence assertions. Assert the untouched row as well as the returned row.

### 2. Reactive ViewModel and stable-ID UI effect orchestration

**Applies to:** `TodoViewModel.kt`, `TodoScreen.kt`, `TodoMutationReactiveTest.kt`

The current ViewModel combines durable Room state with transient in-memory presentation state:

**Source:** `app/src/main/java/io/github/ole/todo/ui/TodoViewModel.kt:35-73`

```kotlin
class TodoViewModel(
    private val repository: TodoRepository,
) : ViewModel() {
    private val agentHighlightedTodoId = MutableStateFlow<String?>(null)

    private val todoPresentation = combine(
        repository.observeTodos(),
        agentHighlightedTodoId,
    ) { todos, highlightedId ->
        TodoPresentation(todos, highlightedId)
    }

    val uiState: StateFlow<TodoUiState> = combine(/* ... */) { /* ... */ }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000),
            initialValue = TodoUiState(),
        )
}
```

The existing Agent correlation waits for the Room row before presenting the stable ID:

**Source:** `app/src/main/java/io/github/ole/todo/ui/TodoViewModel.kt:75-85,126-135`

```kotlin
viewModelScope.launch {
    repository.createdEvents
        .filter { it.origin == TodoCreationOrigin.APP_FUNCTION }
        .collectLatest { event ->
            repository.observeTodos().first { todos ->
                todos.any { todo -> todo.id == event.todoId }
            }
            agentHighlightedTodoId.value = event.todoId
        }
}

fun consumeAgentHighlight(id: String) {
    if (agentHighlightedTodoId.value == id) {
        agentHighlightedTodoId.value = null
    }
}
```

Retain postcondition waiting but replace `collectLatest` for mutation proof with sequential `collect`, since later calls must not cancel earlier snackbar/scroll/highlight evidence. Completion waits for matching `completed = true`; reschedule waits for the expected due date; delete waits for the ID to disappear. Consumable effects remain memory-only and stable-ID correlated.

The reactive test proves both a live event and replay-0 behavior:

**Source:** `app/src/test/java/io/github/ole/todo/appfunctions/CreateTodoReactiveTest.kt:47-69,72-85`

```kotlin
val createdEvent = async(collectorDispatcher) {
    application.todoRepository.createdEvents.first()
}
val persistedRow = async(collectorDispatcher) {
    application.todoRepository.observeTodos().first { it.isNotEmpty() }.single()
}

val row = persistedRow.await()
val event = createdEvent.await()
assertEquals(result.todoId, row.id)
assertEquals(result.todoId, event.todoId)
assertEquals(TodoCreationOrigin.APP_FUNCTION, event.origin)

val replayed = withTimeoutOrNull(1) {
    application.todoRepository.createdEvents.first()
}
assertNull(replayed)
```

Extend this pattern per operation and add a back-to-back operation test so sequential delivery is enforced.

### 3. Grouped keyed Compose list and Material interaction surfaces

**Applies to:** `TodoScreen.kt`, optional `TodoIdSheet.kt`, `strings.xml`, `TodoManagementScreenTest.kt`

The screen owns the `LazyListState`, transient sheet visibility, and durable-state-driven scroll:

**Source:** `app/src/main/java/io/github/ole/todo/ui/TodoScreen.kt:58-71,73-130`

```kotlin
val state by viewModel.uiState.collectAsStateWithLifecycle()
val listState = rememberLazyListState()
var showAddSheet by remember { mutableStateOf(false) }

LaunchedEffect(state.createdTodoId, state.todos) {
    val createdId = state.createdTodoId ?: return@LaunchedEffect
    val index = state.todos.indexOfFirst { it.id == createdId }
    if (index >= 0) {
        listState.animateScrollToItem(index)
        viewModel.consumeCreatedTodo(createdId)
    }
}

Scaffold(/* top bar and FAB */) { scaffoldPadding ->
    // content driven by state.todos
}
```

Phase 2 must deepen this pattern by deriving one flattened presentation list first (header entries plus keyed Todo entries). Compute scroll indexes from that list—not `state.todos`—because headers and collapsed Completed rows change lazy-list positions. Keep Completed expansion as screen-local presentation state; Agent completion may set it to expanded before deriving the target index.

The current list already uses deterministic groups, stable header keys, and stable Todo keys:

**Source:** `app/src/main/java/io/github/ole/todo/ui/TodoScreen.kt:165-207`

```kotlin
val groups = listOf(
    R.string.overdue to todos.filter { it.dueDate.value.isBefore(today) },
    R.string.today to todos.filter { it.dueDate.value == today },
    R.string.upcoming to todos.filter { it.dueDate.value.isAfter(today) },
).filter { (_, groupTodos) -> groupTodos.isNotEmpty() }

groups.forEach { (headingRes, groupTodos) ->
    item(key = "heading_$headingRes") { /* heading */ }
    items(items = groupTodos, key = { todo -> todo.id }) { todo ->
        TodoCard(todo = todo, /* ... */)
    }
}
```

Partition pending/completed before date grouping, append Completed after Upcoming, use a stable Completed header key, and conditionally include completed card entries. Bind checkbox/menu/dialog callbacks to captured `todo.id`. Apply `Modifier.animateItem()` to keyed card containers and let the Room `Flow` drive moves/removals.

The current highlight is stable-ID keyed and respects disabled system motion:

**Source:** `app/src/main/java/io/github/ole/todo/ui/TodoScreen.kt:226-269`

```kotlin
val motionScale = remember(context) {
    Settings.Global.getFloat(
        context.contentResolver,
        Settings.Global.ANIMATOR_DURATION_SCALE,
        1f,
    ).coerceAtLeast(0f)
}
val cardColor = remember(todo.id, neutralColor) {
    Animatable(if (agentHighlighted && motionScale > 0f) highlightColor else neutralColor)
}

LaunchedEffect(agentHighlighted, highlightColor, neutralColor, motionScale) {
    if (motionScale == 0f) {
        cardColor.snapTo(neutralColor)
        onAgentHighlightFinished(todo.id)
        return@LaunchedEffect
    }
    // hold, fade, then consume
}
```

Reuse this effect lifecycle for completion/reschedule highlight. Deletion proof needs the event snapshot for the snackbar because the row will no longer be in Room.

The modal/date interaction and accessible 48dp control pattern comes from `AddTodoSheet`:

**Source:** `app/src/main/java/io/github/ole/todo/ui/AddTodoSheet.kt:52-79,116-130,171-217`

```kotlin
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AddTodoSheet(/* callbacks */) {
    ModalBottomSheet(onDismissRequest = onDismiss) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = 600.dp)
                .padding(horizontal = 24.dp, vertical = 8.dp),
        ) { /* content */ }
    }
}

OutlinedButton(
    onClick = { showDatePicker = true },
    modifier = Modifier
        .fillMaxWidth()
        .sizeIn(minHeight = 48.dp)
        .semantics { contentDescription = dueDateLabel },
) { Text(dueDateLabel) }
```

Use this structure for the ID sheet and reuse `TodoDatePickerDialog` semantics/conversion for rescheduling. The ID sheet should take the selected `Todo`, render `todo.id` with `FontFamily.Monospace` and wrapping, call `LocalClipboard.current.setClipEntry(ClipEntry(ClipData.newPlainText(...)))` from a coroutine, keep the sheet open, and route “Todo ID copied” through the screen's single `SnackbarHostState`. Use Material `Checkbox`, `IconButton`, `DropdownMenu`, `AlertDialog`, and `ModalBottomSheet`; add content descriptions/test tags through existing resource conventions.

The UI test analog constructs the real ViewModel with a reactive fake DAO:

**Source:** `app/src/androidTest/java/io/github/ole/todo/ui/TodoScreenTest.kt:118-153`

```kotlin
private fun setTodoContent(dao: FakeTodoDao = FakeTodoDao()) {
    val viewModel = TodoViewModel(TodoRepository(dao))
    composeRule.setContent {
        TodoTheme(dynamicColor = false) {
            TodoScreen(viewModel = viewModel)
        }
    }
}

private class FakeTodoDao(initial: List<TodoEntity> = emptyList()) : TodoDao {
    private val rows = MutableStateFlow(initial.sortedWith(ENTITY_ORDER))
    override fun observeAll(): Flow<List<TodoEntity>> = rows
    override suspend fun count(): Int = rows.value.size
    override suspend fun insert(todo: TodoEntity) {
        rows.value = (rows.value + todo).sortedWith(ENTITY_ORDER)
    }
}
```

Extend this fake for all new DAO methods and re-sort after reschedule. UI tests should assert control semantics, completed group count/collapse, named confirmation and cancel/confirm behavior, ID sheet/copy/snackbar, exact-row changes, and stable visual order.

### 4. Thin typed App Function boundary and shared DTO mapping

**Applies to:** `BaseTodoAppFunctionService.kt`, `TodoFunctionResult.kt`, `ManageTodoAppFunctionTest.kt`, `CreateTodoAppFunctionTest.kt`

The existing generated service entry point resolves the Application-lifetime repository and catches only caller validation failures:

**Source:** `app/src/main/java/io/github/ole/todo/appfunctions/BaseTodoAppFunctionService.kt:13-42`

```kotlin
@AppFunctionServiceEntryPoint(
    serviceName = "TodoAppFunctionService",
    appFunctionXmlFileName = "todo_app_functions",
)
abstract class BaseTodoAppFunctionService : AppFunctionService() {
    private val repository: TodoRepository
        get() = (application as TodoApplication).todoRepository

    @AppFunction
    @AppFunctionInstruction("Creates one pending Todo. ...")
    suspend fun createTodo(/* instructed scalar parameters */): TodoFunctionResult = try {
        repository.createTodo(
            description = description,
            dueDate = dueDate,
            origin = TodoCreationOrigin.APP_FUNCTION,
        ).toFunctionResult()
    } catch (error: TodoValidationException) {
        throw AppFunctionInvalidArgumentException(error.message ?: "Invalid Todo input")
    }
}
```

Add the three methods here, with KDoc/instructions on function, parameters, and result. Pass `APP_FUNCTION`; map `TodoNotFound` to `AppFunctionElementNotFoundException`; map date validation only on `changeTodoDueDate` to `AppFunctionInvalidArgumentException`. Do not catch broad `Exception` or cancellation. Agent delete executes directly without a confirmation protocol.

The result mapper is already the correct shared transport boundary:

**Source:** `app/src/main/java/io/github/ole/todo/appfunctions/TodoFunctionResult.kt:7-25`

```kotlin
@AppFunctionSerializable
data class TodoFunctionResult(
    val todoId: String,
    val description: String,
    val dueDate: String,
    val completed: Boolean,
)

internal fun Todo.toFunctionResult(): TodoFunctionResult = TodoFunctionResult(
    todoId = id,
    description = description,
    dueDate = dueDate.toString(),
    completed = completed,
)
```

Reuse it for updated and deleted snapshots. Only generalize its instruction text if it currently says creation-specific wording; do not introduce three redundant DTOs.

### 5. Generated dispatch, metadata, and typed-error test harness

**Applies to:** `ManageTodoAppFunctionTest.kt`, `CreateTodoAppFunctionTest.kt`

The current test consumes generated inventory and launches the generated concrete service under Robolectric:

**Source:** `app/src/test/java/io/github/ole/todo/appfunctions/CreateTodoAppFunctionTest.kt:31-49,52-70`

```kotlin
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36], application = TodoApplication::class)
class CreateTodoAppFunctionTest {
    private val application: TodoApplication = ApplicationProvider.getApplicationContext()
    private val inventory = `$BaseTodoAppFunctionService_AppFunctionInventory`()
    private lateinit var serviceController: ServiceController<TodoAppFunctionService>

    @Before
    fun setUp() = runBlocking {
        withContext(Dispatchers.IO) { application.database.clearAllTables() }
        serviceController = Robolectric.buildService(TodoAppFunctionService::class.java).create()
    }

    @Test
    fun `metadata exposes only createTodo with its complete structured contract`() {
        assertEquals(setOf(FUNCTION_ID), inventory.functionIdToMetadataMap.keys)
        // parameter and response metadata assertions
    }
}
```

Update the singleton function-set assertion to the exact four Phase 2 function IDs. Keep parameter order/requiredness, response reference, descriptions, and shared DTO-field assertions. Do not edit generated files.

The dispatch helper builds typed `AppFunctionData`, invokes `onExecuteFunction`, and drives the main looper until completion:

**Source:** `app/src/test/java/io/github/ole/todo/appfunctions/CreateTodoAppFunctionTest.kt:121-150`

```kotlin
val parameters = AppFunctionData.Builder(
    metadata.parameters,
    inventory.componentsMetadata,
)
    .setString("description", description)
    .setString("dueDate", dueDate)
    .build()

serviceController.get().onExecuteFunction(
    ExecuteAppFunctionRequest(
        targetPackageName = application.packageName,
        functionIdentifier = FUNCTION_ID,
        functionParameters = parameters,
    ),
    CancellationSignal(),
) { result -> response = result }

repeat(200) {
    shadowOf(Looper.getMainLooper()).idle()
    response?.let { return it }
    Thread.sleep(5)
}
```

Factor or duplicate this narrowly for complete/delete/reschedule. Assert returned serialization and persisted state together. For failures, assert exact `AppFunctionElementNotFoundException` or `AppFunctionInvalidArgumentException` and assert no unrelated row or old due date changed.

## Shared Patterns

### Validation and exact-row safety

- Validate `dueDate` with `TodoDate.parse` before entering the DAO mutation.
- Address rows only by opaque `todo.id`, never description or list index.
- Use Room bind parameters and a transaction-local lookup.
- Missing ID returns no DAO mutation, becomes `TodoNotFound`, and is mapped only at the App Function boundary.
- Same completion/date returns the current snapshot without issuing an update.

### Durable state versus transient proof

- Room `Flow` is authoritative for cards, ordering, grouping, movement, and removal.
- Emit replay-0 operation events after successful DAO completion.
- Keep origin, snackbar, expanded-for-Agent behavior, active highlight, and scroll requests out of Room.
- Process Agent mutation events sequentially and wait for the matching durable postcondition.

### Error handling

- Repository methods expose narrow domain errors (`TodoNotFound`, existing validation errors).
- App Functions catch only errors that need typed caller-facing conversion.
- ViewModel coroutine handlers rethrow `CancellationException`, matching `TodoViewModel.kt:116-120`.
- UI human-operation failures remain transient presentation feedback; do not optimistically diverge from Room.

### Compose accessibility and state

- Continue Material controls and string resources rather than custom-drawn controls.
- Use stable IDs for lazy keys, callbacks, test tags, animation identity, and event correlation.
- Keep icon-only controls at least 48dp with content descriptions and completed-state semantics.
- Use one screen-level `SnackbarHostState` for copy and Agent-operation feedback.
- Respect disabled animation scale and consume effects even when animation is skipped.

### Test layering

- Real Room instrumented tests own atomicity/idempotence/exact-row guarantees.
- Compose instrumented tests own interaction, semantics, grouping, dialog/sheet, snackbar, and visible ordering.
- Robolectric generated-service tests own metadata, dispatch, serialization, and typed exceptions.
- Coroutine/reactive tests own post-commit event correlation, sequential delivery, and replay-0 behavior.

## No Analog Found

| File/Concern | Reason | Planner Guidance |
|---|---|---|
| `TodoIdSheet.kt` clipboard implementation | No current clipboard usage exists | Follow Research Pattern 4: current `LocalClipboard` + `ClipEntry`; copy only the ID and keep sheet open |
| Flattened heterogeneous list-entry model | Current UI groups directly inside `LazyColumn` | Introduce a small sealed/private presentation model based on Research Pattern 3, then render and index the same list |
| Typed element-not-found conversion | Current service only maps validation | Use alpha10 `AppFunctionElementNotFoundException(message)` exactly as verified by research |

## Anti-Patterns to Reject in Plans

- Repository read followed by a separate non-transactional update/delete.
- Mutation by visible position or description.
- Changing the Room entity/schema for transient effects.
- Parsing a reschedule date after a write.
- Emitting a transient event before transaction completion.
- `collectLatest` for Agent mutation proof.
- Scrolling by `state.todos.indexOf` once headers/collapse exist.
- Optimistically deleting cards outside the Room stream.
- Broad `Exception` conversion at the App Function boundary.
- Editing KSP-generated inventory, dispatcher, factory, or XML.

## Metadata

**Analog search scope:** `app/src/main`, `app/src/test`, `app/src/androidTest`

**Files scanned deeply:** `TodoDao.kt`, `Todo.kt`, `TodoRepository.kt`, `TodoViewModel.kt`, `TodoScreen.kt`, `AddTodoSheet.kt`, `BaseTodoAppFunctionService.kt`, `TodoFunctionResult.kt`, `TodoPersistenceTest.kt`, `TodoScreenTest.kt`, `CreateTodoAppFunctionTest.kt`, `CreateTodoReactiveTest.kt`

**Pattern extraction date:** 2026-07-21

**Planning note:** The five analog families above cover every extracted production/test target. Optional extraction of `TodoIdSheet.kt` should be decided by plan cohesion, not by introducing a new architectural layer.
