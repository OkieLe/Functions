---
phase: 23-private-android-reliability
plan: "06"
subsystem: android-sdk
tags: [android, app-functions, authority, invocation, diagnostics, aar-privacy]
requires:
  - phase: 23-05
    provides: staged public API, private authority registry, diagnostic storage boundary
provides:
  - Thin Android composition with substantive authority and invocation owners
  - Generation-owned fail-open diagnostic queue recovery
  - Source-derived private AAR inventory with consumer denial coverage
affects: [phase-26-provider-acceptance, android-sdk]
tech-stack:
  added: []
  patterns: [identity-witness authority, separated admission-and-terminal guards, generation-owned diagnostics]
key-files:
  created: []
  modified:
    - agent-sdk-android/src/main/kotlin/io/github/ole/agentsdk/android/internal/AndroidSdkClientComposition.kt
    - agent-sdk-android/src/main/kotlin/io/github/ole/agentsdk/android/internal/authority/AndroidDiscoverySupport.kt
    - agent-sdk-android/src/main/kotlin/io/github/ole/agentsdk/android/internal/invocation/AndroidInvocationBridge.kt
    - agent-sdk-android/src/main/kotlin/io/github/ole/agentsdk/android/internal/diagnostics/DiagnosticController.kt
    - agent-sdk-android/src/test/kotlin/io/github/ole/agentsdk/android/AndroidAarConsumerCompileTest.kt
key-decisions:
  - "Keep the two public AppFunctionSdk factories unchanged while moving discovery and bridge mechanics behind private focused owners."
  - "Diagnostic append and history failures only affect the matching configuration generation; explicit reconfiguration is the sole recovery boundary."
  - "Derive the AAR denial manifest from private source declarations, including nested diagnostic route/test-seam binary names."
patterns-established:
  - "Composition files wire staged adapters and diagnostics only; Android discovery/recheck and transport algorithms live in authority/invocation packages."
  - "Queued observational work carries configuration ownership so stale failure cannot mutate a recovered route."
requirements-completed: [SDK-03, SDK-04]
coverage:
  - id: D1
    description: "Private authority and invocation owners preserve the staged exact-target and terminal reliability contracts."
    requirement: SDK-04
    verification:
      - kind: unit
        ref: "AndroidInvocationBridgeTest, StagedWorkflowTracerTest, AndroidInvocationNoRetryTest"
        status: pass
    human_judgment: false
  - id: D2
    description: "Recovered diagnostics ignore delayed failures from an earlier configuration generation."
    requirement: SDK-04
    verification:
      - kind: unit
        ref: "DiagnosticControllerTest#delayedOldGenerationAppendFailureDoesNotDisableRecoveredRoute"
        status: pass
    human_judgment: false
  - id: D3
    description: "Release AAR preserves the two-factory facade while denying all private implementation types."
    requirement: SDK-03
    verification:
      - kind: integration
        ref: "AndroidAarConsumerCompileTest and releaseReadinessCheck"
        status: pass
    human_judgment: false
duration: 14m
completed: 2026-08-05
status: complete
---

# Phase 23 Plan 06: Ownership and Privacy Closure Summary

**Substantive Android discovery/recheck and invocation transport ownership with generation-safe fail-open diagnostics and certified private AAR visibility.**

## Performance

- **Duration:** 14m
- **Started:** 2026-08-05T06:53:24Z
- **Completed:** 2026-08-05T07:07:38Z
- **Tasks:** 3/3
- **Files modified:** 9

## Accomplishments

- Moved live Android discovery, metadata normalization, raw witness transfer, and exact recheck into the authority owner; moved bridge transport, cancellation, codecs, terminal arbitration, and outcome mappings into the invocation owner.
- Added generation-tagged diagnostics queue ownership and a deterministic delayed-old-failure/new-history regression.
- Added behavior-aware source ownership checks and recertified all final private declarations through the release AAR consumer matrix.

## Task Commits

1. **Task 1: Relocate one real staged invocation into authority and invocation owners** - `fc46b08` (RED), `b88ba5b` (feature)
2. **Task 2: Make queued diagnostic failures generation-owned across explicit recovery** - `deb94f4` (RED), `81aab71` (feature)
3. **Task 3: Add the ownership guard and certify the final private AAR inventory** - `1fa32ce` (test)

## Files Created/Modified

- `AndroidSdkClientComposition.kt` - Reduced to stable factory, staged adaptation, and diagnostic wiring.
- `authority/AndroidDiscoverySupport.kt` - Owns live discovery, metadata retention/normalization, failure mapping, and exact recheck.
- `invocation/AndroidInvocationBridge.kt` - Owns the direct transport bridge, cancellation, codecs, terminal selection, and result mappings.
- `diagnostics/DiagnosticController.kt` - Tags route and queued diagnostics work with configuration generations.
- `AndroidInvocationBridgeTest.kt` and `AndroidAarConsumerCompileTest.kt` - Enforce ownership placement and release-AAR privacy.

## Decisions Made

- Retained the public two-factory API, the approved JVM-public `DiagnosticHistoryDatabase` Room exception, and Phase 26's real-provider proof boundary.
- Kept prepared-call admission in `AndroidInvocationCoordinator`; the bridge retains independent terminal arbitration.

## Deviations from Plan

### Auto-fixed Issues

**1. [Rule 1 - Build correctness] Corrected moved private type references and transport placement**
- **Found during:** Task 1
- **Issue:** The extraction initially left test reflection and coordinator imports pointing at root-package declarations, and the direct platform bridge needed to remain alongside its moved owner.
- **Fix:** Rewired moved FQCNs/imports and retained the sole `executeAppFunction` caller in the invocation package.
- **Files modified:** composition, invocation bridge/coordinator, test platform
- **Verification:** Focused staged tracer, bridge, no-retry, and durable diagnostics tests passed.
- **Committed in:** `b88ba5b`

**2. [Rule 2 - Reliability] Propagated route-generation ownership through composition and all queued controller state**
- **Found during:** Task 2
- **Issue:** A string-only diagnostic route could not prevent an old queued append failure from marking a newly reconfigured route unavailable.
- **Fix:** Added internal route-generation snapshots, generation-owned availability, and deterministic test-only queue synchronization.
- **Files modified:** composition, diagnostic controller, controller tests
- **Verification:** Diagnostic controller and durable diagnostics suites passed; final full suite and release readiness passed.
- **Committed in:** `81aab71`, `1fa32ce`

**Total deviations:** 2 auto-fixed (1 Rule 1, 1 Rule 2).

## Issues Encountered

Gradle initially required its normal user cache lock outside the workspace sandbox; subsequent planned verification ran successfully with the existing cache.

## User Setup Required

None - no external service configuration required.

## Next Phase Readiness

Phase 23's private decomposition and local/AAR reliability evidence are complete. The authorized real installed-provider discovery-to-diagnostic-readback acceptance remains intentionally deferred to Phase 26.

## Self-Check: PASSED

- Required owner, diagnostics, and test files exist.
- All Task 1-3 RED/GREEN and final commits exist in Git history.
- Focused suite, full `:agent-sdk-android:testDebugUnitTest`, and `releaseReadinessCheck` passed.
