# Phase 1: Create and See - Research

**Researched:** 2026-07-20
**Domain:** Android 16 App Functions provider, Room persistence, and reactive Compose UI
**Confidence:** HIGH for the product architecture and stable Android libraries; MEDIUM for the preview App Functions integration until an installed API 36 build proves generation and execution

<user_constraints>
## User Constraints (from CONTEXT.md)

### Locked Decisions

## Implementation Decisions

### App Identity

- **D-01:** Use `io.github.ole.todo` as the Android application ID and Agent-facing package identity.
- **D-02:** Use **Todo - AI** as the launcher label.
- **D-03:** Use a Material 3 checkmark/Todo identity with a subtle AI sparkle motif.
- **D-04:** Enable Material dynamic colors when available, with an indigo fallback palette.

### Creation Flow

- **D-05:** A floating action button opens Todo creation in a modal bottom sheet.
- **D-06:** Due-date entry uses a Material date picker; the creation form does not expose an editable ISO text field.
- **D-07:** Validate fields live and keep the Create action disabled until the description and due date are valid.
- **D-08:** After successful creation, close the bottom sheet and ensure the created Todo is revealed in its sorted list position.

### Todo List Presentation

- **D-09:** Render each Todo as a compact, touch-friendly Material card.
- **D-10:** Display due dates in localized human-readable form; do not show the ISO value in the primary list UI.
- **D-11:** The empty list uses a friendly checkmark/sparkle illustration, “No todos yet” messaging, and guidance to use the Add button.
- **D-12:** When a Todo created through App Functions appears while the list is visible, apply a brief tonal highlight animation, then return it to normal card styling.
- **D-13:** Keep cards neutral and render overdue due dates with the Material error color.
- **D-14:** Render long descriptions on one line with an ellipsis.
- **D-15:** Divide the list into **Overdue**, **Today**, and **Upcoming** groups.
- **D-16:** Within each group, preserve the locked due-date-then-stable-ID ordering.

### Walking-Skeleton Proof

- **D-17:** Build the walking skeleton UI-first: prove a Todo created in the UI persists across app/process recreation before connecting `createTodo`.
- **D-18:** The first skeleton UI is a functional Material shell using the final app identity, a basic list, the add bottom sheet, and the date picker. Refined grouping, animation, and illustration can follow later within the phase.
- **D-19:** The App Function skeleton proof uses an installed API 36 build, inspects generated metadata with platform tooling, invokes `createTodo` through supported platform tooling or a test harness while the activity is closed, then verifies the item after reopening.
- **D-20:** The walking-skeleton gate requires one successful persisted UI creation and one successful background `createTodo`. Invalid-input, duplicate-description, distinct-ID, and full reactive behavior coverage follow later in Phase 1.

### the agent's Discretion

- Android module/package structure, dependency injection approach, Room table/DAO names, stable-ID generation mechanism, and model-to-DTO mapping details.
- Exact indigo fallback color values, icon artwork execution, typography, spacing, card elevation, animation duration, and localized date-format pattern.
- Exact testing libraries and division between local, Robolectric, instrumented, and shell-driven checks, provided the installed API 36 proof remains present.
- Error-message wording, accessibility labels, keyboard behavior, and focus management consistent with the locked flow.

### Deferred Ideas (OUT OF SCOPE)

None — discussion stayed within the Phase 1 boundary.
</user_constraints>

<phase_requirements>
## Phase Requirements

| ID | Description | Research Support |
|----|-------------|------------------|
| TODO-01 | Each Todo has an opaque stable ID that remains unchanged for the lifetime of the item. | Generate a UUID once in the repository, store it as the Room primary key, and return the stored value unchanged. |
| TODO-02 | Each Todo stores a nonblank description, a calendar due date, and a completion status. | Validate the trimmed description and strict ISO date before one atomic Room insert; initialize `completed=false`. |
| TODO-03 | Todo data persists across application closure, process death, and device restart. | Use a file-backed Room database as the only durable source of truth. |
| TODO-04 | Duplicate Todo descriptions are allowed and remain independently addressable by stable ID. | Do not put a uniqueness constraint on description; use the opaque ID as the sole primary key. |
| TODO-05 | Due-date inputs use a valid ISO `YYYY-MM-DD` calendar date without time-of-day or time-zone semantics. | Validate an exact-width ISO string with `LocalDate`; store the canonical string and never convert it through an instant or zone. |
| UI-01 | A user can view persisted Todos in deterministic due-date-then-ID order. | Put `ORDER BY dueDate ASC, id ASC` in the observable Room query; fixed-width canonical ISO dates sort chronologically. |
| UI-02 | A user can create a Todo by entering a nonblank description and valid due date. | Hoist form state in a ViewModel and route submission through the same repository used by App Functions. |
| UI-07 | The UI reactively reflects Todo mutations made through App Functions without requiring an application restart. | Expose the Room query as `Flow<List<Todo>>` and collect it with `collectAsStateWithLifecycle`. |
| FUNC-01 | An Agent can invoke `createTodo(description, dueDate)` to persist a Todo and receive its stable ID, description, due date, and completion status. | Use alpha10 `@AppFunctionServiceEntryPoint`, `@AppFunction`, and an `@AppFunctionSerializable` result DTO over the shared repository. |
| FUNC-02 | `createTodo` rejects a blank description or invalid calendar date with an App Function invalid-argument error. | Map repository validation failures to `AppFunctionInvalidArgumentException` before any insert. |
</phase_requirements>

## Summary

Phase 1 should be planned as three vertical proofs: scaffold a buildable Android 16 application, prove UI-to-Room persistence, then attach alpha10 `createTodo` to the same repository and verify the installed provider. The durable state belongs in Room; the Compose UI and generated App Function service are peer entry points. `[VERIFIED: official Android Room, Compose, and App Functions documentation]`

The current App Functions release is `1.0.0-alpha10`, released July 1, 2026. It is a preview and contains a breaking provider change: every `@AppFunction` must be declared in an abstract `AppFunctionService` class annotated with `@AppFunctionServiceEntryPoint`. The compiler generates the concrete service and an XML asset, while the application manifest must declare that generated service with `BIND_APP_FUNCTION_SERVICE` and the current schema/v2 properties. `[VERIFIED: https://developer.android.com/jetpack/androidx/releases/appfunctions and https://developer.android.com/reference/androidx/appfunctions/AppFunctionServiceEntryPoint]`

