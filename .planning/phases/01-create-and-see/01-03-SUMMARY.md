---
phase: 01-create-and-see
plan: "03"
subsystem: ui
tags: [compose, material3, room, viewmodel, instrumentation, datepicker]
requires:
  - phase: 01-create-and-see
    plan: "02"
    provides: Strict Todo dates and the application-shared Room repository
provides:
  - Application-owned database and repository wired to a lifecycle-aware Compose ViewModel
  - Material creation sheet with valid-only submission and calendar date selection
  - Connected UI proof that a created Todo remains visible after activity recreation
affects: [01-04, 01-05, 01-06, 01-07, appfunctions, todo-ui]
tech-stack:
  added: []
  patterns: [application-owned dependency container, Room Flow UI source of truth, single-flight form submission, UTC date-picker boundary conversion]
key-files:
  created: [app/src/main/java/io/github/ole/todo/TodoApplication.kt, app/src/main/java/io/github/ole/todo/ui/TodoViewModel.kt, app/src/main/java/io/github/ole/todo/ui/TodoScreen.kt, app/src/main/java/io/github/ole/todo/ui/AddTodoSheet.kt, app/src/androidTest/java/io/github/ole/todo/ui/TodoWalkingSkeletonTest.kt]
  modified: [app/src/main/AndroidManifest.xml, app/src/main/java/io/github/ole/todo/ui/MainActivity.kt, app/src/main/res/values/strings.xml]
key-decisions:
  - "Own the Room database and TodoRepository at Application lifetime, then inject that same repository into the UI ViewModel with a small factory."
  - "Keep form, submission, persistence error, and created-ID reveal state in one ViewModel while Room Flow remains the durable list source of truth."
  - "Convert Material DatePicker UTC epoch values to LocalDate at UTC before passing canonical ISO text to the repository."
patterns-established:
  - "UI write path: Compose event -> TodoViewModel single-flight guard -> shared TodoRepository -> Room Flow -> Compose list."
  - "Creation reveal: retain the created stable ID until its Room row appears, scroll to the deterministic position, then consume the transient ID."
requirements-completed: [TODO-03, UI-02]
coverage:
  - id: D1
    description: "The launcher UI and future provider share one application-lifetime Room repository, with ordered rows collected through lifecycle-aware state."
    requirement: UI-02
    verification:
      - kind: integration
        ref: "JAVA_HOME=JDK17 ./gradlew :app:assembleDebug :app:testDebugUnitTest"
        status: pass
    human_judgment: false
  - id: D2
    description: "A Material FAB, modal sheet, description input, and calendar picker enable exactly one valid creation and reveal the persisted row."
    requirement: TODO-03
    verification:
      - kind: automated_ui
        ref: "app/src/androidTest/java/io/github/ole/todo/ui/TodoWalkingSkeletonTest.kt#validTodoIsRevealedAndSurvivesActivityRecreation"
        status: pass
    human_judgment: false
  - id: D3
    description: "The same UI-visible description and localized due date remain after activity recreation without clearing app data."
    requirement: UI-02
    verification:
      - kind: e2e
        ref: "Phone_API_36(AVD): io.github.ole.todo.ui.TodoWalkingSkeletonTest"
        status: pass
    human_judgment: false
duration: 14 min
completed: 2026-07-21
status: complete
---

# Phase 1 Plan 3: Direct UI-to-Room Walking Skeleton Summary

**A lifecycle-aware Material Todo UI now creates through the application-owned Room repository and visibly restores the same dated row after activity recreation.**

## Performance

- **Duration:** 14 min
- **Started:** 2026-07-21T02:10:01Z
- **Completed:** 2026-07-21T02:23:45Z
- **Tasks:** 3
- **Files modified:** 9

## Accomplishments

- Connected the launcher and lifecycle ViewModel to the same application-owned Room repository reserved for the App Functions provider.
- Added the approved Material shell, dynamic/indigo theme, persisted list, modal creation sheet, live valid-only action, localized dates, and Material date picker.
- Passed a connected API 36 Compose test that creates through the visible UI, observes sheet dismissal and list reveal, recreates the activity, and sees the same row again.

