# Phase 4: Discover and Diagnose - Research

**Researched:** 2026-07-22
**Domain:** AndroidX App Functions metadata and service interception, Room audit persistence, Compose diagnostics UI
**Confidence:** HIGH for repository-specific architecture; MEDIUM-HIGH for the fast-moving alpha10 API surface

## User Constraints

### Phase Boundary

Phase 4 makes the existing six-function App Functions contract fully discoverable and auditable. Every authorized App Function attempt records its exact inputs, success result or typed failure, and timestamp in persistent local history. A dedicated Diagnostics screen lets a human inspect that newest-first history and read an in-app reference whose semantics match the Agent-readable metadata.

This phase does not change the six functions' established behavior, add new functions, record direct UI operations as Agent calls, add history retention/clearing/export controls, or certify the intended external Agent end to end. Those items are already fixed, deferred to v2, or assigned to Phase 5.

### Implementation Decisions

#### Invocation History Rows

- **D-01:** Each collapsed history row shows the function name, explicit success or failure status, timestamp, and a one-line input summary.
- **D-02:** Show relative time in the history row, such as “2 minutes ago,” and show the exact local date and time in invocation details.
- **D-03:** Distinguish success and failure with a status icon, an explicit **Success** or **Failed** label, and semantic color; do not rely on color alone.
- **D-04:** Tapping a history row opens a detail sheet with its complete inputs, result or error, and exact timestamp.

#### Input and Outcome Details

- **D-05:** Present inputs as labeled fields using the function's parameter names and preserve their exact values; do not substitute a raw payload or paraphrase.
- **D-06:** Display every stable Todo ID in full monospaced text with a dedicated Copy button, consistent with the existing Todo ID sheet.
- **D-07:** Successful details show every returned field. Todo results include the full Todo snapshot; query results include every returned Todo and the result count.
- **D-08:** Failed details show the typed error category and actionable error message as separate labeled fields.

#### Diagnostics Navigation

- **D-09:** Add a diagnostics icon to the Todo list's top app bar. It opens a dedicated Diagnostics screen rather than an overflow destination or persistent bottom navigation.
- **D-10:** The Diagnostics screen has two top tabs: **History** and **Contract**.
- **D-11:** Diagnostics always opens on History; do not remember the last selected tab across navigation or process restarts.
- **D-12:** An empty History tab says **No App Function calls yet** and guides the user to invoke a function through an authorized Agent. Do not display sample rows.

#### In-App Contract Reference

- **D-13:** Present one expandable card per function. Its collapsed state shows the function name and purpose.
- **D-14:** An expanded card shows the purpose, typed signature, labeled parameters, result fields, possible errors, and all function-specific rules.
- **D-15:** Include one valid input and an abbreviated success result example for each of the six functions.
- **D-16:** The contract may use human-friendly structure and wording, but every rule and field must remain semantically identical to the advertised Agent-readable metadata.

### the agent's Discretion

- Exact icons, spacing, card styling, tab styling, semantic colors, relative-time wording thresholds, and detail-sheet layout, provided accessibility and the decisions above are preserved.
- Invocation-record schema, Room migration structure, serialization format, and interception/decorator shape used to persist both returned results and thrown typed failures.
- Exact one-line input-summary formatting and example fixture values, provided summaries are unambiguous and full exact values remain available in details.
- How metadata and in-app contract content share a source or validation mechanism, provided semantic drift is prevented and tested.

### Deferred Ideas

- Clearing history, configurable retention, and exporting/copying diagnostics remain v2 requirements SAFE-02 and CTRL-03.
- End-to-end discovery and invocation through the intended external AI Agent remains Phase 5.

## Summary

Phase 4 should keep the existing generated, service-backed alpha10 provider and make its six thin methods the exclusive audit boundary. That boundary already distinguishes App Function calls from direct UI repository calls, is application-scoped rather than activity-scoped, and maps domain failures to the two typed categories used by the contract. Service-backed App Functions are globally scoped, and `AppFunctionInstruction` is specifically intended to describe functions, parameters, return values, serializable types, and their fields to agents. `[VERIFIED: repository inspection of BaseTodoAppFunctionService.kt and AndroidManifest.xml]` `[CITED: https://developer.android.com/reference/androidx/appfunctions/metadata/AppFunctionMetadata]` `[CITED: https://developer.android.com/reference/androidx/appfunctions/AppFunctionInstruction]`

Persist audit history in Room schema version 2 using structured relational rows rather than a display-oriented blob. Use a parent invocation row, ordered input rows, and ordered returned-Todo snapshot rows. This preserves exact input values and complete result fields, supports deterministic rendering, and avoids introducing a serialization dependency. Register and test an explicit `1 -> 2` migration so existing Todo rows survive the upgrade; keep the existing exported schema history. `[VERIFIED: repository inspection of TodoDatabase.kt and schema 1 JSON]` `[CITED: https://developer.android.com/training/data-storage/room/migrating-db-versions]` `[CITED: https://developer.android.com/reference/androidx/room/testing/MigrationTestHelper]`

Build Diagnostics as a small second Compose destination owned by the activity-level app shell: Todo top-app-bar icon -> Diagnostics, with History selected on every entry, a top app bar/back affordance, `PrimaryTabRow`, a reactive Room-backed `LazyColumn`, and a Material modal detail sheet. Keep contract wording in compile-time constants/catalog descriptors used by both `@AppFunctionInstruction` annotations and the Contract tab, then test the generated inventory against that catalog. This provides a practical semantic-drift gate without adding a navigation or serialization library. `[VERIFIED: repository inspection of MainActivity.kt, TodoScreen.kt, and generated todo_app_functions.xml]` `[CITED: https://developer.android.com/reference/kotlin/androidx/compose/material3/PrimaryTabRow.composable]`

**Primary recommendation:** Execute the roadmap's three slices in order: contract/catalog and generated-metadata tests; Room v2 audit storage plus six-method recording; then the dedicated History/Contract UI and Compose tests.

## Architectural Responsibility Map

