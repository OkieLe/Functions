---
phase: quick
plan: 260723-kpt
subsystem: ui
tags: [android, compose, canvas, accessibility, instrumentation]
requires:
  - phase: 04
    provides: Shared six-function Contract reference and card-owned expansion semantics
provides:
  - Controlled 32dp by 24dp Canvas chevron for every Contract card
  - Connected geometry, touch delegation, and accessibility regression coverage
affects: [android-ui, diagnostics, contract-reference]
tech-stack:
  added: []
  patterns:
    - Keep decorative expansion visuals pointer-free and semantics-free beneath one card-owned control
key-files:
  created: []
  modified:
    - app/src/main/java/io/github/ole/todo/ui/ContractReference.kt
    - app/src/androidTest/java/io/github/ole/todo/ui/DiagnosticsScreenTest.kt
key-decisions:
  - "Draw the Contract affordance directly on a fixed-size Canvas so its geometry is deterministic without adding an icon dependency."
  - "Keep click and expansion state semantics exclusively on the containing Card while exposing only a stable test tag on the decorative Canvas."
patterns-established:
  - "Contract expansion indicators use symmetric rounded Canvas strokes inside an exact 32dp by 24dp layout."
requirements-completed: [QUICK-260723-KPT]
coverage:
  - id: D1
    description: "Every Contract card renders a centered, unclipped 32dp by 24dp chevron in collapsed and expanded states."
    requirement: QUICK-260723-KPT
    verification:
      - kind: automated_ui
        ref: "app/src/androidTest/java/io/github/ole/todo/ui/DiagnosticsScreenTest.kt#contractExpansionIndicatorHasStableGeometryAndDelegatesTouchAndSemanticsToCard"
        status: pass
      - kind: manual_procedural
        ref: "API 36 emulator Contract-tab collapsed and expanded screenshot inspection"
        status: pass
    human_judgment: false
  - id: D2
    description: "Touching the indicator toggles the containing card while the card remains the single accessible expansion control."
    requirement: QUICK-260723-KPT
    verification:
      - kind: automated_ui
        ref: "app/src/androidTest/java/io/github/ole/todo/ui/DiagnosticsScreenTest.kt#contractExpansionIndicatorHasStableGeometryAndDelegatesTouchAndSemanticsToCard"
        status: pass
    human_judgment: false
duration: 6min
completed: 2026-07-23
status: complete
---

# Quick Task 260723-kpt: Wider Contract Expansion Indicator Summary

**Every Contract card now uses a deterministic 32dp-wide Canvas chevron with symmetric rounded strokes while the full card retains sole ownership of touch and expansion accessibility semantics.**

## Performance

- **Duration:** 6 min
- **Started:** 2026-07-23T06:58:49Z
- **Completed:** 2026-07-23T07:04:12Z
- **Tasks:** 1
- **Files modified:** 2

## Accomplishments

- Replaced the narrow text glyph with a centered 32dp by 24dp Canvas chevron that points down when collapsed and up when expanded.
- Added connected Compose coverage for exact geometry in both states, a center touch that expands the parent card, and the absence of duplicate click, content-description, or state-description semantics on the indicator.
- Preserved the six-function catalog, card spacing, weighted titles, localized card state descriptions, complete expansion content, and whole-card interaction model.

## Task Commits

1. **Task 1 RED: Add failing Contract indicator regression** - `c465569` (test)
2. **Task 1 GREEN: Widen the Contract expansion indicator** - `ecb4971` (feat)

## Files Created/Modified

- `app/src/androidTest/java/io/github/ole/todo/ui/DiagnosticsScreenTest.kt` - Verifies exact indicator size, parent-card touch delegation, expansion content, and single-control semantics.
- `app/src/main/java/io/github/ole/todo/ui/ContractReference.kt` - Draws the fixed-size collapsed and expanded chevrons with theme-derived color and rounded strokes.

## Decisions Made

- Used a two-line Canvas instead of Material Icons so the indicator width and stroke geometry stay explicit without a new dependency.
- Applied only a stable test tag to the Canvas; the parent Card remains the sole click target and the sole owner of localized Collapsed/Expanded state semantics.

## Deviations from Plan

None - plan executed exactly as written.

## Issues Encountered

- The first RED compile exposed a missing Compose `assert` extension import. Added the import, reran RED, and confirmed the intended failure on the absent indicator tag before implementing production code.

## Verification

- RED focused connected test - EXPECTED FAIL because `contract_expand_indicator_createTodo` did not exist.
- GREEN focused connected test - PASS (1 test, Android 16/API 36 emulator).
- `./gradlew :app:connectedDebugAndroidTest -Pandroid.testInstrumentationRunnerArguments.class=io.github.ole.todo.ui.DiagnosticsScreenTest` - PASS (5 tests, Android 16/API 36 emulator).
- `./gradlew :app:assembleDebug` - PASS.
- Collapsed and expanded Contract-tab screenshot inspection - PASS; chevrons are visibly wider, centered, unclipped, balanced beside short and long function names, and point in the correct direction.
- `git diff --check` - PASS.

## TDD Gate Compliance

- RED commit `c465569` precedes GREEN commit `ecb4971`.
- The RED test compiled and failed for the intended missing tagged indicator.
- The focused test and complete Diagnostics class passed after the production implementation.

## Known Stubs

None. Nullable and empty values found in `DiagnosticsScreenTest` are intentional test-fixture defaults and do not flow to production UI rendering.

## User Setup Required

None.

## Self-Check: PASSED

- Both planned modified files exist.
- Task commits `c465569` and `ecb4971` exist in git history.
- No unexpected tracked-file deletions occurred.
- `PLAN.md`, this `SUMMARY.md`, and `STATE.md` were not included in implementation commits.

---
*Quick task: 260723-kpt*
*Completed: 2026-07-23*
