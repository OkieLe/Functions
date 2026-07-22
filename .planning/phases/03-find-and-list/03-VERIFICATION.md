---
phase: 03-find-and-list
verified: 2026-07-22T02:14:11Z
status: human_needed
score: 8/8 must-haves verified
behavior_unverified: 0
overrides_applied: 0
human_verification:
  - test: "With the Todo UI open on an installed API 36 build, invoke listTodosBefore and searchTodos from an authorized external App Functions caller, including one invalid input for each function, then reopen the activity."
    expected: "The caller receives the documented ordered TodoQueryResult or typed invalid-argument error; the active UI shows one input-free function/count or actionable error message per call, changes no Todo row, and replays no prior query message after reopening."
    why_human: "Generated dispatch and connected Compose behavior are independently automated, but no single automated test crosses the installed external caller, platform authorization, generated service, repository event, and human-perceived UI boundary."
---

# Phase 3: Find and List Verification Report

**Phase Goal:** An Agent can deterministically recover Todo IDs using a deadline query or partial-description search.
**Verified:** 2026-07-22T02:14:11Z
**Status:** human_needed
**Re-verification:** No — initial verification

The equivalent valid MVP user story is declared in both plans: “As a Todo Agent, I want to run exact deadline and partial-description queries, so that I can deterministically recover stable Todo IDs.” The shorter ROADMAP goal is verified against that same outcome.

## User Flow Coverage

| Step | Expected | Codebase evidence | Status |
|---|---|---|---|
| Invoke `listTodosBefore(date)` | Only pending Todos strictly before a valid ISO boundary are returned | Generated service dispatches to `TodoRepository.listTodosBefore`; Room uses `completed = 0 AND dueDate < :exclusiveDate` | VERIFIED |
| Inspect deadline results | Full stable-ID snapshots arrive in due-date-then-ID order through the shared wrapper | DAO ordering, `toFunctionResult`, `toQueryResult`, generated schema, and generated-dispatch tests | VERIFIED |
| Invoke `searchTodos(query)` | Literal case-insensitive partial search spans pending and completed Todos | Generated service dispatches to ordered Room candidates and `TodoSearchText.contains` | VERIFIED |
| Use difficult Unicode/literal input | Canonical equivalents match; accents remain distinct; locale, `%`, `_`, backslash, and internal whitespace do not broaden matching | SDK 36 ICU matcher and repository matrix tests | VERIFIED |
| Receive empty/error outcomes | No match is `todos=[]`, `count=0`; invalid date/blank query is typed invalid-argument without row changes | Generated-dispatch and before-read repository tests | VERIFIED |
| Observe live proof in the open UI | One sanitized sequential polite-live-region message appears with no row effect or replay | Connected Compose tests verify the repository-event-to-screen path; installed external-caller handoff remains human UAT | HUMAN NEEDED |
| Outcome | Stable IDs can be recovered deterministically by either query | Both production generated paths and their behavioral tests pass | VERIFIED (installed perception pending) |

## Goal Achievement

### Observable Truths

| # | Truth | Status | Evidence |
|---:|---|---|---|
| 1 | An Agent can list only pending Todos strictly before a valid boundary and receive full details including stable IDs. | ✓ VERIFIED | `TodoDao.kt:25-30`, `TodoRepository.kt:109-129`, `BaseTodoAppFunctionService.kt:48-65`; real-Room and generated-dispatch tests pass. |
| 2 | An Agent can perform case-insensitive partial-description search across pending and completed Todos. | ✓ VERIFIED | `TodoDao.kt:32-33`, `TodoSearchText.kt:6-15`, `TodoRepository.kt:132-153`, generated `searchTodos` dispatch; both-state tests pass. |
| 3 | Both queries return deterministic due-date-then-ID ordering and successful empty lists. | ✓ VERIFIED | Both DAO reads order by `dueDate ASC, id ASC`; filtering preserves candidate order; generated tests decode required empty lists and zero counts. |
| 4 | Invalid deadline dates and blank search queries return typed invalid-argument errors. | ✓ VERIFIED | Validation precedes DAO access; service maps to `AppFunctionInvalidArgumentException`; generated execution tests pass. |
| 5 | Search trims only input ends and otherwise performs NFC/full-fold/NFC literal matching with canonical equivalence, accent sensitivity, and locale independence. | ✓ VERIFIED | `TodoSearchText` uses Android ICU and Kotlin `contains`; SDK 36 tests cover ASCII/non-ASCII/full fold, both canonical directions, accent distinction, and English/Turkish locales. |
| 6 | `%`, `_`, backslash, repeated spaces, tab, and newline remain literal; search spans duplicate pending/completed rows without re-sorting. | ✓ VERIFIED | Matcher and real-Room tests cover every listed literal and whitespace case plus duplicate/both-state canonical ordering. |
| 7 | Both functions share a required non-null `TodoQueryResult(todos, count)` containing full snapshots with `count == todos.size`. | ✓ VERIFIED | Source mapper derives count; generated factory uses required list/int reads; metadata marks response non-null and fields required; dispatch decoding passes. |
| 8 | Successful and invalid query feedback is sanitized, sequential, replay zero, accessible, and has no Todo-row effect. | ✓ VERIFIED | Closed event types cannot carry inputs/IDs; sequential acknowledged ViewModel effects feed one polite snackbar; reactive and connected tests cover success/error sequencing, no highlight, unchanged rows, and no replay. |