| Capability | Primary Tier | Secondary Tier | Rationale |
|---|---|---|---|
| Agent-readable function discovery | Android service/provider boundary | KSP-generated metadata | The annotated `AppFunctionService` owns the callable contract; KSP emits the inventory/XML consumed by Android and callers. `[CITED: https://developer.android.com/reference/androidx/appfunctions/AppFunctionServiceEntryPoint]` |
| Typed success/failure interception | App Function service boundary | Domain repository | Only the service boundary proves that the operation came through App Functions; domain code continues to own Todo validation and behavior. `[VERIFIED: repository inspection]` |
| Invocation persistence and ordering | Room/database | Audit repository | Room owns process-safe durable rows and `ORDER BY`; the repository maps them into UI models. `[CITED: https://developer.android.com/training/data-storage/room/async-queries]` |
| Exact inputs and returned snapshots | Audit domain/data model | App Function DTO mapper | Structured audit records preserve boundary values and copy returned DTO fields before the response leaves the provider. `[VERIFIED: repository inspection of TodoFunctionResult.kt and TodoQueryResult.kt]` |
| Diagnostics navigation and presentation | Compose client | Activity-level app shell/ViewModel | The shell owns the two destinations; the Diagnostics ViewModel observes audit history and the screen owns tabs/sheets. `[VERIFIED: repository inspection of MainActivity.kt and TodoScreen.kt]` |
| Contract drift prevention | Shared contract catalog | Generated-metadata tests and Contract UI | Compile-time strings can feed annotations and UI descriptors; inventory assertions prove that generated metadata still matches. `[CITED: https://developer.android.com/reference/androidx/appfunctions/AppFunctionInstruction]` |

## Standard Stack

### Core

| Library / API | Version | Purpose | Why Standard Here |
|---|---:|---|---|
| AndroidX App Functions | 1.0.0-alpha10 | Service-backed functions, instructions, typed errors, metadata generation | Already pinned and implemented; alpha10 introduced the current service entry-point and instruction APIs. `[CITED: https://developer.android.com/jetpack/androidx/releases/appfunctions]` |
| Room | 2.8.4 | Durable invocation parent/input/result rows and migration | Already pinned; supports suspend writes, observable `Flow`, exported schemas, and migration testing. `[VERIFIED: gradle/libs.versions.toml]` `[CITED: https://developer.android.com/training/data-storage/room/migrating-db-versions]` |
| Compose UI + Material 3 | 1.11.4 / 1.4.0 | Dedicated Diagnostics screen, tabs, cards, sheet | Already pinned and matches the existing UI. `PrimaryTabRow` is designed for related primary content below a top app bar. `[VERIFIED: gradle/libs.versions.toml]` `[CITED: https://developer.android.com/reference/kotlin/androidx/compose/material3/PrimaryTabRow.composable]` |
| Lifecycle/ViewModel + coroutines | 2.11.0 / 1.10.2 | Lifecycle-aware history state and suspend persistence | Already pinned and used by the Todo screen. `[VERIFIED: gradle/libs.versions.toml and TodoViewModel.kt]` |

### Supporting

| API | Purpose | When to Use |
|---|---|---|
| `Migration(1, 2)` + `RoomDatabase.Builder.addMigrations` | Add invocation tables without deleting Todo data | Every open of an existing v1 database. `[CITED: https://developer.android.com/training/data-storage/room/migrating-db-versions]` |
| `MigrationTestHelper` | Create schema 1, migrate to 2, validate schema/data | Instrumented migration test. It relies on exported schemas. `[CITED: https://developer.android.com/reference/androidx/room/testing/MigrationTestHelper]` |
| `Flow<List<InvocationWithDetails>>` | Reactive newest-first history | Diagnostics History ViewModel; Room reruns observable queries when referenced tables change. `[CITED: https://developer.android.com/training/data-storage/room/async-queries]` |
| `AppFunctionTestRule` or current generated-service Robolectric harness | Discover and execute functions locally | Metadata/dispatch/audit tests; still leave real installed-system proof to Phase 5. `[CITED: https://developer.android.com/reference/androidx/appfunctions/testing/AppFunctionTestRule]` |
| Platform `DateUtils` plus localized exact formatter | Relative row time and exact detail time | Format a persisted epoch-millisecond instant using a single injected/current `now` value per render. `[CITED: https://developer.android.com/reference/android/text/format/DateUtils]` |

### Alternatives Considered

| Instead of | Could Use | Tradeoff |
|---|---|---|
| Structured Room child rows | JSON strings in one invocation row | JSON is compact but adds codec/schema/versioning work, makes exact field-level queries/tests weaker, and would either hand-roll a codec or add a dependency. The six fixed functions only return strings, booleans, counts, and ordered Todo snapshots, so relational rows are straightforward. `[VERIFIED: repository DTO inspection]` |
| Small activity-owned destination state | Navigation Compose | Navigation Compose is appropriate for a growing graph, but this phase has exactly two app destinations and the project does not currently depend on it. A sealed destination plus `BackHandler` is sufficient and avoids a new package. `[VERIFIED: repository dependency and UI inspection]` |
| Manual migration | Room auto-migration | Adding tables is auto-migration-capable, but an explicit SQL migration is easier to audit against the exact normalized schema and consistent with the requested migration-focused verification. Both approaches are officially supported. `[CITED: https://developer.android.com/training/data-storage/room/migrating-db-versions]` |

**Installation:** No new dependency is required. Continue using the pinned catalog and existing `room-testing`, App Functions testing, and Compose UI test dependencies. `[VERIFIED: app/build.gradle.kts and gradle/libs.versions.toml]`

## Package Legitimacy Audit

This phase installs no external packages, so the package-legitimacy gate is not applicable. All recommended APIs come from dependencies already pinned in the repository. `[VERIFIED: app/build.gradle.kts]`

## Architecture Patterns

### System Architecture Diagram

