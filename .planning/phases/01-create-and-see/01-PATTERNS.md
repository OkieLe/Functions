# Phase 1: Create and See - Pattern Map

**Mapped:** 2026-07-20  
**Files analyzed:** 32 new file groups  
**Analogs found:** 0 / 32  
**Repository state:** Greenfield. Outside `.planning/`, the repository contains only an empty `README.md`; there is no Android build, source, resource, or test code to copy.

## Planning Direction

There are no codebase analogs for this phase. The planner must use the verified patterns and code examples in `01-RESEARCH.md`, not invent local matches or claim conventions that do not exist. Phase 1 establishes the conventions that later phases will reuse.

The most authoritative implementation references are:

- `01-RESEARCH.md:146-201` — pinned toolchain, dependencies, KSP configuration, and built-in Kotlin constraints.
- `01-RESEARCH.md:204-230` — two-entry-point data flow through one repository and Room source of truth.
- `01-RESEARCH.md:233-258` — recommended package and test-source layout.
- `01-RESEARCH.md:260-278` — application-owned dependency container.
- `01-RESEARCH.md:280-297` — strict calendar-date validation before persistence.
- `01-RESEARCH.md:299-325` — stable UUID identity, Room schema, atomic insert, and deterministic query.
- `01-RESEARCH.md:327-372` — current alpha10 App Functions service and serializable result contract.
- `01-RESEARCH.md:374-394` — exact generated-service manifest declaration.
- `01-RESEARCH.md:396-410` — reactive Room state, transient origin event, and anti-patterns.
- `01-RESEARCH.md:412-423` — platform/library capabilities that must not be hand-rolled.
- `01-RESEARCH.md:499-554` — test architecture, requirement-to-test mapping, and Wave 0 gaps.
- `01-UI-SPEC.md` — approved Compose UI, component, state, motion, accessibility, and localization contract.

## File Classification

| New/Modified File | Role | Data Flow | Closest Analog | Match Quality |
|---|---|---|---|---|
| `settings.gradle.kts` | config | build configuration | None | no analog |
| `build.gradle.kts` | config | build configuration | None | no analog |
| `gradle/libs.versions.toml` | config | dependency resolution | None | no analog |
| `gradle/wrapper/*`, `gradlew`, `gradlew.bat` | config | build bootstrap | None | no analog |
| `app/build.gradle.kts` | config | build/code generation | None | no analog |
| `app/src/main/AndroidManifest.xml` | config | platform service registration | None | no analog |
| `app/src/main/java/io/github/ole/todo/TodoApplication.kt` | provider | dependency construction | None | no analog |
| `app/src/main/java/io/github/ole/todo/data/local/TodoDatabase.kt` | store | CRUD | None | no analog |
| `app/src/main/java/io/github/ole/todo/data/local/TodoEntity.kt` | model | transform/persistence | None | no analog |
| `app/src/main/java/io/github/ole/todo/data/local/TodoDao.kt` | store | CRUD/streaming | None | no analog |
| `app/src/main/java/io/github/ole/todo/domain/Todo.kt` | model | transform | None | no analog |
| `app/src/main/java/io/github/ole/todo/domain/TodoDate.kt` | utility/model | validation/transform | None | no analog |
| `app/src/main/java/io/github/ole/todo/domain/CreateOrigin.kt` | model | event-driven | None | no analog |
| `app/src/main/java/io/github/ole/todo/domain/TodoRepository.kt` | service/store | CRUD/streaming/event-driven | None | no analog |
| `app/src/main/java/io/github/ole/todo/appfunctions/TodoFunctionResult.kt` | model | request-response/transform | None | no analog |
| `app/src/main/java/io/github/ole/todo/appfunctions/BaseTodoAppFunctionService.kt` | service/controller | request-response/CRUD | None | no analog |
| `app/src/main/java/io/github/ole/todo/ui/MainActivity.kt` | controller/component | event-driven | None | no analog |
| `app/src/main/java/io/github/ole/todo/ui/TodoViewModel.kt` | store/controller | streaming/event-driven | None | no analog |
| `app/src/main/java/io/github/ole/todo/ui/TodoScreen.kt` | component | streaming/event-driven | None | no analog |
| `app/src/main/java/io/github/ole/todo/ui/AddTodoSheet.kt` | component | event-driven/request-response | None | no analog |
| `app/src/main/java/io/github/ole/todo/ui/theme/Color.kt` | config | transform | None | no analog |
| `app/src/main/java/io/github/ole/todo/ui/theme/Theme.kt` | component/config | transform | None | no analog |
| `app/src/main/java/io/github/ole/todo/ui/theme/Type.kt` | config | transform | None | no analog |
| `app/src/main/res/values/strings.xml` | config/resource | localization | None | no analog |
| `app/src/main/res/drawable/*`, `mipmap-*/*` | resource | rendering | None | no analog |
| `app/src/test/java/io/github/ole/todo/domain/TodoDateTest.kt` | test | validation/transform | None | no analog |
| `app/src/test/java/io/github/ole/todo/appfunctions/CreateTodoAppFunctionTest.kt` | test | request-response/CRUD | None | no analog |
| `app/src/test/java/io/github/ole/todo/appfunctions/CreateTodoReactiveTest.kt` | test | streaming/event-driven | None | no analog |
| `app/src/androidTest/java/io/github/ole/todo/data/TodoRepositoryTest.kt` | test | CRUD | None | no analog |
| `app/src/androidTest/java/io/github/ole/todo/data/TodoPersistenceTest.kt` | test | file-I/O/CRUD | None | no analog |
| `app/src/androidTest/java/io/github/ole/todo/ui/TodoScreenTest.kt` | test | event-driven/streaming | None | no analog |
| Phase 1 installed API 36 UAT checklist/artifact | test | request-response/file-I/O | None | no analog |