The phase is not complete when local tests pass. `AppFunctionTestRule` simulates cross-app interaction and explicitly recommends real system-level testing. The walking-skeleton gate therefore needs an installed API 36 build, metadata inspection, execution while no activity is open, and a persisted result visible after reopening. `[VERIFIED: https://developer.android.com/reference/androidx/appfunctions/testing/AppFunctionTestRule and https://developer.android.com/agents/skills/device-ai/appfunctions/references/adb-interaction-testing]`

**Primary recommendation:** implement the UI-persistence slice first, keep the App Functions adapter thin, and make the installed API 36 metadata/background execution check a blocking Phase 1 task rather than an end-of-project check.

## Architectural Responsibility Map

| Capability | Primary Tier | Secondary Tier | Rationale |
|------------|--------------|----------------|-----------|
| Todo creation rules | Domain/repository | UI and App Function adapters | One validator and use case prevents entry-point drift. `[VERIFIED: project architecture research plus official Android architecture guidance]` |
| Stable ID allocation | Domain/repository | Room storage | Identity must be generated once and persisted, not recalculated by a caller or UI. `[VERIFIED: Phase requirements]` |
| Durable Todo state | Database/storage | Repository | Room is the process-safe source of truth. `[VERIFIED: https://developer.android.com/training/data-storage/room]` |
| Reactive list | Compose client | Room observable query | Room `Flow` invalidation drives lifecycle-aware recomposition. `[VERIFIED: https://developer.android.com/training/data-storage/room/async-queries and https://developer.android.com/develop/ui/compose/state]` |
| External execution | Generated App Function service | Repository | The platform owns binding/IPC; the generated service delegates business behavior. `[VERIFIED: AppFunctionServiceEntryPoint reference]` |
| Agent-visible result/errors | App Functions transport adapter | Domain validation | DTOs and typed exceptions are IPC concerns; validation remains shared. `[VERIFIED: AppFunction and AppFunctionSerializable references]` |
| Agent insertion highlight | Compose client | Process-local repository event | The durable list comes from Room; a no-replay event supplies transient origin only while UI is visible. `[ASSUMED]` |

## Project Constraints (from AGENTS.md)

- Target Android 16+ with `compileSdk` 37 and `targetSdk`/`minSdk` 36. App Functions alpha10 and Lifecycle 2.11 require the newer compile surface without changing the runtime boundary. `[VERIFIED: resolved Maven AAR metadata and user-approved architecture decision]`
- Persist Todo state locally; do not use an in-memory store as the source of truth. `[VERIFIED: AGENTS.md]`
- Existing-item identity is an opaque stable ID; Phase 1 must create and return that ID. `[VERIFIED: AGENTS.md and TODO-01]`
- Treat due dates as calendar dates without time-of-day or time-zone semantics. `[VERIFIED: AGENTS.md and TODO-05]`
- Implement only the provider application; the external Agent is outside this repository. `[VERIFIED: AGENTS.md]`
- Use App Functions `1.0.0-alpha10`, Room `2.8.4`, Compose UI `1.11.4`, Material 3 `1.4.0`, AGP `9.3.0`, Gradle `9.5.0`, and JDK 17 as the planned stack. `[VERIFIED: AGENTS.md and official release pages checked 2026-07-20]`
- Use KSP, supported primitive/string/serializable App Function DTOs, ISO strings at the transport boundary, and explicit mapping between transport, domain, and Room models. `[VERIFIED: AGENTS.md and AppFunctionSerializable reference]`
- Keep storage work off the main thread; App Function methods should be `suspend`. `[VERIFIED: AGENTS.md and AppFunction reference]`
- Do not introduce Hilt for this one-module walking skeleton; use an `Application`-owned container/factory unless dependency construction becomes materially complex. `[VERIFIED: AGENTS.md stack guidance]`
- Keep planning and implementation changes inside the GSD workflow. `[VERIFIED: AGENTS.md]`

## Standard Stack

### Core

| Library/tool | Version | Purpose | Why standard |
|--------------|---------|---------|--------------|
| Android SDK | compile 37, target/min 36 | API 37 compile surface with Android 16 App Functions runtime boundary | Current alpha10 dependencies require compile SDK 37, while `AppFunctionService` and the product runtime floor remain API 36. `[VERIFIED: resolved Maven AAR metadata and AppFunctionService API reference]` |
| Android Gradle Plugin | 9.3.0 | Android build and built-in Kotlin | AGP 9.3 supports API 37 maximum, Gradle 9.5.0, Build Tools 36.0.0, and JDK 17 baseline. `[VERIFIED: https://developer.android.com/build/releases/agp-9-3-0-release-notes]` |
| Gradle | 9.5.0 | Build runtime and wrapper | This is AGP 9.3's minimum/default version. `[VERIFIED: AGP 9.3 release notes]` |
| JDK | 17 toolchain | Build JVM | This is AGP 9.3's minimum/default JDK. `[VERIFIED: AGP 9.3 release notes]` |
| App Functions | 1.0.0-alpha10 | Typed provider API, code generation, metadata, local integration tests | It is the current alpha as of 2026-07-20 and introduced the current service entry-point model. `[VERIFIED: AndroidX App Functions release page]` |
| Compose UI/runtime/foundation | 1.11.4 | Reactive native UI | Current stable AndroidX Compose line as of 2026-07-20. `[VERIFIED: https://developer.android.com/jetpack/androidx/versions]` |
| Compose Material 3 | 1.4.0 | Locked Material components, date picker, sheet, dynamic color | Current stable Material 3 line as of 2026-07-20. `[VERIFIED: https://developer.android.com/jetpack/androidx/releases/compose-material3]` |
| Room | 2.8.4 | File-backed persistence and observable DAO | Current stable Room release; Kotlin projects use KSP. `[VERIFIED: https://developer.android.com/jetpack/androidx/releases/room]` |

### Supporting