```text
Authorized Agent / Android App Functions manager
                       |
                       v
Generated TodoAppFunctionService (manifest-protected, global)
                       |
                       v
BaseTodoAppFunctionService: six annotated methods
        | capture exact inputs + invocation timestamp
        v
  call existing TodoRepository/domain operation
        |
        +-----------------------+
        | success               | known domain failure
        v                       v
 map complete DTO/result   map typed category + actionable message
        |                       |
        +-----------+-----------+
                    v
        InvocationHistoryRepository / Room DAO
          parent + ordered inputs + ordered result snapshots
                    |
             persist before return/rethrow
                    |
          +---------+----------+
          |                    |
          v                    v
 return typed result     throw typed AppFunctionException

Room Flow (newest first) ---> DiagnosticsViewModel ---> History tab/detail sheet

Shared Todo contract constants/catalog
          |                                  |
          v                                  v
@AppFunctionInstruction -> generated XML    Contract tab cards/examples
          \____________ metadata/catalog parity tests ____________/
```

This flow records only calls that enter the six service methods. Direct UI operations continue to call `TodoRepository` and therefore never create audit rows. `[VERIFIED: repository inspection]`

### Recommended Project Structure

```text
app/src/main/java/io/github/ole/todo/
├── appfunctions/
│   ├── BaseTodoAppFunctionService.kt     # six entry methods + audit wrapper use
│   ├── TodoFunctionContract.kt           # compile-time instruction constants/catalog
│   ├── TodoFunctionResult.kt             # existing shared result shape
│   └── TodoQueryResult.kt                # existing ordered query wrapper
├── data/local/
│   ├── TodoDatabase.kt                   # schema v2 + MIGRATION_1_2
│   ├── InvocationEntities.kt             # parent, ordered input/result children, aggregate relation
│   └── InvocationDao.kt                  # transactional aggregate + newest-first Flow
├── diagnostics/
│   ├── InvocationHistoryRepository.kt    # audit write/read boundary and mapping
│   └── InvocationModels.kt               # closed function/status/error/input models
└── ui/
    ├── TodoApp.kt                        # Todo/Diagnostics destination owner
    ├── DiagnosticsViewModel.kt
    ├── DiagnosticsScreen.kt
    ├── InvocationDetailSheet.kt
    └── ContractReference.kt
```

File names may be consolidated, but keep provider, persistence, domain mapping, and presentation responsibilities separate. `[VERIFIED: recommendation derived from current package boundaries]`

### Pattern 1: Structured Invocation Aggregate

Use a parent row and ordered children:

- `InvocationEntity`: opaque invocation ID, stable function name, status, captured-at epoch milliseconds, nullable typed error category/message, nullable query result count.
- `InvocationInputEntity`: invocation ID, ordinal, exact parameter name, exact string value; composite key `(invocationId, ordinal)`.
- `InvocationResultTodoEntity`: invocation ID, ordinal, `todoId`, `description`, `dueDate`, `completed`; composite key `(invocationId, ordinal)`.
- Foreign keys cascade when a future retention/clear feature eventually deletes a parent, but do not expose clearing in v1.
- Map relation child lists with explicit `sortedBy(ordinal)`; do not depend on implicit relation query order.

All six current function parameters are strings, every success is either one `TodoFunctionResult` or one `TodoQueryResult`, and the query wrapper has an explicit count, so this schema is lossless for the established contract. `[VERIFIED: BaseTodoAppFunctionService.kt, TodoFunctionResult.kt, and TodoQueryResult.kt]`

### Pattern 2: One Audit Wrapper at the Provider Boundary

Capture exact input pairs before validation or trimming. Invoke the existing repository, map the successful returned object into immutable audit snapshots, persist the success row, then return the same result. For each known domain exception, create the exact typed App Function exception/category/message, persist the failure row, then throw it. Do not move recording into `TodoRepository`; that would mislabel direct UI calls and violate DIAG-06. `[VERIFIED: repository call paths]`

Do not catch and convert `CancellationException` or arbitrary `Throwable` into a documented business failure. The contract currently promises invalid-argument and element-not-found failures; framework decode failures that occur before the annotated method is entered cannot be captured by a method-level wrapper and should not be falsely represented as a completed service attempt. `[CITED: https://developer.android.com/reference/androidx/appfunctions/AppFunction]` `[VERIFIED: generated service and service-method inspection]`

### Pattern 3: Explicit Audit Commit Semantics

Persist the audit row before returning a success or throwing the mapped typed error, and make the parent/children insertion one Room transaction. A transaction rolls back its body when an exception escapes, preventing partial parent/input/result aggregates. `[CITED: https://developer.android.com/reference/kotlin/androidx/room/Transaction]`

The existing repository emits replay-zero UI events after its own DAO calls. Wrapping the entire Todo repository operation in a new outer database transaction would change when those events occur relative to the final commit. Unless the implementation deliberately refactors event publication, keep Todo mutation and audit-aggregate insertion as separate commits and test the required normal-path invariant: every returned success and every thrown documented typed failure has a complete persisted audit row. `[VERIFIED: TodoRepository.kt and TodoDao.kt]`

### Pattern 4: One Contract Catalog, Two Consumers, One Parity Test

Define `const val` instruction strings for every function purpose/rule, parameter, response, DTO type, and DTO field so annotations can use them. Build six immutable UI contract descriptors from those same constants, adding typed signatures, possible-error descriptors, and example fixtures. Test the generated inventory/XML against the catalog for:

- exactly six function IDs/names;
- exact parameter names, order, requiredness, and descriptions;
- response descriptions and referenced result shapes;
- all result field names/descriptions;
- explicit stable-ID, ISO-date, exclusive/pending-only, and completed-inclusive literal-search semantics;
- function-specific possible typed errors included in the function instruction/catalog.

`AppFunctionInstruction` values override KDoc descriptions, so explicit constants are the strongest single source for this project. `[CITED: https://developer.android.com/reference/androidx/appfunctions/AppFunctionInstruction]` `[CITED: https://developer.android.com/reference/androidx/appfunctions/AppFunction]`

### Pattern 5: Small Dedicated Compose Destination

Add an activity-level `TodoApp` composable with a closed `Todo` / `Diagnostics` destination state. Pass `onOpenDiagnostics` into `TodoScreen`; the top-app-bar icon switches destination. Diagnostics provides an Up button and system `BackHandler` to return. Keep selected tab in plain `remember { mutableIntStateOf(0) }` inside Diagnostics so every fresh entry starts on History and state is not persisted. `[VERIFIED: recommendation based on current one-activity Compose shell]`

