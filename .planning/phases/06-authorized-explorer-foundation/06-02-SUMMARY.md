---
phase: 06-authorized-explorer-foundation
plan: "02"
subsystem: platform
tags: [android, appfunctions, package-visibility, permissions, tdd]

requires:
  - phase: 06-authorized-explorer-foundation
    provides: Independent Explorer Android application and scoped App Function service query
provides:
  - Immutable six-stage readiness snapshot with bounded diagnostic evidence
  - Explorer-owned Android identity and AndroidX App Functions gateway seams
  - Ordered fail-closed readiness orchestration with exhaustive SDK 36 tests
affects: [06-03-readiness-dashboard, 06-05-smoke-execution, AOSP-03]

tech-stack:
  added: []
  patterns:
    - Ordered prerequisite probes with causal blocked states
    - Preview AndroidX APIs isolated behind an Explorer-owned gateway
    - Fixed local failure categories without raw cross-package error content

key-files:
  created:
    - explorer/src/main/java/io/github/ole/funcexplorer/readiness/ReadinessModels.kt
    - explorer/src/main/java/io/github/ole/funcexplorer/platform/AppFunctionGateway.kt
    - explorer/src/main/java/io/github/ole/funcexplorer/platform/AndroidIdentityGateway.kt
    - explorer/src/main/java/io/github/ole/funcexplorer/platform/ReadinessRepository.kt
    - explorer/src/test/java/io/github/ole/funcexplorer/platform/ReadinessRepositoryTest.kt
  modified: []

key-decisions:
  - "Treat AndroidX AppFunctionManager nullability, not API level alone, as the support authority."
  - "Represent a failed canPackageQuery probe as not found or filtered because Android does not distinguish those causes."
  - "Keep host readiness evidence explicitly non-authoritative for product placement, grants, installed visibility, indexing, or Binder execution under D-17."

patterns-established:
  - "Fail-closed readiness: SUPPORT → EXECUTION_PERMISSION → SERVICE_QUERY → FIXTURE_VISIBILITY → TARGETED_METADATA → ENABLED_STATE."
  - "Bounded failure mapping: platform exceptions become fixed local evidence and never expose provider messages."

requirements-completed: [AOSP-03]

coverage:
  - id: D1
    description: "Six independently observable readiness gates short-circuit unsafe downstream probes and retain a result for every stage."
    requirement: AOSP-03
    verification:
      - kind: unit
        ref: "explorer/src/test/java/io/github/ole/funcexplorer/platform/ReadinessRepositoryTest.kt"
        status: pass
    human_judgment: false
  - id: D2
    description: "Android identity evidence distinguishes package/API/build, permission grant, scoped service packages, and current-user fixture visibility."
    requirement: AOSP-03
    verification:
      - kind: unit
        ref: "explorer/src/test/java/io/github/ole/funcexplorer/platform/ReadinessRepositoryTest.kt#allGatesPassForOnlyTheFixedSmokeFixtureWithBoundedIdentityEvidence"
        status: pass
    human_judgment: false
  - id: D3
    description: "Preview alpha10 search and enabled-state APIs remain isolated from presentation contracts and readiness never executes a function."
    requirement: AOSP-03
    verification:
      - kind: other
        ref: "source-boundary scans plus :explorer:assembleDebug"
        status: pass
    human_judgment: false

duration: 11 min
completed: 2026-07-24
status: complete
---

# Phase 6 Plan 2: Authorized Explorer Foundation Summary

**Fail-closed six-stage Android readiness pipeline with bounded diagnostics and an isolated alpha10 App Functions gateway**

## Performance

- **Duration:** 11 min
- **Started:** 2026-07-24T01:56:34Z
- **Completed:** 2026-07-24T02:07:26Z
- **Tasks:** 1
- **Files modified:** 5

## Accomplishments

- Separated manager support, execution permission, scoped service visibility, known-fixture visibility, targeted metadata, and enabled state into deterministic ordered gates.
- Preserved actionable evidence for all six stages while preventing metadata and enabled probes after any failed prerequisite.
- Isolated AndroidX alpha10 search/enabled APIs behind an Explorer-owned adapter and normalized platform exceptions without raw provider content.

## Task Commits

The TDD task was committed atomically:

1. **Task 1 RED: Add failing readiness pipeline contract** - `46a4123` (test)
2. **Task 1 GREEN: Implement fail-closed readiness pipeline** - `dde97bd` (feat)

## Files Created/Modified

- `explorer/src/main/java/io/github/ole/funcexplorer/readiness/ReadinessModels.kt` - Defines immutable stages, statuses, failures, probes, and complete snapshots.
- `explorer/src/main/java/io/github/ole/funcexplorer/platform/AppFunctionGateway.kt` - Owns the alpha10 manager, targeted search, and cross-package enabled-state adapter.
- `explorer/src/main/java/io/github/ole/funcexplorer/platform/AndroidIdentityGateway.kt` - Captures package/API/build identity, permission state, scoped services, and honest fixture visibility.
- `explorer/src/main/java/io/github/ole/funcexplorer/platform/ReadinessRepository.kt` - Orchestrates ordered fail-closed probes and causal blocked results.
- `explorer/src/test/java/io/github/ole/funcexplorer/platform/ReadinessRepositoryTest.kt` - Proves every failure class, exact call order, short-circuiting, bounded exceptions, and no execution.

## Decisions Made

- AndroidX manager nullability is the support gate; SDK 36 alone is not treated as proof of App Functions availability.
- `NameNotFoundException` and a false `canPackageQuery` result share the honest local state `NOT_FOUND_OR_FILTERED`.
- The readiness layer targets only the fixed verification fixture. General discovery and arbitrary execution remain outside Phase 6.
- D-17 remains binding: the passing host suite proves local policy and build integrity only, not product placement, restricted grants, installed package visibility, metadata indexing, or Binder behavior.

## Deviations from Plan

None - plan executed exactly as written.

## Issues Encountered

- The managed sandbox could not write the shared Gradle wrapper cache; approved Gradle execution outside the sandbox completed the RED and GREEN cycles.

## Known Stubs

None. Nullable identity fields represent probes that have not safely run after a failed prerequisite; they do not feed placeholder UI data.

## TDD Gate Compliance

- RED commit `46a4123` failed during test compilation because the production readiness contracts and orchestration were absent.
- GREEN commit `dde97bd` made the nine-case SDK 36 readiness suite, the full Explorer unit suite, and `:explorer:assembleDebug` pass.
- No refactor commit was necessary.

## User Setup Required

None - no external service configuration required.

## Next Phase Readiness

- Plan 06-03 can render every stage from one immutable `ReadinessSnapshot` and expose the fixed smoke route only when `isReady` is true.
- Plan 06-05 can extend the isolated gateway with fixed execution without leaking preview types into presentation code.
- Installed-product acceptance remains deferred to the D-17 clean-image sequence.

## Self-Check: PASSED

- All five created implementation/test files exist.
- Commits `46a4123` and `dde97bd` exist in repository history.
- The focused readiness suite, full Explorer unit suite, and debug assembly pass.
- Readiness models contain no App Functions imports, and `ReadinessRepository` contains no execution call.

---
*Phase: 06-authorized-explorer-foundation*
*Completed: 2026-07-24*
