---
phase: 02-manage-by-stable-id
verified: 2026-07-21T09:29:39Z
status: human_needed
score: 16/17 must-haves verified
behavior_unverified: 1
overrides_applied: 0
re_verification:
  previous_status: human_needed
  previous_score: 14/15
  gaps_closed:
    - "The Completed section label now shares the rendered left edge of ordinary pending section labels while preserving its full-row 48dp action."
  gaps_remaining: []
  regressions: []
behavior_unverified_items:
  - truth: "Every successful live Agent completion, reschedule, and deletion is visibly attributable through the required snackbar and operation-specific motion."
    test: "Keep the Todo screen open and invoke completeTodo, changeTodoDueDate, and deleteTodo against identifiable rows, including a completed row while Completed is collapsed."
    expected: "Each successful call names the affected Todo; completion expands/reveals/highlights Completed, reschedule reveals/highlights the new position, and deletion visibly removes the card while naming it."
    why_human: "Connected automation exercises the completed-reschedule reveal path and code wiring covers all operations, but the suite does not render all three operations end to end or judge animation timing and visual attribution."
human_verification:
  - test: "Walk through the MVP human flow with duplicate descriptions: view/copy both IDs, complete one row, reschedule a pending and a completed row, cancel one named deletion, then confirm deletion of the intended row."
    expected: "Only the selected stable-ID Todo changes each time; Completed grouping, copied ID, due date, persistence, and deletion remain visibly consistent."
    why_human: "MVP verification requires the real user-flow walk-through even though connected tests cover its individual controls and state transitions."
  - test: "Keep the UI open and invoke completeTodo, changeTodoDueDate, and deleteTodo from an authorized Agent caller; also try an unknown ID and an invalid calendar date."
    expected: "Successful calls return the matching Todo snapshot and produce operation-specific visible proof; failed calls return the documented typed error and leave every Todo unchanged."
    why_human: "The generated dispatcher and UI components are automated separately, but external caller authorization plus the complete live visual handoff and animation quality require device observation."
---

# Phase 2: Manage by Stable ID Verification Report

**Phase Goal:** As a human or AI agent, I want to complete, reschedule, and delete exactly the intended Todo using its stable ID, so that the correct Todo is changed reliably and the result is visibly verifiable.
**Verified:** 2026-07-21T09:29:39Z
**Status:** human_needed
**Re-verification:** Yes — after Plan 02-04 closed the Completed-label UAT gap

## User Flow Coverage

User story: “As a human or AI agent, I want to complete, reschedule, and delete exactly the intended Todo using its stable ID, so that the correct Todo is changed reliably and the result is visibly verifiable.”

| Step | Expected | Evidence | Status |
|---|---|---|---|
| Open the app and identify a Todo | Every card addresses its Room row by opaque stable ID; View ID exposes the full ID without crowding the card | `TodoScreen.kt` captures `Todo`, `TodoIdSheet.kt` renders/copies `todo.id`; `viewIdCopiesOnlyTheFullIdAndKeepsTheSheetOpen` | VERIFIED |
| Complete the intended Todo | The pending checkbox passes that row's ID, completion is one-way, and the row moves to an aligned, accessible Completed group | `TodoDao.completeById`; completion/persistence tests plus the Plan 02-04 geometry regression | VERIFIED |
| Reschedule the intended Todo | Overflow selection retains the exact ID through the date picker and Room reorders the committed row | `TodoScreen.kt:414-424,180-188`, `TodoRepository.changeTodoDueDate`; persistence/UI tests | VERIFIED |
| Delete the intended Todo | Direct UI deletion names the selected Todo and requires confirmation; Agent deletion is direct and returns the removed snapshot | `TodoScreen.kt:191-219`, `TodoDao.deleteById`, generated dispatcher tests | VERIFIED |
| Invoke by stable ID as an Agent | Generated functions return structured committed/pre-delete snapshots and narrow typed failures | `BaseTodoAppFunctionService.kt`, generated inventory/XML, `ManageTodoAppFunctionTest` | VERIFIED |
| Observe the outcome | Room Flow updates the list; live Agent operations queue named feedback and stable-ID-correlated reveal/removal behavior | `TodoViewModel.kt:103-124`, `TodoScreen.kt:79-111,281-298`; one connected Agent-reschedule case | HUMAN NEEDED for all-operation visual timing |
| Outcome | The correct Todo changes reliably and the result is visibly verifiable | Exact-ID transaction and test evidence is complete; full live visual walkthrough remains | HUMAN NEEDED |