## Task Commits

Each task was committed atomically:

1. **Task 1: Connect application lifetime state to the UI** - `786f96d` (feat)
2. **Task 2: Implement the direct functional creation slice** - `252f70e` (feat)
3. **Task 3: Prove the direct walking-skeleton happy path** - `7236f94` (test)

## Files Created/Modified

- `TodoApplication.kt`, `AndroidManifest.xml`, and `MainActivity.kt` - Application-lifetime dependency ownership and final launcher wiring.
- `TodoViewModel.kt` - Ordered Room state, form validity, cancellation-safe single-flight submission, failure preservation, and created-ID reveal state.
- `TodoScreen.kt` - Edge-to-edge Material shell, empty identity, persisted cards, FAB, and deterministic created-row reveal.
- `AddTodoSheet.kt` - Autofocused creation form, Material date picker, live validation, accessible failure state, and valid-only Create action.
- `Theme.kt` and `strings.xml` - Dynamic Material colors, indigo fallback roles, constrained typography, and localized UI copy.
- `TodoWalkingSkeletonTest.kt` - Connected UI creation and activity-recreation persistence proof.

## Decisions Made

- Used a small `ViewModelProvider.Factory` over an application-owned container rather than adding a DI framework or activity-scoped storage.
- Kept Room Flow authoritative for list rendering; the successful repository result only carries a transient stable ID until that durable row is observed and revealed.
- Interpreted Material DatePicker epoch values in UTC, preventing local time-zone offsets from changing the selected calendar day.

## Deviations from Plan

### Auto-fixed Issues

**1. [Rule 1 - Bug] Preserved coroutine cancellation during submission**
- **Found during:** Task 2 cancellation-safety review
- **Issue:** A broad persistence exception handler would also catch `CancellationException`, preventing structured cancellation from propagating.
- **Fix:** Re-throw cancellation while retaining the visible retry state for ordinary persistence failures; the `finally` block still releases the single-flight mutex.
- **Files modified:** `app/src/main/java/io/github/ole/todo/ui/TodoViewModel.kt`
- **Verification:** `:app:assembleDebug` and `:app:testDebugUnitTest` passed.
- **Committed in:** `252f70e`

**2. [Rule 3 - Blocking] Matched Material DatePicker's accessible full-date semantics**
- **Found during:** Task 3 first connected UI run
- **Issue:** Material 3 exposes calendar days as full localized date text rather than bare day numbers, so the initial day selector found no node.
- **Fix:** Selected a deterministic day using its localized full-date semantic label and adopted the current Compose v2 Android rule.
- **Files modified:** `app/src/androidTest/java/io/github/ole/todo/ui/TodoWalkingSkeletonTest.kt`
- **Verification:** The focused test passed 1/1 on `Phone_API_36(AVD)`.
- **Committed in:** `7236f94`

**Total deviations:** 2 auto-fixed (1 bug, 1 blocking test integration issue).
**Impact on plan:** Both changes strengthen the required cancellation and installed UI verification behavior without expanding product scope.

## Issues Encountered

- Gradle required approved access to the existing user cache outside the workspace sandbox; builds and connected tests passed with JDK 17 after access was granted.

## User Setup Required

None - no external service configuration required.

## Next Phase Readiness

- Plan 01-04 can inject the application-owned `TodoRepository` into the generated App Functions entry point.
- Plan 01-05 can install the same launcher/provider build for platform discovery and background invocation proof.
- Plan 01-06 can refine grouping, illustration, responsive polish, and full visual hierarchy without changing the proven creation path.

## Self-Check: PASSED

- All declared application, UI, resource, connected-test, and summary files exist.
- Task commits `786f96d`, `252f70e`, and `7236f94` are present in git history.
- `:app:assembleDebug`, `:app:testDebugUnitTest`, the focused connected API 36 test, and `git diff --check` passed.

---
*Phase: 01-create-and-see*
*Completed: 2026-07-21*
