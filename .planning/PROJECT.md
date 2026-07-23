# Functions Todo

## What This Is

Functions Todo is a native Android 16+ Todo application designed to verify end-to-end integration with Android's standard App Functions API. A separate AI Agent application discovers and invokes the app's functions, while a fully interactive Todo UI makes each mutation and its persisted result immediately visible to a human verifier.

The shipped v1.0 provider exposes a complete six-function contract with stable identifiers, strict calendar dates, deterministic ordering, shared Room persistence, typed failures, persistent invocation history, and in-app diagnostics and contract reference surfaces. Installed end-to-end verification passed through authorized `adb shell cmd app_function` on Android 16/API 36, including atomic mutation/audit persistence, privacy-safe UI feedback, and a SHA-bound foreground/configuration UAT. End-to-end UAT through the intended external AI Agent and real TalkBack speech/focus proof remain explicitly deferred.

## Core Value

An external AI Agent can reliably discover and invoke every advertised Todo function, and a human can clearly verify the resulting behavior in the app.

## Current State

**Shipped:** v1.0 MVP on 2026-07-23

- Six service-backed App Functions cover create, complete, delete, due-date change, deadline listing, and partial-description search.
- Room persists Todo state and complete success/typed-failure invocation audits across process restarts.
- The Material Todo and Diagnostics UI visibly verifies exact stable-ID lifecycle changes and the shared function contract.
- All 52 v1 and hardening requirements, 28 plans, and six phase verifications passed at the approved authorized-adb provider boundary.
- The codebase contains approximately 8,108 lines of Kotlin and targets Android 16+.

## Next Milestone Goals

Fresh requirements have not been committed. Candidate directions for the next milestone are:

- Runtime function controls, metadata self-checking, and diagnostics export.
- Confirmation and retention controls for safer destructive actions and audit management.
- Bounded or paginated queries for larger Todo datasets.
- End-to-end evidence through the intended external AI Agent application.
- Real TalkBack speech, focus-order, and live-region verification.

## Requirements

### Validated

- ✓ A user or authorized App Function caller can create a valid dated Todo and see the same Room-persisted item in the Android UI — Phase 1.
- ✓ Each Todo has an opaque stable ID, description, calendar due date, and completion status; duplicate descriptions receive distinct IDs — Phase 1.
- ✓ `createTodo(description, dueDate)` is discoverable and executable while the activity is closed and returns the created Todo with its stable ID — Phase 1.
- ✓ Blank descriptions and invalid ISO calendar dates fail without persisting partial data — Phase 1.
- ✓ Agent-created Todos appear reactively in deterministic order with transient, non-replaying visual feedback — Phase 1.
- ✓ A user can create, view, complete, reschedule, and delete persisted Todos through the Android UI — Phase 2.
- ✓ An Agent can complete, reschedule, or delete exactly the intended Todo by stable ID and receive authoritative Todo details — Phase 2.
- ✓ Unknown stable IDs and invalid reschedule dates return typed App Function errors without changing another Todo — Phase 2.
- ✓ App Function lifecycle mutations persist and become visibly attributable in the open Todo UI — Phase 2.
- ✓ An Agent can discover and invoke `listTodosBefore(date)` to receive pending Todos due strictly before the supplied calendar date, including their stable IDs — Phase 3.
- ✓ An Agent can discover and invoke `searchTodos(query)` to perform a Unicode-aware, case-insensitive partial-description search across pending and completed Todos — Phase 3.
- ✓ Query App Function calls return structured successes or actionable invalid-argument errors, with deterministic due-date-then-ID results — Phase 3.
- ✓ A persistent invocation history records each App Function name, exact inputs, outcome or typed error, and timestamp across process restarts — Phase 4.
- ✓ A developer can inspect newest-first invocation details and the complete shared six-function contract in the Android diagnostics UI — Phase 4.
- ✓ Installed end-to-end verification through authorized `adb shell cmd app_function` covers all six functions, documented results and errors, closed-activity execution, and visible Todo/Diagnostics evidence on Android 16/API 36 — Phase 5, with the retained execution-history caveat.
- ✓ Successful Todo mutations and their invocation audits commit atomically, while typed failures remain caller-visible and auditable — Phase 05.1.
- ✓ Foreground App Function feedback is privacy-safe, one-shot, non-replaying, and visibly recoverable after an invalid call — Phase 05.1.
- ✓ Light/dark, portrait/landscape, large-font, keyboard, direct-retry, History, and six-function Contract surfaces passed the SHA-bound Android 16 human matrix — Phase 05.1.

