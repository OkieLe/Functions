# Phase 4: Discover and Diagnose - Pattern Map

**Mapped:** 2026-07-22
**Files analyzed:** 27 proposed new/modified files
**Analogs found:** 25 / 27
**Dispatch:** generic-agent workaround for `gsd-pattern-mapper` (typed agent dispatch unavailable)

## File Classification

| New/Modified File | Role | Data Flow | Closest Analog | Match Quality |
|---|---|---|---|---|
| `app/src/main/java/io/github/ole/todo/appfunctions/BaseTodoAppFunctionService.kt` | service/provider | request-response | same file, lines 17-46 and 89-152 | exact |
| `app/src/main/java/io/github/ole/todo/appfunctions/TodoFunctionContract.kt` | model/config | transform | `TodoFunctionResult.kt`, lines 7-24; `BaseTodoAppFunctionService.kt`, lines 25-35 | role-match |
| `app/src/main/java/io/github/ole/todo/appfunctions/TodoFunctionResult.kt` | transport model | transform | same file, lines 7-24 | exact |
| `app/src/main/java/io/github/ole/todo/appfunctions/TodoQueryResult.kt` | transport model | transform | same file, lines 7-20 | exact |
| `app/src/main/java/io/github/ole/todo/data/local/InvocationEntity.kt` | persistence model | CRUD | `TodoEntity.kt`, lines 9-32 | exact-role |
| `app/src/main/java/io/github/ole/todo/data/local/InvocationInputEntity.kt` | persistence model | CRUD | `TodoEntity.kt`, lines 9-18 | role-match |
| `app/src/main/java/io/github/ole/todo/data/local/InvocationResultTodoEntity.kt` | persistence model | CRUD | `TodoEntity.kt`, lines 9-32 | exact-role |
| `app/src/main/java/io/github/ole/todo/data/local/InvocationDao.kt` | store/DAO | CRUD + streaming | `TodoDao.kt`, lines 11-44 | exact-role |
| `app/src/main/java/io/github/ole/todo/data/local/TodoDatabase.kt` | database config/migration | migration | same file, lines 8-26 | exact baseline |
| `app/src/main/java/io/github/ole/todo/diagnostics/InvocationModels.kt` | domain/UI model | transform | `TodoRepository.kt`, lines 33-35; `TodoFunctionResult.kt`, lines 20-24 | role-match |
| `app/src/main/java/io/github/ole/todo/diagnostics/InvocationHistoryRepository.kt` | repository | CRUD + streaming | `TodoRepository.kt`, lines 12-35 and 37-58 | exact-role |
| `app/src/main/java/io/github/ole/todo/TodoApplication.kt` | provider/wiring | lazy dependency construction | same file, lines 7-14 | exact |
| `app/src/main/java/io/github/ole/todo/ui/TodoApp.kt` | route/app shell | event-driven | `MainActivity.kt`, lines 13-25 | role-match |
| `app/src/main/java/io/github/ole/todo/ui/MainActivity.kt` | activity/controller | event-driven | same file, lines 13-36 | exact |
| `app/src/main/java/io/github/ole/todo/ui/TodoScreen.kt` | component | streaming + event-driven | same file, lines 77-217 | exact |
| `app/src/main/java/io/github/ole/todo/ui/DiagnosticsViewModel.kt` | store/ViewModel | streaming | `TodoViewModel.kt`, lines 54-101 | exact-role |
| `app/src/main/java/io/github/ole/todo/ui/DiagnosticsScreen.kt` | component | streaming + event-driven | `TodoScreen.kt`, lines 77-217 and 359-415 | exact-role |
| `app/src/main/java/io/github/ole/todo/ui/InvocationDetailSheet.kt` | component | event-driven | `TodoIdSheet.kt`, lines 32-107 | exact-role |
| `app/src/main/java/io/github/ole/todo/ui/ContractReference.kt` | component | event-driven + transform | `TodoScreen.kt`, lines 359-415 and 418-579 | role-match |
| `app/src/main/res/values/strings.xml` | resource/config | lookup | existing resource file and `TodoScreen.kt` string-resource calls | exact |
| `app/schemas/io.github.ole.todo.data.local.TodoDatabase/2.json` | generated schema artifact | migration | `.../1.json` | exact baseline |
| `app/src/test/java/io/github/ole/todo/appfunctions/TodoContractMetadataTest.kt` | test | request-response + metadata | `QueryTodoAppFunctionTest.kt`, lines 31-78 and 178-204 | exact-role |
| `app/src/test/java/io/github/ole/todo/appfunctions/AppFunctionInvocationAuditTest.kt` | test | request-response + CRUD | `QueryTodoAppFunctionTest.kt`, lines 31-48 and 157-196 | exact-role |
| `app/src/test/java/io/github/ole/todo/diagnostics/InvocationPresentationTest.kt` | test | transform | no direct formatter-test analog | no analog |
| `app/src/androidTest/java/io/github/ole/todo/data/TodoDatabaseMigrationTest.kt` | test | migration | no existing migration test; `TodoPersistenceTest.kt`, lines 70-110 is partial | partial |
| `app/src/androidTest/java/io/github/ole/todo/data/InvocationPersistenceTest.kt` | test | file-I/O + CRUD | `TodoPersistenceTest.kt`, lines 70-110 | exact-role |
| `app/src/androidTest/java/io/github/ole/todo/ui/DiagnosticsScreenTest.kt` | test | event-driven UI | `TodoScreenTest.kt`, lines 34-46 and 118-137 | exact-role |

