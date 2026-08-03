---
phase: 19-exact-invocation-reliability
plan: "01"
subsystem: android-invocation
tags: [kotlin, coroutines, cancellation, app-functions, diagnostics]
requires:
  - phase: 19-00
    provides: stable-field-only API-37 invocation evidence
provides:
  - bridge-owned cancellation signal propagation with a first-terminal-wins diagnostic record
  - portable cancellation outcomes and post-dispatch diagnostic correlation IDs
affects: [19-02, AndroidInvocationBridge, PreparedInvocation]
tech-stack:
  added: []
  patterns: ["Bridge-owned cancellation signal", "first-terminal-wins observation", "correlated post-dispatch outcomes"]
key-files:
  created: []
  modified:
    - agent-sdk-api/src/main/kotlin/io/github/ole/agentsdk/api/InvocationModels.kt
    - agent-sdk-android/src/main/kotlin/io/github/ole/agentsdk/android/internal/AndroidInvocationBridge.kt
    - agent-sdk-api/api/agent-sdk-api.api
key-decisions:
  - "Cancelled callers observe CancellationException while the bridge records a private terminal cancellation outcome."
  - "Every post-dispatch terminal outcome owns the correlation ID used by its diagnostic record."
patterns-established:
  - "Select the terminal outcome before fail-open observer work, and share its correlation ID with diagnostics."
requirements-completed: [RUN-02, RUN-03, RUN-04]
coverage:
  - id: D1
    description: Host cancellation cancels the sole Android signal and records exactly one terminal outcome.
    requirement: RUN-02
    verification:
      - kind: unit
        ref: "./gradlew :agent-sdk-android:testDebugUnitTest --tests 'io.github.ole.agentsdk.android.AndroidInvocationNoRetryTest'"
        status: pass
    human_judgment: false
  - id: D2
    description: Portable cancellation and correlated outcome catalog round-trips without Android control types.
    requirement: RUN-03
    verification:
      - kind: unit
        ref: "./gradlew :agent-sdk-api:test --tests 'io.github.ole.agentsdk.api.InvocationModelsTest' --tests 'io.github.ole.agentsdk.api.ApiBoundaryTest'"
        status: pass
    human_judgment: false
  - id: D3
    description: The public ABI records the new closed outcome contract.
    requirement: RUN-04
    verification:
      - kind: unit
        ref: "./gradlew :agent-sdk-api:checkLegacyAbi"
        status: pass
    human_judgment: false
duration: 24min
completed: 2026-08-03
status: complete
---

# Phase 19 Plan 01: Cancellation Terminal Reliability Summary

**Host cancellation now cancels the private Android signal while diagnostics retain one correlated first-terminal outcome without exposing Android transport controls.**

## Performance

- **Duration:** 24 min
- **Completed:** 2026-08-03T07:20:06Z
- **Tasks:** 2/2
- **Files modified:** 9

## Accomplishments

- Added Android-free before/after-dispatch cancellation outcomes and correlation IDs for every post-dispatch result.
- Made the Android bridge cancel its sole `CancellationSignal`, choose one terminal result, and keep observer errors fail-open.
- Locked the portable serialization, API boundary, no-retry race, and ABI contracts with focused tests.

## Task Commits

1. **Task 1: Record one terminal result while propagating staged host cancellation** - `0e316bb` (test), `97d2013` (feat)
2. **Task 2: Lock portable serializability and the private seam boundary** - `590ca5f` (test)
3. **ABI baseline correction** - `2d770ed` (fix)

## Files Created/Modified

- `agent-sdk-api/src/main/kotlin/io/github/ole/agentsdk/api/InvocationModels.kt` - closed cancellation outcomes and correlation fields.
- `agent-sdk-api/src/main/kotlin/io/github/ole/agentsdk/api/DiagnosticModels.kt` - exhaustive diagnostic categories.
- `agent-sdk-android/src/main/kotlin/io/github/ole/agentsdk/android/internal/AndroidInvocationBridge.kt` - cancellation propagation and terminal winner.
- `agent-sdk-android/src/test/kotlin/io/github/ole/agentsdk/android/AndroidInvocationNoRetryTest.kt` - cancellation/race correlation coverage.
- `agent-sdk-api/src/test/kotlin/io/github/ole/agentsdk/api/InvocationModelsTest.kt` - portable serialization coverage.
- `agent-sdk-api/src/test/kotlin/io/github/ole/agentsdk/api/ApiBoundaryTest.kt` - no public Android-control seam assertions.
- `agent-sdk-api/api/agent-sdk-api.api` - checked-in ABI baseline.

## Decisions Made

- Preserve D-16: cancelling the host suspension throws `CancellationException`; no closed result is promised to that caller.
- Treat a synchronous exception after the bridge dispatch boundary as uncertain-after-dispatch, never as safely retryable.

## Deviations from Plan

### Auto-fixed Issues

**1. [Rule 1 - Bug] Updated the obsolete synchronous-fault classification test.**
- **Found during:** Task 1
- **Issue:** A legacy test called an already-attempted platform execution a pre-dispatch system failure.
- **Fix:** Asserted the required correlated `POST_DISPATCH_EXCEPTION` uncertainty instead.
- **Files modified:** `agent-sdk-android/src/test/kotlin/io/github/ole/agentsdk/android/AndroidInvocationBridgeTest.kt`
- **Verification:** `./gradlew :agent-sdk-android:testDebugUnitTest`
- **Committed in:** `0e316bb`, `97d2013`

**2. [Rule 3 - Blocking] Updated the checked-in API ABI declaration.**
- **Found during:** Task 2 verification
- **Issue:** `checkLegacyAbi` rejected the intentional public cancellation/correlation contract expansion.
- **Fix:** Regenerated the existing legacy ABI baseline and re-ran its check.
- **Files modified:** `agent-sdk-api/api/agent-sdk-api.api`
- **Verification:** `./gradlew :agent-sdk-api:checkLegacyAbi`
- **Committed in:** `2d770ed`

**Total deviations:** 2 auto-fixed (1 Rule 1, 1 Rule 3). No scope expansion beyond the public contract and directly affected verification.

## Known Stubs

None.

## Next Phase Readiness

The bridge exposes correlated, one-shot cancellation semantics for the staleness work in Plans 19-02 and 19-03.

## Self-Check: PASSED

- Verified all listed commits exist and all implementation/test files are present.