| Library | Version | Purpose | When to use |
|---------|---------|---------|-------------|
| `androidx.appfunctions:appfunctions` | 1.0.0-alpha10 | Annotations, DTO metadata, manager, typed exceptions | Main and test code. `[VERIFIED: App Functions release page]` |
| `androidx.appfunctions:appfunctions-compiler` | 1.0.0-alpha10 | Generated service and XML | `ksp` and `kspTest`. `[VERIFIED: App Functions release page and AppFunctionTestRule reference]` |
| `androidx.appfunctions:appfunctions-testing` | 1.0.0-alpha10 | Local/Robolectric discovery and execution | Fast provider contract tests. `[VERIFIED: AppFunctionTestRule reference]` |
| `androidx.room:room-runtime`, `room-ktx`, `room-compiler` | 2.8.4 | Room runtime, coroutines/Flow, KSP | Domain persistence. `[VERIFIED: Room release and async-query pages]` |
| `androidx.activity:activity-compose` | 1.13.0 | Compose activity host | App launcher activity. `[VERIFIED: https://developer.android.com/jetpack/androidx/releases/activity]` |
| `androidx.lifecycle:lifecycle-runtime-compose`, `lifecycle-viewmodel-compose` | 2.11.0 | Lifecycle-aware Flow collection and ViewModel integration | UI state boundary. `[VERIFIED: https://developer.android.com/jetpack/androidx/releases/lifecycle]` |
| KSP Gradle plugin | 2.3.4 | Symbol processing for App Functions and Room | Required processor path with built-in Kotlin. `[CITED: https://developer.android.com/build/migrate-to-ksp]` |
| JUnit 4, Robolectric, AndroidX Test, Compose UI Test | resolved stable set | Unit, local provider, device DB, and UI tests | Wave 0 test infrastructure. `[VERIFIED: official AppFunctionTestRule, Room testing, and Compose testing guidance]` |

### Required Gradle shape

```kotlin
// Source: AndroidX release pages and AppFunctionTestRule reference.
plugins {
    id("com.android.application") version "9.3.0"
    id("com.google.devtools.ksp") version "2.3.4"
}

android {
    namespace = "io.github.ole.todo"
    compileSdk = 37
    defaultConfig {
        applicationId = "io.github.ole.todo"
        minSdk = 36
        targetSdk = 36
    }
}

dependencies {
    implementation("androidx.appfunctions:appfunctions:1.0.0-alpha10")
    ksp("androidx.appfunctions:appfunctions-compiler:1.0.0-alpha10")
    testImplementation("androidx.appfunctions:appfunctions-testing:1.0.0-alpha10")
    kspTest("androidx.appfunctions:appfunctions-compiler:1.0.0-alpha10")

    implementation("androidx.room:room-runtime:2.8.4")
    implementation("androidx.room:room-ktx:2.8.4")
    ksp("androidx.room:room-compiler:2.8.4")
}

ksp {
    arg("appfunctions:aggregateAppFunctions", "true")
    arg("room.schemaLocation", "$projectDir/schemas")
}
```

AGP 9 enables built-in Kotlin; do not also apply `org.jetbrains.kotlin.android`. `[VERIFIED: https://developer.android.com/build/migrate-to-built-in-kotlin]`

### Alternatives Considered

| Instead of | Could use | Tradeoff |
|------------|-----------|----------|
| One application module | Multiple feature/library modules | Adds generation and wiring seams before the first proof; split only when later phases create meaningful boundaries. `[ASSUMED]` |
| Application-owned dependency container | Hilt | Hilt is valuable at larger construction graphs, but unnecessary for one database, repository, activity, and service. `[VERIFIED: locked AGENTS.md recommendation]` |
| Room | Raw SQLite | Raw SQLite would hand-roll invalidation, mapping, schema validation, and test support. `[VERIFIED: official Room architecture/testing docs]` |
| Generated Jetpack service | Raw platform `AppFunctionService` | Raw APIs are useful for platform-internals tests, but lose the locked type-safe generator path. `[VERIFIED: platform package overview recommends Jetpack for most developers]` |

## Package Legitimacy Audit

The GSD legitimacy seam supports npm, PyPI, and crates only; invoking it for Maven returned its documented usage error. Maven coordinates were therefore checked against official Android Developers dependency pages rather than assigned an unsupported registry verdict. `[VERIFIED: local `gsd-tools` execution and official AndroidX release pages]`

| Package group | Registry | Authority | Version | Verdict | Disposition |
|---------------|----------|-----------|---------|---------|-------------|
| `androidx.appfunctions:*` | Google Maven | AndroidX release page | 1.0.0-alpha10 | Official preview | Approved, pin exactly |
| `androidx.room:*` | Google Maven | AndroidX Room release page | 2.8.4 | Official stable | Approved |
| `androidx.compose:*` | Google Maven | AndroidX versions/release pages | 1.11.4 / Material3 1.4.0 | Official stable | Approved |
| `androidx.activity:*` | Google Maven | AndroidX Activity release page | 1.13.0 | Official stable | Approved |
| `androidx.lifecycle:*` | Google Maven | AndroidX Lifecycle release page | 2.11.0 | Official stable | Approved |
| `com.google.devtools.ksp` | Gradle Plugin Portal/Google guidance | Official Android KSP migration guide | 2.3.4 | Officially documented | Approved, verify clean build |

**Packages removed due to a SLOP verdict:** none.

**Packages flagged as suspicious:** none. The unresolved risk is compatibility of the complete greenfield dependency graph, not package legitimacy; the first clean build is the gate.

## Architecture Patterns

### System Architecture Diagram

```text
Human tap                         Authorized Agent/platform call
    │                                         │
    ▼                                         ▼
Compose form/ViewModel             Generated TodoAppFunctionService
    │                             (BIND_APP_FUNCTION_SERVICE)
    │                                         │
    └──────── create(description, ISO date, origin) ────────┐
                                                            ▼
                                             TodoRepository / CreateTodo
                                      trim + validate + UUID allocation
                                                            │
                                                            ▼
                                          Room DAO atomic insert
                                                            │
                         ┌──────────────────────────────────┴─────────────┐
                         ▼                                                ▼
               Flow<List<Todo>>                                Create result DTO
           ORDER BY dueDate, id                        id/description/date/completed
                         │
                         ▼
          lifecycle-aware Compose state
      groups + sorted cards + transient Agent highlight
```

### Recommended Project Structure

