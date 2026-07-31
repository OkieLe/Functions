---
phase: 17-explorer-adoption-seam-release-validation
plan: 03
subsystem: testing
tags: [android, robolectric, app-functions, host-fixture, documentation]
requires:
  - phase: 17-01
    provides: public-only future-host adoption seam and fixture boundary
  - phase: 17-02
    provides: qualified release validation matrix
provides:
  - API-36 Robolectric proof of configured public client construction
  - Future-host guide construction step tied to the executable proof
affects: [future-host adoption, release validation, agent-sdk-host-fixture]
tech-stack:
  added: []
  patterns:
    - Public factory construction is proven from an isolated API-36 Robolectric fixture.
key-files:
  created:
    - agent-sdk-host-fixture/src/test/kotlin/io/github/ole/agentsdk/hostfixture/SupportedFactoryConstructionTest.kt
  modified:
    - docs/agent-sdk-explorer-adoption.md
key-decisions:
  - "Document and prove only the supported configured public factory; leave discovery, selection, invocation, diagnostics policy, and history host-owned."
  - "Keep concrete construction proof in the test-only fixture and retain SDK-owned connected migration validation."
patterns-established:
  - "A future host starts from AppFunctionSdk.create(context, DiagnosticsConfiguration()) before entering the host-owned workflow."
requirements-completed: [SDKE-01, SDKE-02]
coverage:
  - id: D1
    description: API-36 host fixture constructs the portable client through the configured public Android factory.
    requirement: SDKE-02
    verification:
      - kind: unit
        ref: "./gradlew :agent-sdk-host-fixture:testDebugUnitTest --tests 'io.github.ole.agentsdk.hostfixture.SupportedFactoryConstructionTest'"
        status: pass
      - kind: unit
        ref: "./gradlew :agent-sdk-api:test --tests 'io.github.ole.agentsdk.api.ApiBoundaryTest'"
        status: pass
    human_judgment: false
  - id: D2
    description: Future-host guide places configured public construction before the host-owned workflow.
    requirement: SDKE-01
    verification:
      - kind: other
        ref: "rg -F 'AppFunctionSdk.create(context, DiagnosticsConfiguration())' docs/agent-sdk-explorer-adoption.md"
        status: pass
    human_judgment: false
duration: 11min
completed: 2026-07-31
status: complete
---

# Phase 17 Plan 03: Supported Factory Construction Summary

**API-36 public-factory construction proof and a future-host guide that begins with the configured AppFunctionSdk entry point.**

## Performance

- **Duration:** 11 min
- **Started:** 2026-07-31T17:10:44+08:00
- **Completed:** 2026-07-31T09:21:32Z
- **Tasks:** 2/2
- **Files modified:** 2

## Accomplishments

- Added an isolated API-36 Robolectric regression that constructs the production portable client through `AppFunctionSdk.create(context, DiagnosticsConfiguration())`.
- Added the same supported construction step, complete Kotlin imports, host-ownership explanation, and matrix/test linkage before the existing host-owned guide flow.
- Preserved fixture isolation: no Explorer, Todo, Compose, Room, persistence, product dependency, adapter type, or internal SDK authority was added.

## Task Commits

1. **Task 1: Prove configured public factory construction in the isolated API-36 host** - `7a63793` (test)
2. **Task 2: Put supported construction first in the future-host guide** - `599b379` (docs)

## Files Created/Modified

- `agent-sdk-host-fixture/src/test/kotlin/io/github/ole/agentsdk/hostfixture/SupportedFactoryConstructionTest.kt` - API-36 Robolectric proof for the public configured factory.
- `docs/agent-sdk-explorer-adoption.md` - Supported client construction before the host-owned workflow.

## Verification

- Passed `./gradlew :agent-sdk-host-fixture:testDebugUnitTest --tests 'io.github.ole.agentsdk.hostfixture.SupportedFactoryConstructionTest'`.
- Passed `./gradlew :agent-sdk-api:test --tests 'io.github.ole.agentsdk.api.ApiBoundaryTest'`.
- Passed `./gradlew :agent-sdk-host-fixture:testDebugUnitTest`.
- Confirmed the exact documented construction call with `rg -F 'AppFunctionSdk.create(context, DiagnosticsConfiguration())' docs/agent-sdk-explorer-adoption.md`.
- No API-36 device was attached, so `scripts/verify-phase-17.sh` was not run; connected migration validation remains SDK-owned as planned.

## Decisions Made

- Document and prove only the supported configured public factory; subsequent discovery, descriptor selection, confirmation, one invocation, diagnostics policy, and history remain host-owned.
- Keep factory proof test-only and API-36 Robolectric-based; do not introduce an Explorer migration or a new product adapter.

## Deviations from Plan

None - plan executed exactly as written.

## Issues Encountered

The initial sandboxed Gradle invocation could not create its shared-cache lock. Re-running the planned verification with the necessary shared-cache permission completed successfully; this was an execution-environment permission constraint, not a code issue.

## Known Stubs

None.

## User Setup Required

None - no external service configuration required.

## Next Phase Readiness

The future-host adoption seam now has both an executable supported-construction proof and a guide-first construction path. No API-36 device was available for the optional connected migration verification.

## Self-Check: PASSED

- Confirmed both task artifacts exist and commits `7a63793` and `599b379` are present in git history.
