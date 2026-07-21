---
phase: 01-create-and-see
plan: "06"
subsystem: ui
tags: [android-compose, material3, accessibility, localization, responsive-ui]
requires:
  - phase: 01-create-and-see
    plan: "05"
    provides: Installed and persisted Todo creation path
provides:
  - Deterministic Overdue, Today, and Upcoming Todo groups
  - Localized accessible Todo cards and resilient creation sheet
  - Responsive 600dp-capped Material surface with centralized color and type roles
affects: [01-07, todo-ui, accessibility, localization]
tech-stack:
  added: []
  patterns: [localized resource formatting, deterministic grouped lists, centered responsive content]
key-files:
  created:
    - app/src/main/java/io/github/ole/todo/ui/theme/Color.kt
    - app/src/main/java/io/github/ole/todo/ui/theme/Type.kt
    - app/src/androidTest/java/io/github/ole/todo/ui/TodoScreenTest.kt
  modified:
    - app/src/main/java/io/github/ole/todo/ui/TodoScreen.kt
    - app/src/main/java/io/github/ole/todo/ui/AddTodoSheet.kt
    - app/src/main/java/io/github/ole/todo/ui/theme/Theme.kt
    - app/src/main/res/values/strings.xml
key-decisions:
  - "Classify Todos at render time against the device calendar while preserving repository due-date-then-ID order within each group."
  - "Keep responsive width, localized copy, error semantics, and visual tokens in their owning UI/resource layers."
patterns-established:
  - "Only nonempty Overdue, Today, and Upcoming sections render, in that order."
  - "Wide content is centered and capped at 600dp; compact and large-font surfaces remain scrollable."
requirements-completed: [UI-01, UI-02]
coverage:
  - id: D1
    description: "Todo rows use deterministic groups, localized due dates, textual overdue status, and compact ellipsized cards."
    requirement: UI-02
    verification:
      - kind: automated_ui
        ref: "app/src/androidTest/java/io/github/ole/todo/ui/TodoScreenTest.kt#onlyNonemptyGroupsRenderInDueDateThenIdOrder"
        status: pass
    human_judgment: false
  - id: D2
    description: "The empty state, creation retry flow, and responsive width contract are accessible and resilient."
    requirement: UI-01
    verification:
      - kind: automated_ui
        ref: "app/src/androidTest/java/io/github/ole/todo/ui/TodoScreenTest.kt"
        status: pass
    human_judgment: false
duration: 18 min
completed: 2026-07-21
status: complete
---

# Phase 1 Plan 6: Refined Material Todo Surface Summary

**A deterministic, localized Material Todo surface with responsive grouping, accessible creation recovery, and centralized indigo theme roles.**

## Performance

- **Duration:** 18 min
- **Completed:** 2026-07-21
- **Tasks:** 3
- **Files modified:** 7

## Accomplishments

- Added nonempty Overdue, Today, and Upcoming groups while preserving due-date-then-ID ordering.
- Localized visible copy and due dates, added textual/error overdue status, and retained compact one-line Todo descriptions.
- Centered list and sheet content at a 600dp maximum, kept constrained surfaces scrollable, and enforced accessible form feedback and target sizes.
- Centralized the approved dynamic/indigo Material colors and four typography sizes in dedicated theme files.

## Task Commits

1. **Task 1: Specify the complete static and interactive UI contract** - `9b130dd` (test, RED)
2. **Task 2: Finish grouped cards, empty state, and resilient sheet** - `2200782` (feat, GREEN)
3. **Task 3: Apply approved color and typography roles** - `c2108b7` (style)

## Files Created/Modified

- `app/src/androidTest/java/io/github/ole/todo/ui/TodoScreenTest.kt` - Connected acceptance coverage for empty, grouped, retry, and wide layouts.
- `app/src/main/java/io/github/ole/todo/ui/TodoScreen.kt` - Responsive grouped list, empty state, localized cards, and deterministic ordering.
- `app/src/main/java/io/github/ole/todo/ui/AddTodoSheet.kt` - Centered scroll-safe form with accessible labels, errors, and minimum targets.
- `app/src/main/res/values/strings.xml` - Localized group, due-date, and overdue copy.
- `app/src/main/java/io/github/ole/todo/ui/theme/Color.kt` - Indigo light/dark fallback schemes.
- `app/src/main/java/io/github/ole/todo/ui/theme/Type.kt` - Approved Label, Body, Heading, and Display sizes.
- `app/src/main/java/io/github/ole/todo/ui/theme/Theme.kt` - Dynamic-color selection and centralized theme composition.

## Decisions Made

- Used `LocalDate.now()` only for presentation grouping; persisted and App Function boundaries remain strict ISO calendar dates.
- Kept overdue state both textual and color-coded so color is never the sole status signal.
- Relied on standard Material motion, which honors platform animation settings, and reserved custom Agent insertion motion for Plan 01-07.

## Deviations from Plan

### Auto-fixed Issues

**1. [Rule 1 - Test bug] Allowed multiple Todos to share one localized overdue date**
- **Found during:** Task 2 connected acceptance run
- **Issue:** The test required a unique due-date text node even though two valid overdue Todos shared the same date.
- **Fix:** Asserted that the first matching overdue label is visible while preserving separate ordering assertions for both cards.
- **Files modified:** `app/src/androidTest/java/io/github/ole/todo/ui/TodoScreenTest.kt`
- **Verification:** All four `TodoScreenTest` cases passed on the API 36 emulator.
- **Committed in:** `2200782`

**Total deviations:** 1 auto-fixed test correctness issue.
**Impact on plan:** No product scope change; the corrected assertion matches valid duplicate due dates.

## Issues Encountered

- Two delegated executor turns stalled at the Android-test boundary without modifying product files. Execution continued inline from the intact RED test contract.

## User Setup Required

None.

## Next Phase Readiness

- The neutral final card state, deterministic positions, and Material `primaryContainer` role are ready for Plan 01-07's Agent-origin highlight.
- Stable IDs remain absent from visible UI copy, preserving the Phase 1 information-disclosure constraint.

## Self-Check: PASSED

- All declared source and test files exist.
- Commits `9b130dd`, `2200782`, and `c2108b7` exist in history.
- `TodoScreenTest` passed 4/4 on the API 36 emulator and `:app:assembleDebug` passed under JDK 17.
- Stub scan and `git diff --check` passed.

---
*Phase: 01-create-and-see*
*Completed: 2026-07-21*