Use `PrimaryTabRow` with text labels History and Contract, a `LazyColumn` for history/cards, and `ModalBottomSheet` for details. Material components supply baseline semantics, while the icon button still needs a content description and status needs visible icon + label in addition to semantic color. `[CITED: https://developer.android.com/reference/kotlin/androidx/compose/material3/PrimaryTabRow.composable]` `[CITED: https://developer.android.com/develop/ui/compose/accessibility/semantics]`

### Pattern 6: Deterministic Time Presentation

Persist an absolute epoch-millisecond timestamp captured at service entry. Render relative time from an injected/current `now` and the device locale; render the detail timestamp as localized exact local date and time. Refresh relative labels at a coarse screen-level interval rather than one coroutine per row, and inject time into formatter tests. `[CITED: https://developer.android.com/reference/android/text/format/DateUtils]`

### Anti-Patterns to Avoid

- **Recording inside `TodoRepository`:** Direct UI and Agent calls share it, so attribution would be wrong. `[VERIFIED: repository inspection]`
- **Storing only a human summary:** It cannot reconstruct exact labeled inputs or every returned field. Store structure first; derive summaries in presentation. `[VERIFIED: D-05 and D-07]`
- **Storing only success rows:** Typed exceptions must be recorded before rethrow. `[VERIFIED: DIAG-01 and DIAG-02]`
- **Using `fallbackToDestructiveMigration`:** It can delete existing Todo state and violates persistence. `[CITED: https://developer.android.com/training/data-storage/room/migrating-db-versions]`
- **Trusting child relation order:** Always sort inputs/results by stored ordinal before mapping. `[VERIFIED: deterministic-design recommendation]`
- **Duplicating contract prose in annotations and UI:** Drift is inevitable without shared constants and parity tests. `[VERIFIED: current generated XML and D-16]`
- **Using `rememberSaveable` for the Diagnostics tab:** It conflicts with always opening on History and not remembering the tab. `[VERIFIED: D-11]`
- **Color-only success/failure:** Explicit icon and text are locked accessibility requirements. `[VERIFIED: D-03]`
- **Treating local App Functions tests as installed-system proof:** Official testing guidance says the rule simulates cross-app behavior and prefers real system tests; Phase 5 owns authoritative installed/cold-start/Agent UAT. `[CITED: https://developer.android.com/reference/androidx/appfunctions/testing/AppFunctionTestRule]`

## Don't Hand-Roll

| Problem | Don't Build | Use Instead | Why |
|---|---|---|---|
| Durable observation | File log, SharedFlow replay, or process singleton | Room entity/DAO plus `Flow` | Room supplies file persistence, invalidation, typed queries, and migration support. `[CITED: https://developer.android.com/training/data-storage/room/async-queries]` |
| Schema upgrade | Delete/recreate database | Explicit Room migration + exported schema + `MigrationTestHelper` | Preserves Todo rows and validates the actual schema transition. `[CITED: https://developer.android.com/training/data-storage/room/migrating-db-versions]` |
| App Function transport metadata | Manual XML | alpha10 annotations/KSP and generated inventory | The current provider API generates the bridge and metadata from annotated service methods. `[CITED: https://developer.android.com/reference/androidx/appfunctions/AppFunctionServiceEntryPoint]` |
| Relative date localization | English-only string concatenation | Android `DateUtils` and localized exact date/time formatter | Platform formatters handle locale-sensitive presentation. `[CITED: https://developer.android.com/reference/android/text/format/DateUtils]` |
| Accessibility for tabs/sheets/buttons | Custom gesture-only controls | Material 3 components plus Compose semantics | Material has baseline roles/states; semantics adds descriptions and pane context. `[CITED: https://developer.android.com/develop/ui/compose/accessibility/semantics]` |

**Key insight:** This phase needs a durable structured audit model and a semantic single source of truth, not a logging framework or a second contract format.

## Runtime State Inventory

| Category | Items Found | Action Required |
|---|---|---|
| Stored data | `todo.db` is Room schema version 1 with only `todos`; schema 1 is exported and committed. `[VERIFIED: TodoDatabase.kt and app/schemas/.../1.json]` | Bump to version 2, add invocation tables, register `MIGRATION_1_2`, export schema 2, and prove existing Todo rows survive. |
| Live service config | No remote/live service configuration exists; provider wiring is application + manifest based. `[VERIFIED: TodoApplication.kt and AndroidManifest.xml]` | Keep generated service registration, permission, schema/v2 properties, and intent filter intact. |
| OS-registered state | An installed debug build may have stale indexed metadata; ADB/device state could not be inspected in the research sandbox. `[ASSUMED]` | Rebuild/reinstall before Phase 5 metadata inspection; do not infer installed discovery from generated files alone. |
| Secrets/env vars | No Phase 4 secret or environment-variable integration was found in the inspected app/build/planning files. `[VERIFIED: repository search]` | None. |
| Build artifacts | KSP-generated service/inventory/XML currently exist under `app/build/generated/ksp`; they reflect pre-Phase-4 annotations. `[VERIFIED: build artifact inspection]` | Run a clean/normal KSP build and assert regenerated XML/inventory rather than editing generated files. |

## Common Pitfalls

### Pitfall 1: Missing Failures Because Recording Happens After the `try/catch`

**What goes wrong:** Successes are recorded, but validation and not-found exceptions escape without history. **Why:** The typed exception mapping is duplicated in each method. **Avoid:** Make one audited execution helper that accepts exact inputs and maps each known domain failure to both a persisted category/message and the exception rethrown to the caller. **Warning sign:** Error tests assert response type but never query history. `[VERIFIED: current service structure and DIAG-02]`

### Pitfall 2: Capturing Canonicalized Instead of Exact Inputs

**What goes wrong:** `"  task  "` appears as `"task"`, or whitespace-only failure input is lost. **Why:** Recording happens after repository validation/trim. **Avoid:** Capture ordered parameter name/value pairs at method entry; record returned values separately. **Warning sign:** Audit tests use only already-canonical fixtures. `[VERIFIED: TodoRepository.createTodo/searchTodos trimming behavior and D-05]`

### Pitfall 3: Partial Aggregate Rows

