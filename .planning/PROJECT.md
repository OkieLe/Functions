# Functions Todo

## What This Is

Functions Todo is a native Android 16+ Todo application designed to verify end-to-end integration with Android's standard App Functions API. A separate AI Agent application discovers and invokes the app's functions, while a fully interactive Todo UI makes each mutation and its persisted result immediately visible to a human verifier.

The app exposes structured Todo operations, stable item identifiers, deterministic queries, structured results and errors, and a persistent invocation history for diagnosing Agent-driven calls.

## Core Value

An external AI Agent can reliably discover and invoke every advertised Todo function, and a human can clearly verify the resulting behavior in the app.

## Requirements

### Validated

(None yet — ship to validate)

### Active

- [ ] A user can create, view, complete, reschedule, and delete persisted Todo items through the Android UI.
- [ ] Each Todo has an opaque stable ID, description, calendar due date, and completion status.
- [ ] An Agent can discover and invoke `createTodo(description, dueDate)` and receive the created Todo with its stable ID.
- [ ] An Agent can discover and invoke `completeTodo(todoId)` using a stable Todo ID.
- [ ] An Agent can discover and invoke `deleteTodo(todoId)` using a stable Todo ID.
- [ ] An Agent can discover and invoke `changeTodoDueDate(todoId, dueDate)` using a stable Todo ID and a calendar date.
- [ ] An Agent can discover and invoke `listTodosBefore(date)` to receive pending Todos due strictly before the supplied calendar date, including their stable IDs.
- [ ] An Agent can discover and invoke `searchTodos(query)` to perform a case-insensitive partial-description search across pending and completed Todos.
- [ ] App Function calls return structured success results or actionable structured errors.
- [ ] Todo changes made through App Functions persist and are reflected immediately in the UI.
- [ ] A persistent invocation history records each App Function name, inputs, outcome, and timestamp.

### Out of Scope

- AI Agent application — it is an external consumer used to verify this provider app.
- Accounts, authentication, and cloud synchronization — local end-to-end App Functions verification is the v1 goal.
- Reminders and notifications — not required to verify the Todo function contract.
- Recurring Todos — adds scheduling semantics unrelated to the core verification goal.
- Shared lists and collaboration — multi-user behavior is outside the local verification scenario.

## Context

- The application targets Android 16 and newer because it provides functions through the standard Android App Functions API.
- The primary consumer is a separate AI Agent application that discovers the app and its advertised functions through the platform API.
- The UI must also support normal Todo operations directly so the application remains useful as a standalone test fixture and provides visible proof of mutations.
- Due dates are local calendar dates without time-of-day or time-zone semantics.
- `listTodosBefore(date)` uses an exclusive boundary and returns pending items only.
- `searchTodos(query)` searches descriptions using case-insensitive partial matching and includes both pending and completed items.
- Search and list results include stable Todo IDs so the Agent can address later mutation calls unambiguously.
- Duplicate descriptions are allowed because stable IDs, rather than descriptions, identify Todos.

## Constraints

- **Platform**: Android 16+ — required for the standard App Functions API being verified.
- **Storage**: Todo state and invocation history must persist locally — verification must survive closing and reopening the app.
- **Identity**: Existing Todo mutations accept only opaque stable IDs — avoids ambiguity and decouples callers from storage internals.
- **Date semantics**: Due dates are calendar dates only — keeps the verification contract deterministic and avoids time-zone edge cases.
- **Integration boundary**: This repository implements the provider Todo app, not the external Agent — keeps v1 focused on the App Functions surface.

## Key Decisions

| Decision | Rationale | Outcome |
|----------|-----------|---------|
| Build a fully interactive Todo UI in addition to App Functions | Human verification should be immediate, and the app should work as a standalone test fixture | — Pending |
| Use opaque stable IDs for all existing-item mutations | Descriptions may be duplicated or changed; IDs provide deterministic addressing | — Pending |
| Return IDs from creation and query functions | The Agent needs a supported way to obtain IDs before mutations | — Pending |
| Use calendar-only due dates | Simpler, deterministic contract without time-zone ambiguity | — Pending |
| Make `listTodosBefore` exclusive and pending-only | Matches the function name literally and focuses on outstanding work | — Pending |
| Use case-insensitive partial matching for `searchTodos` | Lets the Agent recover IDs without knowing an exact full description | — Pending |
| Keep a persistent App Function invocation history | Makes execution, inputs, results, failures, and timing visibly verifiable | — Pending |

## Evolution

This document evolves at phase transitions and milestone boundaries.

**After each phase transition** (via `$gsd-transition`):
1. Requirements invalidated? → Move to Out of Scope with reason
2. Requirements validated? → Move to Validated with phase reference
3. New requirements emerged? → Add to Active
4. Decisions to log? → Add to Key Decisions
5. "What This Is" still accurate? → Update if drifted

**After each milestone** (via `$gsd-complete-milestone`):
1. Full review of all sections
2. Core Value check — still the right priority?
3. Audit Out of Scope — reasons still valid?
4. Update Context with current state

---
*Last updated: 2026-07-20 after initialization*