## Goal Achievement

### Observable Truths

| # | Truth | Status | Evidence |
|---:|---|---|---|
| 1 | A user can view/copy an ID and complete, reschedule, or delete that exact Todo from the UI. | ✓ VERIFIED | Stable-ID callbacks, focused ID sheet, named deletion, and six connected management tests. |
| 2 | An Agent can complete or reschedule by ID and receive the updated persisted Todo. | ✓ VERIFIED | Production generated dispatcher returns `TodoFunctionResult`; exact-row/idempotence tests pass. |
| 3 | An Agent can delete by ID, receive deleted details, and the row leaves the Room-backed UI. | ✓ VERIFIED | Dispatcher returns the pre-delete snapshot; reactive test proves absence; connected delete proves Room removal reaches Compose. |
| 4 | Unknown IDs return element-not-found without changing another Todo. | ✓ VERIFIED | Narrow service mapping and duplicate-row generated/persistence tests. |
| 5 | Invalid reschedule dates return invalid-argument and preserve the prior due date. | ✓ VERIFIED | Strict `TodoDate.parse` occurs before DAO access; generated and real-Room tests assert preservation. |
| 6 | Pending completion is one-way and passes the card's stable ID. | ✓ VERIFIED | Checkbox callback is `onComplete(todo.id)` and completed controls have no click action. |
| 7 | Completed Todos leave date groups and appear in the collapsed count-bearing Completed group with completed styling. | ✓ VERIFIED | `buildTodoEntries`, card styling/semantics, and connected group tests. |
| 8 | Completion is idempotent and unknown completion changes no row. | ✓ VERIFIED | Transaction short-circuit plus Room and generated-service tests. |
| 9 | A human can reschedule pending or completed Todos exactly; same-date requests succeed unchanged. | ✓ VERIFIED | Every card has the same captured-ID overflow; Room tests cover pending, completed, idempotent, invalid, missing, and reopen paths. |
| 10 | Human deletion requires named confirmation; cancel and missing-ID paths preserve rows. | ✓ VERIFIED | Dialog retains selected snapshot; connected cancel/confirm and Room missing-ID tests. |
| 11 | View ID shows description/full wrapped monospaced ID, copies only the ID, keeps the sheet open, and announces feedback. | ✓ VERIFIED | `TodoIdSheet.kt` plus clipboard/semantics connected test. |
| 12 | Authorized complete/reschedule/delete functions use the shared exact-ID repository and return authoritative snapshots without an Agent confirmation protocol. | ✓ VERIFIED | Thin service methods pass `APP_FUNCTION` to repository; dispatcher tests execute generated service. |
| 13 | Stable-ID and date failures map narrowly to element-not-found and invalid-argument. | ✓ VERIFIED | Service catches only `TodoNotFound`/`TodoValidationException`; exact exception tests pass. |
| 14 | Successful live Agent events are post-commit, sequential, replay-zero, and Room remains authoritative. | ✓ VERIFIED | Sequential `collect`, durable postcondition waits, `MutableSharedFlow(replay=0)`, and three reactive tests. |
| 15 | The Completed label starts at the same rendered horizontal position as an ordinary pending section label. | ✓ VERIFIED | Unmerged `Today` and `Completed (1)` Text bounds are compared within 0.5px; the focused API 36 test passed independently. |
| 16 | The Completed header remains a full-row clickable control with a minimum 48dp target and unchanged expand/collapse semantics. | ✓ VERIFIED | The merged action is separately checked for click action, card-matching left/right bounds, and minimum 48dp height; all seven management regressions passed. |
| 17 | Every live Agent mutation is visibly attributable through a named snackbar and operation-specific motion. | ⚠️ PRESENT_BEHAVIOR_UNVERIFIED | Code is present and wired; connected automation covers completed reschedule only, not all three rendered transitions or animation quality. |

