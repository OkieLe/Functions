---
phase: 04-discover-and-diagnose
plan: "05"
subsystem: ui
tags: [compose, material3, appfunctions-contract, connected-tests, accessibility]
requires:
  - phase: 04-discover-and-diagnose
    plan: "01"
    provides: authoritative six-function catalog and generated-metadata parity gate
  - phase: 04-discover-and-diagnose
    plan: "04"
    provides: navigable reactive History destination and complete invocation details
provides:
  - History and Contract tabs with fresh History selection on every Diagnostics entry
  - Six expandable cards rendered directly from the authoritative App Functions catalog
  - Connected acceptance proof for navigation, history, details, copy, accessibility, and contract expansion
affects: [05-installed-agent-verification, diagnostics-ui, contract-uat]
tech-stack:
  added: []
  patterns: [shared-descriptor UI rendering, bounded scrollable contract reference, stable Compose acceptance tags]
key-files:
  created:
    - app/src/main/java/io/github/ole/todo/ui/ContractReference.kt
    - app/src/androidTest/java/io/github/ole/todo/ui/DiagnosticsScreenTest.kt
  modified:
    - app/src/main/java/io/github/ole/todo/ui/DiagnosticsScreen.kt
    - app/src/main/res/values/strings.xml
key-decisions:
  - "Render Contract cards directly from TodoFunctionContract.functions and localize only presentation headings, so Agent-visible semantics retain one source of truth."
  - "Keep six bounded cards in one scrollable column with entry-local expansion state and stable semantics tags for complete connected proof."
patterns-established:
  - "Contract presentation: structural headings are resources, while purpose, signature, fields, errors, rules, and examples come directly from the shared descriptor."
  - "Connected diagnostics acceptance: verify merged interactive cards through stable outer tags and descriptor details through the unmerged semantics tree."
requirements-completed: [DIAG-04, DIAG-05, DIAG-07]
coverage:
  - id: D1
    description: "Todo navigation, Up, system back, and repeated Diagnostics entry always select History with the exact no-sample empty state."
    requirement: DIAG-04
    verification:
      - kind: automated_ui
        ref: "app/src/androidTest/java/io/github/ole/todo/ui/DiagnosticsScreenTest.kt#todoActionUpSystemBackAndReentryAlwaysStartOnExactEmptyHistory"
        status: pass
    human_judgment: false
  - id: D2
    description: "Newest-first success and failure rows open complete results or typed errors and independently copy full stable IDs."
    requirement: DIAG-05
    verification:
      - kind: automated_ui
        ref: "app/src/androidTest/java/io/github/ole/todo/ui/DiagnosticsScreenTest.kt#newestFirstRowsExposeStatusCompleteDetailsErrorsAndIndependentCopy"
        status: pass
    human_judgment: false
  - id: D3
    description: "Exactly six collapsed Contract cards expand to every shared signature, ordered parameter, result field, typed error, rule, valid input, and abbreviated success result."
    requirement: DIAG-07
    verification:
      - kind: automated_ui
        ref: "app/src/androidTest/java/io/github/ole/todo/ui/DiagnosticsScreenTest.kt#contractRendersExactlySixCollapsedSharedDescriptorsAndCompleteExpansions"
        status: pass
      - kind: integration
        ref: "app/src/test/java/io/github/ole/todo/appfunctions/TodoContractMetadataTest.kt"
        status: pass
    human_judgment: false
  - id: D4
    description: "History and Contract remain visually scannable and scroll-safe under real device font and display settings."
    requirement: DIAG-07
    verification:
      - kind: automated_ui
        ref: "./gradlew :app:connectedDebugAndroidTest"
        status: pass
    human_judgment: true
    rationale: "Final visual hierarchy and large-font scanning require device judgment even though scrolling and semantics are exercised automatically."
duration: 11 min
completed: 2026-07-22
status: complete
---

# Phase 4 Plan 5: Shared Contract Diagnostics Summary

**Diagnostics now combines persistent invocation evidence with a scrollable six-function reference rendered directly from the same catalog advertised to Agents.**

## Performance