## Pattern Assignments

### Provider contract, shared catalog, and audit interception

**Apply to:** `BaseTodoAppFunctionService.kt`, `TodoFunctionContract.kt`, `TodoFunctionResult.kt`, `TodoQueryResult.kt`, `TodoContractMetadataTest.kt`, `AppFunctionInvocationAuditTest.kt`

**Primary analog:** `app/src/main/java/io/github/ole/todo/appfunctions/BaseTodoAppFunctionService.kt`

**Generated service and application-owned repository pattern** (lines 17-23):

```kotlin
@AppFunctionServiceEntryPoint(
    serviceName = "TodoAppFunctionService",
    appFunctionXmlFileName = "todo_app_functions",
)
abstract class BaseTodoAppFunctionService : AppFunctionService() {
    private val repository: TodoRepository
        get() = (application as TodoApplication).todoRepository
```

Keep this generated, manifest-protected service entry point. Add the history dependency through `TodoApplication`; do not move audit recording into `TodoRepository`, because direct UI calls use that repository too.

**Annotation and exact boundary-input pattern** (lines 25-46):

```kotlin
@AppFunction
@AppFunctionInstruction(
    "Creates one pending Todo. Duplicate descriptions are allowed. " +
        "The due date must be a valid ISO YYYY-MM-DD calendar date.",
)
suspend fun createTodo(
    @AppFunctionInstruction("Nonblank Todo description.")
    description: String,
    @AppFunctionInstruction("Valid calendar date in ISO YYYY-MM-DD format.")
    dueDate: String,
): @AppFunctionInstruction("The newly persisted Todo, including its stable ID.")
TodoFunctionResult = try {
    repository.createTodo(
        description = description,
        dueDate = dueDate,
        origin = TodoCreationOrigin.APP_FUNCTION,
    ).toFunctionResult()
} catch (error: TodoValidationException) {
    throw AppFunctionInvalidArgumentException(error.message ?: "Invalid Todo input")
}
```

Capture the raw `description`/`dueDate` pair before the repository trims or parses it. Refactor the repeated `try` shape into one audit helper only if each method still supplies an explicit ordered input list, success snapshots, and its exhaustive known-error mapping. Persist before returning or rethrowing. Do not catch `CancellationException` or arbitrary `Throwable` as a documented business failure.

**Typed not-found and invalid-argument mapping** (lines 114-131):

```kotlin
TodoFunctionResult = try {
    repository.changeTodoDueDate(
        todoId = todoId,
        dueDate = dueDate,
        origin = TodoMutationOrigin.APP_FUNCTION,
    ).toFunctionResult()
} catch (error: TodoNotFound) {
    throw AppFunctionElementNotFoundException(error.message ?: "Todo not found: $todoId")
} catch (error: TodoValidationException) {
    throw AppFunctionInvalidArgumentException(
        error.message ?: "Invalid Todo due date: $dueDate",
    )
}
```

The audit failure must store the same category and actionable message that are then thrown. The six existing functions and their behavior remain unchanged.

**Transport DTO mapping pattern** (`TodoFunctionResult.kt`, lines 7-24; `TodoQueryResult.kt`, lines 7-20):

```kotlin
@AppFunctionSerializable
@AppFunctionInstruction("A persisted Todo snapshot returned after creation or mutation.")
data class TodoFunctionResult(
    @param:AppFunctionInstruction("Opaque stable ID used to address this Todo.")
    val todoId: String,
    val description: String,
    val dueDate: String,
    val completed: Boolean,
)

internal fun List<Todo>.toQueryResult(): TodoQueryResult {
    val snapshots = map(Todo::toFunctionResult)
    return TodoQueryResult(todos = snapshots, count = snapshots.size)
}
```