**Score:** 16/17 truths verified (1 present, behavior-unverified)

### Re-verification: Completed Header Gap Closure

| Check | Evidence | Status |
|---|---|---|
| RED was specific to the diagnosed inset | Commit `e60eb6c` introduced an unmerged-label test whose historical failure reported ordinary x=42px versus Completed x=74px and the unique `Completed label horizontal inset` message after confirming the approximately 12dp Material inset. | VERIFIED |
| Production correction is scoped | Commit `2cdccb6` adds only `contentPadding = PaddingValues(0.dp)` to the existing Completed `TextButton`. | VERIFIED |
| Label geometry is measured correctly | Test queries `Today` and `Completed (1)` with `useUnmergedTree = true` and compares `boundsInRoot.left` within 0.5px. | VERIFIED |
| Interaction geometry remains intact | A separate merged node selected by expand content description must have a click action, match the pending card's full-row left/right bounds, and be at least 48dp high. | VERIFIED |
| GREEN and regression | Plan execution recorded 7/7 management tests; the orchestrator passed all unit tests, all 20 connected API 36 tests, and assembly. The verifier independently reran the focused API 36 test: 1/1 passed. | VERIFIED |

The original UAT issue is closed in code and automated behavior. The installed corrected APK still needs the ordinary human re-walk already required by MVP mode; this is not a remaining implementation gap.

### Required Artifacts

| Artifact | Expected | Status | Details |
|---|---|---|---|
| `TodoDao.kt` | Atomic primary-key complete/reschedule/delete transactions | VERIFIED | Selects by ID in transactions, short-circuits idempotent updates, enforces one affected row, returns snapshots. |
| `TodoRepository.kt` | Shared validation, typed missing-row errors, and post-commit events | VERIFIED | All mutations delegate to DAO and emit only after success. |
| `TodoScreen.kt` | Exact-card actions, aligned Completed group, confirmation, and live effects | VERIFIED | Completed keeps its full-width 48dp action and explicitly removes only the Material button's internal content inset. |
| `TodoIdSheet.kt` | Full stable-ID clipboard surface | VERIFIED | Full soft-wrapped monospace ID, exact clipboard payload, callback leaves sheet open. |
| `BaseTodoAppFunctionService.kt` | Three typed mutation functions | VERIFIED | KSP entry point uses shared repository and narrow error conversion. |
| `TodoViewModel.kt` | UI mutations and sequential Agent effect correlation | VERIFIED | User actions call repository; Agent events wait for matching Room postconditions. |
| `TodoMutationPersistenceTest.kt` | Real-Room exact-row and preservation proof | VERIFIED | 5 connected tests, 0 failures/errors. |
| `TodoManagementScreenTest.kt` | Connected lifecycle UI and header-geometry proof | VERIFIED | 7-test GREEN run; focused geometry test independently reran 1/1 passing. |
| `ManageTodoAppFunctionTest.kt` | Generated inventory/dispatch/error proof | VERIFIED | 6 focused tests passed independently during verification. |
| `TodoMutationReactiveTest.kt` | Ordering/post-commit/replay proof | VERIFIED | 3 focused tests passed independently during verification. |

All artifact declarations across the four plans exist and are substantive; Plan 02-04 modifies and behaviorally guards the existing screen/test artifacts rather than adding an orphaned component.

### Key Link Verification

