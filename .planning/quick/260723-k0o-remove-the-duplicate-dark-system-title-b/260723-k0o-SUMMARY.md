---
phase: quick
plan: 260723-k0o
subsystem: ui
tags: [android, compose, window-theme, instrumentation]
requires:
  - phase: 04
    provides: Activity-owned Todo and Diagnostics navigation
provides:
  - Activity-scoped no-action-bar window contract for MainActivity
  - Runtime regression coverage for platform and Compose chrome ownership
affects: [android-ui, diagnostics, window-chrome]
tech-stack:
  added: []
  patterns:
    - Scope platform window chrome configuration to the owning activity
key-files:
  created:
    - app/src/androidTest/java/io/github/ole/todo/ui/MainActivityWindowChromeTest.kt
  modified:
    - app/src/main/AndroidManifest.xml
key-decisions:
  - "Use the platform Theme.Material.NoActionBar only on MainActivity, leaving Compose and edge-to-edge ownership unchanged."
patterns-established:
  - "Window chrome tests verify resolved theme attributes, framework ownership, decor containers, and retained Compose navigation."
requirements-completed: [QUICK-260723-K0O]
coverage:
  - id: D1
    description: "MainActivity launches without a platform action bar while retaining its Compose Todo app bar."
    requirement: QUICK-260723-K0O
    verification:
      - kind: automated_ui
        ref: "app/src/androidTest/java/io/github/ole/todo/ui/MainActivityWindowChromeTest.kt#activityWindowDoesNotInstallAPlatformActionBar"
        status: pass
      - kind: automated_ui
        ref: "app/src/androidTest/java/io/github/ole/todo/ui/MainActivityWindowChromeTest.kt#composeAppBarRemainsVisibleAndOpensDiagnostics"
        status: pass
    human_judgment: false
duration: 4min
completed: 2026-07-23
status: complete
---

# Quick Task 260723-k0o: Remove Duplicate Dark System Title Bar Summary

**MainActivity now uses an activity-scoped platform no-action-bar theme while the Compose Todo title, accessible info action, Diagnostics navigation, and edge-to-edge setup remain intact.**

## Performance

- **Duration:** 4 min
- **Started:** 2026-07-23T06:26:00Z
- **Completed:** 2026-07-23T06:30:11Z
- **Tasks:** 1
- **Files modified:** 2

## Accomplishments

- Removed the duplicate platform title/action bar through one manifest theme assignment on MainActivity.
- Added a real-activity API 36 regression test for the resolved window action-bar contract and decor ownership.
- Proved the retained Compose title and info action remain visible and navigate to Diagnostics.

## Task Commits

1. **Task 1 RED: Add failing MainActivity window chrome regression** - `213d9c7` (test)
2. **Task 1 GREEN: Remove the platform action bar** - `fc1610e` (fix)

## Files Created/Modified

- `app/src/androidTest/java/io/github/ole/todo/ui/MainActivityWindowChromeTest.kt` - Verifies platform chrome absence and retained Compose navigation.
- `app/src/main/AndroidManifest.xml` - Assigns `@android:style/Theme.Material.NoActionBar` to MainActivity only.

## Decisions Made

- Used the framework-provided Material no-action-bar theme at the activity boundary; no AppCompat dependency, XML Material theme, activity code, or Compose app-bar change was needed.
- Kept the planned runtime oracle because it is compatible with ComponentActivity on API 36.

## Deviations from Plan

None - plan executed exactly as written.

## Issues Encountered

None. The RED test failed on the expected `windowActionBar` assertion before the manifest change.

## Verification

- `./gradlew :app:connectedDebugAndroidTest -Pandroid.testInstrumentationRunnerArguments.class=io.github.ole.todo.ui.MainActivityWindowChromeTest` - PASS (2 tests, API 36 emulator)
- `./gradlew :app:assembleDebug` - PASS
- `git diff --check` - PASS

## Known Stubs

None.

## User Setup Required

None.

## Self-Check: PASSED

- Created and modified files exist.
- Task commits `213d9c7` and `fc1610e` exist in git history.
- No unexpected tracked-file deletions occurred.

---
*Quick task: 260723-k0o*
*Completed: 2026-07-23*
