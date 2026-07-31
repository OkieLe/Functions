---
phase: 17-explorer-adoption-seam-release-validation
plan: 01
subsystem: testing
tags: [android, kotlin, app-function-sdk, robolectric, diagnostics, documentation]
requires:
  - phase: 16-runtime-policy-filtered-viewports
    provides: Public diagnostics configuration and typed cursor history contracts.
provides:
  - A test-only Android host fixture proving the public discovery-to-history adoption flow.
  - A future-host guide defining host-owned selection, invocation, diagnostics, and pagination behavior.
affects: [17-02, explorer-adoption, release-validation]
tech-stack:
  added: []
  patterns: [Public-only host fixture, host-owned explicit invocation protocol]
key-files:
  created:
    - agent-sdk-host-fixture/build.gradle.kts
    - agent-sdk-host-fixture/src/test/kotlin/io/github/ole/agentsdk/hostfixture/PublicHostFlowTest.kt
    - docs/agent-sdk-explorer-adoption.md
  modified:
    - settings.gradle.kts
key-decisions:
  - "Keep the adoption seam as a public-only fixture and guide, without a new adapter or Explorer dependency."
  - "Require the host to own explicit descriptor choice, confirmation, one invocation, diagnostics policy, and cursor state."
patterns-established:
  - "Future hosts select only an exact descriptor from the successful snapshot and invoke once after accepted preflight."
  - "Invalid diagnostic cursors restart only under unchanged filters with an empty cursor."
requirements-completed: [SDKE-01, SDKE-02]
coverage:
  - id: D1
    description: Public-only host discovery, explicit selection, preflight, one invocation, diagnostics policy, and typed history protocol.
    requirement: SDKE-01
    verification:
      - kind: unit
        ref: "./gradlew :agent-sdk-host-fixture:testDebugUnitTest --tests 'io.github.ole.agentsdk.hostfixture.PublicHostFlowTest'"
        status: pass
    human_judgment: false
  - id: D2
    description: Future-host adoption guide with closed result branches and deferred Explorer boundary.
    requirement: SDKE-02
    verification:
      - kind: other
        ref: "test -s docs/agent-sdk-explorer-adoption.md"
        status: pass
    human_judgment: false
duration: 10min
completed: 2026-07-31
status: complete
---

# Phase 17 Plan 01: Public SDK Host Adoption Summary

**A public-only Android host fixture and adoption guide now define explicit discovery, selection, one invocation, diagnostics, and typed history pagination for future Explorer owners.**

## Performance

- **Duration:** 10 min
- **Started:** 2026-07-31T08:09:48Z
- **Completed:** 2026-07-31T08:19:15Z
- **Tasks:** 2/2
- **Files modified:** 4

## Accomplishments

- Added a unit-test-only Android host fixture with test-scoped SDK dependencies and no product, UI, persistence, or device-test source.
- Proved discovery through explicit host selection, confirmation-time preflight, exactly one invocation, all terminal outcome families, diagnostics policy, and cursor restart behavior.
- Published a Kotlin-style future-host guide that keeps presentation and state outside the SDK and makes deferred Explorer integration explicit.

## Task Commits

1. **Task 1: Establish a public-only host-fixture discovery-to-history path** - `3ea4733` (test), `713cfa2` (feat)
2. **Task 2: Publish the future Explorer adoption guide** - `92ffb3a` (docs)

## Files Created/Modified

- `settings.gradle.kts` - Includes the isolated host-fixture module.
- `agent-sdk-host-fixture/build.gradle.kts` - Defines the Android-library test fixture and test-scoped SDK dependencies.
- `agent-sdk-host-fixture/src/test/kotlin/io/github/ole/agentsdk/hostfixture/PublicHostFlowTest.kt` - Public-API-only host protocol regression.
- `docs/agent-sdk-explorer-adoption.md` - Complete future-host pseudocode and ownership guidance.

## Decisions Made

- Kept the fixture and guide strictly on exported SDK API types; no internal discovery, dispatch, Room, Explorer, Todo, Compose, or persistence authority is used.
- Kept invocation user-driven and single-attempt: no automatic selection, retry, replay, batching, or fallback targeting.
- Kept diagnostics capture disabled by default and restricted cursor recovery to an unchanged-filter empty-cursor restart.

## Deviations from Plan

None - plan executed exactly as written.

## Issues Encountered

- The initial sandboxed Gradle run could not create a shared-cache lock; the same planned test passed when run with the required cache access.

## User Setup Required

None - no external service configuration required.

## Next Phase Readiness

- Plan 17-02 can add the planned hostile-fixture and real-tree boundary regressions.
- No Explorer migration, public adapter, or product integration was introduced by this plan.

## Self-Check: PASSED

- Confirmed all four plan artifacts exist.
- Confirmed task commits `3ea4733`, `713cfa2`, and `92ffb3a` exist in Git history.

---
*Phase: 17-explorer-adoption-seam-release-validation*
*Completed: 2026-07-31*