Move instruction prose to compile-time `const val` values in `TodoFunctionContract`; use those constants both in annotations and immutable UI descriptors. Preserve the DTO property names and ordered query snapshots exactly.

**Generated dispatch and metadata-test harness** (`QueryTodoAppFunctionTest.kt`, lines 31-42, 50-78, 160-181):

```kotlin
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36], application = TodoApplication::class)
class QueryTodoAppFunctionTest {
    private val inventory = `$BaseTodoAppFunctionService_AppFunctionInventory`()
    private lateinit var serviceController: ServiceController<TodoAppFunctionService>

    @Before
    fun setUp() = runBlocking {
        withContext(Dispatchers.IO) { application.database.clearAllTables() }
        serviceController = Robolectric.buildService(TodoAppFunctionService::class.java).create()
    }
```

```kotlin
val metadata = requiredMetadata(LIST_BEFORE_ID)
assertEquals(listOf("date"), metadata.parameters.map { it.name })
val packagedMetadata = checkNotNull(
    javaClass.classLoader?.getResourceAsStream("assets/todo_app_functions.xml"),
).bufferedReader().use { it.readText() }
```

Reuse the inventory plus packaged-XML assertions for exact six-function parity. Reuse `execute(...)` through the generated service for the audit matrix; after every success and typed error, query the durable history and assert exact pre-normalization inputs.

### Structured Room invocation aggregate

**Apply to:** all three invocation entities, `InvocationDao.kt`, `TodoDatabase.kt`, `InvocationModels.kt`, `InvocationHistoryRepository.kt`, `TodoApplication.kt`, schema 2, persistence/migration tests

**Entity and explicit mapper pattern** (`TodoEntity.kt`, lines 9-32):

```kotlin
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

internal fun TodoEntity.toDomain(): Todo = Todo(...)
internal fun Todo.toEntity(): TodoEntity = TodoEntity(...)
```

Follow the same flat Room-entity/explicit-mapper split. The new aggregate should use a parent invocation row plus ordered input and result-Todo children. Use composite keys `(invocationId, ordinal)`, foreign keys with cascade, a newest-first timestamp index, and explicit `sortedBy(ordinal)` in mapping.

**Transactional write and deterministic query pattern** (`TodoDao.kt`, lines 11-20 and 41-54):

```kotlin
@Dao
interface TodoDao {
    @Query("SELECT * FROM todos ORDER BY dueDate ASC, id ASC")
    fun observeAll(): Flow<List<TodoEntity>>

    @Insert(onConflict = OnConflictStrategy.ABORT)
    suspend fun insert(todo: TodoEntity)

    @Transaction
    suspend fun completeById(todoId: String): TodoEntity? {
        val current = findById(todoId) ?: return null
        if (current.completed) return current
        val completed = current.copy(completed = true)
        check(update(completed) == 1) { "Completion must update exactly one Todo" }
        return completed
    }
}
```

`InvocationDao.record(...)` should transactionally insert the parent and all children so partial aggregates roll back. Its observer should order parents by `capturedAtMillis DESC, invocationId DESC`; never trust implicit child relation order.

**Database factory extension point** (`TodoDatabase.kt`, lines 8-26):

```kotlin
@Database(
    entities = [TodoEntity::class],
    version = 1,
    exportSchema = true,
)
abstract class TodoDatabase : RoomDatabase() {
    abstract fun todoDao(): TodoDao

    fun open(...): TodoDatabase = Room.databaseBuilder(
        context.applicationContext,
        TodoDatabase::class.java,
        name,
    ).build()
}
```

Bump to version 2, add the entities/DAO, define `MIGRATION_1_2`, and register it with `.addMigrations(MIGRATION_1_2)`. Do not add destructive fallback. Schema 2 must be generated by Room and checked against the migration SQL.

**Repository Flow mapping pattern** (`TodoRepository.kt`, lines 12-35):

```kotlin
class TodoRepository(
    private val todoDao: TodoDao,
    private val idFactory: () -> String = { UUID.randomUUID().toString() },
) {
    fun observeTodos(): Flow<List<Todo>> = todoDao.observeAll().map { entities ->
        entities.map { it.toDomain() }
    }
}
```

Use constructor injection for the DAO, ID factory, and clock where deterministic tests need them. `InvocationHistoryRepository.observeNewestFirst()` should map Room relations into closed diagnostics models. Keep audit writes separate from Todo repository transactions so existing replay-zero event timing is not silently changed.

**Application-lifetime wiring** (`TodoApplication.kt`, lines 7-14):

