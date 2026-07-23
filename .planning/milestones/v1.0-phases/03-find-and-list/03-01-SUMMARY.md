---
phase: 03-find-and-list
plan: "01"
subsystem: appfunctions-query-ui
tags: [android-app-functions, room, kotlin-flow, compose, stable-id, deadline-query]
requires:
  - phase: 02-manage-by-stable-id
    plan: "03"
    provides: Generated provider, full Todo snapshots, shared Room repository, and sequential replay-zero Agent feedback
provides:
  - Generated listTodosBefore App Function with typed full-snapshot result wrapper
  - Validated exclusive pending-before Room query in due-date-then-ID order
  - Sanitized replay-zero query outcomes and accessible row-neutral live feedback
affects: [03-02-unicode-search, 04-discover-and-diagnose, 05-verify-end-to-end, appfunctions, todo-ui]
tech-stack:
  added: []
  patterns: [validate-before-bound-read, shared-query-wrapper, sanitized-query-events, acknowledged-query-effects]
key-files:
  created:
    - app/src/main/java/io/github/ole/todo/appfunctions/TodoQueryResult.kt
    - app/src/test/java/io/github/ole/todo/domain/TodoQueryRepositoryTest.kt
    - app/src/test/java/io/github/ole/todo/appfunctions/QueryTodoAppFunctionTest.kt
    - app/src/test/java/io/github/ole/todo/appfunctions/TodoQueryReactiveTest.kt
  modified:
    - app/src/main/java/io/github/ole/todo/data/local/TodoDao.kt
    - app/src/main/java/io/github/ole/todo/domain/Todo.kt
    - app/src/main/java/io/github/ole/todo/domain/TodoRepository.kt
    - app/src/main/java/io/github/ole/todo/appfunctions/BaseTodoAppFunctionService.kt
    - app/src/main/java/io/github/ole/todo/ui/TodoViewModel.kt
    - app/src/main/java/io/github/ole/todo/ui/TodoScreen.kt
    - app/src/main/res/values/strings.xml
    - app/src/androidTest/java/io/github/ole/todo/ui/TodoManagementScreenTest.kt
key-decisions:
  - "Validate and canonicalize the exclusive deadline before invoking one fixed bound Room query, preserving storage-owned due-date-then-ID order."
  - "Represent live query proof as closed operation/outcome values that cannot carry caller input or Todo IDs."
  - "Queue query feedback independently from mutation feedback and acknowledge it only after the existing polite snackbar finishes."
patterns-established:
  - "Deadline query path: strict TodoDate parse -> fixed pending-before DAO read -> ordered domain snapshots -> shared typed transport wrapper."
  - "Query proof path: sanitized replay-0 event -> one nullable ViewModel effect -> existing polite snackbar -> exact-value acknowledgement."
requirements-completed: [QURY-01, QURY-02, QURY-03, QURY-04, QURY-09]
coverage:
  - id: D1
    description: "listTodosBefore returns only pending Todos strictly before a valid exclusive boundary in due-date-then-ID order."
    requirement: QURY-01
    verification:
      - kind: integration
        ref: "app/src/test/java/io/github/ole/todo/domain/TodoQueryRepositoryTest.kt#deadline query is pending only exclusive and ordered by due date then id"
        status: pass
    human_judgment: false
  - id: D2
    description: "Generated dispatch returns complete stable-ID snapshots through the shared required todos/count wrapper, including an empty success."
    requirement: QURY-02
    verification:
      - kind: integration
        ref: "app/src/test/java/io/github/ole/todo/appfunctions/QueryTodoAppFunctionTest.kt"
        status: pass
    human_judgment: false
  - id: D3
    description: "Invalid calendar input becomes typed invalid-argument without a deadline DAO read or Todo-row mutation."
    requirement: QURY-04
    verification:
      - kind: integration
        ref: "app/src/test/java/io/github/ole/todo/domain/TodoQueryRepositoryTest.kt#invalid deadline is rejected before DAO access and preserves rows"
        status: pass
      - kind: integration
        ref: "app/src/test/java/io/github/ole/todo/appfunctions/QueryTodoAppFunctionTest.kt#invalid date returns invalid argument without changing rows"
        status: pass
    human_judgment: false
  - id: D4
    description: "Live deadline success and invalid feedback is sequential, input-free, row-neutral, and non-replaying through a polite live region."
    verification:
      - kind: unit
        ref: "app/src/test/java/io/github/ole/todo/appfunctions/TodoQueryReactiveTest.kt"
        status: pass
      - kind: automated_ui
        ref: "TodoManagementScreenTest on Phone_API_36(AVD), 11/11 passed"
        status: pass
    human_judgment: false
  - id: D5
    description: "An installed authorized App Function invocation produces perceivable transient deadline feedback in the active app."
    verification:
      - kind: automated_ui
        ref: "app/src/androidTest/java/io/github/ole/todo/ui/TodoManagementScreenTest.kt"
        status: pass
    human_judgment: true
    rationale: "The generated dispatcher and UI are automated separately; final installed caller-to-human perception remains an end-of-phase device UAT observation."
