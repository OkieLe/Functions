---
phase: 02-manage-by-stable-id
plan: "01"
subsystem: database-ui
tags: [room, stable-id, compose, accessibility, android-instrumentation]
requires:
  - phase: 01-create-and-see
    provides: Room-backed stable Todo identity, deterministic ordering, and grouped Compose UI
provides:
  - Atomic idempotent completion of exactly one Todo by opaque stable ID
  - Replay-free mutation events carrying the committed Todo snapshot and origin
  - One-way pending checkboxes and a count-bearing collapsed Completed group
affects: [02-02, 02-03, todo-mutations, todo-ui, app-functions]
tech-stack:
  added: []
  patterns: [transactional lookup-mutate-return, replay-zero mutation events, flattened keyed presentation entries]
key-files:
  created:
    - app/src/androidTest/java/io/github/ole/todo/data/TodoMutationPersistenceTest.kt
    - app/src/androidTest/java/io/github/ole/todo/ui/TodoManagementScreenTest.kt
  modified:
    - app/src/main/java/io/github/ole/todo/data/local/TodoDao.kt
    - app/src/main/java/io/github/ole/todo/domain/Todo.kt
    - app/src/main/java/io/github/ole/todo/domain/TodoRepository.kt
    - app/src/main/java/io/github/ole/todo/ui/TodoViewModel.kt
    - app/src/main/java/io/github/ole/todo/ui/TodoScreen.kt
    - app/src/main/res/values/strings.xml
    - app/src/androidTest/java/io/github/ole/todo/ui/TodoScreenTest.kt
key-decisions:
  - "Complete a Todo by selecting its bound primary-key ID and updating it inside one Room transaction, with exactly-one-row enforcement."
  - "Keep mutation origin and operation snapshots in a replay-0 process event stream while Room remains the only durable UI state."
  - "Render date sections and Completed from one flattened stable-key list so grouping, animation, and scroll indices share one model."
patterns-established:
  - "Stable-ID mutation: lookup, idempotence check, affected-row validation, and returned snapshot belong to one DAO transaction."
  - "Completed presentation: pending date groups first, then one count-bearing header and conditionally rendered completed items."
requirements-completed: [UI-03]
coverage:
  - id: D1
    description: "Completion mutates only the supplied stable ID, survives database reopen, is idempotent, and leaves every row unchanged for an unknown ID."
    requirement: UI-03
    verification:
      - kind: integration
        ref: "app/src/androidTest/java/io/github/ole/todo/data/TodoMutationPersistenceTest.kt (2 tests on Phone_API_36 AVD)"
        status: pass
    human_judgment: false
  - id: D2
    description: "A pending checkbox completes its exact card through Room, repository, and ViewModel while completed status remains one-way."
    requirement: UI-03
    verification:
      - kind: automated_ui
        ref: "app/src/androidTest/java/io/github/ole/todo/ui/TodoManagementScreenTest.kt#pendingCheckboxCompletesExactCardAndCompletedGroupExpandsOnDemand"
        status: pass
    human_judgment: false
  - id: D3
    description: "Completed Todos render only in a collapsed-by-default count-bearing group with durable expansion, due dates, muted checked semantics, and stable keyed motion."
    requirement: UI-03
    verification:
      - kind: automated_ui
        ref: "app/src/androidTest/java/io/github/ole/todo/ui/TodoManagementScreenTest.kt#completedGroupStartsCollapsedAndReportsAccurateCount"
        status: pass
      - kind: integration
        ref: "./gradlew :app:assembleDebug"
        status: pass
    human_judgment: false
duration: 17 min
completed: 2026-07-21
status: complete
---

# Phase 2 Plan 1: Stable-ID Completion Summary

**Atomic primary-key completion now moves exactly one durable Todo into an accessible, collapsed Completed group with idempotent domain semantics.**

## Performance

- **Duration:** 17 min
- **Started:** 2026-07-21T07:44:59Z
- **Completed:** 2026-07-21T08:02:18Z
- **Tasks:** 3
- **Files modified:** 9

## Accomplishments

