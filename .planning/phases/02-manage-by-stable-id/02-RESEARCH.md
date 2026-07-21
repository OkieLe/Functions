# Phase 2: Manage by Stable ID - Research

<user_constraints>
## User Constraints (from CONTEXT.md)

### Locked Decisions

### Card Actions and Completed Todos

- **D-01:** Put a leading checkbox on each pending Todo card for direct completion.
- **D-02:** Put reschedule, View ID, and delete actions in the card's overflow menu; do not make swipe gestures or a detail screen the primary action surface.
- **D-03:** Completion is one-way in this phase. A completed Todo's checked control communicates status rather than reopening it.
- **D-04:** Move completed Todos into a separate **Completed** group after Upcoming.
- **D-05:** Render completed cards with a checked indicator, muted colors, a struck-through description, and the due date still visible.
- **D-06:** The Completed group is collapsed by default and its header shows the completed-item count. A human can expand or collapse it.

### Stable-ID Visibility and Copying

- **D-07:** The overflow menu's **View ID** action opens a small sheet instead of putting long IDs on every compact card.
- **D-08:** The ID sheet shows the Todo description, the full opaque stable ID, and a dedicated **Copy ID** button.
- **D-09:** Render the full ID as monospaced text that wraps across lines without truncation.
- **D-10:** Confirm a successful copy with a brief, accessible “Todo ID copied” snackbar and keep the sheet open.

### Mutation Semantics and Safety

- **D-11:** `completeTodo(todoId)` is idempotent: an already-completed Todo returns successful unchanged completed details.
- **D-12:** Any existing Todo, including a completed one, can be rescheduled.
- **D-13:** Rescheduling to the current due date is idempotent and returns successful unchanged Todo details.
- **D-14:** Direct UI deletion requires a confirmation dialog that names the Todo. Agent `deleteTodo` executes directly when an authorized caller invokes it.
- **D-15:** Preserve the roadmap contracts: every unknown stable ID produces an element-not-found error without mutating another row, and an invalid reschedule date produces invalid-argument without changing the prior due date.

### Live Agent-Operation Feedback

- **D-16:** Every successful live Agent mutation produces a brief snackbar naming the operation and affected Todo, plus a mutation-specific card or group animation.
- **D-17:** If an Agent completes a Todo while Completed is collapsed, expand the group, scroll to and highlight the completed card, and leave the group expanded.
- **D-18:** If Agent rescheduling moves a Todo to another group or position, scroll to its new position and briefly highlight it.
- **D-19:** If an Agent deletes a currently visible Todo, animate the card out and show a snackbar naming the deleted Todo. If it is off-screen, the snackbar remains the explicit proof.
- **D-20:** Carry forward Phase 1's transient-event rule: live Agent feedback is correlated by stable ID, is not persisted, and does not replay after recreation. Durable Todo state remains authoritative.

### the agent's Discretion

- Exact overflow and checkbox icons, menu wording, confirmation-dialog wording, snackbar duration, animation timing/easing, and completed-header styling, provided the selected behaviors and accessibility semantics remain intact.
- Exact ViewModel event/state representation, DAO transaction shapes, repository result types, and App Function DTO mapping.
- Error wording beyond the required typed categories and actionable identification of the failing ID or date.
- Whether normal human-triggered completion automatically scrolls to Completed; the locked automatic reveal behavior applies specifically to live Agent completion.

### Deferred Ideas (OUT OF SCOPE)

None — discussion stayed within the Phase 2 boundary.
</user_constraints>

<phase_requirements>
## Phase Requirements

| ID | Description | Research Support |
|----|-------------|------------------|
| UI-03 | A user can mark a pending Todo as completed. | Leading one-way Material checkbox, transactional repository mutation, Completed presentation model, and UI test seam. |
| UI-04 | A user can change an existing Todo's due date. | Reuse the UTC-safe Material date picker conversion, validate before mutation, and let Room reorder the shared stream. |
| UI-05 | A user can delete an existing Todo. | Named confirmation dialog, transactional snapshot-and-delete, stable-key removal animation. |
| UI-06 | A user can view and copy each Todo's stable ID. | Overflow action, modal ID sheet, current Compose clipboard API, snackbar/live-region feedback. |
| FUNC-03 | `completeTodo(todoId)` returns the updated Todo. | Reuse `TodoFunctionResult`; add an annotated alpha10 service method backed by idempotent repository completion. |
| FUNC-04 | `deleteTodo(todoId)` returns deleted Todo details. | Return the entity snapshot selected inside the same delete transaction and map it through the existing DTO. |
| FUNC-05 | `changeTodoDueDate(todoId, dueDate)` returns the updated Todo. | Strict `TodoDate.parse` before transactional ID lookup/update, then map the committed entity. |
| FUNC-06 | Missing IDs produce App Function element-not-found. | Domain `TodoNotFound` maps to alpha10 `AppFunctionElementNotFoundException(String)` at the service boundary. |
| FUNC-07 | Invalid reschedule dates produce invalid-argument. | Existing `TodoValidationException` maps to alpha10 `AppFunctionInvalidArgumentException(String)` before any DAO mutation. |
</phase_requirements>