duration: 29 min
completed: 2026-07-22
status: complete
---

# Phase 3 Plan 1: Typed Deadline Query and Live Proof Summary

**A generated `listTodosBefore` now validates an exclusive ISO date, returns ordered pending Room snapshots in a shared typed wrapper, and shows sanitized replay-free proof in the active Todo UI.**

## Performance

- **Duration:** 29 min
- **Started:** 2026-07-22T01:21:11Z
- **Completed:** 2026-07-22T01:50:17Z
- **Tasks:** 3
- **Files modified:** 14

## Accomplishments

- Added the fixed bound `completed = 0 AND dueDate < :exclusiveDate` Room read and strict repository validation before any deadline DAO access.
- Added the shared required `TodoQueryResult(todos, count)` contract and generated `listTodosBefore(date)` dispatch with full stable-ID snapshots, canonical ordering, empty success, and typed invalid-date errors.
- Added structurally sanitized replay-zero query events plus sequential acknowledged snackbars that name `listTodosBefore`, report count/actionable error, use the existing polite live region, and never affect Todo rows.
- Proved the slice with real Room, production-generated dispatcher, reactive event, and 11-case API 36 connected UI coverage.

## Task Commits

1. **Task 1: Establish failing deadline-query end-to-end proof** - `ef3c9c4` (test, RED)
2. **Task 2: Make the typed deadline query pass from generated provider to Room** - `6c716cb` (feat, GREEN)
3. **Task 3: Surface accessible transient deadline feedback without row effects** - `137a1c4` (feat, GREEN)

## Files Created/Modified

- `TodoDao.kt`, `TodoRepository.kt`, and `Todo.kt` - Bound deadline selection, strict validation, ordered domain mapping, and sanitized query events.
- `TodoQueryResult.kt` and `BaseTodoAppFunctionService.kt` - Shared full-snapshot wrapper and generated provider boundary.
- `TodoViewModel.kt`, `TodoScreen.kt`, and `strings.xml` - Sequential query effects and localized polite-live-region feedback without row presentation changes.
- `TodoQueryRepositoryTest.kt`, `QueryTodoAppFunctionTest.kt`, and `TodoQueryReactiveTest.kt` - Room semantics, generated transport/errors, sequential sanitized events, and replay-zero proof.
- `TodoManagementScreenTest.kt` and `TodoScreenTest.kt` - Connected success/error/sequence/no-replay assertions and compile-safe deadline DAO fakes.
- `CreateTodoAppFunctionTest.kt` - Five-function generated inventory regression for the new deadline slice.

## Decisions Made

- Kept deadline selection and ordering in one Room query because canonical persisted ISO dates compare chronologically and the DAO is the established ordering authority.
- Kept query event payloads limited to operation plus success count/invalid category, making raw deadline and Todo identity disclosure unrepresentable.
- Reused the screen's single snackbar host and separate query effect state; query results never enter card expansion, scrolling, highlight, saved state, or Room.

## Deviations from Plan

### Auto-fixed Issues

**1. [Rule 1 - Test fixture] Read function instructions from the authoritative packaged metadata**
- **Found during:** Task 2 generated metadata verification
- **Issue:** Alpha10 compile-time inventory exposes parameter/response types but not the function-level instruction string used by the initial assertion.
- **Fix:** Kept schema assertions on the production inventory and read semantic instructions from generated packaged `assets/todo_app_functions.xml` through the test classpath.
- **Files modified:** `app/src/test/java/io/github/ole/todo/appfunctions/QueryTodoAppFunctionTest.kt`
- **Verification:** Focused generated-dispatch suite passed.
- **Committed in:** `6c716cb`