## Pattern Assignments

### Build and code-generation files

**Files:** root Gradle files, wrapper, version catalog, `app/build.gradle.kts`

**Analog:** None.

**Use instead:** `01-RESEARCH.md:146-201`.

Apply these exact constraints:

- AGP `9.3.0`, Gradle `9.5.0`, API 36 for compile/min/target, JDK 17.
- AGP built-in Kotlin; do not apply `org.jetbrains.kotlin.android`.
- KSP `2.3.4`, with both App Functions and Room processors.
- Pin all App Functions artifacts to `1.0.0-alpha10`.
- Set `appfunctions:aggregateAppFunctions=true` and a Room schema location.
- Include `kspTest` for the App Functions compiler and local provider tests.

The first build and generated-output inspection are compatibility gates, not routine setup, because this exact greenfield dependency graph has not yet built locally.

### `AndroidManifest.xml`

**Role/data flow:** config; platform binding and request-response dispatch.

**Analog:** None.

**Use instead:** copy the alpha10 manifest pattern from `01-RESEARCH.md:374-394`. Register the KSP-generated `.appfunctions.TodoAppFunctionService`, require `android.permission.BIND_APP_FUNCTION_SERVICE`, set `android:exported="true"`, include the schema and v2 XML properties, and add the `android.app.appfunctions.AppFunctionService` intent action. Also register `TodoApplication`, the launcher activity, package identity `io.github.ole.todo`, and label `Todo - AI`.

Do not weaken the service permission to make ordinary cross-package callers work.

### `TodoApplication.kt`

**Role/data flow:** provider; app-scoped dependency construction.

**Analog:** None.

**Use instead:** the lazy application container in `01-RESEARCH.md:260-278`.

Construct one file-backed Room database and one application-scoped repository. Both the ViewModel and generated service retrieve the same repository from this process-safe container. Do not introduce Hilt or any activity-scoped storage.

### Room persistence files

**Files:** `TodoDatabase.kt`, `TodoEntity.kt`, `TodoDao.kt`

**Role/data flow:** store/model; CRUD plus observable streaming.

**Analog:** None.

**Use instead:** `01-RESEARCH.md:299-325`.

Preserve these concrete patterns:

- `id: String` is the sole primary key.
- `description` has no unique index.
- `dueDate` is canonical fixed-width ISO text.
- `completed` is persisted and initially false.
- Add a composite `dueDate,id` index.
- `observeAll()` returns `Flow<List<TodoEntity>>` using SQL `ORDER BY dueDate ASC, id ASC`.
- `insert` is `suspend` with `OnConflictStrategy.ABORT`.
- Use a file-backed production database; never call `allowMainThreadQueries()`.

