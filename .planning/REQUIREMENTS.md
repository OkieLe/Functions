# Requirements: Functions Todo

**Defined:** 2026-07-20
**Core Value:** An external AI Agent can reliably discover and invoke every advertised Todo function, and a human can clearly verify the resulting behavior in the app.

## v1 Requirements

### Todo Data

- [x] **TODO-01**: Each Todo has an opaque stable ID that remains unchanged for the lifetime of the item.
- [x] **TODO-02**: Each Todo stores a nonblank description, a calendar due date, and a completion status.
- [x] **TODO-03**: Todo data persists across application closure, process death, and device restart.
- [x] **TODO-04**: Duplicate Todo descriptions are allowed and remain independently addressable by stable ID.
- [x] **TODO-05**: Due-date inputs use a valid ISO `YYYY-MM-DD` calendar date without time-of-day or time-zone semantics.

### Interactive UI

- [x] **UI-01**: A user can view persisted Todos in deterministic due-date-then-ID order.
- [x] **UI-02**: A user can create a Todo by entering a nonblank description and valid due date.
- [x] **UI-03**: A user can mark a pending Todo as completed.
- [x] **UI-04**: A user can change an existing Todo's due date.
- [x] **UI-05**: A user can delete an existing Todo.
- [x] **UI-06**: A user can view and copy each Todo's stable ID.
- [x] **UI-07**: The UI reactively reflects Todo mutations made through App Functions without requiring an application restart.

### App Function Discovery

- [x] **DISC-01**: An authorized external Agent can discover all six advertised Todo App Functions through Android's standard App Functions API.
- [x] **DISC-02**: Every advertised function includes Agent-readable metadata describing when to use it and what it returns.
- [x] **DISC-03**: Every function parameter and response field includes Agent-readable metadata describing its format and semantics.
- [x] **DISC-04**: Generated App Function metadata explicitly documents stable-ID usage, ISO date format, exclusive deadline filtering, pending-only deadline results, and completed-inclusive partial search.
- [x] **DISC-05**: All six functions are globally available through a service-backed provider when the app UI is closed.

### App Function Mutations

- [x] **FUNC-01**: An Agent can invoke `createTodo(description, dueDate)` to persist a Todo and receive its stable ID, description, due date, and completion status.
- [x] **FUNC-02**: `createTodo` rejects a blank description or invalid calendar date with an App Function invalid-argument error.
- [x] **FUNC-03**: An Agent can invoke `completeTodo(todoId)` to mark the identified Todo completed and receive the updated Todo.
- [x] **FUNC-04**: An Agent can invoke `deleteTodo(todoId)` to delete the identified Todo and receive the deleted Todo's stable ID and details.
- [x] **FUNC-05**: An Agent can invoke `changeTodoDueDate(todoId, dueDate)` to persist a valid new calendar due date and receive the updated Todo.
- [x] **FUNC-06**: Stable-ID mutation functions return an App Function element-not-found error when the Todo does not exist.
- [x] **FUNC-07**: `changeTodoDueDate` rejects an invalid calendar date with an App Function invalid-argument error.

### App Function Queries

- [x] **QURY-01**: An Agent can invoke `listTodosBefore(date)` to receive pending Todos whose due date is strictly earlier than the supplied date.
- [x] **QURY-02**: `listTodosBefore` returns each matching Todo's stable ID, full description, due date, and completion status.
- [x] **QURY-03**: `listTodosBefore` returns results in deterministic due-date-then-ID order.
- [x] **QURY-04**: `listTodosBefore` rejects an invalid calendar date with an App Function invalid-argument error.
- [x] **QURY-05**: An Agent can invoke `searchTodos(query)` to perform case-insensitive partial matching against Todo descriptions.
- [x] **QURY-06**: `searchTodos` includes both pending and completed matching Todos.
- [x] **QURY-07**: `searchTodos` returns each matching Todo's stable ID, full description, due date, and completion status in deterministic due-date-then-ID order.
- [x] **QURY-08**: `searchTodos` rejects a blank query with an App Function invalid-argument error.
- [x] **QURY-09**: Query functions return a successful empty list when no Todos match.