```kotlin
val database: TodoDatabase by lazy(LazyThreadSafetyMode.SYNCHRONIZED) {
    TodoDatabase.open(this)
}

val todoRepository: TodoRepository by lazy(LazyThreadSafetyMode.SYNCHRONIZED) {
    TodoRepository(database.todoDao())
}
```

Construct one synchronized lazy history repository from `database.invocationDao()` and expose it to both the service and Diagnostics ViewModel. This preserves cold-start service execution without introducing Hilt.

**Close/reopen persistence test** (`TodoPersistenceTest.kt`, lines 70-110):

```kotlin
val firstDatabase = TodoDatabase.open(context, databaseName)
try {
    // write data
} finally {
    firstDatabase.close()
}
val reopenedDatabase = TodoDatabase.open(context, databaseName)
try {
    // assert restored values and order
} finally {
    reopenedDatabase.close()
}
```

Copy this lifecycle for invocation durability. The migration test has no exact local analog: use `MigrationTestHelper` to create schema 1, insert a Todo, run `MIGRATION_1_2`, validate schema, reopen through `TodoDatabase.open`, and assert the Todo remains while history is empty.

### Activity shell, Diagnostics state, and presentation

**Apply to:** `TodoApp.kt`, `MainActivity.kt`, `TodoScreen.kt`, `DiagnosticsViewModel.kt`, `DiagnosticsScreen.kt`, `InvocationDetailSheet.kt`, `ContractReference.kt`, strings, UI/presentation tests

**Activity-owned construction pattern** (`MainActivity.kt`, lines 13-36):

```kotlin
setContent {
    val application = application as TodoApplication
    val todoViewModel: TodoViewModel = viewModel(
        factory = TodoViewModelFactory(application),
    )
    TodoTheme {
        TodoScreen(viewModel = todoViewModel)
    }
}
```

Keep `MainActivity` as the composition root. Introduce `TodoApp` with a closed Todo/Diagnostics destination state, pass `onOpenDiagnostics` to `TodoScreen`, and provide Up/system-back behavior. Keep Diagnostics tab selection in `remember { mutableIntStateOf(0) }`, not `rememberSaveable`, so every new entry starts on History.

**Lifecycle-aware reactive screen pattern** (`TodoScreen.kt`, lines 77-83 and 153-217):

```kotlin
@Composable
fun TodoScreen(viewModel: TodoViewModel) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val listState = rememberLazyListState()
    val snackbarHostState = remember { SnackbarHostState() }

    Scaffold(
        snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
        topBar = { TopAppBar(title = { Text(...) }) },
    ) { scaffoldPadding ->
        Box(Modifier.fillMaxSize().padding(scaffoldPadding)) { /* content */ }
    }
}
```

Add the diagnostics `IconButton` as a `TopAppBar` action with an explicit content description. `DiagnosticsScreen` should use the same centered max-600dp scaffold/content convention, `PrimaryTabRow`, and a Room-backed `LazyColumn` with stable invocation IDs as keys.

**List/card/accessibility pattern** (`TodoScreen.kt`, lines 359-415 and 481-510):

```kotlin
LazyColumn(
    state = listState,
    modifier = Modifier.fillMaxSize().testTag("todo_list"),
    contentPadding = PaddingValues(horizontal = 16.dp, vertical = 16.dp),
    verticalArrangement = Arrangement.spacedBy(8.dp),
) {
    items(items = entries, key = { entry -> entry.key }) { entry -> /* card */ }
}
```

```kotlin
Card(
    modifier = modifier.fillMaxWidth().heightIn(min = 64.dp),
    colors = CardDefaults.cardColors(containerColor = cardColor.value),
) { /* visible text and controls */ }
```

History status must pair semantic color with a visible status icon and literal `Success`/`Failed` label. Empty history should copy the existing centered empty-state layout (TodoScreen lines 282-311), but use exactly `No App Function calls yet` plus authorized-Agent guidance and no fake rows.

**StateFlow ViewModel pattern** (`TodoViewModel.kt`, lines 54-101):

```kotlin
class TodoViewModel(private val repository: TodoRepository) : ViewModel() {
    val uiState: StateFlow<TodoUiState> = combine(/* flows */) { /* map */ }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000),
            initialValue = TodoUiState(),
        )
}
```

Diagnostics ViewModel should expose newest-first history as lifecycle-consumed `StateFlow`; formatting belongs in deterministic presentation functions with injected `now`. Use one screen-level time tick/on-resume refresh, not one coroutine per row.

**Detail-sheet and full-ID copy pattern** (`TodoIdSheet.kt`, lines 32-55 and 74-103):

