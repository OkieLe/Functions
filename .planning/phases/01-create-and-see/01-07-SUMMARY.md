---
phase: 01-create-and-see
plan: "07"
subsystem: ui
tags: [android-appfunctions, kotlin-flow, compose-animation, room, reactive-ui]
requires:
  - phase: 01-create-and-see
    plan: "06"
    provides: Neutral deterministic Todo cards and the completed Material verification surface
provides:
  - Replay-free successful-create origin events correlated with durable Room rows
  - Agent-only transient primaryContainer feedback on the matching Todo card
  - Local proof that live App Function creation updates state without replay after recreation
affects: [phase-02, app-functions, todo-ui, reactive-state]
tech-stack:
  added: []
  patterns: [room-flow-source-of-truth, replay-zero-origin-events, correlated-transient-ui-state]
key-files:
  created:
    - app/src/test/java/io/github/ole/todo/appfunctions/CreateTodoReactiveTest.kt
  modified:
    - app/src/main/java/io/github/ole/todo/domain/TodoRepository.kt
    - app/src/main/java/io/github/ole/todo/ui/TodoViewModel.kt
    - app/src/main/java/io/github/ole/todo/ui/TodoScreen.kt
    - app/src/androidTest/java/io/github/ole/todo/ui/TodoWalkingSkeletonTest.kt
key-decisions:
  - "Emit creation origin only after Room insertion succeeds, while retaining Room Flow as the sole durable Todo state."
  - "Filter transient presentation state to APP_FUNCTION events, wait for the matching durable ID, and clear it after the card animation."
  - "Use the platform animator-duration setting for an immediate neutral final state when animation is disabled."
patterns-established:
  - "Durable state may replay; presentation-only invocation origin must use a replay-0 process event."
  - "Transient UI effects correlate by opaque stable ID and are consumed after rendering."
requirements-completed: [UI-07]
coverage:
  - id: D1
    description: "A live App Function create emits one matching durable row and one APP_FUNCTION-origin event after persistence."
    requirement: UI-07
    verification:
      - kind: automated_test
        ref: "app/src/test/java/io/github/ole/todo/appfunctions/CreateTodoReactiveTest.kt"
        status: pass
    human_judgment: false
  - id: D2
    description: "Restored rows and UI-created rows do not replay Agent styling; an Agent-created card returns to its neutral final state."
    requirement: UI-07
    verification:
      - kind: automated_test
        ref: "app/src/test/java/io/github/ole/todo/appfunctions/CreateTodoReactiveTest.kt"
        status: pass
      - kind: human_uat
        ref: "User verification confirmation"
        status: pass
    human_judgment: true
duration: 18 min
completed: 2026-07-21
status: complete
---

# Phase 1 Plan 7: Reactive Agent Insertion Feedback Summary

**A replay-free Agent-origin signal now links successful App Function creation to one matching, transiently highlighted Todo card without contaminating durable state.**

## Performance

- **Duration:** 18 min
- **Completed:** 2026-07-21
- **Tasks:** 2
- **Files modified:** 5

## Accomplishments

- Proved the real generated App Function provider returns the same stable ID observed through both Room Flow and the live origin event.
- Preserved Room as the only durable source of truth while making successful Agent creation visible immediately to a live UI.
- Applied Agent-only `primaryContainer` feedback for a 400ms hold and 800ms Material transition, then cleared presentation state.
- Prevented historical events, UI-created Todos, and activity recreation from replaying Agent styling; disabled animation resolves immediately to neutral.

## Task Commits

1. **Task 1: Specify visible insertion and replay-free origin behavior** - `67a8ab8` (test)
2. **Task 2: Wire one live Agent insertion to transient tonal feedback** - `645719e` (feat)

## Files Created/Modified

- `app/src/test/java/io/github/ole/todo/appfunctions/CreateTodoReactiveTest.kt` - Real provider/repository integration proof for ordered row emission and replay-0 origin.
- `app/src/main/java/io/github/ole/todo/domain/TodoRepository.kt` - Successful-create event emission after durable insertion.
- `app/src/main/java/io/github/ole/todo/ui/TodoViewModel.kt` - Agent-only event filtering, durable-ID correlation, and consumable highlight state.
- `app/src/main/java/io/github/ole/todo/ui/TodoScreen.kt` - Matching-card tonal animation, disabled-motion handling, and card-date test seam.
- `app/src/androidTest/java/io/github/ole/todo/ui/TodoWalkingSkeletonTest.kt` - Visible card-date assertion scoped away from the hidden Material date picker.

## Decisions Made

- Used suspend `emit` after DAO success so an active collector cannot silently lose the origin event while replay remains zero.
- Kept origin out of Room entities and transport DTOs because it controls only a process-local visual effect.
- Waited for the event's stable ID to appear in Room Flow before exposing highlight state, preventing animation from racing durable rendering.
- Cleared only the currently highlighted ID so a completed older animation cannot erase a newer Agent insertion.

## Deviations from Plan

### Auto-fixed Issues

**1. [Rule 3 - Blocking compatibility] Used the Android animation-scale setting available to this Compose version**
- **Found during:** Task 2 compilation
- **Issue:** The planned Compose motion-scale local is not exposed by the pinned Compose 1.11.4 surface.
- **Fix:** Read `Settings.Global.ANIMATOR_DURATION_SCALE`; a zero scale snaps directly to the neutral final color and consumes the effect.
- **Files modified:** `app/src/main/java/io/github/ole/todo/ui/TodoScreen.kt`
- **Verification:** Focused unit test, full connected suite, and both JDK 21/JDK 17 builds passed.
- **Committed in:** `645719e`

**2. [Rule 1 - Test bug] Scoped the walking-skeleton due date to rendered Todo cards**
- **Found during:** Task 2 full connected verification
- **Issue:** The existing localized date assertion selected the hidden Material date-picker semantics node after the sheet closed; the visible card date also legitimately includes an `Overdue` prefix.
- **Fix:** Added a semantics-neutral `todo_due_date` test tag and matched localized date text as a substring on tagged card nodes.
- **Files modified:** `app/src/main/java/io/github/ole/todo/ui/TodoScreen.kt`, `app/src/androidTest/java/io/github/ole/todo/ui/TodoWalkingSkeletonTest.kt`
- **Verification:** Focused walking-skeleton test passed 1/1 and the full connected suite passed 8/8 on API 36.
- **Committed in:** `645719e`

**Total deviations:** 2 auto-fixed issues.
**Impact on plan:** No feature-scope change; both fixes preserve the intended UI behavior and make verification accurate on the pinned stack.

## Issues Encountered

- The initial card/date matcher was still too broad because description and date semantics did not resolve as dependable direct siblings. The final tagged seam excludes hidden picker state without adding visible or accessibility copy.

## User Setup Required

None.

## Next Phase Readiness

- Phase 1 is complete: UI and authorized App Function creation share one persisted repository, and live Agent insertion is visibly distinguishable without replay.
- Phase 2 can add stable-ID completion, rescheduling, and deletion over the same repository/ViewModel boundary.

## Self-Check: PASSED

- Commits `67a8ab8` and `645719e` exist in history.
- Focused reactive unit test passed; focused walking-skeleton connected test passed 1/1.
- Full unit suite, all 8 connected API 36 tests, and debug assembly passed under JDK 21.
- Planned `:app:assembleDebug` production baseline passed under JDK 17.
- Existing installed API 36 provider evidence remains PASS; no registration or contract surface changed.
- Stub scan, generated-cache cleanup, and `git diff --check` passed.

---
*Phase: 01-create-and-see*
*Completed: 2026-07-21*
