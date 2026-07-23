---
phase: 02-manage-by-stable-id
plan: "02"
subsystem: ui
tags: [room, compose, stable-id, clipboard, transactions, accessibility]
requires:
  - phase: 02-manage-by-stable-id
    plan: "01"
    provides: Stable-ID completion transactions, mutation events, and flattened grouped cards
provides:
  - Atomic exact-ID reschedule and snapshot-delete repository operations
  - Per-card reschedule and named confirmed-delete interactions
  - Focused full-ID sheet with exact clipboard copy and accessible feedback
affects: [02-03, appfunctions, todo-ui, diagnostics]
tech-stack:
  added: []
  patterns: [transaction-returned mutation snapshots, screen-retained stable-id selection, coroutine clipboard write]
key-files:
  created: [app/src/main/java/io/github/ole/todo/ui/TodoIdSheet.kt]
  modified: [app/src/main/java/io/github/ole/todo/data/local/TodoDao.kt, app/src/main/java/io/github/ole/todo/domain/TodoRepository.kt, app/src/main/java/io/github/ole/todo/ui/TodoViewModel.kt, app/src/main/java/io/github/ole/todo/ui/TodoScreen.kt, app/src/main/java/io/github/ole/todo/ui/AddTodoSheet.kt, app/src/main/res/values/strings.xml, app/src/androidTest/java/io/github/ole/todo/data/TodoMutationPersistenceTest.kt, app/src/androidTest/java/io/github/ole/todo/ui/TodoManagementScreenTest.kt, app/src/androidTest/java/io/github/ole/todo/ui/TodoScreenTest.kt]
key-decisions:
  - "Validate and canonicalize reschedule dates before entering the DAO transaction, then return the transaction's authoritative snapshot."
  - "Retain the selected Todo snapshot in screen state across menu, picker, dialog, and sheet interactions so duplicate descriptions never affect identity targeting."
  - "Use Compose LocalClipboard from a coroutine and route copy confirmation through the screen's single polite-live-region SnackbarHostState."
patterns-established:
  - "Stable-ID mutation: validate boundary input -> transaction lookup/write -> exactly-one-row assertion -> committed snapshot event."
  - "Transient card actions capture the full selected Todo while Room Flow remains the only source of rendered list truth."
requirements-completed: [UI-04, UI-05, UI-06]
coverage:
  - id: D1
    description: "Pending and completed Todos can be rescheduled by stable ID, including unchanged dates, with invalid and missing requests preserving every row."
    requirement: UI-04
    verification:
      - kind: integration
        ref: "app/src/androidTest/java/io/github/ole/todo/data/TodoMutationPersistenceTest.kt#rescheduleMutatesOnlyTheSuppliedStableIdAndSurvivesReopen"
        status: pass
      - kind: automated_ui
        ref: "app/src/androidTest/java/io/github/ole/todo/ui/TodoManagementScreenTest.kt#rescheduleMenuRetainsTheSelectedStableId"
        status: pass
    human_judgment: false
  - id: D2
    description: "Delete names the selected Todo, leaves rows unchanged on cancel, and removes only the confirmed stable ID while returning its pre-delete snapshot."
    requirement: UI-05
    verification:
      - kind: integration
        ref: "app/src/androidTest/java/io/github/ole/todo/data/TodoMutationPersistenceTest.kt#deleteReturnsPreDeleteSnapshotAndRemovesOnlyTheSuppliedStableId"
        status: pass
      - kind: automated_ui
        ref: "app/src/androidTest/java/io/github/ole/todo/ui/TodoManagementScreenTest.kt#deleteCancelIsInertAndConfirmDeletesOnlyTheNamedStableId"
        status: pass
    human_judgment: false
  - id: D3
    description: "View ID shows the description and full wrapped opaque ID, copies only that ID, keeps the sheet open, and announces accessible feedback."
    requirement: UI-06
    verification:
      - kind: automated_ui
        ref: "app/src/androidTest/java/io/github/ole/todo/ui/TodoManagementScreenTest.kt#viewIdCopiesOnlyTheFullIdAndKeepsTheSheetOpen"
        status: pass
    human_judgment: false
duration: 6 min
completed: 2026-07-21
status: complete
---

# Phase 2 Plan 2: Stable-ID Management Summary

**Atomic Room rescheduling and snapshot deletion now pair with exact-card overflow actions, named confirmation, and an accessible full-ID clipboard sheet.**

## Performance

- **Duration:** 6 min
- **Started:** 2026-07-21T08:09:00Z
- **Completed:** 2026-07-21T08:15:06Z
- **Tasks:** 3
- **Files modified:** 10