```text
app/src/main/java/io/github/ole/todo/
├── TodoApplication.kt                # app-scoped container
├── data/local/
│   ├── TodoDatabase.kt
│   ├── TodoEntity.kt
│   └── TodoDao.kt
├── domain/
│   ├── Todo.kt
│   ├── TodoRepository.kt
│   ├── TodoDate.kt
│   └── TodoRepository.kt       # repository plus creation-origin event contract
├── appfunctions/
│   ├── BaseTodoAppFunctionService.kt # annotated abstract generated-service entry point
│   └── TodoFunctionResult.kt          # transport DTO only
└── ui/
    ├── MainActivity.kt
    ├── TodoViewModel.kt
    ├── TodoScreen.kt
    ├── AddTodoSheet.kt
    └── theme/
```

`app/src/test` owns date/domain and Robolectric App Function tests; `app/src/androidTest` owns Room device tests, Compose UI tests, and installed-state helpers. `[ASSUMED]`

### Pattern 1: One repository, two entry points

The activity ViewModel and App Function service must call the same application-scoped repository. Never let the service depend on an activity, ViewModel, composable, or in-memory list. The Android system can instantiate the exported service when no activity exists. `[VERIFIED: AppFunctionService reference and official Android architecture guidance]`

Use a tiny `TodoApplication` container rather than Hilt:

```kotlin
class TodoApplication : Application() {
    val container by lazy {
        AppContainer(
            database = Room.databaseBuilder(
                applicationContext,
                TodoDatabase::class.java,
                "todo.db",
            ).build(),
        )
    }
}
```

### Pattern 2: Canonical domain validation before persistence

Validate before allocating/inserting, return a canonical domain value, and translate only at entry-point boundaries. The App Function adapter maps `InvalidDescription` and `InvalidDueDate` to `AppFunctionInvalidArgumentException`; the UI maps the same failures to inline state. `[VERIFIED: AppFunction typed error guidance and Phase requirements]`

```kotlin
private val exactIsoDate = Regex("""\d{4}-\d{2}-\d{2}""")

fun parseDueDate(raw: String): LocalDate {
    if (!exactIsoDate.matches(raw)) throw InvalidDueDate(raw)
    return try {
        LocalDate.parse(raw, DateTimeFormatter.ISO_LOCAL_DATE)
    } catch (error: DateTimeParseException) {
        throw InvalidDueDate(raw, error)
    }
}
```

This rejects malformed calendar values and prevents implicit time-zone conversion. `[VERIFIED: TODO-05 plus Java `LocalDate`/ISO formatter contract]`

### Pattern 3: Stable identity and deterministic database order

Generate an opaque ID once with `UUID.randomUUID().toString()`, persist it as a `String` primary key, and never derive it from description or due date. Do not add a unique index on description. Store canonical fixed-width ISO dates as text and place sorting in SQL. `[ASSUMED]`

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

@Dao
interface TodoDao {
    @Query("SELECT * FROM todos ORDER BY dueDate ASC, id ASC")
    fun observeAll(): Flow<List<TodoEntity>>