### Diagnostics

- [x] **DIAG-01**: Every App Function attempt persists an invocation record containing the function name, input values, outcome, and timestamp.
- [x] **DIAG-02**: Failed App Function attempts persist the typed error category and actionable error details.
- [x] **DIAG-03**: Invocation records persist across application closure and process death.
- [x] **DIAG-04**: A user can view invocation history in a dedicated diagnostics UI ordered newest first.
- [x] **DIAG-05**: A user can distinguish successful and failed invocations and inspect their inputs and outcomes.
- [x] **DIAG-06**: Direct UI operations are not misrepresented as external App Function invocations.
- [x] **DIAG-07**: The app includes an in-app contract reference describing all six functions and their date, filtering, search, error, and stable-ID semantics.

### Verification

- [x] **VERI-01**: Automated repository tests verify stable IDs, persistence, CRUD behavior, date validation, exclusive deadline filtering, pending-only deadline results, completed-inclusive partial search, and deterministic ordering.
- [x] **VERI-02**: App Function integration tests verify generated metadata, serializable request/response types, successful execution, and typed error mapping.
- [x] **VERI-03**: UI tests verify direct Todo operations, reactive Agent-originated updates, visible stable IDs, diagnostics history, and contract reference access.
- [x] **VERI-04**: An installed API 36 build exposes all six expected functions through `adb shell cmd app_function` metadata inspection.
- [x] **VERI-05**: Device or emulator tests verify successful App Function execution and typed failure paths on Android 16/API 36.
- [x] **VERI-06**: Device or emulator tests verify App Functions execute after the app process is stopped and while no activity is open.
- [x] **VERI-07**: End-to-end verification on Android 16/API 36 uses authorized `adb shell cmd app_function` to discover and invoke all six functions and assert the documented structured results and typed errors; UAT through the intended external AI Agent is explicitly deferred.
- [x] **VERI-08**: Human UAT verifies every mutation invoked through the authorized App Functions shell caller becomes visible in the Todo UI and all six lifecycle calls become visible with stable-ID continuity in diagnostics history; this evidence does not certify the intended external AI Agent.

## Phase 05.1 Hardening Requirements

- [x] **HARD-01**: Complete the full foreground authorized-`adb` live UI and evidence matrix with one explicit result per check and explicit residual boundaries for the intended external Agent and real TalkBack behavior.
- [x] **HARD-02**: Make every successful mutation and its success audit atomic, preserve typed domain errors when failure-audit persistence fails, and fail closed on unaudited successful queries across all six App Functions.
- [x] **HARD-03**: Add deterministic calendar, grouped reveal, light/dark theme, and duplicate-targeting coverage while removing raw Todo and invocation IDs from non-ID UI semantics.
- [ ] **HARD-04**: Reconcile Phase 1–4 validation metadata only against retained evidence, preserve the immutable Phase 5 execution-history caveat, verify Phase 05.1, and produce a fresh milestone audit.

## v2 Requirements

### Verification Controls

- **CTRL-01**: A user can enable or disable individual App Functions at runtime to test availability-state behavior.
- **CTRL-02**: A user can run an in-app metadata self-check and compare discovered functions with the expected contract.
- **CTRL-03**: A user can export or copy invocation diagnostics for sharing outside the app.

### Safety and Scale

- **SAFE-01**: Destructive Agent actions can require an explicit user confirmation flow before execution.
- **SAFE-02**: A user can clear or configure retention for invocation history.
- **SCAL-01**: Query functions support bounded or paginated results for large Todo datasets.

## Out of Scope