### Domain and repository files

**Files:** `Todo.kt`, `TodoDate.kt`, `CreateOrigin.kt`, `TodoRepository.kt`

**Role/data flow:** model, validation utility, service/store; CRUD, streaming, and transient events.

**Analog:** None.

**Use instead:** `01-RESEARCH.md:280-325` and `01-RESEARCH.md:396-410`.

The repository owns the canonical create operation for both entry points:

1. Trim and reject blank descriptions.
2. Require exact `YYYY-MM-DD` width and parse with `LocalDate`/`ISO_LOCAL_DATE`.
3. Allocate `UUID.randomUUID().toString()` only after validation.
4. Create `completed=false`.
5. Insert exactly once through Room.
6. Return the persisted domain Todo.

Expose durable rows as Room-backed `Flow`. Keep origin separate: after a successful App Function insert, emit a process-local event with no replay. Never persist an Agent badge or derive identity from description/date.

### App Functions files

**Files:** `TodoFunctionResult.kt`, `BaseTodoAppFunctionService.kt`

**Role/data flow:** transport model and service/controller; request-response over CRUD.

**Analog:** None.

**Use instead:** the current alpha10 example in `01-RESEARCH.md:327-372`.

Follow the example closely:

- `TodoFunctionResult` is `@AppFunctionSerializable`, has only required public constructor properties, and returns `todoId`, `description`, canonical `dueDate`, and `completed`.
- Use `@AppFunctionInstruction` on the DTO, fields, function, parameters, and return to create stable discoverable metadata.
- `BaseTodoAppFunctionService` is abstract, extends `AppFunctionService`, and uses `@AppFunctionServiceEntryPoint`.
- `createTodo` is `suspend`, delegates to the application repository, and marks the origin as `APP_FUNCTION`.
- Translate only shared domain input failures to `AppFunctionInvalidArgumentException`.

Do not use alpha09 `AppFunctionConfiguration`, `*Compat` APIs, a plain annotated helper class, custom Binder/JSON dispatch, or `LocalDate` in the transport DTO.

### Activity, ViewModel, and Compose screen files

**Files:** `MainActivity.kt`, `TodoViewModel.kt`, `TodoScreen.kt`, `AddTodoSheet.kt`

**Role/data flow:** controller, state holder, and components; streaming and event-driven UI.

**Analog:** None.

**Use instead:** `01-UI-SPEC.md` in full plus the reactive pattern at `01-RESEARCH.md:396-398`.

Required seams:

- `MainActivity` hosts edge-to-edge Compose and obtains the application repository through a factory/container.
- `TodoViewModel` hoists list, form, submission, persistence-error, reveal target, and transient highlight state.
- Collect Room `Flow` with `collectAsStateWithLifecycle`; do not poll or refresh manually.
- Group already deterministically ordered Todos into Overdue, Today, and Upcoming without disturbing order inside a group.
- The FAB opens `ModalBottomSheet`; `DatePickerDialog` is the sole human due-date input.
- The Create action stays disabled until valid, guards duplicate taps, preserves values on failure, and dismisses/reveals on success.
- UI-created rows scroll/reveal without an Agent highlight. Only a live App Function-origin event gets the no-replay tonal animation.
- Persisted rows restored after recreation render without insertion effects.

Use standard Material 3 components and approved copy. Cards are informational and non-clickable in Phase 1.

### Theme, strings, icons, and resources

**Files:** theme files, `strings.xml`, checkmark/sparkle vector drawables, launcher resources.

**Role/data flow:** configuration/resources; rendering and localization.

**Analog:** None.

**Use instead:** `01-UI-SPEC.md` Design System, Color, Copywriting, Accessibility, and Responsive sections.

Enable Android dynamic colors and use the approved indigo fallback roles. Keep all visible and accessibility copy in string resources from the first implementation. Add only the required Material Symbols vectors rather than the legacy all-icons artifact. The empty-state sparkle is decorative and has no content description.

### Tests and installed-device proof