**Score:** 8/8 truths verified (0 present, behavior-unverified)

### Required Artifacts

| Artifact | Expected | Status | Details |
|---|---|---|---|
| `TodoDao.kt` | Exclusive pending deadline read and all-row ordered search candidates | VERIFIED | Both suspend queries are fixed SQL with canonical ordering; caller search text never enters SQL. |
| `TodoSearchText.kt` | Unicode-aware literal substring matcher | VERIFIED | Substantive NFC → full default case fold → NFC → `contains` implementation. |
| `TodoRepository.kt` | Validate-before-read, read-only filtering, and sanitized query events | VERIFIED | Both operations are wired to DAO/matcher and emit closed replay-zero outcomes. |
| `TodoQueryResult.kt` | Shared typed wrapper and authoritative count mapping | VERIFIED | Required list and count are serialized; production mapper derives count from mapped snapshots. |
| `BaseTodoAppFunctionService.kt` | Generated query boundaries and typed errors | VERIFIED | Both annotated functions delegate to the application-owned repository and generated service invokes them. |
| `TodoViewModel.kt` / `TodoScreen.kt` | Sequential acknowledged accessible query proof | VERIFIED | Query stream is collected sequentially, shown in the existing polite snackbar, then consumed exactly. |
| Query test suites | Domain, Room, generated transport, reactive, and connected UI proof | VERIFIED | All planned Wave 0 files exist and execute in the full green gate. |

### Key Link Verification

| From | To | Via | Status | Details |
|---|---|---|---|---|
| Generated `TodoAppFunctionService` | `BaseTodoAppFunctionService` | Generated `executeFunction` branches call `listTodosBefore` / `searchTodos` | WIRED | Generated source and real service-controller tests exercise production dispatch. |
| `BaseTodoAppFunctionService` | `TodoRepository` | Thin delegation plus narrow validation translation | WIRED | Manual tracing confirms `repository.listTodosBefore(date)` and `repository.searchTodos(query)`; generic checker false negatives were caused by multiline formatting. |
| `TodoRepository.listTodosBefore` | `TodoDao.listPendingBefore` | Strict `TodoDate.parse` then bound canonical date | WIRED | Invalid test proves zero deadline reads; valid tests exercise real Room. |
| `TodoRepository.searchTodos` | DAO + `TodoSearchText` | Ordered candidate read followed by literal in-process filtering | WIRED | Blank test proves zero candidate reads; valid tests exercise real Room and ICU. |
| Domain Todos | `TodoQueryResult` | `toFunctionResult` and `toQueryResult` | WIRED | Generated serializer and dispatcher return full nested snapshots plus derived count. |
| Repository query events | ViewModel | Replay-zero `SharedFlow` and sequential `collect` | WIRED | Event order/no-replay tests pass. |
| ViewModel query effect | Screen | Snackbar display followed by exact-effect acknowledgement | WIRED | Connected tests exercise production `TodoScreen` with polite live-region semantics. |

### Data-Flow Trace (Level 4)

| Output | Source | Produces real data | Status |
|---|---|---|---|
| Deadline result | Bound Room read → domain mapping → full transport snapshots | Yes, persisted pending rows | FLOWING |
| Search result | Canonically ordered Room read → ICU literal filter → full transport snapshots | Yes, persisted pending/completed rows | FLOWING |
| Query count | Size of the mapped production snapshot list | Yes, derived rather than caller supplied | FLOWING |
| Live feedback | Repository outcome → replay-zero event → acknowledged ViewModel effect → snackbar | Yes, current invocation outcome only | FLOWING |

### Behavioral Spot-Checks