| Feature | Reason |
|---------|--------|
| AI Agent application | It remains an external consumer; end-to-end UAT through that intended application is deferred beyond this provider-only v1 milestone |
| Accounts and authentication | Local App Functions verification does not require user identity |
| Cloud synchronization | Adds network and conflict behavior outside the v1 verification goal |
| Reminders and notifications | Introduces scheduling and permission behavior unrelated to the agreed contract |
| Recurring Todos | Expands date and mutation semantics beyond v1 |
| Shared lists and collaboration | Multi-user behavior is outside the local verification scenario |
| Natural-language parsing inside the provider | The external Agent supplies typed function parameters |
| Caller-specific function behavior | Functions should behave consistently for every authorized Agent |
| Time-of-day and time-zone deadlines | v1 deliberately uses calendar-only dates |
| Fuzzy or semantic Todo search | v1 requires deterministic case-insensitive substring matching |

## Traceability

Traceability is populated during roadmap creation. Each v1 requirement must map to exactly one phase.

| Requirement | Phase | Status |
|-------------|-------|--------|
| TODO-01 | Phase 1 | Complete |
| TODO-02 | Phase 1 | Complete |
| TODO-03 | Phase 1 | Complete |
| TODO-04 | Phase 1 | Complete |
| TODO-05 | Phase 1 | Complete |
| UI-01 | Phase 1 | Complete |
| UI-02 | Phase 1 | Complete |
| UI-03 | Phase 2 | Complete |
| UI-04 | Phase 2 | Complete |
| UI-05 | Phase 2 | Complete |
| UI-06 | Phase 2 | Complete |
| UI-07 | Phase 1 | Complete |
| DISC-01 | Phase 4 | Complete |
| DISC-02 | Phase 4 | Complete |
| DISC-03 | Phase 4 | Complete |
| DISC-04 | Phase 4 | Complete |
| DISC-05 | Phase 4 | Complete |
| FUNC-01 | Phase 1 | Complete |
| FUNC-02 | Phase 1 | Complete |
| FUNC-03 | Phase 2 | Complete |
| FUNC-04 | Phase 2 | Complete |
| FUNC-05 | Phase 2 | Complete |
| FUNC-06 | Phase 2 | Complete |
| FUNC-07 | Phase 2 | Complete |
| QURY-01 | Phase 3 | Complete |
| QURY-02 | Phase 3 | Complete |
| QURY-03 | Phase 3 | Complete |
| QURY-04 | Phase 3 | Complete |
| QURY-05 | Phase 3 | Complete |
| QURY-06 | Phase 3 | Complete |
| QURY-07 | Phase 3 | Complete |
| QURY-08 | Phase 3 | Complete |
| QURY-09 | Phase 3 | Complete |
| DIAG-01 | Phase 4 | Complete |
| DIAG-02 | Phase 4 | Complete |
| DIAG-03 | Phase 4 | Complete |
| DIAG-04 | Phase 4 | Complete |
| DIAG-05 | Phase 4 | Complete |
| DIAG-06 | Phase 4 | Complete |
| DIAG-07 | Phase 4 | Complete |
| VERI-01 | Phase 5 | Complete |
| VERI-02 | Phase 5 | Complete |
| VERI-03 | Phase 5 | Complete |
| VERI-04 | Phase 5 | Complete |
| VERI-05 | Phase 5 | Complete |
| VERI-06 | Phase 5 | Complete |
| VERI-07 | Phase 5 | Complete |
| VERI-08 | Phase 5 | Complete |
| HARD-01 | Phase 05.1 | Complete |
| HARD-02 | Phase 05.1 | Complete |
| HARD-03 | Phase 05.1 | Complete |
| HARD-04 | Phase 05.1 | Pending |

**Coverage:**

- v1 requirements: 48 total
- Mapped to phases: 48
- Unmapped: 0 ✓
- Phase 05.1 hardening requirements: 4 total
- Mapped to Phase 05.1: 4
- Pending execution: 1

---
*Requirements defined: 2026-07-20*
*Last updated: 2026-07-23 after Phase 05.1 behavioral verification*