**Files:** all listed JVM, Robolectric, instrumented, Compose, and UAT artifacts.

**Role/data flow:** tests spanning validation, CRUD, file persistence, streaming, and request-response.

**Analog:** None.

**Use instead:** `01-RESEARCH.md:499-554`.

The planner should create test infrastructure with the production seams rather than defer all tests:

- `TodoDateTest`: exact-width ISO dates, leap dates, malformed strings, and impossible dates.
- `TodoRepositoryTest`: stable IDs, field persistence, duplicate descriptions with distinct IDs, deterministic ordering, and atomic invalid rejection.
- `TodoPersistenceTest`: close/reopen a file-backed database and recover the same ID/row.
- `CreateTodoAppFunctionTest`: `AppFunctionTestRule`, generated metadata, structured execution result, typed invalid-argument failures, and no insert on failure.
- `CreateTodoReactiveTest`: repository/App Function insert updates the observable list without activity restart.
- `TodoScreenTest`: validation, date picker/form flow, grouping/order, create success/failure, restoration, and reactive appearance.

Local simulation is insufficient. The blocking walking-skeleton proof must build/install on API 36, confirm `adb shell cmd app_function help`, inspect the installed generated function ID, execute while the activity is closed, reopen `Todo - AI`, and verify the returned stable ID corresponds to the visible persisted row.

## Shared Patterns

### Single source of truth

**Source:** `01-RESEARCH.md:204-230,260-278`  
**Apply to:** application container, repository, ViewModel, App Function service, and tests.

Room is the durable authority. The UI and generated service are peer adapters over one repository; neither owns a second store.

### Validation and error translation

**Source:** `01-RESEARCH.md:280-297,451-457`  
**Apply to:** repository, ViewModel, App Function service, and validation tests.

Validate once at the repository boundary before ID allocation and insertion. Adapters translate the same domain failures: inline UI state for humans and `AppFunctionInvalidArgumentException` for callers.

### Deterministic identity and ordering

**Source:** `01-RESEARCH.md:299-325`  
**Apply to:** entity, DAO, repository, result DTO, UI grouping, and tests.

Allocate and persist an opaque UUID once. Order at the DAO boundary by canonical due date then ID; downstream grouping must preserve that order.

### Durable state versus one-time effects

**Source:** `01-RESEARCH.md:396-410`; `01-UI-SPEC.md` Interaction States and Motion Contract  
**Apply to:** repository, ViewModel, and Todo cards.

Room `Flow` owns durable rows. A no-replay process-local event owns only the transient Agent-origin highlight. Process restoration must never replay the effect.

### App Functions security and preview API discipline

**Source:** `01-RESEARCH.md:327-394,427-449`  
**Apply to:** Gradle, manifest, service, DTO, local provider tests, and installed UAT.

Pin and consistently use alpha10. Protect the generated exported service with the platform binding permission. Treat caller privilege and installed discovery as independent verification seams.

### Calendar-only date handling

**Source:** `01-RESEARCH.md:280-297,459-466`; `01-UI-SPEC.md` Accessibility and Localization  
**Apply to:** date utility, repository, DTO, date picker adapter, list formatter, and tests.

Persist and transport canonical ISO calendar strings, convert picker values directly to `LocalDate`, and localize only for presentation. Do not route through a timestamp or time zone.

## No Analog Found

Every planned file has no close repository match. In particular:

| File group | Reason | Planner fallback |
|---|---|---|
| Gradle/module configuration | No Android project exists | Use the verified Gradle shape in `01-RESEARCH.md` |
| Room/entity/DAO/repository | No source code exists | Use Research Patterns 1-3 |
| App Functions service/DTO/manifest | No provider code exists | Use Research Patterns 4-5 exactly; do not use memory or stale examples |
| Compose UI/theme/resources | No UI or resource tree exists | Use the approved `01-UI-SPEC.md` |
| Tests/UAT | No test framework or tests exist | Use the Validation Architecture and installed API 36 gate in Research |

## Metadata

**Analog search scope:** repository root excluding `.git/` and planning documents as implementation analogs  
**Implementation files scanned:** 1 (`README.md`, empty)  
**Project skill indexes found:** 0  
**Pattern extraction date:** 2026-07-20

