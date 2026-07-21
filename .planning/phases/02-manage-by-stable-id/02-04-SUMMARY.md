---
phase: 02-manage-by-stable-id
plan: "04"
subsystem: ui
tags: [compose, material3, accessibility, connected-test, geometry]
requires:
  - phase: 02-manage-by-stable-id
    plan: "03"
    provides: Flattened keyed Todo list with a full-row expandable Completed group
provides:
  - Pixel-aligned ordinary and Completed section labels
  - Connected geometry regression preserving the full-row 48dp Completed action
affects: [todo-ui, phase-02-uat, completed-group]
tech-stack:
  added: []
  patterns: [unmerged-label-geometry-test, merged-action-target-test, explicit-material-content-padding]
key-files:
  created: []
  modified:
    - app/src/main/java/io/github/ole/todo/ui/TodoScreen.kt
    - app/src/androidTest/java/io/github/ole/todo/ui/TodoManagementScreenTest.kt
key-decisions:
  - "Neutralize only the Material TextButton internal content padding; retain the existing full-width 48dp action, semantics, and callback."
  - "Measure label geometry in the unmerged tree while testing clickability and target bounds through the separate merged action node."
patterns-established:
  - "Layout regression tests distinguish rendered child geometry from the merged interactive semantics target."
requirements-completed: [UI-03]
coverage:
  - id: D1
    description: "The Completed label starts at the same rendered horizontal position as an ordinary pending section label."
    requirement: UI-03
    verification:
      - kind: automated_ui
        ref: "app/src/androidTest/java/io/github/ole/todo/ui/TodoManagementScreenTest.kt#completedHeaderAlignsWithPendingHeaderAndKeepsFullRowTarget"
        status: pass
    human_judgment: false
  - id: D2
    description: "The Completed header remains a full-row clickable action with at least a 48dp target and unchanged expansion behavior."
    requirement: UI-03
    verification:
      - kind: automated_ui
        ref: "TodoManagementScreenTest on Phone_API_36(AVD), 7/7 passed"
        status: pass
    human_judgment: false
duration: 3 min
completed: 2026-07-21
status: complete
---

# Phase 2 Plan 4: Completed Header Alignment Summary

**The Completed label now shares the ordinary section-label left edge while its full-row, minimum-48dp expand/collapse target remains intact.**

## Performance

- **Duration:** 3 min
- **Started:** 2026-07-21T09:22:51Z
- **Completed:** 2026-07-21T09:26:06Z
- **Tasks:** 2
- **Files modified:** 2

## Accomplishments

- Added a connected regression that measured the diagnosed 12dp Material inset using two unmerged rendered Text nodes.
- Separately guarded the merged Completed action's clickability, full-row left/right bounds, and minimum 48dp height.
- Removed only the Completed TextButton's internal padding; all seven management tests and debug assembly remain green.

## Task Commits

1. **Task 1: Add a failing connected header-alignment regression** - `e60eb6c` (test, RED)
2. **Task 2: Neutralize only the Completed button's internal inset** - `2cdccb6` (fix, GREEN)

## Files Created/Modified

- `TodoManagementScreenTest.kt` - Unmerged label geometry plus merged click-target regression, with a date-selectable Todo fixture.
- `TodoScreen.kt` - Explicit zero content padding on the existing Completed TextButton.

## Decisions Made

- Kept the existing Material control rather than restructuring layout, so accessibility semantics and the full-row interaction target remain unchanged.
- Used the pending card bounds only for full-row action comparison; label alignment compares only the two actual Text nodes.

## Deviations from Plan

### Auto-fixed Issues

**1. [Rule 3 - Verification command] Matched literal connected-test XML markup**
- **Found during:** Task 1 RED verification
- **Issue:** The plan's XML-embedded shell example represented `<testsuite>` and `<testcase>` delimiters as `&lt;...`, while Gradle's result file contains literal XML elements.
- **Fix:** Ran the same focused method and inspected the literal XML elements for one named testcase, one failure, zero errors, and the unique failure message.
- **Files modified:** None.
- **Verification:** The API 36 result reported x=42px versus x=74px and `Completed label horizontal inset`, with exactly one failed test and zero errors.
- **Committed in:** `e60eb6c`

**Total deviations:** 1 auto-fixed verification-command encoding issue.
**Impact on plan:** Only the result-file matcher syntax changed; the required RED evidence and product scope are unchanged.

## Issues Encountered

None.

## User Setup Required

None - no external service configuration required.

## Next Phase Readiness

- The diagnosed Phase 2 cosmetic UAT gap is closed and ready for human re-verification.
- Stable-ID completion, reschedule, deletion, ID copy, and Agent feedback behavior remains covered and unchanged.

## Self-Check: PASSED

- Both modified files exist and contain the bounds regression and exact `contentPadding = PaddingValues(0.dp)` correction.
- RED commit `e60eb6c` and GREEN commit `2cdccb6` exist in git history in the required order.
- The focused pre-fix run failed only with the unique alignment assertion after confirming the 12dp baseline and target invariants.
- The complete `TodoManagementScreenTest` suite passed 7/7 on `Phone_API_36(AVD)` and `:app:assembleDebug` passed.
- `git diff --check`, stub scan, and threat-surface scan passed; no storage, App Functions, dependency, or stable-ID mutation path changed.

---
*Phase: 02-manage-by-stable-id*
*Completed: 2026-07-21*
