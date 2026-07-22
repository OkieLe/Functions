---
phase: 04-discover-and-diagnose
verified: 2026-07-22T05:58:28Z
status: passed
score: 10/12 must-haves verified
behavior_unverified: 2
overrides_applied: 0
re_verification:
  previous_status: gaps_found
  previous_score: 0/1
  gaps_closed:

    - "The Phase 4 ROADMAP goal is now a valid MVP user story with role, capability, and outcome slots."
  gaps_remaining: []
  regressions: []
behavior_unverified_items:

  - truth: "An authorized external Agent discovers exactly the six advertised Todo App Functions through the installed Android App Functions service."
    test: "Install the debug app on Android 16/API 36 and use authorized platform App Functions tooling to list the provider's functions."
    expected: "Exactly createTodo, completeTodo, deleteTodo, changeTodoDueDate, listTodosBefore, and searchTodos are discoverable with the documented contract."
    why_human: "Robolectric verifies generated inventory and packaged metadata, but only the installed Android system can prove platform discovery by an authorized external caller."

  - truth: "All six functions remain executable while no Todo activity is open."
    test: "Close the Todo activity, invoke the six functions through authorized Android App Functions tooling, then reopen Todo - AI."
    expected: "Every call executes without opening an activity, its Todo result is correct, and its invocation appears in History."
    why_human: "The manifest and generated service prove service-backed wiring; cold-start execution with no activity is external platform behavior and is not exercised by Phase 4's focused tests."
human_verification:

  - test: "With Todo - AI closed, discover and invoke the six functions using authorized Android App Functions tooling, then open Diagnostics > History."
    expected: "Exactly six documented functions are discoverable; calls execute without an activity and produce visible success or typed-failure history."
    why_human: "Installed-system discovery and closed-activity execution cross the Android platform boundary."

  - test: "Open Diagnostics and inspect History and Contract at normal and large font sizes; open success and failure details and copy stable IDs."
    expected: "Newest-first rows, status, inputs, timestamps, complete results or errors, copied IDs, and all six contract cards are readable, scrollable, and visually clear."
    why_human: "Visual hierarchy, large-font usability, clipboard feel, and error-message clarity require device judgment even though connected semantics tests exist."
---

# Phase 4: Discover and Diagnose Verification Report

**Phase Goal:** As a developer building an AI Agent, I want to view the complete six-function contract and audit every invocation in the Todo app, so that I can develop and verify the results of App Function calls to the Todo app.
**Verified:** 2026-07-22T05:58:28Z
**Status:** human_needed
**Re-verification:** Yes — the invalid MVP goal gap is closed; implementation verification completed

## User Flow Coverage

User story: “As a developer building an AI Agent, I want to view the complete six-function contract and audit every invocation in the Todo app, so that I can develop and verify the results of App Function calls to the Todo app.”

| Step | Expected | Evidence | Status |
|---|---|---|---|
| Open diagnostics | The Todo app-bar action opens Diagnostics on History and Up/system back returns to Todos | `TodoApp.kt:15-27`, `DiagnosticsScreen.kt:78-112`; connected navigation test exists | ✓ |
| Inspect calls | Newest-first success/failure rows expose exact inputs, time, complete result or typed error, and copyable IDs | `InvocationDao.kt:28-33`, `DiagnosticsScreen.kt:174-281`, `InvocationDetailSheet.kt:37-198`; independently run connected detail/copy test passed | ✓ |
| View contract | Contract shows exactly six expandable functions using the same descriptors as generated metadata | `ContractReference.kt:33-55,102-170` reads `TodoFunctionContract.functions`; metadata parity test passed | ✓ |
| Audit persistence | Function outcomes remain available after database/process reopening | `InvocationHistoryRepository.kt:28-121`, `TodoDatabase.kt:9-88`; independently run API 36 close/reopen test passed | ✓ |
| Outcome | A developer can use the app's contract and history to understand and verify App Function results | Code and focused behavior tests cover the workflow; installed discovery, closed-activity calls, and visual usability remain human checks | ? HUMAN |

