---
phase: 02-manage-by-stable-id
plan: "03"
subsystem: appfunctions-ui
tags: [android-app-functions, ksp, room, kotlin-flow, compose-animation, stable-id]
requires:
  - phase: 02-manage-by-stable-id
    plan: "02"
    provides: Exact-ID complete, reschedule, and delete repository transactions plus flattened keyed UI
provides:
  - Three generated stable-ID mutation App Functions with structured Todo snapshots
  - Narrow element-not-found and invalid-argument caller error mapping
  - Sequential replay-zero live Agent mutation feedback with durable postcondition correlation
affects: [03-find-and-list, 04-discover-and-diagnose, 05-verify-end-to-end, appfunctions, todo-ui]
tech-stack:
  added: []
  patterns: [thin generated provider adapter, sequential consumable mutation effects, durable-postcondition-before-presentation]
key-files:
  created:
    - app/src/test/java/io/github/ole/todo/appfunctions/ManageTodoAppFunctionTest.kt
    - app/src/test/java/io/github/ole/todo/appfunctions/TodoMutationReactiveTest.kt
  modified:
    - app/src/main/java/io/github/ole/todo/appfunctions/BaseTodoAppFunctionService.kt
    - app/src/main/java/io/github/ole/todo/appfunctions/TodoFunctionResult.kt
    - app/src/main/java/io/github/ole/todo/ui/TodoViewModel.kt
    - app/src/main/java/io/github/ole/todo/ui/TodoScreen.kt
    - app/src/main/res/values/strings.xml
    - app/src/test/java/io/github/ole/todo/appfunctions/CreateTodoAppFunctionTest.kt
    - app/src/androidTest/java/io/github/ole/todo/ui/TodoManagementScreenTest.kt
key-decisions:
  - "Keep the generated provider thin: pass APP_FUNCTION origin to the shared exact-ID repository and translate only TodoNotFound or due-date validation failures."
  - "Process mutation effects with sequential collect and keep each effect active until its snackbar proof completes, preventing later calls from replacing earlier visible evidence."
  - "Expand Completed before deriving the rendered flattened-list index for completed Agent mutations, then leave the group expanded."
patterns-established:
  - "Agent mutation proof: committed repository snapshot -> matching Room postcondition -> one queued screen effect -> explicit consumption."
  - "Generated contract tests use the production inventory and concrete service, never duplicate or edit KSP output."
requirements-completed: [FUNC-03, FUNC-04, FUNC-05, FUNC-06, FUNC-07]
coverage:
  - id: D1
    description: "completeTodo addresses the supplied stable ID, is idempotent, and returns the committed structured Todo."
    requirement: FUNC-03
    verification:
      - kind: integration
        ref: "app/src/test/java/io/github/ole/todo/appfunctions/ManageTodoAppFunctionTest.kt#generated dispatch completes exactly the supplied stable ID idempotently"
        status: pass
    human_judgment: false
  - id: D2
    description: "deleteTodo directly removes the supplied stable ID and returns its pre-delete structured snapshot."
    requirement: FUNC-04
    verification:
      - kind: integration
        ref: "app/src/test/java/io/github/ole/todo/appfunctions/ManageTodoAppFunctionTest.kt#generated dispatch deletes directly and returns the pre-delete snapshot"
        status: pass
    human_judgment: false
  - id: D3
    description: "changeTodoDueDate reschedules pending or completed Todos idempotently and returns committed details."
    requirement: FUNC-05
    verification:
      - kind: integration
        ref: "app/src/test/java/io/github/ole/todo/appfunctions/ManageTodoAppFunctionTest.kt#generated dispatch reschedules completed Todo and same date is idempotent"
        status: pass
    human_judgment: false
  - id: D4
    description: "Unknown IDs and invalid dates produce exact typed errors without changing prior or unrelated rows."
    requirement: FUNC-06
    verification:
      - kind: integration
        ref: "app/src/test/java/io/github/ole/todo/appfunctions/ManageTodoAppFunctionTest.kt#missing IDs return element not found without changing existing rows"
        status: pass
      - kind: integration
        ref: "app/src/test/java/io/github/ole/todo/appfunctions/ManageTodoAppFunctionTest.kt#invalid reschedule date returns invalid argument and preserves prior date"
        status: pass
    human_judgment: false
  - id: D5
    description: "Back-to-back successful Agent mutations retain sequential replay-zero snapshots and wait for matching durable state before presentation."
    requirement: FUNC-07
    verification:
      - kind: integration
        ref: "app/src/test/java/io/github/ole/todo/appfunctions/TodoMutationReactiveTest.kt"
        status: pass
      - kind: automated_ui
        ref: "app/src/androidTest/java/io/github/ole/todo/ui/TodoManagementScreenTest.kt#agentRescheduleOfCompletedTodoExpandsRevealsHighlightsAndLeavesExpanded"
        status: pass
    human_judgment: false
  - id: D6
    description: "Live completion, reschedule, and deletion feedback is visually unmistakable through named snackbars and operation-specific motion."
    verification:
      - kind: automated_ui
        ref: "TodoManagementScreenTest on Phone_API_36(AVD), 6/6 passed"
        status: pass
    human_judgment: true
    rationale: "Animation quality and visual attribution timing require end-to-end human observation."