    @Insert(onConflict = OnConflictStrategy.ABORT)
    suspend fun insert(todo: TodoEntity)
}
```

Room supports suspend one-shot writes and observable `Flow` queries; its observable query reruns when referenced tables change. `[VERIFIED: https://developer.android.com/training/data-storage/room/async-queries]`

### Pattern 4: Current alpha10 generated-service contract

All Phase 1 functions belong to the annotated abstract service itself. `@AppFunctionInstruction` is preferable for explicit stable metadata because it overrides KDoc extraction and can annotate the function, parameters, result type, and DTO properties. `[VERIFIED: AppFunctionServiceEntryPoint and AppFunctionInstruction references]`

```kotlin
@AppFunctionSerializable
@AppFunctionInstruction("A persisted Todo returned after creation.")
data class TodoFunctionResult(
    @AppFunctionInstruction("Opaque stable ID used to address this Todo.")
    val todoId: String,
    @AppFunctionInstruction("Full Todo description.")
    val description: String,
    @AppFunctionInstruction("Calendar due date in ISO YYYY-MM-DD format.")
    val dueDate: String,
    @AppFunctionInstruction("Whether the Todo is completed.")
    val completed: Boolean,
)

@AppFunctionServiceEntryPoint(
    serviceName = "TodoAppFunctionService",
    appFunctionXmlFileName = "todo_app_functions",
)
abstract class BaseTodoAppFunctionService : AppFunctionService() {
    private val repository: TodoRepository
        get() = (application as TodoApplication).container.todoRepository

    @AppFunction
    @AppFunctionInstruction(
        "Creates one pending Todo. Duplicate descriptions are allowed. " +
            "The due date must be a valid ISO YYYY-MM-DD calendar date."
    )
    suspend fun createTodo(
        @AppFunctionInstruction("Nonblank Todo description.")
        description: String,
        @AppFunctionInstruction("Valid calendar date in ISO YYYY-MM-DD format.")
        dueDate: String,
    ): @AppFunctionInstruction("The newly persisted Todo, including its stable ID.")
    TodoFunctionResult = try {
        repository.create(description, dueDate, CreateOrigin.APP_FUNCTION).toFunctionResult()
    } catch (error: InvalidTodoInput) {
        throw AppFunctionInvalidArgumentException(error.message ?: "Invalid Todo input")
    }
}
```

`@AppFunctionSerializable` exposes public primary-constructor properties in metadata and supports strings, booleans, numeric primitives/arrays, `List<String>`, nested serializables, and parcelables. Keep this DTO required-only; alpha10 ignores Kotlin default values when optional fields are absent. `[VERIFIED: AppFunctionSerializable reference]`

### Pattern 5: Exact manifest declaration for alpha10

```xml
<!-- Source: AppFunctionServiceEntryPoint alpha10 reference. -->
<service
    android:name=".appfunctions.TodoAppFunctionService"
    android:exported="true"
    android:permission="android.permission.BIND_APP_FUNCTION_SERVICE">
    <property
        android:name="android.app.appfunctions.schema"
        android:value="app_functions_schema.xsd" />
    <property
        android:name="android.app.appfunctions.v2"
        android:value="todo_app_functions.xml" />
    <intent-filter>
        <action android:name="android.app.appfunctions.AppFunctionService" />
    </intent-filter>
</service>
```

The KSP compiler generates the concrete service subclass, function ID constants, and the XML asset named by the entry-point annotation. Inspect generated sources/assets and the merged manifest during the walking-skeleton task. `[VERIFIED: AppFunctionServiceEntryPoint reference]`

### Pattern 6: Reactive state plus non-durable origin event

Use Room `Flow` for every durable screen state and `collectAsStateWithLifecycle()` in Compose. For the locked Agent-only highlight, emit a process-local, `replay=0` creation event after a successful insert. The ViewModel highlights only an `APP_FUNCTION` event whose ID is now present. A later process recreation reads the Todo from Room but cannot replay the event, satisfying the “do not replay insertion highlights” UI contract. `[ASSUMED]`

### Anti-Patterns to Avoid

- **Copying the June integration guide as build truth:** it predates alpha10; use the July 1 release/API references for imports, entry point, manifest, and exceptions. `[VERIFIED: official page update dates]`
- **Annotating a plain helper class only:** alpha10 requires `@AppFunction` methods under an `@AppFunctionServiceEntryPoint` `AppFunctionService`. `[VERIFIED: alpha10 release notes]`
- **Using `AppFunctionConfiguration` as the new provider seam:** the release notes say it will be removed in favor of `AppFunctionServiceEntryPoint`. `[VERIFIED: alpha10 release notes]`
- **Storing `LocalDate` or an instant in the transport DTO:** `LocalDate` is not in the supported serializable type list; use a validated string. `[VERIFIED: AppFunctionSerializable reference]`
- **Relying on Kotlin DTO default values:** missing optional fields use alpha10's specified JVM/null/empty rules, not Kotlin defaults. `[VERIFIED: AppFunctionSerializable reference]`
- **Calling blocking persistence from a non-suspend App Function:** annotated functions run on the main thread by default. `[VERIFIED: AppFunction reference]`
- **Sorting in Compose only:** every consumer then risks different ordering; order at the DAO/repository boundary. `[VERIFIED: UI-01 requirement; implementation recommendation is ASSUMED]`
- **Persisting the Agent highlight as a permanent badge:** this violates the locked transient presentation. Use an ephemeral event only. `[VERIFIED: D-12 and UI-SPEC]`
- **Using `am force-stop` as an unquestioned cold-start test:** force-stop has package-stopped semantics distinct from ordinary process death. Start with activity-closed/process-killed execution and separately document any force-stop behavior observed on the target build. `[ASSUMED]`

## Don't Hand-Roll

| Problem | Don't build | Use instead | Why |
|---------|-------------|-------------|-----|
| IPC serialization and metadata | Custom Binder, JSON schema, or Parcelable Todo contract | App Functions annotations/compiler and supported DTOs | The platform caller consumes generated App Function metadata. `[VERIFIED: platform overview]` |
| Provider service dispatch | Manual function-ID switch and response encoding | `@AppFunctionServiceEntryPoint` generated service | Alpha10 generates dispatch, response conversion, IDs, and XML. `[VERIFIED: entry-point reference]` |
| Local relational persistence | Raw SQLite helper or JSON file | Room 2.8.4 | Room supplies DAO generation, invalidation, schema validation, and test APIs. `[VERIFIED: Room docs]` |
| Reactive lifecycle wiring | Manual `onStart`/`onStop` collectors | Room `Flow` + `collectAsStateWithLifecycle` | Official Compose guidance recommends lifecycle-aware collection. `[VERIFIED: Compose state guidance]` |
| Calendar parsing | Substring/range checks only | Exact format check + `LocalDate.parse` | Month/day/leap-year correctness is library behavior. `[VERIFIED: Java date API contract]` |
| Stable ID from user data | Hashes or description/date composites | Random UUID stored once | Duplicates must remain independently addressable. `[VERIFIED: TODO-01 and TODO-04; UUID choice is ASSUMED]` |
| Date picker, sheet, card, theming | Custom canvas/widgets | Material 3 components | The UI-SPEC explicitly locks standard Material components. `[VERIFIED: 01-UI-SPEC.md]` |
| Material icon bundle | Legacy all-icons Compose artifact | Downloaded Material Symbols vector drawables | Material 3 release notes no longer recommend the legacy icons library. `[VERIFIED: Material 3 1.4 release notes]` |

## Common Pitfalls

### Pitfall 1: Alpha09/alpha10 API mixing

**What goes wrong:** imports compile partially, the wrong configuration mechanism is used, or metadata/service generation does not match the manifest.  
**Why it happens:** the broad integration guide was updated June 11, 2026; alpha10 shipped July 1.  
**How to avoid:** pin every App Functions artifact to alpha10 and follow the alpha10 release/API references.  
**Warning signs:** `AppFunctionConfiguration`, `*Compat` names in new code, no generated service, or old manifest property names.  
`[VERIFIED: official release notes and page timestamps]`

### Pitfall 2: Build success without installed discovery

**What goes wrong:** annotated code and local tests pass but `adb shell cmd app_function list-app-functions` does not show the package.  
**Why it happens:** KSP aggregation, generated asset, manifest value, install/indexing, or device service can be wrong independently.  
**How to avoid:** inspect KSP outputs and merged manifest, install on API 36, run `adb shell cmd app_function help`, then list/filter metadata.  
**Warning signs:** `cmd: Can't find service: app_function`, missing package/function ID, or stale metadata after reinstall.  
`[VERIFIED: AppFunctionTestRule and ADB interaction docs]`

### Pitfall 3: Caller privilege mistaken for provider failure

**What goes wrong:** an ordinary second app cannot discover or execute `createTodo`.  
**Why it happens:** cross-app App Functions are designed for trusted/system-privileged agents; AndroidX search/execute methods require App Functions permissions and package visibility for other packages.  
**How to avoid:** use adb/platform tooling for the skeleton and validate the intended privileged Agent environment later; do not weaken the provider service.  
**Warning signs:** denied/empty cross-package search while same-package or shell tests work.  
`[VERIFIED: https://developer.android.com/reference/android/app/appfunctions/package-summary and AppFunctionManager references]`

### Pitfall 4: Invalid data partially persisted

**What goes wrong:** blank/invalid records appear or an ID is returned for a failed create.  
**Why it happens:** UI-only validation, parser fallback, or insert before validation.  
**How to avoid:** validate trimmed description and exact ISO date in the repository before the single insert; translate the same domain failure at both adapters.  
**Warning signs:** UI and Agent accept different inputs or a failed call changes DAO count.  
`[VERIFIED: Phase requirements; architecture recommendation is ASSUMED]`

### Pitfall 5: Time-zone leakage

**What goes wrong:** the selected date changes across locale/zone or device restart.  
**Why it happens:** converting a date-picker selection through UTC/local epoch milliseconds without defining the calendar conversion.  
**How to avoid:** normalize the picker result immediately to a `LocalDate`, persist/transport only canonical `YYYY-MM-DD`, and localize only at rendering.  
**Warning signs:** tests fail near UTC offsets, dates shift by one day, or storage contains timestamps.  
`[VERIFIED: TODO-05 and UI-SPEC; conversion detail is ASSUMED]`

### Pitfall 6: Reactive list with replayed visual origin

**What goes wrong:** Agent inserts require refresh, or every restored row flashes after rotation/restart.  
**Why it happens:** durable data and one-time UI effects are represented by the same state.  
**How to avoid:** Room Flow owns rows; a no-replay event owns the transient Agent highlight.  
**Warning signs:** polling/refresh buttons, persistent `createdByAgent` badge, or highlight on initial database load.  
`[VERIFIED: D-12 and UI-07; event implementation is ASSUMED]`

### Pitfall 7: Main-thread service work

**What goes wrong:** cold App Function execution stalls or triggers strict-mode/ANR behavior.  
**Why it happens:** `@AppFunction` runs on the main thread by default.  
**How to avoid:** declare it `suspend`, use Room suspend DAO methods, and inject an IO dispatcher around any blocking repository work.  
**Warning signs:** non-suspend function performing database access or `allowMainThreadQueries()`.  
`[VERIFIED: AppFunction and Room async-query docs]`

## State of the Art

| Old approach | Current approach | Changed | Planning impact |
|--------------|------------------|---------|-----------------|
| `AppFunctionConfiguration`/older provider examples | `@AppFunctionServiceEntryPoint` on an abstract `AppFunctionService` | App Functions 1.0.0-alpha10, 2026-07-01 | Scaffold against alpha10 only. `[VERIFIED: release notes]` |
| Older package/import and `*Compat` examples | Moved alpha10 `androidx.appfunctions` APIs and current `AppFunctionManager` | alpha10 | Validate imports from current references. `[VERIFIED: release notes/API]` |
| Generic KDoc-only metadata | `@AppFunctionInstruction` explicit descriptions, with precedence over KDoc | alpha10 | Put exact contract wording on function, inputs, return, and DTO fields. `[VERIFIED: AppFunctionInstruction reference]` |
| Legacy Material Icons bundle | Material Symbols vector assets | Material 3 1.4 guidance | Add only the two needed vectors. `[VERIFIED: Material 3 release notes]` |
| External Kotlin Android plugin | AGP built-in Kotlin | AGP 9.0+ | Do not apply `org.jetbrains.kotlin.android`. `[VERIFIED: built-in Kotlin migration guide]` |

## Validation Architecture

### Test Framework

| Property | Value |
|----------|-------|
| Framework | JUnit 4 + Kotlin coroutine test + Robolectric/AppFunctionTestRule + AndroidX Test/Room + Compose UI Test |
| Config file | None — greenfield; create Gradle test dependencies and source sets in Wave 0 |
| Quick run command | `./gradlew :app:testDebugUnitTest` |
| Full suite command | `./gradlew :app:testDebugUnitTest :app:connectedDebugAndroidTest :app:assembleDebug` |

`AppFunctionTestRule` is local simulation, requires `kspTest` plus `appfunctions:aggregateAppFunctions=true`, and is not a substitute for system testing. Use its current alpha10 `getAppFunctionManager()` API rather than stale `getAppFunctionManagerCompat()` snippets. `[VERIFIED: current AppFunctionTestRule API reference]`

### Phase Requirements → Test Map

| Req ID | Behavior | Test type | Automated command | File exists? |
|--------|----------|-----------|-------------------|--------------|
| TODO-01 | Created ID is nonblank and unchanged after reload | repository/device integration | `./gradlew :app:connectedDebugAndroidTest -Pandroid.testInstrumentationRunnerArguments.class=io.github.ole.todo.data.TodoPersistenceTest` | ❌ Wave 0 |
| TODO-02 | Description/date/completed=false persist | repository/device integration | same repository class command | ❌ Wave 0 |
| TODO-03 | File-backed row survives DB close/reopen; installed UAT covers process/device lifecycle | integration + manual API 36 | `./gradlew :app:connectedDebugAndroidTest -Pandroid.testInstrumentationRunnerArguments.class=io.github.ole.todo.data.TodoPersistenceTest` | ❌ Wave 0 |
| TODO-04 | Duplicate descriptions yield distinct IDs and two rows | repository/device integration | repository class command | ❌ Wave 0 |
| TODO-05 | Exact ISO valid/leap dates accepted; malformed/impossible values rejected | JVM unit | `./gradlew :app:testDebugUnitTest --tests io.github.ole.todo.domain.TodoDateTest` | ❌ Wave 0 |
| UI-01 | DAO/UI order is due-date then ID and groups preserve it | DAO + Compose UI | `./gradlew :app:connectedDebugAndroidTest -Pandroid.testInstrumentationRunnerArguments.class=io.github.ole.todo.ui.TodoScreenTest` | ❌ Wave 0 |
| UI-02 | Form disabled until valid; create closes sheet and reveals row | Compose UI | same TodoScreenTest command | ❌ Wave 0 |
| UI-07 | Repository/App Function insertion appears without restart | Robolectric/Compose integration + API 36 manual | `./gradlew :app:testDebugUnitTest --tests io.github.ole.todo.appfunctions.CreateTodoReactiveTest` | ❌ Wave 0 |
| FUNC-01 | Metadata/execution returns persisted structured Todo | Robolectric AppFunctionTestRule + API 36 | `./gradlew :app:testDebugUnitTest --tests io.github.ole.todo.appfunctions.CreateTodoAppFunctionTest` | ❌ Wave 0 |
| FUNC-02 | Blank and invalid date return invalid-argument and insert nothing | Robolectric AppFunctionTestRule | same CreateTodoAppFunctionTest command | ❌ Wave 0 |

### Installed API 36 Walking-Skeleton Gate

```bash
./gradlew :app:assembleDebug
adb install -r app/build/outputs/apk/debug/app-debug.apk
adb shell cmd app_function help
adb shell cmd app_function list-app-functions \
  | grep --after-context 20 io.github.ole.todo
adb shell cmd app_function execute-app-function \
  --package io.github.ole.todo \
  --function '<ID_FROM_LIST_OUTPUT>' \
  --parameters '{"description":"Created while closed","dueDate":"2026-07-21"}'
```

Read the installed metadata first and use its exact generated function ID. Then reopen **Todo - AI** and verify the row and returned ID. The official adb guide says to quote JSON parameters with single quotes and to treat `cmd: Can't find service: app_function` as an unsupported device/service. `[VERIFIED: App Function ADB Interaction Testing]`

### Sampling Rate

- **Per task commit:** focused JVM/local test class plus `./gradlew :app:assembleDebug`.
- **Per wave merge:** `./gradlew :app:testDebugUnitTest :app:connectedDebugAndroidTest`.
- **Walking-skeleton checkpoint:** installed API 36 metadata and one activity-closed execution.
- **Phase gate:** full suite green plus manual persistence/process recreation and Agent-origin insertion observation before `$gsd-verify-work`.

### Wave 0 Gaps

- [ ] Gradle 9.5 wrapper, root settings/build files, version catalog, and `app` module.
- [ ] `TodoDateTest.kt` for exact date grammar and calendar validity.
- [ ] `TodoPersistenceTest.kt` consolidates IDs, duplicates, ordering, atomic invalid-input rejection, and file reopen.
- [ ] `CreateTodoAppFunctionTest.kt` with `AppFunctionTestRule`, metadata assertions, execution, and typed failures.
- [ ] `TodoScreenTest.kt` for form validation, creation, grouping/order, restored rows, and reactive update.
- [ ] API 36 installed-UAT checklist capturing `help`, metadata, execution result, and visible persisted row.

## Security Domain

### Applicable ASVS Categories

| ASVS category | Applies | Standard control |
|---------------|---------|------------------|
| V2 Authentication | No application account authentication | Rely on Android's system-managed App Functions caller permission; do not invent provider credentials. `[VERIFIED: platform App Functions overview]` |
| V3 Session Management | No | No accounts, tokens, cookies, or remote sessions are in scope. `[VERIFIED: project Out of Scope]` |
| V4 Access Control | Yes | Export only the generated service and protect it with `android.permission.BIND_APP_FUNCTION_SERVICE`; callers need platform discovery/execution permission. `[VERIFIED: entry-point and manager references]` |
| V5 Input Validation | Yes | Shared nonblank and strict calendar-date validation before Room; map Agent errors to `AppFunctionInvalidArgumentException`. `[VERIFIED: requirements and typed exception reference]` |
| V6 Cryptography | No custom cryptography | IDs are opaque identifiers, not secrets; do not use them as authorization tokens. `[VERIFIED: product identity semantics; security interpretation is ASSUMED]` |

### Known Threat Patterns

| Pattern | STRIDE | Standard mitigation |
|---------|--------|---------------------|
| Unprivileged direct service binding | Elevation of privilege | Manifest `BIND_APP_FUNCTION_SERVICE`, generated service, and platform permission checks. `[VERIFIED: entry-point reference]` |
| Over-broad data/function exposure | Information disclosure | Phase 1 exposes only create input and the agreed four result fields; no device/user metadata. `[VERIFIED: official narrow-access guidance and FUNC-01]` |
| Malformed/oversized input | Tampering/denial of service | Validate at repository boundary; add a reasonable description-length cap only if product decides one, otherwise test representative long input and avoid copying into logs. `[ASSUMED]` |
| SQL manipulation through description | Tampering | Room generated/parameterized DAO APIs; never concatenate input into SQL. `[VERIFIED: Room DAO model]` |
| Duplicate submission | Tampering | UI disables while submitting; database primary key prevents ID collision; each intentional duplicate description remains a separate Todo. `[VERIFIED: UI-SPEC and requirements; collision behavior is ASSUMED]` |
| Leaking Todo text through diagnostics | Information disclosure | Phase 1 has no invocation-history logging; keep logs free of full descriptions and exception payloads. `[ASSUMED]` |

The external Agent's privilege is an environment precondition, not something the provider can grant. Cross-package execution requires `EXECUTE_APP_FUNCTIONS` or system-level permission; discovery also applies package visibility and permission rules. `[VERIFIED: platform and AndroidX AppFunctionManager references]`

## Environment Availability

| Dependency | Required by | Available | Observed version/state | Fallback/action |
|------------|-------------|-----------|------------------------|-----------------|
| Android SDK platform 36 | compile/install | ✓ | `$HOME/Library/Android/sdk/platforms/android-36` exists | None |
| API 36 system image | installed UAT | ✓ files | `system-images/android-36/default/arm64-v8a` exists | Repair emulator if image cannot boot |
| Android emulator CLI | installed UAT | ⚠ | Binary exists but `emulator -version` failed with “Incompatible processor…requires neon” | Use Android Studio/device or repair emulator package |
| adb | install/metadata/UAT | ⚠ | 37.0.0 binary exists; sandbox could not create its local socket | Run outside restricted sandbox against a connected API 36 target |
| App Functions shell service | metadata/execution | Unknown | Requires a booted compatible target | Gate with `adb shell cmd app_function help` |
| JDK 17 | AGP build baseline | ✗ exact baseline | Only OpenJDK 21.0.11 is registered | Install/select JDK 17 or prove AGP 9.3 build on 21 before implementation |
| Gradle 9.5 wrapper | build | ✗ | No project wrapper; caches stop at 9.4.1 | Wave 0 creates/downloads wrapper 9.5 |
| SDK manager CLI | tool installation | ✗ on PATH/filesystem search | Not found | Use Android Studio SDK Manager or install command-line tools |
| Network/Google Maven | first dependency resolution | Unknown | Restricted execution environment | Use approved Gradle download/network execution |

**Missing dependencies with no immediate fallback:** a functioning API 36 device/emulator with `app_function` service is required for the walking-skeleton gate.

**Missing dependencies with fallback:** Gradle wrapper, JDK 17, and command-line SDK tooling can be provisioned in Wave 0; adb work can run outside the restricted sandbox.

## Open Questions (RESOLVED)

1. **RESOLVED — Does the installed target expose the expected shell service and alpha10 metadata schema?**
   - Known: official docs define the commands and the API 36 service contract. `[VERIFIED]`
   - Planning disposition: no compatible target was running during research, so `adb shell cmd app_function help` and installed metadata inspection are the first blocking installed checkpoint. Execution evidence remains pending until that checkpoint runs.

2. **RESOLVED — Can the intended external AI Agent hold the required cross-package permissions on the target build?**
   - Known: ordinary apps cannot assume these permissions. `[VERIFIED]`
   - Planning disposition: the Agent build and privilege environment are an external precondition outside this provider repository. Phase 1 proves the provider through shell/harness execution; the real Agent integration remains mapped to Phase 5.

3. **RESOLVED — Will AGP 9.3 + built-in Kotlin + KSP 2.3.4 + both processors resolve cleanly on this machine?**
   - Known: every coordinate/version is documented officially. `[VERIFIED]`
   - Planning disposition: Wave 0 provisions or selects official JDK 17 and Gradle 9.5, then requires the first clean build before implementation proceeds. This is an adopted gate, not a claim that the build has already succeeded.

## Assumptions Log

| # | Claim | Section | Risk if wrong |
|---|-------|---------|---------------|
| A1 | UUID string generation is the selected stable-ID implementation. | Architecture | Low; replace generator without changing external contract before data ships. |
| A2 | A process-local no-replay creation event is sufficient to identify Agent insertions while UI is visible. | Architecture | Medium; verify service/activity process behavior and event timing. |
| A3 | The proposed package/test file organization fits the greenfield module. | Structure/validation | Low; planner may rename files without changing seams. |
| A4 | `am force-stop` should not be treated as equivalent to ordinary process death. | Pitfalls | Medium; verify exact target build behavior and document the chosen cold-start command. |
| A5 | JDK 21 might build AGP 9.3, but JDK 17 is the official baseline and should be selected. | Environment | Low; use the official baseline. |
| A6 | Description length needs no new product cap in Phase 1. | Security | Medium; if transport/storage limits emerge, discuss and document a deterministic cap before implementation. |

## Sources

### Primary (HIGH confidence)

- Context7 `/websites/developer_android` — official Android documentation lookup for App Functions, Room, Compose, and toolchain topics.
- https://developer.android.com/jetpack/androidx/releases/appfunctions — alpha10 release, date, dependencies, breaking API changes.
- https://developer.android.com/reference/androidx/appfunctions/AppFunctionServiceEntryPoint — generated service/XML and exact manifest contract.
- https://developer.android.com/reference/androidx/appfunctions/AppFunction — threading, supported types, typed error guidance.
- https://developer.android.com/reference/androidx/appfunctions/AppFunctionSerializable — exact DTO type/constructor/default constraints.
- https://developer.android.com/reference/androidx/appfunctions/AppFunctionInstruction — explicit function/parameter/result/property metadata.
- https://developer.android.com/reference/androidx/appfunctions/AppFunctionInvalidArgumentException — invalid-argument type.
- https://developer.android.com/reference/androidx/appfunctions/testing/AppFunctionTestRule — KSP test setup and local-vs-system caveat.
- https://developer.android.com/reference/androidx/appfunctions/AppFunctionManager — discovery/execution permission surface.
- https://developer.android.com/reference/android/app/appfunctions/package-summary — trusted/system-privileged Agent model.
- https://developer.android.com/agents/skills/device-ai/appfunctions/references/adb-interaction-testing — current shell list/execute/state commands.
- https://developer.android.com/ai/appfunctions/add-appfunctions — product safety/narrow-access guidance and integration verification.
- https://developer.android.com/build/releases/agp-9-3-0-release-notes — Gradle/JDK/SDK compatibility.
- https://developer.android.com/build/migrate-to-built-in-kotlin — AGP built-in Kotlin configuration.
- https://developer.android.com/build/migrate-to-ksp — KSP guidance/version example.
- https://developer.android.com/jetpack/androidx/versions — current Compose, Activity, Lifecycle, and App Functions versions.
- https://developer.android.com/jetpack/androidx/releases/compose-material3 — Material 3 version and Material Symbols guidance.
- https://developer.android.com/jetpack/androidx/releases/room — Room 2.8.4 dependency/version status.
- https://developer.android.com/training/data-storage/room/async-queries — suspend and Flow DAO behavior.
- https://developer.android.com/training/data-storage/room/testing-db — device/in-memory Room testing.
- https://developer.android.com/develop/ui/compose/state — lifecycle-aware Flow collection.

### Local authoritative inputs

- `.planning/phases/01-create-and-see/01-CONTEXT.md`
- `.planning/phases/01-create-and-see/01-UI-SPEC.md`
- `.planning/REQUIREMENTS.md`
- `.planning/ROADMAP.md`
- `.planning/research/{SUMMARY,STACK,ARCHITECTURE,PITFALLS}.md`
- `AGENTS.md`

### Research tooling notes

- The research-plan seam selected Context7 for all four documentation questions.
- Context7 results were supplemented and cross-checked with current official Android Developer pages because its broad App Functions query surfaced incomplete API-diff material.
- Research-cache writes were blocked by the workspace sandbox (`~/.gsd/research-cache` was not writable); this does not reduce the source verification captured here.
- No third-party/community source was used for an authoritative implementation claim.

## Metadata

**Confidence breakdown:**

- Standard stack: HIGH — official release and compatibility pages checked on 2026-07-20.
- App Functions API syntax: HIGH as documentation; MEDIUM operationally until code generation and installed API 36 execution pass.
- Architecture: HIGH — standard Room/repository/Compose shape with one explicitly logged assumption for transient origin events.
- Validation: MEDIUM — commands and test seams are authoritative, but the repository is greenfield and the local emulator/adb environment is not operational inside the sandbox.
- Security: HIGH for platform permission boundaries; MEDIUM for environment-specific Agent authorization.

**Research date:** 2026-07-20  
**Valid until:** 2026-07-27 for App Functions preview details; 2026-08-19 for stable Room/Compose/toolchain details.