- **Duration:** 11 min
- **Started:** 2026-07-22T05:26:09Z
- **Completed:** 2026-07-22T05:36:54Z
- **Tasks:** 2
- **Files modified:** 4

## Accomplishments

- Completed the History/Contract destination with entry-local History selection and six expandable catalog-driven cards.
- Rendered every signature, ordered parameter, result field, typed error, rule, valid input, and abbreviated success example without duplicating Agent-visible semantics.
- Added connected API 36 acceptance for navigation/re-entry, exact empty state, newest-first statuses, complete details, independent clipboard actions, and every Contract expansion.

## Task Commits

Each task was committed atomically:

1. **Task 1: Establish failing connected Diagnostics acceptance proof** - `803303b` (test, RED)
2. **Task 2: Render the shared contract and close the Diagnostics journey** - `4ca3d1e` (feat, GREEN)

## Files Created/Modified

- `app/src/main/java/io/github/ole/todo/ui/ContractReference.kt` - Scrollable six-card reference whose semantic content comes directly from the shared catalog.
- `app/src/main/java/io/github/ole/todo/ui/DiagnosticsScreen.kt` - Makes the shared reference the production Contract tab content while preserving fresh History state.
- `app/src/main/res/values/strings.xml` - Localized structural headings and expansion-state labels.
- `app/src/androidTest/java/io/github/ole/todo/ui/DiagnosticsScreenTest.kt` - Full connected Diagnostics journey and descriptor-by-descriptor contract proof.

## Decisions Made

- Kept Agent-visible prose entirely inside `TodoFunctionContract`; Contract UI resources contain only presentation headings and accessibility state labels.
- Used a bounded vertical scroll container for the fixed six-card inventory so every card remains composed for exact inventory assertions while long expansions remain scrollable.

## Deviations from Plan

None - plan executed exactly as written.

## Issues Encountered

- Material clickable cards merge descendant semantics. The acceptance suite deliberately uses stable card tags in the merged tree and detailed field tags/text in the unmerged tree, matching the actual accessibility structure.

## TDD Gate Compliance

- RED: `803303b` compiled successfully; the navigation and History/detail/copy tests passed while the Contract test failed because no contract cards existed.
- GREEN: `4ca3d1e` supplied the catalog-driven reference; metadata parity and all three connected Diagnostics tests passed.
- REFACTOR: No behavior-neutral follow-up was needed.

## Security and Stub Scan

- Diagnostics remains in-app only; no exported activity, deep link, share, export, clear, retention, network, authentication, or file-access surface was added.
- Contract values are immutable shared descriptors, and the metadata/catalog parity suite remains green.
- No goal-blocking placeholders, TODOs, empty UI data sources, or known stubs remain in the files created or modified by this plan.

## Verification

- `./gradlew :app:compileDebugAndroidTestKotlin` — passed.
- `./gradlew :app:testDebugUnitTest --tests '*TodoContractMetadataTest*'` — passed.
- `./gradlew :app:connectedDebugAndroidTest -Pandroid.testInstrumentationRunnerArguments.class=io.github.ole.todo.ui.DiagnosticsScreenTest` — 3/3 passed on API 36.
- `./gradlew :app:testDebugUnitTest :app:connectedDebugAndroidTest :app:assembleDebug` — full phase gate passed; 33/33 connected tests passed.
- `git diff --check` — passed.

## User Setup Required

None - no external service configuration required.

## Next Phase Readiness

- Phase 4 automated implementation gates are complete; device UAT can inspect real History/Contract visual hierarchy and installed metadata.
- Phase 5 can use the same stable diagnostics tags and shared contract to certify installed cold-start and intended-Agent behavior.

## Self-Check: PASSED

- Both created files and both modified production/resource files exist.
- Commits `803303b` and `4ca3d1e` exist with no tracked deletions.
- Metadata parity, focused connected acceptance, full unit/connected suites, and debug APK assembly pass.
- Stub and threat-surface scans found no incomplete implementation or new external trust boundary.

---
*Phase: 04-discover-and-diagnose*
*Completed: 2026-07-22*