## Accomplishments

- Added exact-ID Room transactions for idempotent rescheduling and pre-delete snapshot removal, with repository validation and post-commit mutation events.
- Added per-card overflow actions that preserve the selected stable ID through a UTC-safe date picker and a deletion dialog naming the Todo.
- Added a 600dp-capped ID sheet with description, full wrapped monospaced ID, exact clipboard copy, and polite snackbar feedback while the sheet remains open.
- Proved duplicate-description targeting, pending/completed rescheduling, unchanged dates, invalid/missing preservation, reopen persistence, delete cancel/confirm, and clipboard contents on an API 36 emulator.

## Task Commits

1. **Task 1: Establish failing reschedule, deletion, and ID-copy coverage** - `0394562` (test, RED)
2. **Task 2: Reschedule and delete the selected Todo end to end** - `9b64ac4` (feat, GREEN)
3. **Task 3: Expose and copy the full stable ID accessibly** - `7cc29c9` (feat, GREEN)

## Files Created/Modified

- `TodoDao.kt` and `TodoRepository.kt` - Exact-ID reschedule/delete transactions, validation, snapshots, and mutation events.
- `TodoViewModel.kt` - Serialized USER-origin mutations with cancellation-safe failure state.
- `TodoScreen.kt`, `AddTodoSheet.kt`, and `strings.xml` - Stable-ID overflow actions, reusable initialized date picker, named confirmation, ID sheet wiring, and localized feedback.
- `TodoIdSheet.kt` - Full untruncated monospaced ID display and coroutine-based exact clipboard copy.
- `TodoMutationPersistenceTest.kt`, `TodoManagementScreenTest.kt`, and `TodoScreenTest.kt` - Real Room and connected Compose acceptance coverage plus deterministic fake DAO behavior.

## Decisions Made

- Kept same-date rescheduling inside the DAO transaction as a successful no-write return of the authoritative stored snapshot.
- Parsed `TodoDate` before any DAO call so invalid calendar text cannot reach or alter storage.
- Serialized direct mutations with one ViewModel mutex and disabled competing card actions while a write is in flight.
- Kept ID/clipboard presentation transient and copied no description or metadata beyond the selected opaque ID.

## Deviations from Plan

### Auto-fixed Issues

**1. [Rule 3 - Blocking] Exposed the established date picker for reschedule reuse**
- **Found during:** Task 2
- **Issue:** The action required reusing the UTC-safe picker, but it was file-private and `AddTodoSheet.kt` was omitted from the task's file list.
- **Fix:** Made the picker module-internal, added current-date initialization, and added a stable cancel test tag while preserving creation behavior.
- **Files modified:** `app/src/main/java/io/github/ole/todo/ui/AddTodoSheet.kt`
- **Verification:** Kotlin compilation passed; focused reschedule UI and full screen suites passed.
- **Committed in:** `9b64ac4`

**2. [Rule 1 - Test correctness] Scoped duplicate-description sheet assertion**
- **Found during:** Task 3 connected verification
- **Issue:** The card behind the modal and the ID sheet correctly rendered the same description, making an unscoped single-node assertion ambiguous.
- **Fix:** Added a focused sheet-description semantics tag and asserted that node.
- **Files modified:** `TodoIdSheet.kt`, `TodoManagementScreenTest.kt`
- **Verification:** The complete 9-test management/screen suite passed on the API 36 emulator.
- **Committed in:** `7cc29c9`

**Total deviations:** 2 auto-fixed (1 blocking integration issue, 1 test correctness issue).
**Impact on plan:** Both fixes preserve the locked UI contract and strengthen deterministic verification without changing product scope or storage architecture.

## Issues Encountered

- Task 2 used its persistence class plus its two focused UI methods because the same class intentionally still contained Task 3's RED ID-copy case; the final combined suite passed all 14 tests after Task 3.

## User Setup Required

None - no external service configuration required.

## Next Phase Readiness

- Plan 02-03 can expose the same repository operations through App Functions and consume committed snapshots for Agent feedback.
- The exact-ID transaction, mutation-origin, and replay-0 event seams are complete; no blocker remains.

## Self-Check: PASSED

- The created `TodoIdSheet.kt` and all declared source, resource, and test files exist.
- Task commits `0394562`, `9b64ac4`, and `7cc29c9` exist in git history.
- All 14 focused connected tests passed on `Phone_API_36(AVD)`; debug unit tests and `:app:assembleDebug` passed.
- `git diff --check`, stub scan, and threat-surface scan passed; no schema, network, authentication, or file-access boundary was added.

---
*Phase: 02-manage-by-stable-id*
*Completed: 2026-07-21*
