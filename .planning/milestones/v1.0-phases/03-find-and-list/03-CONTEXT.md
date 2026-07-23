# Phase 3: Find and List - Context

**Gathered:** 2026-07-21
**Status:** Ready for planning

<domain>
## Phase Boundary

Deliver two typed App Functions that let an Agent recover stable Todo IDs without mutating data: `listTodosBefore(date)` lists pending Todos strictly before an ISO calendar-date boundary, and `searchTodos(query)` performs deterministic case-insensitive partial-description search across pending and completed Todos. Both return full Todo snapshots in due-date-then-ID order, map invalid input to invalid-argument errors, and provide transient live UI feedback. Persistent invocation history and the final six-function contract UI remain Phase 4 work.

</domain>

<decisions>
## Implementation Decisions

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

</decisions>

<canonical_refs>
## Canonical References

**Downstream agents MUST read these before planning or implementing.**

### Product and Phase Contract

- `.planning/PROJECT.md` — Defines the stable-ID, calendar-date, deadline-filter, partial-search, persistence, and integration constraints.
- `.planning/REQUIREMENTS.md` § App Function Queries — Defines QURY-01 through QURY-09 and the required success/error behavior.
- `.planning/ROADMAP.md` § Phase 3: Find and List — Defines the phase goal, boundary, success criteria, and planned repository/App Function split.
- `.planning/phases/02-manage-by-stable-id/02-CONTEXT.md` — Defines established stable-ID mutation semantics and replay-0 Agent feedback behavior carried into this phase.

### Existing Implementation

- `app/src/main/java/io/github/ole/todo/data/local/TodoDao.kt` — Existing Room DAO and canonical due-date-then-ID database ordering.
- `app/src/main/java/io/github/ole/todo/domain/TodoRepository.kt` — Repository boundary, domain mapping, validation style, and live event streams.
- `app/src/main/java/io/github/ole/todo/domain/TodoDate.kt` — Strict ISO calendar-date parsing and invalid-date domain error.
- `app/src/main/java/io/github/ole/todo/appfunctions/BaseTodoAppFunctionService.kt` — Existing service-backed function declarations, instructions, repository delegation, and typed error mapping.
- `app/src/main/java/io/github/ole/todo/appfunctions/TodoFunctionResult.kt` — Existing stable Todo transport snapshot to reuse inside query results.
- `app/src/test/java/io/github/ole/todo/appfunctions/ManageTodoAppFunctionTest.kt` — Existing metadata, execution, response-decoding, and typed-error test patterns.

No external specs were referenced during discussion; requirements are captured by the project artifacts and decisions above.

</canonical_refs>

<code_context>
## Existing Code Insights

### Reusable Assets

- `TodoDate.parse`: Reuse for the strict exclusive deadline input boundary and existing `InvalidDueDate` mapping.
- `TodoFunctionResult` and `Todo.toFunctionResult()`: Reuse each complete stable-ID Todo snapshot inside the shared query wrapper.
- `TodoRepository` event streams: Extend the established replay-0 event approach for live query success/failure feedback.
- `ManageTodoAppFunctionTest`: Follow its generated inventory inspection and `ExecuteAppFunctionResponse` decoding patterns for the two query functions.

### Established Patterns

- Room is the single durable source of truth; DAO queries order rows by `dueDate ASC, id ASC`.
- App Functions are suspend functions on the global service entry point and delegate validation/data behavior to the repository/domain layers.
- Domain validation exceptions map to `AppFunctionInvalidArgumentException` at the service boundary.
- Durable state and transient Agent attribution are separate: Room persists Todos while replay-0 events drive current-session UI feedback.

### Integration Points

- Add deterministic read queries to `TodoDao` and expose domain-level methods through `TodoRepository`.
- Add the shared serializable `TodoQueryResult` and two annotated functions to `BaseTodoAppFunctionService`.
- Connect query events to the existing ViewModel/snackbar pipeline without mutating or highlighting Todo cards.
- Extend repository, App Function metadata/execution, and reactive-feedback tests around empty, invalid, Unicode, wildcard, completion-state, and ordering cases.

</code_context>

<specifics>
## Specific Ideas

- A successful message should resemble “Agent search found 3 Todos” or “Agent deadline query found 2 Todos.”
- Searching for `50%` must search for the literal percent sign, not broaden the match through SQL wildcard behavior.
- Canonically equivalent forms such as precomposed `é` and `e` plus a combining accent should match, while `cafe` and `café` should remain different.

</specifics>

<deferred>
## Deferred Ideas

- Persistent query invocation records and replayable query evidence belong to Phase 4 diagnostics.
- A dedicated result screen or persistent highlighting of matched Todos is not part of this phase.
- Pagination and bounded result sets remain the v2 SCAL-01 requirement.

</deferred>

---

*Phase: 3-find-and-list*
*Context gathered: 2026-07-21*