## Summary

Phase 2 should extend the existing shared repository rather than create separate UI and App Function mutation paths. The safe primitive is a Room transaction that selects exactly one row by primary-key ID, performs an idempotent update or delete, verifies the affected-row count, and returns the exact persisted/deleted snapshot. Room validates DAO SQL at compile time, matches convenience updates/deletes by primary key, permits affected-row counts, and rolls a transaction back when an exception escapes. [VERIFIED: current repository plus Android Room DAO and `@Transaction` documentation]

The UI work is mostly presentation orchestration over the existing ordered Room `Flow`. Build one flattened lazy-list presentation model containing headers and stable-ID card entries; this fixes index calculations when headers, collapsed Completed content, and movement are present. Apply `Modifier.animateItem()` to keyed cards, use local expanded/collapsed state for Completed, and react to successful live Agent mutation events only after the durable postcondition is observable. [VERIFIED: current `TodoScreen.kt`; CITED: https://developer.android.com/develop/ui/compose/lists]

The alpha10 provider should add three methods to the existing service entry point and reuse `TodoFunctionResult`. Installed alpha10 bytecode and current official API reference both confirm the message-only constructors required here: `AppFunctionElementNotFoundException(String)` and `AppFunctionInvalidArgumentException(String)`. KSP will regenerate the inventory, dispatcher, serializable factory references, and packaged XML; tests must assert that expanded generated contract. [VERIFIED: installed `appfunctions-1.0.0-alpha10.aar`, generated KSP output, and official API reference]

**Primary recommendation:** Implement and test one atomic ID-addressed domain seam first, then layer human controls and non-replaying Agent effects over it, and finally expose the same seam through three generated App Functions. [VERIFIED: codebase architecture and locked decisions]

## Architectural Responsibility Map

| Capability | Primary Tier | Secondary Tier | Rationale |
|------------|-------------|----------------|-----------|
| Exact-row lookup/update/delete | Database / Storage | Domain repository | Room owns atomic ID matching; repository owns validation, domain errors, origin, and event emission. [VERIFIED: current code and Room docs] |
| UI completion/reschedule/delete/copy | Android client UI | ViewModel | Compose owns interaction/presentation; ViewModel dispatches repository calls and presents transient errors/effects. [VERIFIED: current UI architecture] |
| Agent complete/reschedule/delete | App Function service / API boundary | Domain repository | Generated service owns transport metadata and typed exception mapping; repository owns behavior. [VERIFIED: generated alpha10 service] |
| Live mutation proof | Android client UI | Repository/ViewModel transient event seam | Durable Room state drives truth; replay-0 events identify the operation and affected stable ID. [VERIFIED: Phase 1 event pattern and D-20] |
| Caller authorization | Android platform | App Function service declaration | Cross-app execution permission and enabled state are enforced by the App Functions platform; this phase does not invent app-level auth. [CITED: https://developer.android.com/reference/android/app/appfunctions/AppFunctionManager] |

## Project Constraints (from AGENTS.md)

- Keep min/target SDK 36 and compile SDK 37; use Kotlin/AGP 9.3, JDK 17, AppFunctions alpha10, Compose/Material 3, Room, KSP, and coroutines already pinned in the repository. [VERIFIED: `AGENTS.md`, version catalog, build files]
- Persist Todo state locally in Room, keep opaque stable IDs, and keep due dates as strict calendar-only ISO strings at external boundaries. [VERIFIED: `AGENTS.md`]
- Implement the provider Todo app only; external Agent implementation and final cross-app certification remain out of scope. [VERIFIED: `AGENTS.md` and roadmap]
- Use service-backed global App Functions, supported serializable primitive DTO fields, suspend APIs, and explicit transport/domain/entity mapping. [VERIFIED: `AGENTS.md` and existing code]
- Do not add in-memory production storage, activity-scoped runtime functions, Java date/time transport DTOs, main-thread storage, Hilt, raw platform service code, or stale alpha09 patterns. [VERIFIED: `AGENTS.md`]
- Follow existing code patterns because conventions/architecture documents are not yet populated; no project skills were found. [VERIFIED: `AGENTS.md` and project skill discovery]
- Repository edits must occur inside the active GSD workflow. [VERIFIED: `AGENTS.md`; this research was dispatched by the phase-planning workflow]

## Standard Stack

### Core

| Library | Version | Purpose | Why Standard Here |
|---------|---------|---------|-------------------|
| Android SDK | compile 37, min/target 36 | Android 16 App Functions provider/runtime | Already compiled and validated in Phase 1. [VERIFIED: build files and prior phase evidence] |
| AndroidX AppFunctions | 1.0.0-alpha10 | Typed service functions, exceptions, metadata, dispatcher | Existing generated provider seam; alpha10 is the pinned current project API. [VERIFIED: installed AAR, version catalog, release notes] |
| Jetpack Compose / Material 3 | 1.11.4 / 1.4.0 | Cards, checkbox, menu, sheets, dialog, snackbar, lazy animations | Every required control exists in the current stack. [VERIFIED: installed artifacts; official Compose docs] |
| Room | 2.8.4 | Atomic ID-addressed persistence and reactive ordering | Existing source of truth; DAO updates/deletes support affected-row counts and transactions. [VERIFIED: version catalog; official Room docs] |
| Kotlin coroutines / Lifecycle | 1.10.2 / 2.11.0 | Suspend mutations, Flow, lifecycle collection | Existing repository/ViewModel pattern. [VERIFIED: version catalog and source] |

### Supporting

| Library | Version | Purpose | When to Use |
|---------|---------|---------|-------------|
| AppFunctions compiler | 1.0.0-alpha10 | Regenerate inventory, dispatcher, XML, DTO factory | Every build after adding the three annotated service methods. [VERIFIED: KSP output] |
| Compose UI test + AndroidX test | 1.11.4 / pinned catalog | Semantics, control, grouping, copy-feedback, and movement tests | Instrumented UI coverage. [VERIFIED: current test dependencies] |
| Robolectric + JUnit | 4.16.1 / 4.13.2 | Fast generated-service dispatch and metadata tests | Preserve the working Phase 1 service harness. [VERIFIED: current tests] |
| Room testing | 2.8.4 | Real persistence/transaction tests | Already available to `androidTest`; no library addition is required. [VERIFIED: build file] |

### Alternatives Considered

| Instead of | Could Use | Tradeoff |
|------------|-----------|----------|
| Transactional select-then-update/delete | Separate repository lookup followed by mutation | Rejected: creates a time-of-check/time-of-use seam and cannot reliably return the exact deleted snapshot. [VERIFIED: first-principles analysis plus Room transaction semantics] |
| Built-in Material controls | Custom checkbox/menu/sheet/snackbar | Rejected: loses default semantics, focus, and touch-target behavior with no phase benefit. [CITED: https://developer.android.com/develop/ui/compose/accessibility/api-defaults] |
| Current generated service | Raw platform `AppFunctionService` | Rejected by project constraints and would duplicate the compiler contract. [VERIFIED: `AGENTS.md`] |

**Installation:** No new dependency is needed. Add no package-install task. [VERIFIED: all needed artifacts are already declared]

## Package Legitimacy Audit

Not applicable: Phase 2 installs no external packages and uses only already-pinned AndroidX/Kotlin dependencies. [VERIFIED: build files and recommendation]

## Architecture Patterns

### System Architecture Diagram

```text
Human control ──> Compose card/menu/sheet/dialog ──> TodoViewModel ─┐
                                                                  │
Authorized caller ──> generated TodoAppFunctionService ───────────┤
                                                                  v
                                            TodoRepository validation/origin
                                                                  │
                                    strict date parse before write │
                                                                  v
                         Room @Transaction: SELECT WHERE id = ?
                              ├─ missing ──> no write ──> TodoNotFound
                              ├─ same value ──> unchanged success snapshot
                              └─ change ──> UPDATE/DELETE one row ──> snapshot
                                                                  │
                                  ┌───────────────────────────────┴─────────────┐
                                  v                                             v
                       ordered Room Flow                              replay-0 event after commit
                                  │                                             │
                                  v                                             v
                   authoritative grouped UI                        snackbar/scroll/highlight/removal

Service error mapping:
TodoNotFound ──> AppFunctionElementNotFoundException
InvalidDueDate ──> AppFunctionInvalidArgumentException
```

### Recommended Project Structure

```text
app/src/main/java/io/github/ole/todo/
├── data/local/TodoDao.kt                    # ID query + atomic transaction methods
├── domain/Todo.kt                           # origins/events + TodoNotFound
├── domain/TodoRepository.kt                 # public mutation contract and post-commit events
├── appfunctions/BaseTodoAppFunctionService.kt # three typed provider methods
├── appfunctions/TodoFunctionResult.kt       # shared result DTO mapping
└── ui/
    ├── TodoViewModel.kt                     # user actions + live Agent effects
    ├── TodoScreen.kt                        # flattened grouped list and card actions
    └── TodoIdSheet.kt                       # focused ID/copy surface (optional extraction)
```

### Pattern 1: Atomic lookup-mutate-return

**What:** Select by primary key and perform the mutation in one Room transaction. Return `null` for missing, the unchanged row for idempotent success, the updated row for updates, and the selected pre-delete row for deletion. Verify update/delete count equals one. [VERIFIED: Room DAO/update/delete/transaction docs]

**When to use:** All three stable-ID operations, from both UI and App Function entry points. [VERIFIED: requirements]

```kotlin
// Source: https://developer.android.com/reference/androidx/room/Transaction
@Query("SELECT * FROM todos WHERE id = :todoId LIMIT 1")
suspend fun findById(todoId: String): TodoEntity?

@Update
suspend fun update(todo: TodoEntity): Int

@Delete
suspend fun delete(todo: TodoEntity): Int

@Transaction
suspend fun completeById(todoId: String): TodoEntity? {
    val current = findById(todoId) ?: return null
    if (current.completed) return current
    return current.copy(completed = true).also { updated ->
        check(update(updated) == 1)
    }
}
```

The same shape applies to reschedule and delete. `TodoDate.parse(raw)` must happen before calling the DAO reschedule transaction, guaranteeing invalid input cannot write. [VERIFIED: existing `TodoDate` and D-15]

### Pattern 2: One domain mutation contract with post-commit origin events

**What:** Repository methods accept an origin (human or App Function), map missing DAO results to a domain `TodoNotFound(todoId)`, and emit a replay-0 event only after transaction success. Include operation kind and the returned snapshot so delete feedback can name a row that no longer exists. [VERIFIED: existing creation-event pattern and D-16–D-20]

**When to use:** App Function calls pass `APP_FUNCTION`; UI methods use `USER`. The ViewModel filters Agent events and waits for the matching Room postcondition before requesting scroll/highlight. Use `collect`, not `collectLatest`, when every successful live operation must produce proof. [VERIFIED: D-16; code inspection identified current `collectLatest` cancellation risk]

### Pattern 3: Flatten presentation entries before scrolling

**What:** Derive a list such as `Header(Overdue)`, `TodoItem(id)`, …, `Header(Completed,count)`, conditionally followed by completed cards. Use header keys and `todo.id` keys. Find scroll indices in this exact flattened list, not in `state.todos`. Apply `animateItem()` to the keyed item container. [VERIFIED: current grouped list shape; CITED: https://developer.android.com/develop/ui/compose/lists]

**When to use:** Creation reveal, Agent completion reveal, Agent reschedule movement, completion collapse/expand, and deletion animation. [VERIFIED: locked decisions]

### Pattern 4: Current clipboard and accessible Material controls

**What:** Use `LocalClipboard.current` with `ClipEntry(ClipData.newPlainText(...))` from a coroutine; `LocalClipboardManager` is deprecated in the installed Compose 1.11.4 bytecode. Keep the ID sheet open, use monospaced wrapping text, and send “Todo ID copied” through the screen `SnackbarHostState`. [VERIFIED: installed Compose bytecode; CITED: https://developer.android.com/develop/ui/compose/touch-input/copy-and-paste]

Use built-in `Checkbox`, `IconButton`, `DropdownMenu`, `AlertDialog`, `ModalBottomSheet`, and `SnackbarHost`. Give icon-only controls descriptions, expose completed state, keep touch targets at least 48dp, and prefer polite live feedback for non-urgent snackbars. [CITED: https://developer.android.com/develop/ui/compose/accessibility/api-defaults and https://developer.android.com/develop/ui/compose/accessibility/semantics]

### Pattern 5: Thin typed App Function boundary

```kotlin
// Source: installed appfunctions alpha10 AAR and official API reference
@AppFunction
suspend fun completeTodo(todoId: String): TodoFunctionResult = try {
    repository.completeTodo(todoId, origin = TodoMutationOrigin.APP_FUNCTION)
        .toFunctionResult()
} catch (error: TodoNotFound) {
    throw AppFunctionElementNotFoundException(error.message)
}
```

`changeTodoDueDate` additionally catches `TodoValidationException` and maps it to `AppFunctionInvalidArgumentException`. Do not catch broad `Exception`, which would misclassify storage/programming failures as caller errors or swallow cancellation. [VERIFIED: typed API classes and coroutine correctness]

### Anti-Patterns to Avoid

- **Mutating by description or visible index:** duplicates and regrouping make both ambiguous; always bind actions to captured `todo.id`. [VERIFIED: TODO-04 and phase goal]
- **Parsing the new date after writing:** invalid input must be rejected before DAO mutation. [VERIFIED: D-15]
- **Persisting operation origin/highlight in Room:** this replays transient Agent proof after recreation. [VERIFIED: D-20]
- **Using `collectLatest` for the Agent operation stream:** a later call can cancel earlier scroll/snackbar proof. [VERIFIED: D-16 and coroutine semantics]
- **Scrolling with `todos.indexOf`:** lazy-list headers and collapsed Completed rows make that index wrong. [VERIFIED: current `TodoScreen.kt` structure]
- **Removing UI cards optimistically:** Room is authoritative; animate the keyed item when the Flow removes it. [VERIFIED: D-20 and Compose list docs]
- **Changing the Room schema:** no entity column changes are required; keep database version/schema 1. [VERIFIED: existing entity already has completion/date/ID fields]
- **Adding a separate delete confirmation to the Agent call:** authorization is the platform boundary; D-14 requires direct deterministic execution. [VERIFIED: D-14]

## Don't Hand-Roll

| Problem | Don't Build | Use Instead | Why |
|---------|-------------|-------------|-----|
| Exact-row atomicity | Locks or repository read-then-write logic | Room `@Transaction`, primary key, affected-row counts | Handles serialization/rollback and keeps mutation with persistence. [VERIFIED: Room docs] |
| List movement/removal motion | Per-card coordinate bookkeeping | Stable keys + `Modifier.animateItem()` | Compose tracks keyed additions, moves, and removals. [CITED: https://developer.android.com/develop/ui/compose/lists] |
| Control accessibility | Custom drawn checkbox/menu/dialog | Material controls + semantics | Built-ins provide role, state, click, focus, and touch sizing. [CITED: Compose accessibility defaults] |
| Clipboard | Custom service wrapper | `LocalClipboard` + `ClipEntry` | Current Compose API already provides suspend clipboard access. [VERIFIED: installed Compose artifact] |
| Typed provider errors | Integer/string error payloads | Alpha10 exception subclasses | Generated dispatch preserves the App Function error category. [VERIFIED: installed AAR and generated dispatcher tests] |

**Key insight:** Stable-ID correctness is a storage transaction property first; UI labels, animations, and transport DTOs should consume the committed snapshot rather than infer what changed. [VERIFIED: first-principles analysis]

## Common Pitfalls

### Pitfall 1: Existing metadata test expects exactly one function
**What goes wrong:** `CreateTodoAppFunctionTest.metadata exposes only createTodo` fails as soon as KSP correctly adds three functions. [VERIFIED: current test]
**How to avoid:** Replace the singleton assertion with the exact four Phase 2 function IDs, parameter order/requiredness, response reference, descriptions, and shared DTO fields. Keep exact-count discovery for later six-function hardening. [VERIFIED: roadmap]

### Pitfall 2: Generated artifacts appear stale
**What goes wrong:** tests inspect old inventory/XML after annotations change. [VERIFIED: KSP-generated repository outputs]
**How to avoid:** Compile KSP first, then inspect `app/build/generated/ksp/debug/kotlin/...Inventory.kt` and `resources/assets/todo_app_functions.xml`; never edit generated files. [VERIFIED: current build outputs]

### Pitfall 3: Wrong exception class or constructor from older samples
**What goes wrong:** imports/packages or constructor arguments do not compile, or missing IDs become generic app errors. [VERIFIED: alpha preview churn]
**How to avoid:** Import `androidx.appfunctions.AppFunctionElementNotFoundException` and `AppFunctionInvalidArgumentException`; alpha10 accepts a nullable/message `String` public Kotlin constructor. [VERIFIED: installed AAR; official reference]

### Pitfall 4: Idempotence still emits an UPDATE
**What goes wrong:** unchanged completion/date causes unnecessary invalidation/animation and obscures semantics. [VERIFIED: D-11/D-13]
**How to avoid:** Transactionally return the current entity before update when the value already matches. Still return success and emit live Agent operation proof because the call succeeded. [VERIFIED: locked decisions]

### Pitfall 5: Event/Flow race targets the old position
**What goes wrong:** event arrives before Room invalidation is rendered, so scrolling uses the old group/index. [VERIFIED: independent Flow/event channels]
**How to avoid:** For complete/reschedule, wait until `observeTodos()` contains the event's expected completed/date state; expand Completed before deriving the flattened index, then scroll/highlight. For delete, wait until the ID is absent and use the event snapshot for snackbar text. [VERIFIED: architecture analysis]

### Pitfall 6: Completed items leak into date groups
**What goes wrong:** current grouping filters only by date, so completed items appear twice or in Overdue/Today/Upcoming. [VERIFIED: current grouping code]
**How to avoid:** Partition pending vs completed first; date-group only pending; append one Completed header/group after Upcoming. Preserve repository order within every filtered group. [VERIFIED: D-04/D-06]

### Pitfall 7: Test fakes stop compiling
**What goes wrong:** adding abstract DAO primitives requires `TodoScreenTest.FakeTodoDao` to implement them. [VERIFIED: current fake implements the full DAO interface]
**How to avoid:** Extend the fake with ID lookup/update/delete and deterministic re-sort, or introduce a narrowly scoped repository fake only if it reduces rather than expands the interface. Keep real Room transaction tests separately. [VERIFIED: test seam inspection]

### Pitfall 8: UI copy feedback duplicates or disappears
**What goes wrong:** Android 13+ may show system clipboard UI, while product still requires the exact accessible snackbar. [CITED: Android copy/paste docs]
**How to avoid:** Keep the required in-app snackbar for deterministic verification, route it through one `SnackbarHost`, and test its semantics/text; do not close the sheet. [VERIFIED: D-10]

## State of the Art

| Old Approach | Current Approach | When Changed | Impact |
|--------------|------------------|--------------|--------|
| App Function provider examples outside service entry point | Annotated functions inside `@AppFunctionServiceEntryPoint` service | AppFunctions alpha10 | Add methods only to `BaseTodoAppFunctionService`; KSP owns dispatcher/metadata. [CITED: https://developer.android.com/jetpack/androidx/releases/appfunctions] |
| Generic/hand-encoded request failure | Typed `AppFunctionElementNotFoundException` / `AppFunctionInvalidArgumentException` | Element-not-found alpha08; invalid-argument alpha10 API | Tests can assert exact error subclasses/categories. [CITED: official API reference] |
| `animateItemPlacement`-style list movement only | `Modifier.animateItem()` for add/remove/move | Current Compose | One modifier covers the phase's keyed movement/removal. [CITED: Compose lists docs] |
| `LocalClipboardManager` | `LocalClipboard` suspend API | Current installed Compose 1.11.4 deprecates old local | Use `ClipEntry` from a coroutine and avoid a new deprecation. [VERIFIED: installed bytecode] |

## Assumptions Log

| # | Claim | Section | Risk if Wrong |
|---|-------|---------|---------------|
| — | No `[ASSUMED]` claims. All implementation recommendations were verified against locked context, current code/artifacts, or official Android documentation. | All | — |

## Open Questions (RESOLVED)

1. **Exact transient-effect state machine — RESOLVED**
   - What we know: every successful live Agent call needs non-replaying snackbar plus operation-specific motion, and completion/reschedule require post-mutation scrolling. [VERIFIED: D-16–D-20]
   - Resolution: use one repository replay-0 operation event containing operation and snapshot, a ViewModel queue processed sequentially with `collect`, and one consumable screen-local active effect. Test back-to-back operations so no proof is cancelled. [VERIFIED: Plans 02-01 and 02-03]

2. **Human completion auto-scroll — RESOLVED**
   - What we know: Agent completion must expand/reveal; human behavior is discretionary. [VERIFIED: context]
   - Resolution: do not auto-scroll for human completion. The Room-driven keyed movement and Completed count provide proof; automatic expansion, scrolling, and highlight remain specific to live Agent completion. [VERIFIED: Plans 02-01 and 02-03]

## Environment Availability

| Dependency | Required By | Available | Version | Fallback |
|------------|-------------|-----------|---------|----------|
| Android SDK platform | compile/device tests | ✓ | platforms `android-36` and `android-37.0` installed | — |
| ADB | connected tests/UAT | ✓ CLI; daemon probe sandbox-blocked | 37.0.0 | Run outside restricted sandbox/Android Studio. |
| JDK 17 | AGP build | ✓ | 17.0.19 installed | Set `JAVA_HOME=/opt/homebrew/Cellar/openjdk@17/17.0.19/libexec/openjdk.jdk/Contents/Home`. |
| Gradle wrapper distribution | build/tests | ✓ files cached; sandbox native startup blocked | 9.5.0 | Run approved wrapper outside restricted sandbox. |
| API 36 emulator/device | connected tests | Unverified in sandbox | — | Existing prior Phase 1 reports show API 36 connected runs; planner should retain the connected-test gate. [VERIFIED: build reports] |

**Missing dependencies with no fallback:** None identified. [VERIFIED: repository/artifact audit]

**Missing dependencies with fallback:** Sandbox cannot start ADB/Gradle native services; execution already has known approved external commands and Phase 1 connected-test evidence. [VERIFIED: environment probes]

## Validation Architecture

### Test Framework

| Property | Value |
|----------|-------|
| Framework | JUnit 4.13.2 + Robolectric 4.16.1 + AndroidX Compose UI test 1.11.4 + Android instrumented Room tests [VERIFIED: version catalog] |
| Config file | `app/build.gradle.kts`; no separate test config needed [VERIFIED: build file] |
| Quick run command | `./gradlew :app:testDebugUnitTest --tests '*TodoMutation*' --tests '*ManageTodoAppFunctionTest'` |
| Full suite command | `./gradlew :app:testDebugUnitTest :app:connectedDebugAndroidTest :app:assembleDebug` |

### Phase Requirements → Test Map

| Req ID | Behavior | Test Type | Automated Command | File Exists? |
|--------|----------|-----------|-------------------|-------------|
| UI-03 | Pending checkbox completes exact row; Completed collapsed/count/style/one-way behavior | Compose instrumented | `./gradlew :app:connectedDebugAndroidTest -Pandroid.testInstrumentationRunnerArguments.class=io.github.ole.todo.ui.TodoManagementScreenTest` | ❌ Wave 0 |
| UI-04 | Reschedule picker updates exact row and moves card/group | Compose instrumented + repository | same UI class; `:app:connectedDebugAndroidTest` data class | ❌ Wave 0 |
| UI-05 | Named confirmation; cancel preserves; confirm deletes exact row with animation contract | Compose instrumented + repository | same UI/data classes | ❌ Wave 0 |
| UI-06 | ID sheet shows full ID/description, copy leaves sheet open, snackbar appears | Compose instrumented | same UI class | ❌ Wave 0 |
| FUNC-03 | Complete dispatch returns committed details; repeated call unchanged success | Robolectric generated-service | `./gradlew :app:testDebugUnitTest --tests '*ManageTodoAppFunctionTest*'` | ❌ Wave 0 |
| FUNC-04 | Delete dispatch returns deleted snapshot and row disappears | Robolectric generated-service | same | ❌ Wave 0 |
| FUNC-05 | Reschedule dispatch returns new persisted date, including same-date success | Robolectric generated-service | same | ❌ Wave 0 |
| FUNC-06 | All three unknown-ID calls return `AppFunctionElementNotFoundException`; no other row changes | Robolectric + Room instrumented | service test plus mutation persistence test | ❌ Wave 0 |
| FUNC-07 | malformed/impossible reschedule returns `AppFunctionInvalidArgumentException`; old date remains | Robolectric + Room instrumented | service test plus mutation persistence test | ❌ Wave 0 |
| D-16–20 support | Agent event is post-commit, correlated, sequential, and replay-0 | Robolectric coroutine/reactive | `./gradlew :app:testDebugUnitTest --tests '*TodoMutationReactiveTest*'` | ❌ Wave 0 |

### Sampling Rate

- **Per task commit:** run the focused local test class for the layer changed; keep it under 30 seconds where possible. [VERIFIED: Nyquist workflow requirement]
- **Per wave merge:** `./gradlew :app:testDebugUnitTest :app:connectedDebugAndroidTest`.
- **Phase gate:** `./gradlew :app:testDebugUnitTest :app:connectedDebugAndroidTest :app:assembleDebug` green before `$gsd-verify-work`.

### Wave 0 Gaps

- [ ] `app/src/androidTest/java/io/github/ole/todo/data/TodoMutationPersistenceTest.kt` — real Room atomicity, idempotence, exact-row behavior, invalid-date preservation (FUNC-03–07, UI-03–05).
- [ ] `app/src/androidTest/java/io/github/ole/todo/ui/TodoManagementScreenTest.kt` — checkbox, grouping/collapse, overflow, reschedule, named delete confirmation, ID/copy/snackbar, accessible semantics (UI-03–06).
- [ ] `app/src/test/java/io/github/ole/todo/appfunctions/ManageTodoAppFunctionTest.kt` — generated dispatch, exact metadata, result serialization, typed errors (FUNC-03–07).
- [ ] `app/src/test/java/io/github/ole/todo/appfunctions/TodoMutationReactiveTest.kt` — live post-commit events and no replay (D-16–20 supporting behavior).
- [ ] Update `CreateTodoAppFunctionTest.kt` exact function-set assertion and `TodoScreenTest.FakeTodoDao` for the expanded DAO seam.
- [ ] Add focused back-to-back Agent operation test so `collectLatest`-style cancellation cannot regress D-16.
- Framework install: none. [VERIFIED: test dependencies already exist]

## Security Domain

### Applicable ASVS Categories

| ASVS Category | Applies | Standard Control |
|---------------|---------|-----------------|
| V2 Authentication | No app-owned authentication | Android App Functions cross-app execution permission/trusted caller environment. [CITED: AppFunctionManager docs] |
| V3 Session Management | No | No sessions/tokens exist in this local provider. [VERIFIED: codebase] |
| V4 Access Control | Yes, platform boundary | Keep generated exported service/manifest contract; do not add a bypass entry point. Agent calls execute only through platform authorization. [VERIFIED: generated service/manifest architecture] |
| V5 Input Validation | Yes | Exact primary-key lookup, strict `TodoDate.parse`, typed request exceptions, parameterized Room DAO methods. [VERIFIED: code and docs] |
| V6 Cryptography | No | No secret or cryptographic material is introduced; stable IDs are opaque identifiers, not authorization tokens. [VERIFIED: product contract] |

### Known Threat Patterns for Android/Room/App Functions

| Pattern | STRIDE | Standard Mitigation |
|---------|--------|---------------------|
| Wrong-row mutation through ambiguous description/index | Tampering | Accept/capture only stable ID; transactionally select by primary key. [VERIFIED: requirements] |
| SQL injection through caller-provided ID/date | Tampering | Room bind parameters in annotated DAO queries; never concatenate SQL. [VERIFIED: Room DAO pattern] |
| Partial mutation on missing ID or invariant failure | Tampering | `@Transaction`, affected-row count check, exception rollback. [VERIFIED: Room docs] |
| Invalid date corrupts prior value | Tampering | Strict parse before DAO call; typed invalid-argument response. [VERIFIED: existing parser and D-15] |
| Unauthorized direct provider invocation | Elevation of privilege | Retain App Functions platform permission/service contract; do not expose a custom exported component. [CITED: AppFunctionManager docs] |
| Sensitive transient event persisted/replayed | Information disclosure / Repudiation confusion | Keep origin/effects in replay-0 memory only; Room stores domain state only. [VERIFIED: D-20] |
| Clipboard preview reveals copied identifier | Information disclosure (low) | Product explicitly requests copying the opaque ID; do not copy description or additional data. Stable ID is not a credential. [VERIFIED: D-08 and product identity model] |

## Sources

### Primary (HIGH confidence)

- Installed `androidx.appfunctions:appfunctions:1.0.0-alpha10` AAR bytecode — exact typed exception constructors and classes. [VERIFIED: local artifact inspection]
- Generated KSP inventory, dispatcher, serializable factory, and `todo_app_functions.xml` — actual repository alpha10 generation shape. [VERIFIED: build outputs]
- Current repository source/tests/build files and locked phase context — integration seams, versions, and constraints. [VERIFIED: codebase inspection]

### Secondary (MEDIUM confidence per research seam)

- https://developer.android.com/reference/androidx/appfunctions/AppFunctionElementNotFoundException — resource/entity-not-found meaning and constructor.
- https://developer.android.com/reference/kotlin/androidx/appfunctions/AppFunctionInvalidArgumentException — invalid request argument meaning and constructor.
- https://developer.android.com/jetpack/androidx/releases/appfunctions — alpha10 entry-point/compiler changes and release date.
- https://developer.android.com/training/data-storage/room/accessing-data — DAO primary-key update/delete and affected-row counts.
- https://developer.android.com/reference/androidx/room/Transaction — transaction rollback and serialization.
- https://developer.android.com/develop/ui/compose/lists — stable keys, `animateItem`, and `LazyListState` scrolling.
- https://developer.android.com/develop/ui/compose/touch-input/copy-and-paste — clipboard API and feedback considerations.
- https://developer.android.com/develop/ui/compose/accessibility/api-defaults — built-in control semantics and 48dp touch targets.
- https://developer.android.com/develop/ui/compose/accessibility/semantics — state descriptions and polite live regions.
- Context7 `/websites/developer_android` and `/websites/developer_android_develop_ui_compose` — Room, App Functions, lists, controls, and accessibility queries. [CITED: official Android corpus]

### Tertiary (LOW confidence)

- None.

## Metadata

**Confidence breakdown:**
- Standard stack: HIGH — fully pinned and installed in the repository.
- Architecture: HIGH — derived from locked decisions, existing Phase 1 seams, real generated output, and Room transaction docs.
- App Function constructors/serialization: HIGH — cross-checked in installed alpha10 bytecode, official reference, and generated dispatcher tests.
- UI patterns: MEDIUM-HIGH — official current Compose documentation plus installed API inspection; exact effect state representation remains discretionary.
- Pitfalls: HIGH — most are directly observable in current tests/source or follow from locked behavior.

**Research date:** 2026-07-21
**Valid until:** 2026-07-28 (App Functions is fast-moving alpha; re-check release notes if planning/execution slips.)