| From | To | Via | Status | Details |
|---|---|---|---|---|
| Todo cards | `TodoViewModel` | Checkbox/menu/dialog/picker callbacks capture `todo.id` or the selected `Todo` snapshot | WIRED | No description or list-position mutation path exists. |
| `TodoViewModel` | `TodoRepository` | USER-origin mutation methods | WIRED | UI state is not optimistically edited; Room Flow supplies rows. |
| `TodoRepository` | `TodoDao` | Parsed date plus transaction-local exact-ID methods | WIRED | Invalid dates fail before DAO access. |
| `TodoIdSheet` | screen snackbar | Exact clipboard write then `onCopy` to the shared `SnackbarHostState` | WIRED | Sheet state is not dismissed on copy. |
| Generated service | repository | APP_FUNCTION-origin calls mapped through `toFunctionResult` | WIRED | Concrete generated dispatch tests execute the production service. |
| Repository event | ViewModel | Replay-zero `mutationEvents` with sequential `collect` | WIRED | Postconditions are awaited before effect publication. |
| ViewModel effect | screen | Operation/snapshot drive expansion, scroll, highlight, removal, and named snackbar | WIRED | Rendered-list indices are derived after Completed expansion. |
| Geometry regression | Completed header | Unmerged Text bounds verify label alignment; merged action bounds verify interaction size | WIRED | The focused test renders production `TodoScreen`, not a duplicate component. |

The generic path checker produced four false negatives where it expected literal target filenames in Kotlin source. Manual symbol/callback tracing above confirms those links.

### Data-Flow Trace (Level 4)

| Artifact | Data | Source | Produces Real Data | Status |
|---|---|---|---|---|
| Todo list/cards | `TodoUiState.todos` | Room `observeAll` → repository mapping → ViewModel state | Yes, database Flow | FLOWING |
| App Function result | `TodoFunctionResult` | DAO transaction snapshot → domain Todo → DTO | Yes, committed/pre-delete row | FLOWING |
| Agent visual effect | `AgentMutationEffect` | Post-commit repository event → matching Room postcondition → ViewModel | Yes, exact stable-ID snapshot | FLOWING |
| ID sheet | selected `Todo` | Exact rendered card callback | Yes, current Room-derived row | FLOWING |

### Behavioral Spot-Checks

| Behavior | Command/evidence | Result | Status |
|---|---|---|---|
| Generated mutation dispatch and typed errors | `./gradlew :app:testDebugUnitTest --tests '*ManageTodoAppFunctionTest*' --tests '*TodoMutationReactiveTest*'` | 9 tests, 0 failures/errors; build successful in 4s | PASS |
| Real-Room complete/reschedule/delete invariants | Latest connected XML for `TodoMutationPersistenceTest` | 5 tests, 0 failures/errors | PASS |
| Connected management controls, geometry, and one live Agent reveal | Plan 02-04 GREEN run | 7 tests, 0 failures/errors | PASS |
| Completed label alignment and full-row target | `./gradlew :app:connectedDebugAndroidTest '-Pandroid.testInstrumentationRunnerArguments.class=io.github.ole.todo.ui.TodoManagementScreenTest#completedHeaderAlignsWithPendingHeaderAndKeepsFullRowTarget'` | 1 test, 0 failures/errors; build successful in 6s | PASS |
| Phase regression/build | Fresh orchestrator gate | Full unit suite, all 20 API 36 connected tests, and debug assembly passed | PASS |

### Probe Execution

No phase probe scripts were declared or implied. Step 7c is not applicable.

### Requirements Coverage