```kotlin
ModalBottomSheet(onDismissRequest = onDismiss) {
    Box(
        modifier = Modifier.fillMaxWidth().navigationBarsPadding(),
        contentAlignment = Alignment.TopCenter,
    ) {
        Column(
            modifier = Modifier.fillMaxWidth().widthIn(max = 600.dp)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 24.dp, vertical = 8.dp),
        ) { /* labeled fields */ }
    }
}
```

```kotlin
Text(text = todo.id, fontFamily = FontFamily.Monospace, softWrap = true)
Button(onClick = {
    scope.launch {
        clipboard.setClipEntry(ClipEntry(ClipData.newPlainText("Todo ID", todo.id)))
        onCopy()
    }
}) { Text(stringResource(R.string.copy_todo_id)) }
```

Reuse this for every Todo ID in inputs and returned snapshots. Render all inputs as named fields, success fields completely, exact localized date/time in details, and typed error category/message as separate labels.

**Compose test harness** (`TodoScreenTest.kt`, lines 34-46 and 118-137):

```kotlin
@RunWith(AndroidJUnit4::class)
class TodoScreenTest {
    @get:Rule val composeRule = createComposeRule()

    composeRule.setContent {
        TodoTheme(darkTheme = darkTheme, dynamicColor = false) {
            TodoScreen(viewModel = viewModel)
        }
    }
}
```

Use stable test tags for diagnostics navigation, tabs, rows, sheet, IDs, and copy controls. Assert visible text and ordering, not private implementation. Exercise light/dark semantic roles and verify History is selected on every fresh entry.

## Shared Patterns

### Error handling

**Source:** `BaseTodoAppFunctionService.kt`, lines 36-46 and 120-132  
**Apply to:** all six provider methods and audit tests

- Map only established domain failures to `AppFunctionInvalidArgumentException` or `AppFunctionElementNotFoundException`.
- Record the mapped category/message before throwing the same typed exception.
- Preserve coroutine cancellation and unexpected infrastructure failures; do not misreport them as business errors.

### Exact boundary values versus canonical domain values

**Source:** `BaseTodoAppFunctionService.kt`, lines 30-41; `TodoRepository.kt`, lines 37-55 and 132-146  
**Apply to:** invocation capture and presentation

- Capture ordered raw inputs at service entry.
- Let the existing repository continue trimming/parsing for behavior.
- Snapshot the actual returned DTO separately; summaries are derived presentation, never the durable source.

### Deterministic ordering

**Source:** `TodoDao.kt`, lines 13-14 and 25-33; `TodoQueryResult.kt`, lines 18-20  
**Apply to:** history parent rows, input children, result children, UI lists, tests

- Parent history: timestamp descending plus invocation ID descending tie-breaker.
- Inputs/results: stored ordinal and explicit mapping sort.
- Compose: stable item keys.

### Persistence transactions

**Source:** `TodoDao.kt`, lines 41-70  
**Apply to:** one invocation aggregate write

- One DAO transaction owns parent plus all children.
- Use abort-on-conflict and invariant checks rather than silent replacement.
- Do not wrap the Todo mutation and audit insert in an outer transaction unless event-publication timing is deliberately redesigned.

### UI accessibility and resources

**Source:** `TodoScreen.kt`, lines 152-178 and 496-510; `TodoIdSheet.kt`, lines 58-103  
**Apply to:** diagnostics icon, statuses, tabs, cards, detail controls

- User-visible copy goes through `strings.xml`.
- Icon-only controls get content descriptions and at least 48dp targets.
- Status uses icon + text + semantic color, not color alone.
- IDs remain full, monospaced, and individually copyable.

## No Analog Found

| File | Role | Data Flow | Reason / Planner Direction |
|---|---|---|---|
| `InvocationPresentationTest.kt` | test | transform | No deterministic clock/relative-time formatter test exists. Follow repository JUnit 4 style, inject `now`, and test relative thresholds plus localized exact formatting without sleeping. |
| `TodoDatabaseMigrationTest.kt` | test | migration | No migration exists in schema v1. Use Room `MigrationTestHelper` per `04-RESEARCH.md`; seed v1 Todo data, migrate and validate, then reopen through production wiring. |

## Metadata

**Analog search scope:** `app/src/main`, `app/src/test`, `app/src/androidTest`, `app/schemas`  
**Primary analog families:** provider/metadata, Room/repository, Compose/ViewModel/sheet, provider/persistence/UI tests  
**Pattern extraction date:** 2026-07-22  
**Project skills:** no `.codex/skills/` or `.agents/skills/` project skill indexes were present