**What goes wrong:** Parent exists without inputs/results, or ordered query results are incomplete. **Why:** Multiple inserts are not transactional. **Avoid:** Make one DAO transaction for the audit parent and all children; add a uniqueness/composite-key constraint. **Warning sign:** tests query only the parent table. `[CITED: https://developer.android.com/reference/kotlin/androidx/room/Transaction]`

### Pitfall 4: Metadata Looks Complete but Omits Error Semantics

**What goes wrong:** An Agent sees parameter formats but not whether invalid argument or element not found can occur. **Why:** Current instructions focus on happy-path behavior, while metadata has no separate project-level error catalog. **Avoid:** Include possible typed errors and triggers in each function instruction and in the shared Contract descriptor; assert both. `[VERIFIED: generated todo_app_functions.xml inspection]`

### Pitfall 5: UI Contract and Generated Metadata Drift

**What goes wrong:** A human reads rules different from what the Agent receives. **Why:** Two prose copies evolve separately. **Avoid:** Shared compile-time constants plus generated-inventory parity tests; do not scrape generated XML at runtime. **Warning sign:** Contract cards contain freehand rule strings. `[VERIFIED: D-16 and generated metadata inspection]`

### Pitfall 6: Relative Timestamps Freeze

**What goes wrong:** A row remains “just now” while the screen stays open. **Why:** Room emits on database changes, not passage of time. **Avoid:** Recompute from one screen-level time tick and on resume; test formatter boundaries with fixed values. `[CITED: https://developer.android.com/training/data-storage/room/async-queries]`

### Pitfall 7: Query Detail Loses Ordering or Count

**What goes wrong:** Returned Todos reorder in the sheet or count is recomputed instead of showing the exact returned field. **Why:** Child relations are treated as implicitly ordered, or the UI derives count. **Avoid:** Persist explicit ordinal and exact result count; sort by ordinal during mapping. `[VERIFIED: TodoQueryResult.kt and D-07]`

### Pitfall 8: Database Migration Passes Fresh-Install Tests Only

**What goes wrong:** New installs work, but upgrades crash or erase Todos. **Why:** Only schema version 2 is tested. **Avoid:** Use schema 1 with `MigrationTestHelper`, insert v1 Todo data, run `MIGRATION_1_2`, validate schema, reopen with the production builder, and confirm Todo + empty history. `[CITED: https://developer.android.com/reference/androidx/room/testing/MigrationTestHelper]`

### Pitfall 9: Alpha10 API Examples Are Internally Inconsistent

The current release page and current API references can disagree in snippets (for example, older service artifact or manager-compat examples remain visible). Use the codebase's already-resolving alpha10 imports and generated output as the build truth, and use release/API pages for behavioral contracts. `[VERIFIED: current build output]` `[CITED: https://developer.android.com/jetpack/androidx/releases/appfunctions]`

## Code Examples

### Explicit Room Migration

```kotlin
// Pattern source: https://developer.android.com/training/data-storage/room/migrating-db-versions
val MIGRATION_1_2 = object : Migration(1, 2) {
    override fun migrate(db: SupportSQLiteDatabase) {
        db.execSQL("CREATE TABLE IF NOT EXISTS `app_function_invocations` (...)")
        db.execSQL("CREATE TABLE IF NOT EXISTS `app_function_invocation_inputs` (...)")
        db.execSQL("CREATE TABLE IF NOT EXISTS `app_function_invocation_todos` (...)")
        db.execSQL(
            "CREATE INDEX IF NOT EXISTS `index_app_function_invocations_capturedAtMillis` " +
                "ON `app_function_invocations` (`capturedAtMillis`)",
        )
    }
}

Room.databaseBuilder(context, TodoDatabase::class.java, name)
    .addMigrations(MIGRATION_1_2)
    .build()
```

The executor must replace ellipses with SQL exactly matching Room's exported schema 2 and include foreign keys/index names expected by schema validation. `[CITED: https://developer.android.com/training/data-storage/room/migrating-db-versions]`

### Newest-First Observable Aggregate

```kotlin
// Pattern sources:
// https://developer.android.com/training/data-storage/room/async-queries
// https://developer.android.com/reference/kotlin/androidx/room/Transaction
@Transaction
@Query(
    "SELECT * FROM app_function_invocations " +
        "ORDER BY capturedAtMillis DESC, invocationId DESC",
)
fun observeNewestFirst(): Flow<List<InvocationWithDetails>>
```

Use a unique invocation ID as the deterministic tie-breaker and explicitly sort each relation's children by ordinal in the mapper. `[VERIFIED: deterministic-design recommendation]`

### Shared Instruction Constants

```kotlin
object TodoFunctionContract {
    const val CREATE_PURPOSE =
        "Creates one pending Todo ... Returns ... Possible error: INVALID_ARGUMENT ..."
    const val TODO_ID = "Opaque stable Todo ID returned by creation or a query."
    const val ISO_DATE = "Valid calendar date in ISO YYYY-MM-DD format."

    val functions: List<FunctionContract> = listOf(
        FunctionContract(
            name = "createTodo",
            purpose = CREATE_PURPOSE,
            // typed signature, parameters, result fields, errors, rules, example
        ),
    )
}

@AppFunction
@AppFunctionInstruction(TodoFunctionContract.CREATE_PURPOSE)
suspend fun createTodo(
    @AppFunctionInstruction(TodoFunctionContract.DESCRIPTION) description: String,
    @AppFunctionInstruction(TodoFunctionContract.ISO_DATE) dueDate: String,
): @AppFunctionInstruction(TodoFunctionContract.CREATE_RESULT) TodoFunctionResult
```

Annotation arguments must remain compile-time constants; the UI descriptor can reference those constants directly. `[VERIFIED: Kotlin/compiler constraint observed by existing annotation usage]`

### Provider-Boundary Audit Shape