| Requirement | Source Plan | Description | Status | Evidence |
|---|---|---|---|---|
| UI-03 | 02-01, 02-04 | Mark a pending Todo completed | SATISFIED | Exact checkbox path, aligned/clickable Completed group, Room/UI tests. |
| UI-04 | 02-02 | Change an existing Todo due date | SATISFIED | Captured-ID picker path and pending/completed persistence coverage. |
| UI-05 | 02-02 | Delete an existing Todo | SATISFIED | Named confirmation, cancel/confirm, exact deletion. |
| UI-06 | 02-02 | View and copy stable ID | SATISFIED | Focused sheet and exact clipboard test. |
| FUNC-03 | 02-03 | `completeTodo(todoId)` returns updated Todo | SATISFIED | Generated dispatch test. |
| FUNC-04 | 02-03 | `deleteTodo(todoId)` returns deleted details | SATISFIED | Generated dispatch and absence assertion. |
| FUNC-05 | 02-03 | `changeTodoDueDate` returns updated Todo | SATISFIED | Generated completed/idempotent reschedule test. |
| FUNC-06 | 02-03 | Unknown IDs map to element-not-found | SATISFIED | All three generated calls tested with state preservation. |
| FUNC-07 | 02-03 | Invalid dates map to invalid-argument | SATISFIED | Generated error and old-date preservation test. |

No Phase 2 requirement is orphaned.

### Anti-Patterns Found

| File | Pattern | Severity | Impact |
|---|---|---|---|
| `TodoViewModel.kt` | Broad UI-layer mutation catches after explicit `CancellationException` rethrow | INFO | Converts unexpected direct-UI failures to retry feedback; provider methods do not broadly catch or misclassify failures. |
| `TodoViewModel.kt` | `collectLatest` remains on Phase 1 creation events | INFO | Mutation events use required sequential `collect`; this does not cancel Phase 2 proof. |
| Tests | Reactive tests prove event ordering but do not render all screen effects | WARNING | Drives the single behavior-unverified truth and human verification. |

Plan 02-04 introduced no new anti-pattern. Its conditional 12dp assertion is diagnostic only when misalignment exists; the unconditional 0.5px equality remains the GREEN contract, and merged-tree action invariants prevent a smaller/non-clickable visual-only fix from passing.

No unreferenced `TBD`, `FIXME`, or `XXX` markers, production placeholders, hardcoded empty data sources, Room schema expansion, custom exported bypass, or broad provider exception mapping was found.

### Adversarial Disconfirmation Pass

- **Partially covered requirement:** all mutation feedback code exists, but connected UI automation renders only Agent reschedule of a completed Todo; complete/delete visual attribution remains a human check.
- **Potentially misleading green test:** `TodoMutationReactiveTest` proves repository ordering and replay semantics, not Compose snackbar/animation behavior; it was not used as sole visual evidence.
- **Uncovered runtime path:** animation timing/quality and the real authorized external caller-to-open-activity handoff are not deterministically asserted. External-Agent certification is explicitly Phase 5; visual attribution remains this phase's human verification item.

### Deferred Scope

Phase 3 owns deadline/search ID recovery, Phase 4 owns six-function discovery and durable invocation diagnostics, and Phase 5 owns installed end-to-end certification with the intended external Agent. None is treated as a Phase 2 gap.

### Human Verification Required

#### 1. MVP direct-human exact-ID flow

**Test:** Create duplicate-description Todos, view/copy their IDs, complete one, reschedule pending and completed items, cancel then confirm a named deletion.

**Expected:** Only the selected stable ID changes, every result is immediately visible, and durable state remains correct after reopening.

**Why human:** MVP mode requires the complete user-flow walk-through and human judgment of the interaction even with connected control coverage.

#### 2. Live Agent feedback and typed failure flow

**Test:** With the UI open, invoke all three mutation App Functions, then invoke an unknown ID and an invalid date.

**Expected:** Success responses match the visibly changed/deleted Todo; completion/reschedule reveal and highlight the right row; deletion removes and names it; failures leave state unchanged.

**Why human:** External authorization and the all-operation visual/animation handoff are not fully represented by the current automated suite.

### Gaps Summary

The reported Completed-label alignment gap is closed with specific RED/GREEN behavioral evidence and no regression to the action target. No implementation gap blocks the phase goal. Sixteen of seventeen must-have truths have behavioral evidence. The remaining truth is present and wired but needs human observation, so the canonical status remains `human_needed` rather than `passed`.

---

_Verified: 2026-07-21T09:29:39Z_
_Verifier: generic-agent workaround (gsd-verifier role)_