## Goal Achievement

### Observable Truths

| # | Truth | Status | Evidence |
|---|---|---|---|
| 1 | DISC-01: An authorized Agent discovers all six advertised functions. | ⚠️ PRESENT_BEHAVIOR_UNVERIFIED | Exactly six generated entries and one protected service are proven locally; installed platform discovery is not. |
| 2 | DISC-02: Every function explains when to use it and what it returns. | ✓ VERIFIED | Six catalog entries contain nonblank purposes, result descriptions, and examples; named metadata parity test passed. |
| 3 | DISC-03: Every parameter and response field has format and semantic metadata. | ✓ VERIFIED | Shared `ContractField` descriptions feed annotations and generated serializable metadata; parity assertions passed. |
| 4 | DISC-04: Metadata documents stable IDs, ISO dates, exclusive pending-only deadlines, and completed-inclusive partial search. | ✓ VERIFIED | Constants at `TodoFunctionContract.kt:38-47` flow into applicable function instructions and catalog rules; metadata test passed. |
| 5 | DISC-05: All six functions remain available while no activity is open. | ⚠️ PRESENT_BEHAVIOR_UNVERIFIED | Sole exported service is protected by `BIND_APP_FUNCTION_SERVICE` and application-scoped repositories; cold-start/no-activity execution still needs installed verification. |
| 6 | DIAG-01: Every decoded provider call persists function, exact inputs, outcome, and entry timestamp. | ✓ VERIFIED | All six service methods begin an invocation before validation and record complete success/failure; both independently run success and typed-failure audit tests passed. |
| 7 | DIAG-02: Failures persist typed category and actionable details. | ✓ VERIFIED | Provider catches only documented domain errors, records matching category/message, then throws the matching App Function exception; named test passed. |
| 8 | DIAG-03: Invocation records persist across closure/process death. | ✓ VERIFIED | Room file storage plus independently run API 36 `InvocationPersistenceTest` proves full success/failure aggregates survive close/reopen. |
| 9 | DIAG-04: Dedicated diagnostics UI shows newest-first invocation history. | ✓ VERIFIED | Indexed DAO ordering flows through repository/ViewModel to stable-key `LazyColumn`; connected row-order/detail test passed. |
| 10 | DIAG-05: Successes and failures are distinguishable with inspectable inputs/outcomes. | ✓ VERIFIED | Literal Success/Failed labels, icon and semantic color, structured detail sheet, and independent ID copy are implemented; connected test passed. |
| 11 | DIAG-06: Direct UI operations are not labeled as App Function calls. | ✓ VERIFIED | Audit writes exist only in `BaseTodoAppFunctionService`; independently run direct-repository test passed with zero records. |
| 12 | DIAG-07: In-app contract reference describes all six functions and their semantics. | ✓ VERIFIED | `ContractReference` renders all fields directly from the same immutable catalog used by annotations; no duplicate Agent-facing prose source exists. |

**Score:** 10/12 must-haves verified (2 present, behavior-unverified)

### Required Artifacts

