---
phase: 07-provider-neutral-function-catalog
plan: "03"
subsystem: catalog
tags: [kotlin, stateflow, coroutines, filtering, snapshot-diff]

requires:
  - phase: 07-provider-neutral-function-catalog
    plan: "01"
    provides: Provider-neutral immutable catalog values and complete normalized equality
  - phase: 07-provider-neutral-function-catalog
    plan: "02"
    provides: Bounded catalog load results and deterministic snapshots
provides:
  - Immediate edge-trimmed literal filtering over the current snapshot
  - Stable-key complete-value catalog diffs
  - One-load automatic discovery with explicit snapshot-preserving refresh and retry
  - Closed loading, ready, stale, empty, no-match, and bounded failure state distinctions
affects: [07-04-catalog-ui, 07-05-production-wiring, 08-metadata-driven-forms]

tech-stack:
  added: []
  patterns:
    - Pure gateway-free projection and diff reducer
    - Immutable StateFlow with refresh generation authority
    - Current-snapshot detail lookup by FunctionKey

key-files:
  created:
    - explorer/src/main/java/io/github/ole/funcexplorer/catalog/CatalogReducer.kt
    - explorer/src/main/java/io/github/ole/funcexplorer/catalog/CatalogViewModel.kt
    - explorer/src/test/java/io/github/ole/funcexplorer/catalog/CatalogReducerTest.kt
    - explorer/src/test/java/io/github/ole/funcexplorer/catalog/CatalogViewModelTest.kt
  modified: []

key-decisions:
  - "Retain the developer's exact query text in UI state while trimming only the local matching needle."
  - "Represent empty and no-match as derived successful projections rather than failures."
  - "Combine coroutine cancellation with a monotonic load generation so even a cancellation-suppressing loader cannot publish stale authority."
  - "Resolve details from the current snapshot on every lookup so removed functions become bounded NotPresent results."

patterns-established:
  - "Local catalog events: query, clear, collapse, and detail lookup never hold or invoke a repository or platform gateway."
  - "Refresh authority: rows and query remain visible during refresh; success atomically replaces snapshot plus diff, and failure annotates the last-good Ready state."

requirements-completed: [DISC-02, DISC-03, DISC-05]

coverage:
  - id: D1
    description: "Filtering is immediate, literal, case-insensitive, edge-trimmed, local-only, group-aware, and distinguishes no-match from successful empty."
    requirement: DISC-02
    verification:
      - kind: unit
        ref: "./gradlew :explorer:testDebugUnitTest --tests '*CatalogReducerTest'"
        status: pass
    human_judgment: false
  - id: D2
    description: "Automatic initial load and explicit refresh/retry preserve the last-good snapshot, atomically publish diffs, and reject superseded completions."
    requirement: DISC-03
    verification:
      - kind: unit
        ref: "./gradlew :explorer:testDebugUnitTest --tests '*CatalogViewModelTest'"
        status: pass
    human_judgment: false
  - id: D3
    description: "Loading, successful empty, no-match, stale snapshot, and four bounded initial failure categories remain distinct."
    requirement: DISC-05
    verification:
      - kind: integration
        ref: "./gradlew :explorer:testDebugUnitTest :explorer:compileDebugAndroidTestKotlin :explorer:assembleDebug"
        status: pass
    human_judgment: false

duration: 5 min
completed: 2026-07-24
status: complete
---

# Phase 07 Plan 03: Deterministic Catalog State Summary

**A pure literal filter/diff reducer and cancellation-safe immutable ViewModel now keep the last authoritative catalog browsable while explicit refreshes replace it atomically.**

## Performance

- **Duration:** 5 min
- **Started:** 2026-07-24T08:36:28Z
- **Completed:** 2026-07-24T08:41:22Z
- **Tasks:** 2
- **Files modified:** 4

## Accomplishments

- Added gateway-free filtering across application label, package name, function ID, and advertised description with exact edge-trim, case-insensitive literal semantics.
- Preserved manual collapse outside filtering, forced matching groups expanded, and separated populated no-match from successful empty catalog projections.
- Added complete normalized value diffs keyed by package/function identity, including label-only and enabled-only updates.
- Added one automatic load plus explicit refresh/retry transitions that preserve rows and query, retain bounded stale failures, and atomically publish replacement snapshots with diffs.
- Added cancellation propagation, monotonic supersession authority, and current-snapshot detail lookup that cannot expose removed metadata.

## Task Commits

Each task was committed atomically:

1. **Task 1: Implement the local filter and stable-key diff contract** - `1260237` (feat)
2. **Task 2: Implement automatic-load and explicit-refresh state transitions** - `67d7450` (feat)

## Files Created/Modified

- `explorer/src/main/java/io/github/ole/funcexplorer/catalog/CatalogReducer.kt` - Pure projection and stable-key diff operations.
- `explorer/src/main/java/io/github/ole/funcexplorer/catalog/CatalogViewModel.kt` - Immutable automatic-load and explicit-refresh state machine.
- `explorer/src/test/java/io/github/ole/funcexplorer/catalog/CatalogReducerTest.kt` - Literal filtering, projection, empty/no-match, and diff matrix.
- `explorer/src/test/java/io/github/ole/funcexplorer/catalog/CatalogViewModelTest.kt` - Load authority, refresh, stale, failure, detail, cancellation, and supersession tests.

## Decisions Made

- Preserve raw query text for presentation while using only its edge-trimmed value as the matching needle; internal whitespace and metacharacters remain literal.
- Keep successful empty and no-match as derived `Ready` projections so neither can masquerade as a platform failure.
- Guard refresh publication with both structured coroutine cancellation and a generation number, because cancellation alone cannot prevent a non-cooperative loader from returning.
- Resolve details against the current snapshot by stable key rather than retaining a stale function value.

## Deviations from Plan

None - plan executed exactly as written.

## Issues Encountered

None.

## User Setup Required

None - no external service configuration required.

## Next Phase Readiness

- Plan 07-04 can render grouped applications directly from `CatalogProjection` and distinguish every required state from `CatalogContent`.
- Plan 07-05 can route only `FunctionKey` and resolve it through `CatalogViewModel.detail`.
- No installed visibility, metadata, enabled-state, device, emulator, ADB, AOSP, deployment, or Binder behavior was exercised or claimed.

## Known Stubs

None. Empty query, nullable stale/diff values, and an absent load job are intentional closed-state defaults rather than unwired presentation data.

## Self-Check: PASSED

- All four created files exist.
- Task commits `1260237` and `67d7450` exist.
- Focused reducer and ViewModel suites pass.
- Full Explorer JVM tests, Android-test Kotlin compilation, and debug assembly pass.
- Source inspection confirms the reducer has no repository, gateway, AndroidX, coroutine, or platform dependency.
- Source inspection confirms no broad visibility, provider-specific identity, background observer, polling, execution path, or new network/file/schema trust surface.
- No device, emulator, ADB, AOSP, deployment, or installed verification was performed.

---
*Phase: 07-provider-neutral-function-catalog*
*Completed: 2026-07-24*