**2. [Rule 1 - Regression] Extended the existing exact function-inventory assertion**
- **Found during:** Task 2 full-suite compatibility review
- **Issue:** `CreateTodoAppFunctionTest` intentionally asserted the complete prior four-function inventory and needed the new deadline function.
- **Fix:** Updated the expected production-generated inventory to five functions.
- **Files modified:** `app/src/test/java/io/github/ole/todo/appfunctions/CreateTodoAppFunctionTest.kt`
- **Verification:** Full debug unit suite passed.
- **Committed in:** `6c716cb`

**3. [Rule 3 - Blocking] Implemented the new DAO member in the second connected-test fake**
- **Found during:** Task 3 Android-test compilation
- **Issue:** `TodoScreenTest.FakeTodoDao` also implements `TodoDao` and blocked instrumentation compilation after adding `listPendingBefore`.
- **Fix:** Added the same pending/exclusive/canonical fake read used by the management-screen fixture.
- **Files modified:** `app/src/androidTest/java/io/github/ole/todo/ui/TodoScreenTest.kt`
- **Verification:** `:app:compileDebugAndroidTestKotlin` and connected tests passed.
- **Committed in:** `137a1c4`

**4. [Rule 1 - Test fixture] Split no-replay proof into a fresh-screen test**
- **Found during:** Task 3 connected UI verification
- **Issue:** Compose's test rule permits one `setContent` call per test, so recreating content inside the success case failed before testing replay behavior.
- **Fix:** Kept the live-success case single-content and added a separate fresh-screen-after-prior-event case to prove replay zero.
- **Files modified:** `app/src/androidTest/java/io/github/ole/todo/ui/TodoManagementScreenTest.kt`
- **Verification:** All 11 focused connected tests passed on the API 36 emulator.
- **Committed in:** `137a1c4`

---

**Total deviations:** 4 auto-fixed (3 Rule 1 test/regression issues, 1 Rule 3 blocking fixture issue).
**Impact on plan:** All fixes preserve the locked deadline/query-feedback contract; no search implementation, dependency, schema, permission, or alternate provider surface was added.

## Issues Encountered

- The first connected run lost its ADB transport after two tests. `adb devices` restored the reachable API 36 emulator, and the subsequent complete 11-test run passed.
- A host-only ViewModel fixture exposed scheduler/subscription timing unrelated to production behavior; sequential acknowledgement is covered at the real Compose screen boundary, while the unit suite retains deterministic repository event ordering and replay-zero coverage.

## TDD Gate Compliance

- RED: `ef3c9c4` introduced the absent-contract proof and failed only on missing deadline DAO/repository/event symbols after fixture corrections.
- GREEN: `6c716cb` passed the focused Room/generated-provider tests; `137a1c4` passed reactive and connected UI tests.
- REFACTOR: No separate behavior-neutral refactor was needed.

## User Setup Required

None - no external service configuration required.

## Next Phase Readiness

- Plan 03-02 can reuse `TodoQueryResult`, `TodoQueryOperation`, `TodoQueryOutcome`, `TodoQueryEvent`, and the acknowledged UI pipeline for the locked Unicode literal-search slice.
- Phase 4 still owns persistent invocation history; this plan added no query persistence or diagnostics schema.
- Installed caller-to-human feedback remains an end-of-phase API 36 UAT observation.

## Self-Check: PASSED

- All four created files and all modified production/test/resource files exist.
- Task commits `ef3c9c4`, `6c716cb`, and `137a1c4` exist in git history with no tracked deletions.
- Focused repository/generated/reactive suites, the full debug unit suite, Android-test compilation, APK assembly, and the 11-test API 36 connected screen suite passed.
- Stub and threat-surface scans found no goal-blocking placeholders and no new network, file, auth, schema, manifest, dependency, or custom exported-component surface.
- Generated App Functions output was observed only; no generated file was edited, and no Phase 03-02 Unicode search behavior was implemented.

---
*Phase: 03-find-and-list*
*Completed: 2026-07-22*