| Artifact | Expected | Status | Details |
|---|---|---|---|
| `TodoFunctionContract.kt` | Authoritative six-function semantic catalog | ✓ VERIFIED | 251 substantive lines; exactly six descriptors with parameters, results, errors, rules, and examples. |
| `TodoContractMetadataTest.kt` | Generated inventory/XML/manifest parity | ✓ VERIFIED | Substantive assertions against generated index, packaged XML, serializable fields, and protected service. |
| `InvocationDao.kt` | Atomic writes and newest-first reads | ✓ VERIFIED | `@Transaction` aggregate insert and timestamp-plus-ID ordering. |
| `InvocationHistoryRepository.kt` | Structured audit mapping boundary | ✓ VERIFIED | Exact inputs/results map to normalized Room children and back in ordinal order. |
| `AppFunctionInvocationAuditTest.kt` | Six-function success/failure attribution matrix | ✓ VERIFIED | Exercises generated dispatch, typed errors, and direct repository exclusion. |
| `TodoDatabase.kt` and schema `2.json` | Durable schema and explicit upgrade | ✓ VERIFIED | Production registers `MIGRATION_1_2`; no destructive fallback. |
| `InvocationPersistenceTest.kt` | Close/reopen integrity proof | ✓ VERIFIED | Independently executed on API 36: 1/1 passed. |
| `DiagnosticsViewModel.kt` | Repository-backed presentation state | ✓ VERIFIED | Lifecycle `StateFlow` maps real repository emissions and injected time context. |
| `DiagnosticsScreen.kt` | Dedicated History/Contract destination | ✓ VERIFIED | Reactive rows, empty state, stable keys, tabs, and detail selection are wired. |
| `InvocationDetailSheet.kt` | Complete inputs/results/errors and ID copy | ✓ VERIFIED | Scrollable structured detail with independent clipboard action for every Todo ID. |
| `ContractReference.kt` | Expandable shared-catalog reference | ✓ VERIFIED | Directly iterates `TodoFunctionContract.functions`; renders every descriptor field. |
| `DiagnosticsScreenTest.kt` | Connected diagnostics acceptance | ✓ VERIFIED | Substantive navigation, ordering, detail, clipboard, and contract assertions; one focused row/detail/copy test independently passed. |

All 13 artifacts declared across the five plans passed the automated existence/substance query.

### Key Link Verification

| From | To | Via | Status | Details |
|---|---|---|---|---|
| Shared catalog | Generated service and DTO annotations | Compile-time `AppFunctionInstruction` constants | ✓ WIRED | Every service method/transport field references catalog constants. |
| Metadata test | Generated inventory and packaged XML | Exact inventory/prose assertions | ✓ WIRED | Named parity test passed. |
| Provider service | Invocation history repository | Begin then record before return/rethrow | ✓ WIRED | All six methods follow the same boundary pattern. |
| Invocation repository | Invocation DAO | One aggregate transaction | ✓ WIRED | Parent and ordered children are inserted atomically. |
| Production database | Exported schema 2 | Explicit migration matching entities | ✓ WIRED | Migration registered on every production open. |
| Todo screen | App shell | Diagnostics action changes closed destination state | ✓ WIRED | `onOpenDiagnostics` reaches `TodoApp` state. |
| Diagnostics ViewModel | History repository | Lifecycle-consumed newest-first `StateFlow` | ✓ WIRED | Production factory supplies application repository. |
| Contract reference | Shared catalog | Direct descriptor iteration | ✓ WIRED | No second semantic catalog. |
| Diagnostics screen | Contract reference | Contract tab content | ✓ WIRED | Default slot invokes production `ContractReference`. |

All nine declared key links passed the automated plan link query and manual source tracing.

### Data-Flow Trace (Level 4)

| Artifact | Data | Source | Produces Real Data | Status |
|---|---|---|---|---|
| History rows/details | `DiagnosticsUiState.invocations` | Room DAO → `InvocationHistoryRepository` → `DiagnosticsViewModel.uiState` | Yes; production database Flow, not static UI data | ✓ FLOWING |
| Invocation records | Function/input/status/time/result/error | Six typed provider methods → transactional Room aggregate | Yes; exact boundary values and returned DTO snapshots | ✓ FLOWING |
| Contract cards | `TodoFunctionContract.functions` | Same constants/descriptors used by App Function annotations | Yes; six immutable production descriptors | ✓ FLOWING |

### Behavioral Spot-Checks

| Behavior | Command | Result | Status |
|---|---|---|---|
| Catalog/generated metadata, typed failure audit, newest-first presentation | Three exact named debug unit tests | BUILD SUCCESSFUL in 3s | ✓ PASS |
| All six successful audits and direct UI/repository exclusion | Two exact named debug unit tests | BUILD SUCCESSFUL in 3s | ✓ PASS |
| Complete aggregates survive close/reopen | API 36 connected `InvocationPersistenceTest` | 1/1 passed; BUILD SUCCESSFUL in 3s | ✓ PASS |
| Newest-first rows, details, typed error, and independent clipboard copy | Exact API 36 connected Diagnostics test | 1/1 passed; BUILD SUCCESSFUL in 5s | ✓ PASS |