- Added a Room transaction that selects only by bound stable ID, short-circuits completed rows, enforces one affected row, and returns the exact committed snapshot.
- Added narrow `TodoNotFound` handling plus general mutation origin, operation, and replay-0 event contracts at the shared repository boundary.
- Added a one-way leading checkbox, exclusive pending/completed partition, count-bearing collapsed Completed group, muted struck-through completed cards, localized labels, stable keys, and keyed item motion.
- Proved exact-row behavior with duplicate descriptions, unknown-ID atomicity, idempotence, file reopen, checkbox wiring, accessibility state, and expansion persistence on an API 36 emulator.

## Task Commits

1. **Task 1: Establish failing exact-row completion coverage** - `8633434` (test, RED)
2. **Task 2: Complete the exact Todo through Room, repository, ViewModel, and checkbox** - `074f736` (feat, GREEN)
3. **Task 3: Finish the Completed group contract and accessibility** - `13759ef` (feat)
4. **Post-task refactor: Use the typed completion API in persistence tests** - `d8f46c9` (refactor)

## Files Created/Modified

- `TodoMutationPersistenceTest.kt` - Real file-backed exact-ID, idempotence, missing-ID, and reopen coverage.
- `TodoManagementScreenTest.kt` - Connected checkbox and Completed-group behavior and semantics coverage.
- `TodoDao.kt` - Primary-key lookup, affected-row update, and transactional completion.
- `Todo.kt` and `TodoRepository.kt` - Narrow missing-ID failure and shared post-commit mutation event contract.
- `TodoViewModel.kt` - USER-origin completion dispatch with cancellation-safe error presentation.
- `TodoScreen.kt` and `strings.xml` - Flattened grouped list, one-way checkbox, Completed presentation, localized accessible labels, and corrected creation scrolling.
- `TodoScreenTest.kt` - Deterministic fake DAO support for the ID-addressed mutation seam.

## Decisions Made

- Kept the already-completed path inside the DAO transaction so idempotent success returns the authoritative stored snapshot without issuing an update.
- Emitted mutation events only after transaction success and kept them separate from Room entities, preserving the durable/transient boundary established in Phase 1.
- Stored Completed expansion as local screen state and derived list entries from current Room rows, so count changes recompose without collapsing explicit human state.

## Deviations from Plan

### Auto-fixed Issues

**1. [Rule 1 - Test compatibility] Replaced an unavailable Compose toggle matcher**
- **Found during:** Task 1 Android-test compilation
- **Issue:** The pinned Compose test API does not expose `hasToggleableState`.
- **Fix:** Selected checkbox semantics with `isToggleable()` and asserted state separately.
- **Files modified:** `app/src/androidTest/java/io/github/ole/todo/ui/TodoManagementScreenTest.kt`
- **Verification:** Android-test compilation passed and the intended RED run produced four behavioral failures with no compilation errors.
- **Committed in:** `8633434`

**2. [Rule 1 - Test bug] Scoped checked-state assertions to completed controls**
- **Found during:** Task 2 connected verification
- **Issue:** A broad toggleable matcher selected the remaining pending checkbox before the completed checkbox.
- **Fix:** Selected completed controls by their localized accessibility description and asserted checked, non-actionable semantics.
- **Files modified:** `app/src/androidTest/java/io/github/ole/todo/ui/TodoManagementScreenTest.kt`
- **Verification:** Focused persistence/UI suite passed 4/4 and final combined suite passed 8/8 on the API 36 emulator.
- **Committed in:** `074f736`

**Total deviations:** 2 auto-fixed test issues.
**Impact on plan:** Both corrections make the tests accurately exercise the pinned Compose surface; product scope and architecture are unchanged.

## Issues Encountered

None.

## User Setup Required

None - no external service configuration required.

## Next Phase Readiness

- Plan 02-02 can add reschedule, confirmed deletion, and ID copying over the same transaction and flattened-card seams.
- Plan 02-03 can pass `TodoMutationOrigin.APP_FUNCTION` and consume the replay-0 snapshot events for live Agent feedback.
- No blocker remains for the next plan.

## Self-Check: PASSED

- Both created test files and all seven modified source/resource files exist.
- Task commits `8633434`, `074f736`, `13759ef`, and `d8f46c9` exist in git history.
- Full debug unit tests passed; the combined persistence/Compose suite passed 8/8 on `Phone_API_36(AVD)`; `:app:assembleDebug` and `git diff --check` passed.
- Stub and threat-surface scans found no incomplete production behavior, new network/auth/file boundary, or Room schema change.

---
*Phase: 02-manage-by-stable-id*
*Completed: 2026-07-21*