### Active

- None until the next milestone is defined through `$gsd-new-milestone`.

### Out of Scope

- AI Agent application — it is an external consumer used to verify this provider app.
- Accounts, authentication, and cloud synchronization — local end-to-end App Functions verification is the v1 goal.
- Reminders and notifications — not required to verify the Todo function contract.
- Recurring Todos — adds scheduling semantics unrelated to the core verification goal.
- Shared lists and collaboration — multi-user behavior is outside the local verification scenario.

## Context

- v1.0 shipped on 2026-07-23 with six verified phases, 28 plans, and 66 implementation tasks.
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
| Build a fully interactive Todo UI in addition to App Functions | Human verification should be immediate, and the app should work as a standalone test fixture | ✓ Create-and-view slice validated in Phase 1 |
| Use opaque stable IDs for all existing-item mutations | Descriptions may be duplicated or changed; IDs provide deterministic addressing | ✓ Identity model validated in Phase 1 |
| Return IDs from creation and query functions | The Agent needs a supported way to obtain IDs before mutations | ✓ Creation validated in Phase 1; query results validated in Phase 3 |
| Use calendar-only due dates | Simpler, deterministic contract without time-zone ambiguity | ✓ Strict ISO boundary and localized display validated in Phase 1 |
| Make `listTodosBefore` exclusive and pending-only | Matches the function name literally and focuses on outstanding work | ✓ Validated in Phase 3 |
| Use case-insensitive partial matching for `searchTodos` | Lets the Agent recover IDs without knowing an exact full description | ✓ Unicode-aware literal matching validated in Phase 3 |
| Keep a persistent App Function invocation history | Makes execution, inputs, results, failures, and timing visibly verifiable | ✓ Persistence, diagnostics, and installed closed-activity UAT validated in Phase 4 |
| Compile against SDK 37 while retaining minSdk/targetSdk 36 | App Functions alpha10 and Lifecycle require the API 37 compile surface without changing the Android 16+ runtime floor | ✓ Build and installed API 36 execution validated in Phase 1 |
| Keep durable rows in Room Flow and creation origin in a replay-0 event | Persistence must survive recreation while transient Agent styling must not replay | ✓ Reactive and no-replay behavior validated in Phase 1 |
| Keep Agent mutation feedback in a sequential replay-0 event stream | Every committed mutation needs visible attribution without replacing earlier feedback or polluting durable state | ✓ Live completion, reschedule, delete, and failure UAT validated in Phase 2 |
| Own query selection and due-date-then-ID ordering in Room, then apply NFC/full Unicode case-folded literal search without reordering candidates | Query results must be deterministic while matching Unicode descriptions consistently | ✓ Deadline and search semantics validated in Phase 3 |
| Return query results through one `TodoQueryResult` wrapper containing full Todo snapshots and count | Both query functions need one stable, typed result shape that exposes IDs | ✓ Installed calls validated in Phase 3 |
| Carry only closed operation/outcome values through replay-0 query feedback | Live proof must be visible without retaining caller inputs, Todo IDs, or row presentation state | ✓ Live feedback and no-replay behavior validated in Phase 3 |
| Use authorized `adb shell cmd app_function` as the Phase 5 caller boundary | The repository can prove the installed provider on API 36 without misrepresenting an unavailable separate Agent application | ✓ Phase 5 installed and human-visible verification passed with its execution-history caveat; intended external-Agent UAT remains deferred |
| Commit successful Todo mutations and invocation audits through one Room transaction | A caller-visible success must never outlive a missing or partial audit record | ✓ Forced-failure and full-suite evidence validated in Phase 05.1 |
| Bind corrected human evidence to one fully tested APK SHA-256 | Failed attempts and corrected runs must remain distinguishable and reproducible | ✓ All 16 blocking foreground/configuration rows passed in Phase 05.1; external-Agent and real TalkBack proof remain residual |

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
*Last updated: 2026-07-23 after v1.0 milestone*