| Behavior | Command/evidence | Result | Status |
|---|---|---|---|
| Full unit, installed UI, and assembly gate | `JAVA_HOME=...openjdk@21... ./gradlew :app:testDebugUnitTest :app:connectedDebugAndroidTest :app:assembleDebug` | BUILD SUCCESSFUL; 39 unit tests and 28 API 36 connected tests, zero failures/errors | PASS |
| Generated contract | KSP-generated service, inventory, XML, and `TodoQueryResult` factory inspected after the fresh build | Six functions; both queries return the same non-null reference; `todos` and `count` are required | PASS |
| Workspace hygiene | `git diff --check` | No whitespace errors | PASS |

The same gate under JDK 17 failed before test methods because Robolectric's SDK 36 provider rejected that runtime. The established project JDK 21 configuration then passed the complete gate; this is an environment/toolchain observation, not a product-test failure.

### Probe Execution

No probe scripts were declared or implied for this Android application phase.

### Requirements Coverage

| Requirement | Source Plan | Status | Evidence |
|---|---|---|---|
| QURY-01 | 03-01 | SATISFIED | Generated deadline dispatch plus real-Room pending/exclusive test. |
| QURY-02 | 03-01 | SATISFIED | Every decoded result has stable ID, description, due date, and completion. |
| QURY-03 | 03-01 | SATISFIED | DAO canonical order and same-date ID tie tests. |
| QURY-04 | 03-01 | SATISFIED | Invalid calendar date becomes typed invalid-argument before DAO access. |
| QURY-05 | 03-02 | SATISFIED | ICU canonical case-folded literal partial matching test matrix. |
| QURY-06 | 03-02 | SATISFIED | Real Room and generated dispatch return both pending and completed matches. |
| QURY-07 | 03-02 | SATISFIED | Full search snapshots preserve due-date-then-ID order. |
| QURY-08 | 03-02 | SATISFIED | Trimmed blank input is rejected before candidate read and translated to invalid-argument. |
| QURY-09 | 03-01, 03-02 | SATISFIED | Both generated functions return required `[]` plus zero for no matches. |

No Phase 3 requirement is orphaned.

### Anti-Patterns and Scope Control

| Check | Result | Impact |
|---|---|---|
| `TBD` / `FIXME` / `XXX` / placeholder scan | None in phase production/tests | No blocker |
| Caller-controlled SQL / `LIKE` / regex matching | Absent | `%`, `_`, and backslash remain literal |
| Raw query/date/ID in feedback event | Structurally absent | Sanitization is enforced by the closed event shape |
| Phase 4 diagnostics/history | Not implemented | Correctly deferred |
| v2 pagination/bounds | Not implemented | Correctly deferred to SCAL-01 |
| New dependency/schema/permission/alternate provider | None | Scope preserved |

### Adversarial Disconfirmation Pass

- **Partially automated boundary:** external installed caller-to-human perception is not covered by one end-to-end test, so it remains the human item below.
- **Potentially misleading green test:** `TodoQueryReactiveTest` proves event values/order/replay, not Compose rendering; connected screen tests provide the rendering evidence and are not conflated with generated dispatch.
- **Uncovered external path:** platform authorization plus an external Agent invoking the installed provider while the UI is open remains manual here and authoritative end-to-end certification remains Phase 5.

### Deferred Scope

- Phase 4 owns discoverability polish and persistent invocation diagnostics/history.
- Phase 5 owns installed metadata, cold-start execution, and intended external-Agent end-to-end certification.
- v2 `SCAL-01` owns bounded or paginated query results.

These are explicit roadmap deferrals, not Phase 3 implementation gaps.

### Human Verification Required

#### 1. Installed external query invocation and live proof

**Test:** With the Todo UI open on an installed API 36 build, invoke valid and invalid `listTodosBefore` and `searchTodos` calls from an authorized external App Functions caller, then reopen the activity.

**Expected:** The caller receives the documented ordered wrapper or typed error; the UI shows exactly one function/count or actionable input-free message per live call, changes/highlights no row, and replays nothing after reopening.

**Why human:** Automated tests independently prove generated provider execution and the repository-event-to-Compose path, but not their full installed external-caller-to-human-perception chain.

### Gaps Summary

No code or automated goal-achievement gap was found. All eight merged roadmap/plan must-haves and QURY-01 through QURY-09 are verified. Canonical status remains `human_needed` solely for the installed external-caller-to-human observation documented by the phase validation contract.

---

_Verified: 2026-07-22T02:14:11Z_
_Verifier: generic-agent workaround (gsd-verifier role)_