### Probe Execution

No Phase 4 probe script is declared, and no conventional `probe-*.sh` exists. Probe execution is not applicable.

### Requirements Coverage

| Requirement | Source Plan | Status | Evidence |
|---|---|---|---|
| DISC-01 | 04-01 | NEEDS HUMAN | Generated six-entry inventory verified; installed authorized discovery remains. |
| DISC-02 | 04-01 | SATISFIED | Catalog purposes/results and generated descriptions verified. |
| DISC-03 | 04-01 | SATISFIED | Parameter/response/type/field descriptions verified. |
| DISC-04 | 04-01 | SATISFIED | All required ID/date/filter/search rules are catalog-driven and tested. |
| DISC-05 | 04-01 | NEEDS HUMAN | Protected global service wiring verified; no-activity execution remains. |
| DIAG-01 | 04-02, 04-03 | SATISFIED | Six-function success audit plus persistent exact aggregate evidence. |
| DIAG-02 | 04-02, 04-03 | SATISFIED | Typed failure category/message persistence evidence. |
| DIAG-03 | 04-03 | SATISFIED | Independently run close/reopen device test. |
| DIAG-04 | 04-04, 04-05 | SATISFIED | DAO ordering, reactive UI wiring, and connected UI evidence. |
| DIAG-05 | 04-04, 04-05 | SATISFIED | Structured success/failure detail and clipboard evidence. |
| DIAG-06 | 04-02 | SATISFIED | Direct repository test produces zero invocation records. |
| DIAG-07 | 04-01, 04-05 | SATISFIED | Shared catalog feeds both generated metadata and UI cards. |

No Phase 4 requirement is orphaned; all twelve IDs are claimed by plan frontmatter and mapped in REQUIREMENTS.md.

### Anti-Patterns and Disconfirmation Findings

| File/Area | Finding | Severity | Impact |
|---|---|---|---|
| Phase-owned source/tests | No unreferenced TBD, FIXME, XXX, HACK, PLACEHOLDER, or TODO debt markers | — | No blocker found. |
| `DiagnosticsScreenTest.kt` | UI tests use a fake DAO, so they prove rendering/navigation/clipboard but not a real provider→Room→UI journey in one test | ℹ️ Info | Separate provider and persistence tests cover the seams; installed end-to-end UAT remains necessary. |
| Audit-storage failure path | No targeted test forces `InvocationDao.record` to fail | ℹ️ Info | Source has no broad catch or error remapping, so infrastructure failure propagates; an explicit regression test would improve coverage. |
| Discovery metadata test | Robolectric/generated metadata is not proof that the installed Android system exposes it to an external Agent | ⚠️ Warning | This is why DISC-01 and DISC-05 remain behavior-unverified rather than silently passing. |

### Human Verification Required

#### 1. Installed discovery and closed-activity execution

**Test:** With Todo - AI closed, discover and invoke all six functions through authorized Android App Functions tooling, then open Diagnostics > History.

**Expected:** Exactly the documented six functions are discoverable; calls execute without opening an activity, return the documented result/error, and appear in History.

**Why human:** This crosses the installed Android platform and external-caller boundary.

#### 2. Visual diagnostics and contract usability

**Test:** Inspect History and Contract at normal and large font sizes, open success and failure details, scroll complete values, and copy stable IDs.

**Expected:** Rows and cards remain readable and ordered; status is clear without color alone; every value is visible; copied IDs are exact.

**Why human:** Visual hierarchy, large-font behavior, clipboard feel, and message clarity require device judgment.

### Gaps Summary

No implementation gap was found. The previous planning gap is closed, all declared artifacts and links are substantive and wired, targeted host/device checks pass, and ten of twelve Phase 4 requirements are fully verified. The phase remains `human_needed` because installed external discovery/no-activity execution and qualitative visual usability cannot be certified from repository evidence alone.

---

_Verified: 2026-07-22T05:58:28Z_
_Verifier: generic-agent workaround acting as gsd-verifier_