```kotlin
suspend fun createTodo(description: String, dueDate: String): TodoFunctionResult {
    val invocation = InvocationDraft(
        function = TodoFunctionName.CREATE,
        capturedAtMillis = clock.millis(),
        inputs = listOf(
            InvocationInput("description", description),
            InvocationInput("dueDate", dueDate),
        ),
    )
    return try {
        val result = repository.createTodo(
            description,
            dueDate,
            origin = TodoCreationOrigin.APP_FUNCTION,
        ).toFunctionResult()
        history.recordSuccess(invocation, result)
        result
    } catch (error: TodoValidationException) {
        val message = error.message ?: "Invalid Todo input"
        history.recordFailure(invocation, "INVALID_ARGUMENT", message)
        throw AppFunctionInvalidArgumentException(message)
    }
}
```

Factor the repeated control flow, but keep mappings explicit enough that each function's inputs, result shape, and documented failures remain exhaustive. `[CITED: https://developer.android.com/reference/androidx/appfunctions/AppFunction]`

## State of the Art

| Old / Existing Approach | Current Phase 4 Approach | When / Why | Impact |
|---|---|---|---|
| Alpha09-era configuration/provider examples | `@AppFunctionServiceEntryPoint` with annotations declared inside the service | alpha10, released 2026-07-01 | Keep the existing generated-service architecture; do not regress to stale examples. `[CITED: https://developer.android.com/jetpack/androidx/releases/appfunctions]` |
| KDoc-only or sparse metadata | Explicit `@AppFunctionInstruction` on function/parameter/return/type/property | alpha10 | Agents receive purpose and field semantics in `AppFunctionMetadata`. `[CITED: https://developer.android.com/reference/androidx/appfunctions/AppFunctionInstruction]` |
| Transient replay-zero Agent feedback | Durable Room invocation aggregates | Phase 4 requirement | History survives process death while transient snackbar attribution remains non-replaying. `[VERIFIED: TodoRepository.kt and requirements]` |
| Todo-only Room schema v1 | Todo + audit schema v2 with explicit migration | Phase 4 | Existing Todo data is preserved and attempts become durable. `[VERIFIED: current schema]` |

**Deprecated/outdated for this project:**

- Activity-scoped runtime registration: service-based functions are globally scoped and do not require an Activity ID. `[CITED: https://developer.android.com/reference/androidx/appfunctions/metadata/AppFunctionMetadata]`
- `AppFunctionConfiguration`-based provider setup: alpha10 release notes say it is being replaced by `AppFunctionServiceEntryPoint`. `[CITED: https://developer.android.com/jetpack/androidx/releases/appfunctions]`
- Destructive Room fallback: incompatible with the persistent Todo/history contract. `[CITED: https://developer.android.com/training/data-storage/room/migrating-db-versions]`

## Assumptions Log

| # | Claim | Section | Risk if Wrong |
|---|---|---|---|
| A1 | An installed debug build may currently contain stale indexed App Function metadata; ADB/device state was unavailable in the research sandbox. | Runtime State Inventory | Low for planning; Phase 5 must reinstall and inspect authoritative platform state. |

## Open Questions — RESOLVED

1. **What should happen if audit persistence itself fails after a Todo mutation commits?**
   - What we know: required successful and typed-failure paths must persist complete audit rows; Room can make the audit aggregate internally atomic. `[VERIFIED: requirements]` `[CITED: https://developer.android.com/reference/kotlin/androidx/room/Transaction]`
   - What's unclear: the product does not define a typed caller-facing category for local audit-storage failure, and wrapping existing repository operations in an outer transaction risks changing replay-zero event timing. `[VERIFIED: CONTEXT.md and TodoRepository.kt]`
   - Recommendation: persist before returning/rethrowing; let unexpected storage failure fail the App Function rather than falsely return an audited success, but do not invent a documented business error category. Test all normal success/failure paths and audit aggregate rollback. Leave disk-corruption/exhaustion semantics outside v1 unless implementation exposes a safe existing internal-error mapping. `[VERIFIED: design recommendation]`
   - **RESOLVED:** Phase 4 adopts the recommendation. Audit-storage failures remain infrastructure failures; they are not converted into INVALID_ARGUMENT, ELEMENT_NOT_FOUND, or any new documented business category. Normal success and documented typed-failure paths persist before return/rethrow, while aggregate-write rollback is tested independently.

2. **Does “every attempt” include requests rejected by generated transport before an annotated method begins?**
   - What we know: the six service methods can record exact, successfully decoded parameters plus all existing domain/typed failures. The generated bridge handles function lookup and parameter decoding before method entry. `[VERIFIED: generated TodoAppFunctionService.kt inspection]`
   - What's unclear: no user decision requires replacing/intercepting the generated bridge, and doing so would fight the alpha10 provider architecture. `[VERIFIED: CONTEXT.md]`
   - Recommendation: define Phase 4 automated acceptance around every invocation that reaches one of the six typed service methods, including all documented invalid-argument/not-found outcomes. Leave malformed transport/unknown-function platform failures to Phase 5 observation rather than hand-writing a service bridge. `[CITED: https://developer.android.com/reference/androidx/appfunctions/AppFunctionServiceEntryPoint]`
   - **RESOLVED:** Phase 4 audits decoded calls that reach one of the six provider methods, including every documented invalid-argument and element-not-found path. Transport decode failures and unknown-function failures that occur before method entry remain platform behavior observed in Phase 5; Phase 4 does not replace the generated bridge.

## Environment Availability

| Dependency | Required By | Available | Version | Fallback |
|---|---|---:|---|---|
| JDK | Gradle/AGP | Yes | Local `java` reports 21.0.11; project baseline is JDK 17 | Use the already-established project JDK 17 command if a toolchain mismatch occurs. `[VERIFIED: local command and project stack]` |
| Gradle wrapper/dependency cache | Build/tests | Present, but sandboxed invocation could not acquire the wrapper lock | Wrapper 9.5.0 configured | Run with the approved/escalated Gradle command during execution. `[VERIFIED: local command and wrapper config]` |
| Android SDK / ADB | Connected migration/UI/system checks | ADB 37.0.0 installed; daemon startup blocked by research sandbox, device availability unconfirmed | 37.0.0 | Local Robolectric/compile checks first; connected checks require normal host access. `[VERIFIED: local adb output]` |
| Existing test infrastructure | Unit/provider/UI/migration tests | Yes | JUnit 4, Robolectric 4.16.1, AndroidX Test, Room testing, Compose UI test | None. `[VERIFIED: app/build.gradle.kts]` |

