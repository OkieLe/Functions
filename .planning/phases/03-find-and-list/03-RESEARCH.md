# Phase 3: Find and List - Research

**Researched:** 2026-07-21
**Domain:** Deterministic Room queries, Unicode caseless substring matching, typed AndroidX App Functions results, and transient Compose feedback
**Confidence:** HIGH

<user_constraints>
## User Constraints (from CONTEXT.md)

### Locked Decisions

### Search Input Rules

- **D-01:** Trim leading and trailing whitespace from `searchTodos` input before matching.
- **D-02:** Reject a query that is blank after trimming as an App Function invalid-argument error; do not execute a database search.
- **D-03:** Treat SQL wildcard characters such as `%` and `_` as literal search text rather than caller-controlled wildcard syntax.
- **D-04:** Preserve internal whitespace exactly; do not collapse repeated spaces, tabs, or line breaks.

### Case and Unicode Matching

- **D-05:** Partial-description search is Unicode-aware rather than limited to SQLite's ASCII-focused `NOCASE` behavior.
- **D-06:** Matching is accent-sensitive: accented and unaccented letters are not equivalent.
- **D-07:** Matching is locale-independent so identical data and input produce identical results regardless of device language.
- **D-08:** Normalize canonically equivalent Unicode forms before matching, so visually identical composed and decomposed text matches.

### Query Result Contract

- **D-09:** Both query functions return a structured response wrapper rather than a bare list.
- **D-10:** Use one shared `TodoQueryResult` response type for both functions.
- **D-11:** `TodoQueryResult` contains a non-null `todos` list of full Todo snapshots and an explicit `count` equal to `todos.size`.
- **D-12:** No matches is a successful response represented as `todos: []` and `count: 0`, never a null or omitted list.

### Live Agent Query Feedback

- **D-13:** A successful live App Function query shows a transient UI message that names the query function and reports the result count without changing or highlighting Todo rows.
- **D-14:** Success feedback does not echo the query text or deadline input.
- **D-15:** Invalid query calls show a transient actionable message identifying the function and explaining whether its query or date was invalid.
- **D-16:** Query feedback uses the existing live-only replay-0 event behavior; it is not persisted and never reappears after activity recreation or reopening.

### Locked Roadmap Semantics

- **D-17:** `listTodosBefore(date)` accepts only a valid ISO `YYYY-MM-DD` calendar date, uses an exclusive boundary, and returns pending Todos only.
- **D-18:** `searchTodos(query)` performs literal partial matching against descriptions and includes both pending and completed Todos.
- **D-19:** Both functions return full Todo details including stable ID, description, due date, and completion status in deterministic due-date-then-ID order.
- **D-20:** Query functions are read-only and return typed invalid-argument errors for invalid dates or blank normalized search queries.

### the agent's Discretion

- The exact Unicode case-folding and canonical-normalization implementation, provided it is accent-sensitive, locale-independent, and covered by representative tests.
- The exact SQL escaping or post-query matching strategy used to keep `%` and `_` literal while preserving deterministic results.
- Exact DTO annotations and metadata wording, provided the response shape and query semantics are explicit to an Agent.
- Exact snackbar wording, duration, and ViewModel/repository event types, provided feedback is accessible, sequential, transient, and non-replaying.

### Deferred Ideas (OUT OF SCOPE)

- Persistent query invocation records and replayable query evidence belong to Phase 4 diagnostics.
- A dedicated result screen or persistent highlighting of matched Todos is not part of this phase.
- Pagination and bounded result sets remain the v2 SCAL-01 requirement.
</user_constraints>

<phase_requirements>
## Phase Requirements

