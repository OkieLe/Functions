---
phase: 04-discover-and-diagnose
plan: "04"
subsystem: ui
tags: [compose, material3, room-flow, diagnostics, clipboard, localized-time]
requires:
  - phase: 04-discover-and-diagnose
    plan: "03"
    provides: durable newest-first invocation aggregates that survive migration and reopen
provides:
  - Deterministic localized row and detail presentation for all six invocation shapes
  - Dedicated reactive History destination with accessible success and failure rows
  - Complete invocation detail sheets with independently copyable stable Todo IDs
  - Closed Todo-to-Diagnostics navigation with Up and system-back behavior
affects: [04-contract-reference, 05-installed-agent-verification, diagnostics-ui]
tech-stack:
  added: []
  patterns: [activity-owned closed destination state, one screen-level time refresh, complete structured audit presentation]
key-files:
  created:
    - app/src/main/java/io/github/ole/todo/ui/TodoApp.kt
    - app/src/main/java/io/github/ole/todo/ui/DiagnosticsViewModel.kt
    - app/src/main/java/io/github/ole/todo/ui/DiagnosticsScreen.kt
    - app/src/main/java/io/github/ole/todo/ui/InvocationDetailSheet.kt
    - app/src/test/java/io/github/ole/todo/ui/InvocationPresentationTest.kt
  modified:
    - app/src/main/java/io/github/ole/todo/ui/MainActivity.kt
    - app/src/main/java/io/github/ole/todo/ui/TodoScreen.kt
    - app/src/main/res/values/strings.xml
key-decisions:
  - "Use Android ICU relative-time formatting and a localized exact formatter with injected locale, zone, and now for deterministic tests."
  - "Keep navigation as an activity-owned closed Todo/Diagnostics state and recreate Diagnostics on entry so History is always selected."
  - "Render every persisted input and outcome field directly, deriving only the collapsed row summary from exact structured values."
patterns-established:
  - "Diagnostics presentation: map durable records once per repository emission or coarse screen refresh, never with a timer per row."
  - "Stable ID detail: every input or returned Todo ID is full, monospaced, and has its own clipboard control."
requirements-completed: [DIAG-04, DIAG-05]
coverage:
  - id: D1
    description: "All six invocation types map to deterministic exact-input summaries, localized times, explicit status roles, and complete ordered outcomes."
    requirement: DIAG-05
    verification:
      - kind: unit
        ref: "app/src/test/java/io/github/ole/todo/ui/InvocationPresentationTest.kt"
        status: pass
    human_judgment: false
  - id: D2
    description: "History visibly renders newest-first success and failure rows and opens complete structured details with copyable IDs."
    requirement: DIAG-04
    verification:
      - kind: other
        ref: "./gradlew :app:compileDebugAndroidTestKotlin :app:assembleDebug"
        status: pass
    human_judgment: true
    rationale: "Visual hierarchy, scrolling at large fonts, and clipboard interaction require device UAT; the connected Compose journey is owned by Plan 04-05."
  - id: D3
    description: "The Todo app-bar action opens Diagnostics on History and both Up and system back return to Todos."
    requirement: DIAG-04
    verification:
      - kind: other
        ref: "./gradlew :app:testDebugUnitTest :app:compileDebugAndroidTestKotlin :app:assembleDebug"
        status: pass
    human_judgment: true
    rationale: "Back-stack interaction and fresh-entry tab state require the connected UI verification added in Plan 04-05."
duration: 50 min
completed: 2026-07-22
status: complete
---

# Phase 4 Plan 4: History Diagnostics UI Summary

**A dedicated reactive History destination now turns durable App Function audits into localized, accessible rows and complete copyable invocation evidence.**

## Performance

- **Duration:** 50 min
- **Started:** 2026-07-22T04:31:59Z
- **Completed:** 2026-07-22T05:22:14Z
- **Tasks:** 3
- **Files modified:** 8

## Accomplishments