**Missing dependencies with no fallback:** None identified.

**Missing dependencies with fallback:** Connected device state was unavailable in the research sandbox; Phase 4 can compile and run local tests first, while device tests run with normal ADB access.

## Validation Architecture

### Test Framework

| Property | Value |
|---|---|
| Framework | JUnit 4 + Robolectric/generated App Function service + AndroidX instrumented Room/Compose tests |
| Config file | `app/build.gradle.kts`; Room schemas in `app/schemas/` |
| Quick run command | `./gradlew :app:testDebugUnitTest` |
| Full suite command | `./gradlew :app:testDebugUnitTest :app:connectedDebugAndroidTest :app:assembleDebug` |

The current App Function test result XML shows 24 provider/reactive tests passing before Phase 4 changes; this is useful regression coverage but not Phase 4 acceptance by itself. `[VERIFIED: app/build/test-results inspection]`

### Phase Requirements -> Test Map

| Req ID | Behavior | Test Type | Automated Command | File Exists? |
|---|---|---|---|---|
| DISC-01 | Exactly six functions are discoverable | Robolectric `AppFunctionTestRule`/inventory | `./gradlew :app:testDebugUnitTest --tests '*TodoContractMetadataTest*'` | No - Wave 0 |
| DISC-02 | Every function describes use and result | Generated metadata parity | same metadata command | No - Wave 0 |
| DISC-03 | Every parameter/response field is described | Generated metadata component assertions | same metadata command | No - Wave 0 |
| DISC-04 | Stable ID, ISO date, exclusive pending deadline, completed-inclusive partial search semantics are explicit | Metadata/catalog semantic assertions | same metadata command plus generated XML assertions after `:app:assembleDebug` | No - Wave 0 |
| DISC-05 | Six service-backed functions remain global with UI closed | Manifest/generated-service assertion + local service execution; installed proof remains Phase 5 | `./gradlew :app:testDebugUnitTest --tests '*TodoContractMetadataTest*' :app:assembleDebug` | Partial - existing service tests, new global-scope/contract test needed |
| DIAG-01 | Every successful/failed method attempt stores function, exact inputs, outcome, timestamp | Robolectric generated dispatch + Room | `./gradlew :app:testDebugUnitTest --tests '*AppFunctionInvocationAuditTest*'` | No - Wave 0 |
| DIAG-02 | Typed category and actionable message persist | Robolectric failure matrix | same audit command | No - Wave 0 |
| DIAG-03 | History survives database close/reopen and schema upgrade | Instrumented Room persistence/migration | `./gradlew :app:connectedDebugAndroidTest -Pandroid.testInstrumentationRunnerArguments.class=io.github.ole.todo.data.InvocationPersistenceTest,io.github.ole.todo.data.TodoDatabaseMigrationTest` | No - Wave 0 |
| DIAG-04 | Dedicated UI observes newest-first history | Compose instrumented | `./gradlew :app:connectedDebugAndroidTest -Pandroid.testInstrumentationRunnerArguments.class=io.github.ole.todo.ui.DiagnosticsScreenTest` | No - Wave 0 |
| DIAG-05 | Status and complete details render; IDs copy | Compose instrumented + formatter unit | same Diagnostics command plus `:app:testDebugUnitTest --tests '*InvocationPresentationTest*'` | No - Wave 0 |
| DIAG-06 | Direct UI operations do not create audit records | Repository/UI integration | audit test + Diagnostics Compose test | No - Wave 0 |
| DIAG-07 | Contract contains all six matching semantics/examples | Catalog unit + Compose instrumented + metadata parity | metadata command + Diagnostics command | No - Wave 0 |

### Sampling Rate

- **Per task commit:** Run the focused new test class plus `./gradlew :app:testDebugUnitTest` when shared provider/database code changes.
- **Per wave merge:** `./gradlew :app:testDebugUnitTest :app:compileDebugAndroidTestKotlin :app:assembleDebug`.
- **Phase gate:** `./gradlew :app:testDebugUnitTest :app:connectedDebugAndroidTest :app:assembleDebug` green before `$gsd-verify-work`; explicitly defer intended external-Agent certification to Phase 5.

### Wave 0 Gaps

- [ ] `app/src/test/.../TodoContractMetadataTest.kt` - exact inventory, instructions, parameter/result metadata, catalog parity, global/service assumptions.
- [ ] `app/src/test/.../AppFunctionInvocationAuditTest.kt` - all six successes and documented typed failure paths, exact pre-normalization inputs, newest-first ties, no direct-UI rows.
- [ ] `app/src/test/.../InvocationPresentationTest.kt` - summary/time/error/result mapping with fixed time and complete ordered fields.
- [ ] `app/src/androidTest/.../TodoDatabaseMigrationTest.kt` - schema 1 to 2 validation and preservation of existing Todo rows.
- [ ] `app/src/androidTest/.../InvocationPersistenceTest.kt` - close/reopen durability, aggregate completeness, order.
- [ ] `app/src/androidTest/.../DiagnosticsScreenTest.kt` - navigation, default History tab, empty state, statuses, detail sheet, Copy buttons, Contract cards/examples, accessibility text.

## Security Domain

### Applicable ASVS Categories

| ASVS Category | Applies | Standard Control |
|---|---|---|
| V2 Authentication | No app-owned authentication | Android authorizes external callers; this provider does not create accounts or credentials. `[VERIFIED: project boundary and manifest]` |
| V3 Session Management | No | No user/session token state exists. `[VERIFIED: repository inspection]` |
| V4 Access Control | Yes | Preserve exported generated service guarded by `android.permission.BIND_APP_FUNCTION_SERVICE`; do not add an unprotected custom service/activity API. `[VERIFIED: AndroidManifest.xml]` |
| V5 Input Validation | Yes | Continue domain validation of nonblank descriptions/search, exact ISO calendar dates, and exact stable IDs; use Room-bound parameters rather than SQL concatenation. `[VERIFIED: TodoRepository.kt and TodoDao.kt]` |
| V6 Cryptography | No | No custom encryption/signing protocol is required or introduced in this phase. `[VERIFIED: phase scope]` |