| ID | Description | Research Support |
|----|-------------|------------------|
| QURY-01 | An Agent can invoke `listTodosBefore(date)` to receive pending Todos whose due date is strictly earlier than the supplied date. | Validate with `TodoDate.parse`, then use a bound Room query with `completed = 0` and `dueDate < :exclusiveDate`. [VERIFIED: `.planning/REQUIREMENTS.md`; codebase inspection] |
| QURY-02 | `listTodosBefore` returns each matching Todo's stable ID, full description, due date, and completion status. | Reuse `TodoFunctionResult` for every element of `TodoQueryResult.todos`. [VERIFIED: `.planning/REQUIREMENTS.md`; `TodoFunctionResult.kt`] |
| QURY-03 | `listTodosBefore` returns results in deterministic due-date-then-ID order. | Put `ORDER BY dueDate ASC, id ASC` in the DAO query, matching the existing canonical order. [VERIFIED: `TodoDao.kt`] |
| QURY-04 | `listTodosBefore` rejects an invalid calendar date with an App Function invalid-argument error. | Reuse `TodoDate.parse` and the existing `TodoValidationException` to `AppFunctionInvalidArgumentException` mapping. [VERIFIED: `TodoDate.kt`; `BaseTodoAppFunctionService.kt`] |
| QURY-05 | An Agent can invoke `searchTodos(query)` to perform case-insensitive partial matching against Todo descriptions. | Trim once, reject blank, then compare NFC-normalized full Unicode case-folded strings with literal Kotlin `contains`. [CITED: https://developer.android.com/reference/kotlin/android/icu/text/CaseMap.Fold] |
| QURY-06 | `searchTodos` includes both pending and completed matching Todos. | Load all rows in canonical order with no completion predicate and filter only by description in the repository. [VERIFIED: codebase inspection] |
| QURY-07 | `searchTodos` returns full snapshots in deterministic due-date-then-ID order. | Filter a DAO-ordered list without re-sorting, then map each `Todo` through `toFunctionResult()`. [VERIFIED: `TodoDao.kt`; `TodoFunctionResult.kt`] |
| QURY-08 | `searchTodos` rejects a blank query with an App Function invalid-argument error. | Use the trimmed query for `isBlank`, throw a dedicated `TodoValidationException`, emit invalid feedback, and map at the service boundary. [VERIFIED: established validation pattern in `TodoRepository.kt` and `BaseTodoAppFunctionService.kt`] |
| QURY-09 | Query functions return a successful empty list when no Todos match. | Always construct `TodoQueryResult(todos = results, count = results.size)`; alpha10 supports lists of nested serializable values. [CITED: https://developer.android.com/reference/kotlin/androidx/appfunctions/AppFunctionSerializable] |
</phase_requirements>

## Summary

Phase 3 should keep the generated App Function service thin and put query semantics in `TodoRepository`, with Room owning durable selection/order and a small ICU-backed domain helper owning Unicode matching. The deadline query belongs fully in SQL because canonical `YYYY-MM-DD` text compares chronologically and Room already uses due-date-then-ID ordering. Search should deliberately avoid SQL `LIKE`/`NOCASE`: SQLite treats `%` and `_` as patterns and its default case handling is ASCII-only, directly conflicting with D-03 and D-05. [VERIFIED: `TodoDate.kt`, `TodoEntity.kt`, `TodoDao.kt`; CITED: https://sqlite.org/lang_expr.html]

For search, normalize both the trimmed query and each stored description to NFC, apply Android ICU full default case folding, normalize to NFC again, then call `contains`. `CaseMap.Fold.apply` is locale-independent and may perform multi-code-point mappings; `Normalizer2.getNFCInstance()` supplies canonical normalization. Neither step removes combining marks, so representative `cafe`/`café` tests enforce the locked accent-sensitive behavior. Both APIs are available below the project's minSdk 36. [CITED: https://developer.android.com/reference/kotlin/android/icu/text/CaseMap.Fold; https://developer.android.com/reference/kotlin/android/icu/text/Normalizer2]

The response should be one `@AppFunctionSerializable` wrapper containing non-null `List<TodoFunctionResult>` plus `Int count`. Alpha10 officially supports nested serializable lists, and the locally resolved alpha10 artifact exposes `setAppFunctionDataList`/`getAppFunctionDataList` plus array metadata. Query success and validation failure should emit input-free replay-0 events into the existing sequential ViewModel/snackbar pipeline; no event persistence, card highlight, or Phase 4 diagnostics work is needed. [CITED: https://developer.android.com/reference/kotlin/androidx/appfunctions/AppFunctionSerializable; VERIFIED: local `appfunctions-1.0.0-alpha10.aar` bytecode and current UI/event code]

**Primary recommendation:** Implement a Room-ordered candidate query plus repository-side `NFC → full default case fold → NFC → contains`, then expose both operations through a shared typed wrapper and a separate replay-0 query-feedback stream. [VERIFIED: codebase inspection; CITED: Android ICU and App Functions references above]

## Architectural Responsibility Map

| Capability | Primary Tier | Secondary Tier | Rationale |
|------------|-------------|----------------|-----------|
| Strict deadline parsing | Domain / Repository | App Function service | `TodoDate.parse` owns calendar validity; the service only maps typed validation errors. [VERIFIED: `TodoDate.kt`; `BaseTodoAppFunctionService.kt`] |
| Pending-before selection and ordering | Database / Storage | Repository | Room can express the exact exclusive predicate and canonical order with bound input. [CITED: https://developer.android.com/training/data-storage/room/accessing-data.html] |
| Unicode literal substring semantics | Domain / Repository | Database / Storage | Android ICU provides required canonical/caseless transforms; SQLite default `LIKE` cannot meet Unicode and literal-wildcard rules together without extra machinery. [CITED: Android ICU and SQLite references] |
| Full transport snapshots and count | App Function transport | Domain / Repository | The repository returns domain Todos; DTO mapping and alpha10 serialization belong at the provider boundary. [VERIFIED: current project pattern] |
| Typed invalid-argument errors | App Function service | Domain / Repository | Domain throws validation exceptions; the service translates them to App Functions errors. [VERIFIED: `BaseTodoAppFunctionService.kt`] |
| Live transient feedback | UI / ViewModel | Repository event stream | Repository emits post-result/invalid-attempt facts; ViewModel serializes accessible snackbar effects without persistence or row changes. [VERIFIED: `TodoRepository.kt`, `TodoViewModel.kt`, `TodoScreen.kt`] |

## Project Constraints (from AGENTS.md)

- Target Android 16+ with compile SDK 37 and min/target SDK 36; App Functions provider APIs remain alpha10 for this project. [VERIFIED: `AGENTS.md`; `gradle/libs.versions.toml`; `app/build.gradle.kts`]
- Persist Todo state locally in Room; query functions must read the shared durable source of truth. [VERIFIED: `AGENTS.md`]
- Existing Todo mutations and returned snapshots use opaque stable IDs; queries are the recovery path for those IDs. [VERIFIED: `AGENTS.md`; phase context]
- Keep date boundaries calendar-only and deterministic; no time or time-zone conversion belongs in this phase. [VERIFIED: `AGENTS.md`]
- Implement only the provider Todo app, not the external Agent. [VERIFIED: `AGENTS.md`]
- Use `@AppFunctionSerializable` DTOs with supported primitives/lists/nested serializable types, ISO strings at transport, `LocalDate` internally, and explicit transport/domain/Room mappings. [VERIFIED: `AGENTS.md`]
- App Functions remain global service-backed suspend functions, and storage work stays off the main thread through Room suspend APIs. [VERIFIED: `AGENTS.md`; current service/DAO code]
- Follow existing architecture because project conventions are not yet separately established. [VERIFIED: `AGENTS.md`]
- All edits must occur through the active GSD workflow; this research was dispatched by the Phase 3 planning workflow. [VERIFIED: `AGENTS.md`; orchestrator task]
- No project-local skills are present under `.codex/skills` or `.agents/skills`. [VERIFIED: filesystem inspection]

## Standard Stack

### Core

| Library / API | Version | Purpose | Why Standard Here |
|---------------|---------|---------|-------------------|
| Android Room | 2.8.4 | Bound deadline/candidate reads with deterministic SQL order | Already owns durable Todo state and compile-time validates DAO SQL. [VERIFIED: version catalog; CITED: Room DAO guide] |
| Android ICU `CaseMap` + `Normalizer2` | Platform API (available by API 29/24; project min 36) | Full locale-independent Unicode case folding and NFC normalization | Meets D-05 through D-08 without adding a package or device-locale dependency. [CITED: Android API references] |
| AndroidX AppFunctions | 1.0.0-alpha10 | Typed provider functions, serializable wrapper/list transport, typed errors | Already pinned and generated in the project; alpha10 explicitly supports nested serializable lists. [VERIFIED: version catalog; CITED: AppFunctionSerializable reference] |
| Kotlin coroutines `SharedFlow` | 1.10.2 | Replay-0 live query attempt/result events | Matches established process-live creation/mutation feedback behavior. [VERIFIED: version catalog and repository code; CITED: kotlinx.coroutines SharedFlow docs] |
| Compose Material 3 Snackbar | 1.4.0 | Polite live-region transient feedback | Existing screen already owns a single `SnackbarHostState` with polite accessibility semantics. [VERIFIED: version catalog; `TodoScreen.kt`] |

### Supporting

| Library | Version | Purpose | When to Use |
|---------|---------|---------|-------------|
| JUnit | 4.13.2 | Domain/repository assertions | Test parsing, ordering, empty results, normalization, literal characters, and event values. [VERIFIED: version catalog] |
| Robolectric | 4.16.1 / SDK 36 | Real Room and generated App Function execution on host | Use for repository and provider tests, especially Android ICU calls and `AppFunctionData` decoding. [VERIFIED: version catalog and existing tests] |
| Compose UI Test | 1.11.4 | Snackbar accessibility/non-highlighting checks | Use for live success/failure feedback and no-replay UI behavior. [VERIFIED: version catalog and existing Android tests] |

**Installation:** None. Every required API/library is already in the project or Android platform. [VERIFIED: `app/build.gradle.kts`; `gradle/libs.versions.toml`]

## Package Legitimacy Audit

No external packages are introduced in this phase, so the package-legitimacy gate is not applicable. [VERIFIED: recommended design and current dependency graph]

## Architecture Patterns

### System Architecture Diagram

```text
Authorized App Function request
        |
        +-- listTodosBefore(raw date)
        |      -> service delegates
        |      -> repository TodoDate.parse
        |           +-- invalid -> emit replay-0 InvalidDate -> throw validation error
        |           |                                      -> service maps InvalidArgument
        |           `-- valid -> Room pending + dueDate < boundary + ORDER BY dueDate,id
        |                       -> domain Todos -> emit replay-0 Success(count)
        |                       -> TodoQueryResult(full snapshots, count)
        |
        `-- searchTodos(raw query)
               -> service delegates
               -> repository trims only the ends
                    +-- blank -> emit replay-0 InvalidQuery -> throw validation error
                    |                                       -> service maps InvalidArgument
                    `-- valid -> Room all rows ORDER BY dueDate,id
                                -> NFC + full case-fold + NFC on query/description
                                -> literal contains filter (both completion states)
                                -> emit replay-0 Success(count)
                                -> TodoQueryResult(full snapshots, count)

Replay-0 query event -> active TodoViewModel only -> sequential SnackbarHost
                                             (function + count/reason; no input; no row effect)
```

[VERIFIED: current project data/service/UI seams; CITED: Android ICU, Room, and App Functions references]

### Recommended Project Structure

```text
app/src/main/java/io/github/ole/todo/
├── data/local/TodoDao.kt                    # one-shot ordered database reads
├── domain/Todo.kt                           # query operation/event/outcome domain types
├── domain/TodoDate.kt                       # existing strict date boundary
├── domain/TodoSearchText.kt                 # NFC + full case-fold canonical matcher
├── domain/TodoRepository.kt                 # validation, filtering, event emission
├── appfunctions/TodoFunctionResult.kt       # existing full snapshot mapping
├── appfunctions/TodoQueryResult.kt          # shared serializable wrapper
├── appfunctions/BaseTodoAppFunctionService.kt # two thin typed functions/error mapping
├── ui/TodoViewModel.kt                      # sequential query effect handoff
├── ui/TodoScreen.kt                         # accessible snackbar, no row changes
└── res/values/strings.xml                   # input-free success/error messages
```

[VERIFIED: existing package structure; recommended new filenames are planning guidance]

### Pattern 1: Database Owns Selection/Order; Repository Owns Unicode Semantics

Use a dedicated suspend DAO query for deadline selection and another one-shot ordered read for search candidates. Do not collect the reactive UI `Flow` just to answer an App Function query. Filtering an already ordered list preserves deterministic order. [VERIFIED: current DAO/repository boundary]

```kotlin
// Sources: existing TodoDao.kt and official Room DAO guidance.
@Query(
    "SELECT * FROM todos " +
        "WHERE completed = 0 AND dueDate < :exclusiveDate " +
        "ORDER BY dueDate ASC, id ASC",
)
suspend fun listPendingBefore(exclusiveDate: String): List<TodoEntity>

@Query("SELECT * FROM todos ORDER BY dueDate ASC, id ASC")
suspend fun listAllOrdered(): List<TodoEntity>
```

Canonical fixed-width `YYYY-MM-DD` text has the same chronological and lexicographic order because every persisted date passes `TodoDate.parse`; do not accept an unparsed boundary at the DAO. [VERIFIED: `TodoDate.kt`; `TodoRepository.kt`; `TodoEntity.kt`]

### Pattern 2: Canonical Caseless Key Without Accent Stripping

```kotlin
// Sources:
// https://developer.android.com/reference/kotlin/android/icu/text/CaseMap.Fold
// https://developer.android.com/reference/kotlin/android/icu/text/Normalizer2
internal object TodoSearchText {
    private val nfc = Normalizer2.getNFCInstance()
    private val fold = CaseMap.fold()

    fun key(value: String): String =
        nfc.normalize(fold.apply(nfc.normalize(value)))

    fun contains(description: String, query: String): Boolean =
        key(description).contains(key(query))
}
```

The first NFC pass unifies composed/decomposed input before folding; full folding handles multi-code-point case mappings and is locale-independent; the final NFC pass restores a canonical representation if folding creates a decomposed sequence. No NFD-mark removal, accent-insensitive collation, device locale, regex, or SQL wildcard is involved. [CITED: Android ICU references]

### Pattern 3: Validate Before Database Work and Emit a Sanitized Outcome

Trim only the query's ends, reject if `isBlank`, and do not call the DAO on that branch. Represent feedback as a closed operation plus outcome (`Success(count)`, `InvalidDate`, `InvalidQuery`) rather than raw parameters, so D-14 is structurally enforced. Emit success only after the read/filter completes; emit invalid immediately before rethrowing the domain validation exception. [VERIFIED: locked decisions and established repository event pattern]

### Pattern 4: Shared Serializable Wrapper and Generated-Dispatch Test

```kotlin
// Source: https://developer.android.com/reference/kotlin/androidx/appfunctions/AppFunctionSerializable
@AppFunctionSerializable
@AppFunctionInstruction("The deterministic result of a Todo query.")
data class TodoQueryResult(
    @param:AppFunctionInstruction("Full matching Todo snapshots in due-date-then-ID order.")
    val todos: List<TodoFunctionResult>,
    @param:AppFunctionInstruction("Number of matching Todos; always equal to todos.size.")
    val count: Int,
)
```

Alpha10 supports `List` of another `@AppFunctionSerializable`; local alpha10 bytecode also exposes `AppFunctionData.getAppFunctionDataList`. Tests should inspect generated metadata and decode `todos` with that API rather than testing only direct Kotlin calls. [CITED: AppFunctionSerializable reference; VERIFIED: local alpha10 AAR inspection]

### Pattern 5: Replay-0, Sequential, Acknowledged UI Effects

Add a separate read-only `queryEvents` stream rather than overloading mutation events. In `TodoViewModel`, filter to App Function query events if origin is modeled, set one `AgentQueryEffect`, and wait until the screen acknowledges it after `showSnackbar` returns before advancing. Keep the existing single polite-live-region `SnackbarHostState`; do not assign `agentHighlightedTodoId`. [VERIFIED: `TodoRepository.kt`, `TodoViewModel.kt`, `TodoScreen.kt`; CITED: https://kotlinlang.org/api/kotlinx.coroutines/kotlinx-coroutines-core/kotlinx.coroutines.flow/-shared-flow/]

### Anti-Patterns to Avoid

- **`LIKE '%' || :query || '%' COLLATE NOCASE`:** `%`/`_` become caller-controlled patterns and default SQLite case-insensitivity is ASCII-only. [CITED: https://sqlite.org/lang_expr.html]
- **Escaped SQL `LIKE` as the whole solution:** escaping fixes literal wildcards but not locked Unicode case/canonical semantics. [CITED: SQLite expression reference]
- **`lowercase()` using the default locale:** output can change with device language, violating D-07. Use Unicode full default case folding. [CITED: CaseMap.Fold reference]
- **NFKC casefold:** compatibility normalization is broader than the locked canonical-equivalence requirement; use NFC plus full case fold so compatibility distinctions are not silently discarded. [CITED: Normalizer2 reference]
- **Removing combining marks:** that makes `cafe` match `café`, violating accent sensitivity. [VERIFIED: locked D-06]
- **Sorting in the service or UI:** order is a repository/storage contract and must be identical with the activity closed. [VERIFIED: phase boundary and current architecture]
- **Returning a nullable/bare list:** violates the shared wrapper and explicit count contract. [VERIFIED: locked D-09 through D-12]
- **Persisting or replaying query events:** leaks into Phase 4 and violates D-16. [VERIFIED: locked/deferred scope]

## Don't Hand-Roll

| Problem | Don't Build | Use Instead | Why |
|---------|-------------|-------------|-----|
| Unicode case mapping | Character-by-character ASCII/lowercase tables | Android ICU `CaseMap.fold()` | Full folding includes multi-code-point mappings and is locale-independent. [CITED: CaseMap.Fold reference] |
| Canonical equivalence | Ad hoc accent replacement tables | `Normalizer2.getNFCInstance()` | Unicode normalization data belongs to ICU. [CITED: Normalizer2 reference] |
| SQL injection defense | String concatenation/escaping general SQL | Room bind parameters | Room validates DAO SQL and binds method parameters. [CITED: Room DAO guide] |
| App Function nested-list transport | Bundles/JSON/custom parceling | `@AppFunctionSerializable` nested list | Alpha10 generates schemas and serializers understood by App Functions callers. [CITED: AppFunctionSerializable reference] |
| UI event persistence | Room history table in Phase 3 | Existing replay-0 `SharedFlow` pattern | D-16 requires live-only non-replay; persistence belongs to Phase 4. [VERIFIED: locked scope] |

**Key insight:** split the query at the seam each platform handles correctly: Room for exact durable predicates/order, ICU for Unicode text equivalence, generated App Functions for transport, and SharedFlow/Compose for live-only feedback. [VERIFIED: synthesis of cited platform capabilities and locked decisions]

## Common Pitfalls

### Pitfall 1: Accidentally Broadening Search Semantics

**What goes wrong:** `50%` or `a_b` matches unrelated descriptions, or `cafe` matches `café`. [VERIFIED: locked examples]
**Why it happens:** SQL pattern syntax or accent-stripping normalization is used. [CITED: SQLite expression reference]
**How to avoid:** Filter with Kotlin literal `contains` on NFC/full-fold keys and never strip marks. [CITED: ICU references]
**Warning signs:** DAO SQL contains `LIKE`; matcher uses NFD plus a combining-mark regex. [VERIFIED: design review heuristic]

### Pitfall 2: Partial Unicode Handling

**What goes wrong:** ASCII pairs pass while non-ASCII case pairs or composed/decomposed forms fail; results can vary by locale. [VERIFIED: locked D-05, D-07, D-08]
**Why it happens:** SQLite `NOCASE`, `String.lowercase()` with device locale, or only one normalization pass is used. [CITED: SQLite and ICU references]
**How to avoid:** Test default full folding under at least two device locales and test both composed-description/decomposed-query and the reverse. [VERIFIED: required representative validation]
**Warning signs:** no tests for `Ä`/`ä`, `é`/`e\u0301`, locale changes, or full-fold expansions such as `ß`/`ss`. [CITED: CaseMap.Fold may change string length]

### Pitfall 3: Invalid Inputs Touch Storage or Lose UI Feedback

**What goes wrong:** blank search runs an all-row query, or the Agent receives an error while an open UI shows nothing. [VERIFIED: locked D-02 and D-15]
**Why it happens:** validation is done after DAO access, or failure events are only emitted in the success path. [VERIFIED: architecture analysis]
**How to avoid:** validate first; emit a sanitized invalid outcome before rethrow; separately assert DAO non-invocation and snackbar text. [VERIFIED: recommended design]
**Warning signs:** a single `try` block emits only after returning results; fake DAO records a call for blank input. [VERIFIED: test heuristic]

### Pitfall 4: Wrapper Metadata Looks Right but Runtime List Decoding Fails

**What goes wrong:** direct service tests pass, but generated dispatch metadata or nested list conversion is wrong. [VERIFIED: existing project learned to test the real generated service]
**Why it happens:** only direct Kotlin invocation is tested, or list metadata is assumed. [VERIFIED: `STATE.md`; `ManageTodoAppFunctionTest.kt`]
**How to avoid:** inspect `AppFunctionArrayTypeMetadata`, its referenced `TodoFunctionResult` item schema, required wrapper fields, and decode the returned `AppFunctionData` list. [VERIFIED: local alpha10 AAR; existing inventory test pattern]
**Warning signs:** tests never instantiate `$BaseTodoAppFunctionService_AppFunctionInventory` or call `getAppFunctionDataList("todos")`. [VERIFIED: existing test seam]

### Pitfall 5: Adding DAO Methods Breaks UI Fakes

**What goes wrong:** Android test compilation fails before query tests run. [VERIFIED: `TodoManagementScreenTest` contains a concrete `FakeTodoDao`]
**Why it happens:** every `TodoDao` implementer must add the new abstract suspend methods. [VERIFIED: Kotlin interface behavior and codebase inspection]
**How to avoid:** update `FakeTodoDao` in the same repository-query task and preserve its due-date-then-ID ordering. [VERIFIED: codebase inspection]
**Warning signs:** `:app:compileDebugAndroidTestKotlin` reports unimplemented DAO members. [VERIFIED: build expectation]

### Pitfall 6: Feedback Replays or Mutates Rows

**What goes wrong:** query snackbar returns after recreation, or matching cards highlight/expand despite D-13/D-16. [VERIFIED: locked decisions]
**Why it happens:** query outcome is stored in durable/UI saved state or routed through mutation highlighting. [VERIFIED: architecture analysis]
**How to avoid:** replay-0 event stream, a transient acknowledged effect, no Todo ID in the effect, and no `agentHighlightedTodoId` assignment. [VERIFIED: established code pattern]
**Warning signs:** query event appears in Room schema, `SavedStateHandle`, or highlight code. [VERIFIED: scope check]

## Code Examples

### Repository Search Skeleton

```kotlin
// Sources: current TodoRepository pattern + Android ICU official references.
suspend fun searchTodos(query: String): List<Todo> {
    val trimmed = query.trim()
    if (trimmed.isBlank()) {
        mutableQueryEvents.emit(TodoQueryEvent.Search.InvalidQuery)
        throw InvalidSearchQuery()
    }

    val matches = todoDao.listAllOrdered()
        .asSequence()
        .map { it.toDomain() }
        .filter { TodoSearchText.contains(it.description, trimmed) }
        .toList()

    mutableQueryEvents.emit(TodoQueryEvent.Search.Success(matches.size))
    return matches
}
```

This trims only the query's ends; internal spaces, tabs, line breaks, `%`, and `_` remain ordinary literal characters. [VERIFIED: locked D-01 through D-04]

### Generated Response Decoding

```kotlin
// Source: locally inspected appfunctions-1.0.0-alpha10 AppFunctionData API.
val wrapper = success(execute(SEARCH_ID, mapOf("query" to "café")))
val todos = wrapper.getAppFunctionDataList("todos").map { it.toResult() }
assertEquals(todos.size, wrapper.getInt("count"))
```

[VERIFIED: local alpha10 AAR bytecode and existing `ManageTodoAppFunctionTest` helpers]

### Service Error Mapping

```kotlin
// Source: established BaseTodoAppFunctionService pattern.
suspend fun searchTodos(query: String): TodoQueryResult = try {
    repository.searchTodos(query).toQueryResult()
} catch (error: TodoValidationException) {
    throw AppFunctionInvalidArgumentException(
        error.message ?: "searchTodos requires a nonblank query",
    )
}
```

[VERIFIED: existing service mapping pattern; exact metadata annotations remain implementation work]

## State of the Art

| Old / Insufficient Approach | Current Approach for This Phase | Impact |
|-----------------------------|---------------------------------|--------|
| SQLite `NOCASE`/default `LIKE` | Android ICU full default case folding plus NFC, repository-side literal `contains` | Unicode-aware, locale-independent, canonical-equivalent matching while `%`/`_` remain literal. [CITED: SQLite and ICU references] |
| AppFunctions alpha09 provider examples | Alpha10 `@AppFunctionServiceEntryPoint` and `@AppFunctionSerializable` nested list wrapper | Matches the project's pinned generated provider and current supported transport rules. [VERIFIED: project stack; CITED: AppFunctionSerializable updated 2026-07-01] |
| Bare list return | Shared `TodoQueryResult(todos, count)` | Makes empty success and result cardinality explicit to the Agent. [VERIFIED: locked contract] |
| Persisted/saved feedback | Replay-0 live event with acknowledged snackbar effect | Meets current-session verification without entering Phase 4 diagnostics. [VERIFIED: locked contract and current UI pattern] |

**Deprecated/outdated for this project:** alpha09 package/entry-point examples and any recommendation for a separate `appfunctions-service` artifact; the repository is pinned to the alpha10 main artifact/provider generator. [VERIFIED: `AGENTS.md`; version catalog]

## Assumptions Log

| # | Claim | Section | Risk if Wrong |
|---|-------|---------|---------------|
| — | None. All implementation-shaping claims were verified against locked project artifacts, current source/generated artifacts, or official Android/SQLite/Kotlin documentation. | — | — |

## Open Questions (RESOLVED)

1. **Should the query event model include an origin field?**
   - What we know: these repository methods currently exist specifically for App Functions, while existing creation/mutation methods allow both USER and APP_FUNCTION origins. [VERIFIED: current source and Phase 3 boundary]
   - What's unclear: whether future UI-only query reuse is expected before v2. [VERIFIED: no such requirement exists]
   - **RESOLVED:** Use the query-specific event model already selected by the plans, without an origin field or unnecessary UI-query scope. The repository methods are Agent-query operations in this phase, and no direct UI query feature is added. [VERIFIED: scope-preserving plan outcome]

2. **Should search use `CaseMap.fold()` (API 29) or `UCharacter.foldCase` (API 24)?**
   - What we know: both are available below minSdk 36 and support full string folding; `CaseMap.Fold.apply` directly documents locale independence. [CITED: CaseMap.Fold and UCharacter references]
   - What's unclear: nothing material for runtime support. [VERIFIED: project minSdk]
   - **RESOLVED:** Use `CaseMap.fold().apply` for the locale-independent full-fold contract and test it through Robolectric SDK 36. [CITED: CaseMap.Fold reference]

## Environment Availability

| Dependency | Required By | Available | Version | Fallback |
|------------|-------------|-----------|---------|----------|
| JDK | Gradle/Kotlin build | ✓ | OpenJDK 21.0.11 detected; project supports its established JDK configuration | Use the already approved JDK 17/21 Gradle command path if the sandbox wrapper lock intervenes. [VERIFIED: environment probe and approved command history] |
| Gradle wrapper | Compile/tests | ✓ cached, but sandbox probe could not create the user-cache lock | 9.5.0 declared | Run through the normal unrestricted/approved project Gradle workflow. [VERIFIED: wrapper config and sandbox probe] |
| Android SDK / platform APIs | ICU, compile, instrumented tests | ✓ | adb 37.0.0; compileSdk 37 | Host Robolectric covers repository/provider logic when a device is unavailable. [VERIFIED: environment probe and build config] |
| API 36 emulator/device | Connected UI tests | Not reachable inside this sandbox probe | adb daemon socket creation was denied | Use the existing emulator-5554 approved workflow during execution/UAT. [VERIFIED: sandbox probe and project command history] |
| Android ICU | Search matching | ✓ platform API | `CaseMap.Fold` API 29, `Normalizer2` API 24; minSdk 36 | None needed. [CITED: Android API references] |

**Missing dependencies with no fallback:** None for implementation or host tests. [VERIFIED: dependency audit]

**Missing dependencies with fallback:** Connected-device access was sandbox-blocked during research; Robolectric is the host fallback for logic/provider tests, while UI instrumentation remains an execution-phase environment step. [VERIFIED: environment probe and existing test architecture]

## Validation Architecture

### Test Framework

| Property | Value |
|----------|-------|
| Framework | JUnit 4.13.2 + Robolectric 4.16.1 (SDK 36) + Compose UI Test 1.11.4 [VERIFIED: version catalog] |
| Config file | `app/build.gradle.kts`; annotations configure Robolectric per test class [VERIFIED: current tests] |
| Quick run command | `./gradlew :app:testDebugUnitTest --tests '*TodoQuery*' --tests '*QueryTodoAppFunctionTest*'` [VERIFIED: established Gradle test filtering pattern] |
| Full suite command | `./gradlew :app:testDebugUnitTest :app:connectedDebugAndroidTest :app:assembleDebug` [VERIFIED: established phase gates] |

### Phase Requirements → Test Map

| Req ID | Behavior | Test Type | Automated Command | File Exists? |
|--------|----------|-----------|-------------------|-------------|
| QURY-01 | Pending only, strictly before boundary | Robolectric repository + generated dispatch | `./gradlew :app:testDebugUnitTest --tests '*TodoQueryRepositoryTest*' --tests '*QueryTodoAppFunctionTest*'` | ❌ Wave 0 |
| QURY-02 | Deadline full stable snapshots | Generated metadata/execution | `./gradlew :app:testDebugUnitTest --tests '*QueryTodoAppFunctionTest*'` | ❌ Wave 0 |
| QURY-03 | Deadline due-date-then-ID ordering | Real Room repository | `./gradlew :app:testDebugUnitTest --tests '*TodoQueryRepositoryTest*'` | ❌ Wave 0 |
| QURY-04 | Invalid date typed error, no read, live invalid feedback | Repository + generated dispatch + reactive UI | `./gradlew :app:testDebugUnitTest --tests '*TodoQuery*' --tests '*QueryTodoAppFunctionTest*'` | ❌ Wave 0 |
| QURY-05 | Literal Unicode-aware case-insensitive canonical substring | Robolectric matcher/repository parameterized cases | `./gradlew :app:testDebugUnitTest --tests '*TodoSearchTextTest*' --tests '*TodoQueryRepositoryTest*'` | ❌ Wave 0 |
| QURY-06 | Search includes pending and completed | Repository + generated dispatch | `./gradlew :app:testDebugUnitTest --tests '*TodoQueryRepositoryTest*' --tests '*QueryTodoAppFunctionTest*'` | ❌ Wave 0 |
| QURY-07 | Search full snapshots and canonical order | Repository + generated metadata/execution | `./gradlew :app:testDebugUnitTest --tests '*QueryTodoAppFunctionTest*'` | ❌ Wave 0 |
| QURY-08 | Trim, blank rejection, no DAO search, typed error, invalid feedback | Repository fake/spy + generated dispatch + reactive | `./gradlew :app:testDebugUnitTest --tests '*TodoQuery*' --tests '*QueryTodoAppFunctionTest*'` | ❌ Wave 0 |
| QURY-09 | Empty wrapper list and zero count for both functions | Generated dispatch decoding | `./gradlew :app:testDebugUnitTest --tests '*QueryTodoAppFunctionTest*'` | ❌ Wave 0 |
| D-13–D-16 | Accessible sequential input-free success/failure snackbar, no row effects/replay | Reactive Robolectric + Compose instrumentation | `./gradlew :app:testDebugUnitTest --tests '*TodoQueryReactiveTest*' && ./gradlew :app:connectedDebugAndroidTest -Pandroid.testInstrumentationRunnerArguments.class=io.github.ole.todo.ui.TodoManagementScreenTest` | ❌ Wave 0 additions |

### Required Representative Search Matrix

- ASCII and non-ASCII case pairs (`TODO`/`todo`, `Ä`/`ä`), plus a full-fold expansion (`Straße`/`STRASSE`). [CITED: full folding may change length]
- Precomposed/decomposed equivalence in both directions (`é` and `e\u0301`). [VERIFIED: locked D-08]
- Accent sensitivity (`cafe` must not match `café`). [VERIFIED: locked D-06]
- Locale independence by running the same cases after switching default locale (for example English and Turkish) and restoring it in `finally`. [VERIFIED: locked D-07]
- Literal `%`, `_`, backslash, repeated internal spaces, tab, and newline; only leading/trailing whitespace is trimmed. [VERIFIED: locked D-01 through D-04]
- Pending plus completed inclusion, empty result, duplicate descriptions, same-date ID tiebreak, and different-date ordering. [VERIFIED: QURY-05 through QURY-09]

### Sampling Rate

- **Per task commit:** targeted new repository/matcher or App Function/reactive class command above. [VERIFIED: test map]
- **Per wave merge:** `./gradlew :app:testDebugUnitTest :app:compileDebugAndroidTestKotlin :app:assembleDebug`. [VERIFIED: project build tasks]
- **Phase gate:** full unit + connected UI suite + assemble green before `$gsd-verify-work`. [VERIFIED: GSD/project history]

### Wave 0 Gaps

- [ ] `app/src/test/java/io/github/ole/todo/domain/TodoSearchTextTest.kt` — Unicode/canonical/accent/locale/literal matrix. [VERIFIED: missing by filesystem scan]
- [ ] `app/src/test/java/io/github/ole/todo/domain/TodoQueryRepositoryTest.kt` — real Room deadline/search semantics and ordering. [VERIFIED: missing by filesystem scan]
- [ ] `app/src/test/java/io/github/ole/todo/appfunctions/QueryTodoAppFunctionTest.kt` — metadata, nested list decoding, empty wrapper, typed errors. [VERIFIED: missing by filesystem scan]
- [ ] `app/src/test/java/io/github/ole/todo/appfunctions/TodoQueryReactiveTest.kt` — success/failure values, sequential delivery, replay zero. [VERIFIED: missing by filesystem scan]
- [ ] Extend `TodoManagementScreenTest.kt` — accessible input-free snackbar messages, no highlight/expansion, no replay after recreation. [VERIFIED: existing file lacks query behavior]
- [ ] Extend `FakeTodoDao` for the new DAO methods so Android tests compile. [VERIFIED: concrete fake implementation]
- Framework install: none. [VERIFIED: current Gradle dependencies]

## Security Domain

### Applicable ASVS Categories

| ASVS Category | Applies | Standard Control |
|---------------|---------|------------------|
| V2 Authentication | No new Phase 3 control | App Functions platform authorization/service permission remains the established provider boundary; this phase does not implement the external Agent. [VERIFIED: project scope and manifest architecture] |
| V3 Session Management | No | No app session is introduced. [VERIFIED: phase scope] |
| V4 Access Control | No new control | Reuse the globally registered App Function service boundary; do not add alternate exported components. [VERIFIED: existing provider design] |
| V5 Input Validation | Yes | `TodoDate.parse`, trimmed/nonblank query validation, Room bind parameters, and generated typed DTOs. [VERIFIED: current code; CITED: Room/App Functions docs] |
| V6 Cryptography | No | No secrets, credentials, or cryptographic operation are introduced. [VERIFIED: phase scope] |

### Known Threat Patterns for Android/Room Queries

| Pattern | STRIDE | Standard Mitigation |
|---------|--------|---------------------|
| SQL injection / wildcard amplification | Tampering / DoS | Bound Room parameters; do not build SQL from query text; repository literal matching keeps `%`/`_` inert. [CITED: Room and SQLite references] |
| Sensitive input disclosure in UI | Information Disclosure | Event types must not carry or render raw query/deadline; messages include only function identity, count, or validation category. [VERIFIED: locked D-14/D-15] |
| Unbounded query workload | DoS | v1 intentionally has no pagination; keep one database read and linear in-process filtering, avoid regex/backtracking, and retain v2 pagination deferral. [VERIFIED: locked deferred scope; architecture analysis] |
| Stale/replayed evidence | Repudiation / Information Disclosure | Replay-0 events and no persistence in Phase 3; persistent audit evidence is Phase 4. [VERIFIED: locked D-16 and deferred diagnostics] |

## Sources

### Primary (HIGH confidence)

- Project `AGENTS.md`, `.planning/REQUIREMENTS.md`, `.planning/ROADMAP.md`, `.planning/STATE.md`, and `03-CONTEXT.md` — locked scope, requirements, architecture constraints. [VERIFIED: direct file inspection]
- Current source/generated code under `app/src` and `app/build/generated` — DAO order, validation/error mapping, DTO generation, replay-0 and snackbar patterns, test seams. [VERIFIED: direct codebase inspection]
- Local `androidx.appfunctions:appfunctions:1.0.0-alpha10` AAR bytecode — nested `AppFunctionData` list getter/setter and array metadata APIs. [VERIFIED: `javap` inspection]

### Secondary (MEDIUM confidence; official documentation)

- https://developer.android.com/reference/kotlin/android/icu/text/CaseMap.Fold — locale-independent full case folding; API 29; length-changing mappings. [CITED: official Android API]
- https://developer.android.com/reference/kotlin/android/icu/text/Normalizer2 — NFC normalization API. [CITED: official Android API]
- https://developer.android.com/reference/kotlin/androidx/appfunctions/AppFunctionSerializable — alpha10 supported nested serializable list and missing-list behavior; updated 2026-07-01. [CITED: official AndroidX API]
- https://developer.android.com/reference/androidx/appfunctions/AppFunction — typed invalid-argument guidance. [CITED: official AndroidX API]
- https://developer.android.com/training/data-storage/room/accessing-data.html — DAO queries, compile-time validation, bind parameters. [CITED: official Android guide]
- https://sqlite.org/lang_expr.html — `LIKE` wildcard syntax, ESCAPE, and default ASCII-only case handling. [CITED: official SQLite documentation]
- https://kotlinlang.org/api/kotlinx.coroutines/kotlinx-coroutines-core/kotlinx.coroutines.flow/-shared-flow/ — replay and subscriber semantics. [CITED: official Kotlin API]

### Tertiary (LOW confidence)

- None. [VERIFIED: source audit]

## Metadata

**Confidence breakdown:**
- Standard stack: HIGH — all dependencies are pinned in the project; no package addition is recommended. [VERIFIED: build files]
- Architecture: HIGH — follows existing DAO/repository/generated-service/ViewModel seams and official platform capabilities. [VERIFIED: codebase; CITED: official docs]
- Unicode matching: HIGH — API semantics are official and the recommendation is directly testable against the locked matrix. [CITED: Android ICU docs]
- App Functions list wrapper: HIGH — official alpha10 docs plus local artifact bytecode agree. [CITED: official App Functions docs; VERIFIED: local AAR]
- Pitfalls: HIGH — each maps to a locked decision, current concrete seam, or official documented behavior. [VERIFIED/CITED as marked]

**Research date:** 2026-07-21
**Valid until:** 2026-08-20 for the stable platform/Room/ICU findings; re-check App Functions release notes before Phase 4 because the project uses an experimental alpha. [VERIFIED: project concern; current alpha10 pin]