duration: 10 min
completed: 2026-07-21
status: complete
---

# Phase 2 Plan 3: Stable-ID App Functions and Live Agent Feedback Summary

**Three generated stable-ID mutation functions now share exact Room transactions and produce sequential, replay-free, operation-specific proof in the live Todo UI.**

## Performance

- **Duration:** 10 min
- **Started:** 2026-07-21T08:18:58Z
- **Completed:** 2026-07-21T08:28:19Z
- **Tasks:** 3
- **Files modified:** 9

## Accomplishments

- Added generated `completeTodo`, `changeTodoDueDate`, and `deleteTodo` operations with explicit stable-ID/date instructions and one shared structured Todo result.
- Proved exact-ID success, idempotence, direct Agent deletion, four-function metadata, serialization, and atomic typed failures through the production-generated dispatcher.
- Added sequential APP_FUNCTION mutation consumption that waits for matching Room completion/reschedule/deletion postconditions and never replays historical effects.
- Added named operation snackbars, Completed expansion before flattened-index lookup, moved-card reveal/highlight, and stable-key deletion motion.

## Task Commits

1. **Task 1: Establish failing generated-dispatch and reactive proof** - `2cbadb0` (test, RED)
2. **Task 2: Expose the three typed stable-ID App Functions** - `6216c6b` (feat, GREEN)
3. **Task 3: Reveal every live Agent mutation without replay** - `278ee0d` (feat, GREEN)

## Files Created/Modified

- `ManageTodoAppFunctionTest.kt` - Production inventory, generated dispatch, structured result, idempotence, exact-ID, and typed atomic failure coverage.
- `TodoMutationReactiveTest.kt` - Post-commit snapshots, back-to-back ordering, idempotent event delivery, and replay-zero coverage.
- `BaseTodoAppFunctionService.kt` and `TodoFunctionResult.kt` - Three thin mutation adapters, narrow caller errors, and shared mutation-capable result metadata.
- `TodoViewModel.kt` - Durable-postcondition correlation and one-at-a-time sequential Agent mutation effects.
- `TodoScreen.kt` and `strings.xml` - Named snackbars plus expansion, rendered-index reveal, highlighting, and stable-key removal proof.
- `CreateTodoAppFunctionTest.kt` and `TodoManagementScreenTest.kt` - Exact four-function inventory regression and completed-reschedule live UI acceptance coverage.

## Decisions Made

- Kept authorization and exported-service protection in the compiler/platform binding contract; no custom component or bypass endpoint was added.
- Reused the repository's replay-zero mutation stream and returned snapshot, including idempotent calls, instead of introducing UI-specific persistence or an invocation-history table.
- Held each queued mutation effect until its snackbar finishes, while card highlight completion clears only presentation color state; later events cannot cancel or overwrite earlier proof.

## Deviations from Plan

### Auto-fixed Issues

**1. [Rule 1 - Test compilation] Replaced an incompatible JUnit failure expression**
- **Found during:** Task 1 unit-test compilation
- **Issue:** JUnit 4's Java `Assert.fail` returns `void`, so using it as a Kotlin Elvis expression prevented metadata variables from being typed.
- **Fix:** Added a small `requiredMetadata` assertion helper that returns the non-null generated metadata after a normal `assertNotNull` check.
- **Files modified:** `app/src/test/java/io/github/ole/todo/appfunctions/ManageTodoAppFunctionTest.kt`
- **Verification:** The RED suite compiled and executed 12 tests with 7 expected assertion failures and zero errors.
- **Committed in:** `2cbadb0`

**Total deviations:** 1 auto-fixed test compilation issue.
**Impact on plan:** The correction preserves the intended RED failure mode and changes no production scope or architecture.

## Issues Encountered

- Gradle verification required user-cache access outside the workspace sandbox; approved Gradle execution completed normally.

## User Setup Required

None - no external service configuration required.

## Next Phase Readiness

- Phase 3 can add deterministic stable-ID recovery queries to the same generated provider and shared structured result boundary.
- Phase 4 still owns durable invocation history and final six-function discovery diagnostics; this plan added neither.
- Cross-package execution privilege remains an intended-Agent environment precondition for Phase 5.

## Self-Check: PASSED

- Both created test suites and all seven modified source/resource/test files exist.
- Task commits `2cbadb0`, `6216c6b`, and `278ee0d` exist in git history.
- Full debug unit tests, the six-test `TodoManagementScreenTest` API 36 connected suite, and `:app:assembleDebug` passed together.
- Generated inventory and XML contain exactly create, complete, change due date, and delete; no generated file was edited.
- Stub, threat-surface, and `git diff --check` scans passed; no schema, network, custom export, authentication, or file-access boundary was introduced.

---
*Phase: 02-manage-by-stable-id*
*Completed: 2026-07-21*