### Known Threat Patterns for Android/Room/App Functions

| Pattern | STRIDE | Standard Mitigation |
|---|---|---|
| Unauthorized cross-app invocation | Elevation of privilege | Keep the platform binding permission and generated service contract; acceptance caller must be authorized by Android. `[VERIFIED: AndroidManifest.xml]` |
| SQL injection through exact audit values | Tampering | Use Room entity inserts and bound DAO parameters; never concatenate caller strings into SQL. `[CITED: https://developer.android.com/training/data-storage/room/accessing-data]` |
| Direct UI action mislabeled as Agent action | Repudiation | Record only at the generated provider's six base methods; test direct repository/UI paths produce zero audit rows. `[VERIFIED: DIAG-06 and repository architecture]` |
| Audit record partial/tampered shape | Tampering | Parent/child foreign keys, composite keys/ordinals, closed enums validated during mapping, and transactional aggregate writes. `[CITED: https://developer.android.com/reference/kotlin/androidx/room/Transaction]` |
| Sensitive Todo text exposed beyond intended UI | Information disclosure | Keep history local, do not add export/share/deep-link endpoints, and show details only inside the app's Diagnostics UI. Export is explicitly deferred. `[VERIFIED: phase constraints]` |
| Unbounded local history growth | Denial of service | Accepted v1 risk because retention/clearing is explicitly deferred; keep indexed newest-first reads and lazy rendering, and do not silently add retention that violates the locked scope. `[VERIFIED: Deferred Ideas]` |

## Project Constraints (from AGENTS.md)

- Target Android 16+; the provider must use the standard App Functions API. `[VERIFIED: AGENTS.md]`
- Persist Todo state and invocation history locally across app/process closure. `[VERIFIED: AGENTS.md]`
- Existing mutations accept only opaque stable IDs. `[VERIFIED: AGENTS.md]`
- Due dates remain calendar dates, not timestamps. `[VERIFIED: AGENTS.md]`
- This repository implements the provider Todo app, not the external Agent. `[VERIFIED: AGENTS.md]`
- Keep compile SDK 37, target/min 36, alpha10 App Functions, Room 2.8.4, Compose/Material 3, KSP, and JDK 17-compatible build settings unless a separate workflow changes the stack. `[VERIFIED: AGENTS.md]`
- Use suspend App Functions and asynchronous Room APIs; do not perform storage work on the main thread. `[VERIFIED: AGENTS.md]` `[CITED: https://developer.android.com/reference/androidx/appfunctions/AppFunction]`
- Use `@AppFunctionSerializable` supported transport shapes and ISO strings at the function boundary. `[VERIFIED: AGENTS.md]`
- Follow existing architecture patterns because no separate conventions/architecture map or project skills are defined. `[VERIFIED: AGENTS.md and project skill discovery]`
- Planning artifacts may be written through this active GSD plan-phase workflow; implementation edits must later run through `$gsd-execute-phase`. `[VERIFIED: AGENTS.md workflow enforcement]`

## Sources

### Primary / authoritative

- https://developer.android.com/jetpack/androidx/releases/appfunctions - alpha10 date and API changes.
- https://developer.android.com/reference/androidx/appfunctions/AppFunctionServiceEntryPoint - generated service entry point.
- https://developer.android.com/reference/androidx/appfunctions/AppFunctionInstruction - metadata instruction targets and precedence.
- https://developer.android.com/reference/androidx/appfunctions/AppFunction - typed errors, suspend/threading, supported types, descriptions.
- https://developer.android.com/reference/androidx/appfunctions/metadata/AppFunctionMetadata - metadata fields and global service scope.
- https://developer.android.com/reference/androidx/appfunctions/testing/AppFunctionTestRule - local discovery/execution test setup and system-test caveat.
- https://developer.android.com/training/data-storage/room/migrating-db-versions - migration paths, schema export, testing, destructive fallback warning.
- https://developer.android.com/reference/androidx/room/testing/MigrationTestHelper - schema-based migration validation.
- https://developer.android.com/training/data-storage/room/async-queries - suspend and observable Flow behavior.
- https://developer.android.com/reference/kotlin/androidx/room/Transaction - transaction success/rollback behavior.
- https://developer.android.com/reference/kotlin/androidx/compose/material3/PrimaryTabRow.composable - primary tab placement and behavior.
- https://developer.android.com/develop/ui/compose/accessibility/semantics - Compose semantics, icon descriptions, and pane semantics.
- https://developer.android.com/reference/android/text/format/DateUtils - platform relative-time formatting.

### Repository evidence

- `BaseTodoAppFunctionService.kt`, `TodoFunctionResult.kt`, `TodoQueryResult.kt` - six methods, typed mapping, complete result shapes.
- `TodoRepository.kt`, `TodoDao.kt`, `TodoDatabase.kt`, exported schema 1 - call paths, replay-zero events, persistence/migration baseline.
- `MainActivity.kt`, `TodoScreen.kt`, `TodoViewModel.kt` - current single-screen UI shell and established Compose patterns.
- Generated `TodoAppFunctionService.kt`, inventory, and `todo_app_functions.xml` - actual alpha10 generated bridge/metadata.
- `app/build.gradle.kts`, `gradle/libs.versions.toml`, current test result XML - pinned stack and test baseline.

## Metadata

**Confidence breakdown:**

- Standard stack: HIGH - pinned dependencies and current official AndroidX release/API pages agree.
- Architecture: HIGH - based on the repository's single service boundary, Room source of truth, and Compose shell.
- App Functions edge behavior: MEDIUM-HIGH - alpha10 is a preview and some official snippets retain stale names/artifacts; current compiling generated output is the tie-breaker.
- Persistence/migration: HIGH - stable Room APIs, committed schema 1, and official migration guidance.
- UI/accessibility: HIGH - locked decisions align with Material 3/Compose semantics guidance.

**Research mode:** generic-agent workaround for the required `gsd-phase-researcher` role; the runtime did not expose typed agent dispatch.

**Research date:** 2026-07-22
**Valid until:** 2026-07-29 for App Functions alpha APIs; 2026-08-21 for stable Room/Compose guidance.