- Added deterministic presentation for all six exact-input shapes, localized relative and exact timestamps, explicit success/failure roles, complete result snapshots, and typed errors.
- Built a centered, lazy newest-first History screen with the exact empty message, authorized-Agent guidance, semantic status treatment, and complete scrollable detail sheets.
- Added an accessible Todo app-bar action and closed two-destination shell whose Up and system-back paths return to Todos and whose fresh Diagnostics entries start on History.

## Task Commits

1. **Task 1: Specify deterministic invocation presentation (RED)** - `ab73d44` (test)
2. **Task 1: Implement deterministic invocation presentation (GREEN)** - `8e67ae6` (feat)
3. **Task 2: Render accessible History and complete invocation details** - `65efea5` (feat)
4. **Task 3: Wire the dedicated Diagnostics destination** - `00ea2dc` (feat)

## Files Created/Modified

- `DiagnosticsViewModel.kt` - Observes newest-first Room history and maps it with injected time, locale, and zone context.
- `DiagnosticsScreen.kt` - Provides History/Contract tabs, empty state, stable-key rows, coarse time refresh, and detail selection.
- `InvocationDetailSheet.kt` - Renders exact labeled inputs, complete results or typed failures, and a Copy button for every stable ID.
- `TodoApp.kt` - Owns the closed Todo and Diagnostics destinations plus system-back handling.
- `MainActivity.kt` - Constructs both application-lifetime repository-backed ViewModels.
- `TodoScreen.kt` - Adds the accessible 48dp Diagnostics app-bar action.
- `strings.xml` - Defines diagnostics navigation, empty, and structured detail copy.
- `InvocationPresentationTest.kt` - Covers all six summaries, time thresholds, statuses, ordered results, errors, and stable identity.

## Decisions Made

- Used Android ICU for platform-localized relative wording while keeping a fixed locale, zone, and current time injectable for reliable tests.
- Kept exact inputs and returned values as presentation data; only collapsed summaries are derived, so details never depend on lossy text.
- Kept the two-destination shell local instead of adding Navigation Compose, matching the fixed small graph and fresh-History-entry contract.

## Deviations from Plan

None - plan executed exactly as written.

## Issues Encountered

- Android's current US locale data places a narrow no-break space before the AM/PM marker; the exact-time assertion was aligned with the platform-localized output.

## Known Stubs

- `DiagnosticsScreen.kt` accepts an empty default `contractContent` slot. This is intentional and does not block the History goal; Plan 04-05 supplies the shared six-function Contract reference and connected UI tests.

## TDD Gate Compliance

- RED: `ab73d44` added the presentation specification and failed compilation on the absent formatter and presentation types.
- GREEN: `8e67ae6` implemented deterministic mapping and the focused six-test suite passed.
- Task 2 rendered directly from the Task 1 tested presentation contract; its focused unit suite and Android-test compilation both passed.

## Threat Surface

- Invocation details remain reachable only through the non-exported in-app destination; no deep link, share, export, history-clear, or retention surface was added.
- Success/failure is derived from the closed persisted status and displayed with an icon, literal label, semantic color, and accessibility description.
- The history uses stable-key lazy rows and one coarse screen-level time refresh rather than per-row jobs.

## User Setup Required

None - no external service configuration required.

## Next Phase Readiness

- Plan 04-05 can provide the shared contract cards through the existing Contract slot and add connected navigation/history/detail/copy verification.
- The debug unit suite, Android-test compilation, and APK assembly pass; final visual and clipboard UAT remains intentionally routed to device verification.

## Self-Check: PASSED

- All five created files and all three modified files exist.
- Commits `ab73d44`, `8e67ae6`, `65efea5`, and `00ea2dc` exist with no tracked deletions.
- Focused presentation tests, the full debug unit suite, Android-test compilation, debug assembly, and `git diff --check` passed.
- Stub and threat scans found only the intentional Plan 04-05 Contract content slot and no unexpected exported surface.

---
*Phase: 04-discover-and-diagnose*
*Completed: 2026-07-22*
