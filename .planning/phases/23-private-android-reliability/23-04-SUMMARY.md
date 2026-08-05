---
phase: 23-private-android-reliability
plan: "04"
subsystem: android-sdk
tags: [android, facade, composition, authority, invocation]
requires:
  - phase: 23-03
    provides: diagnostics and AAR boundary regressions
provides:
  - two-factory Android facade delegating into private composition
  - authority-owned platform discovery entry point
  - reflected test seam for the moved private composition root
affects: [23-05, android-sdk]
tech-stack:
  added: []
  patterns: [thin public factory facade, private composition root, authority discovery routing]
key-files:
  created:
    - agent-sdk-android/src/main/kotlin/io/github/ole/agentsdk/android/internal/AndroidSdkClientComposition.kt
    - agent-sdk-android/src/main/kotlin/io/github/ole/agentsdk/android/internal/authority/AndroidDiscoverySupport.kt
  modified:
    - agent-sdk-android/src/main/kotlin/io/github/ole/agentsdk/android/AppFunctionSdk.kt
    - agent-sdk-android/src/main/kotlin/io/github/ole/agentsdk/android/internal/invocation/AndroidInvocationBridge.kt
    - agent-sdk-android/src/main/kotlin/io/github/ole/agentsdk/android/internal/invocation/AndroidInvocationCoordinator.kt
    - agent-sdk-android/src/test/kotlin/io/github/ole/agentsdk/android/TestInvocationPlatform.kt
    - agent-sdk-android/src/test/kotlin/io/github/ole/agentsdk/android/AndroidInvocationBridgeTest.kt
decisions:
  - "AppFunctionSdk is limited to its two stable create overloads and delegates to AndroidSdkClientComposition."
  - "Platform discovery, raw-metadata capture, and exact recheck route through authority-owned AndroidDiscoverySupport."
metrics:
  duration: 24min
  completed: 2026-08-05
status: complete
---

# Phase 23 Plan 04: Thin Android Facade Summary

**The Android SDK now presents a stable two-factory facade that delegates staged construction to private composition while preserving identity-issued discovery, exact rechecks, one dispatch, cancellation, typed outcomes, and fail-open diagnostics.**

## Accomplishments

- Reduced `AppFunctionSdk` to its documented `create(Context)` and `create(Context, DiagnosticsConfiguration)` overloads.
- Moved staged client construction and test-only reflective construction targets into `AndroidSdkClientComposition`.
- Routed platform discovery, raw metadata capture, and exact recheck through an authority-package entry point without exposing a consumer construction seam.
- Preserved the existing coordinator admission guard, bridge terminal arbitration, cancellation signal propagation, and diagnostic observer behavior under focused and full module regressions.

## Task Commits

1. **Task 1: Move the live bridge and composition path behind the two-factory facade** — `e2f7768` (test), `dca09bb` (refactor)
2. **Task 2: Move Android discovery mechanics and lock the preserved behavioral contract** — `9f87872` (refactor)

## Verification

- `./gradlew :agent-sdk-android:testDebugUnitTest --tests 'io.github.ole.agentsdk.android.StagedWorkflowTracerTest' --tests 'io.github.ole.agentsdk.android.AndroidInvocationBridgeTest' --tests 'io.github.ole.agentsdk.android.AndroidInvocationNoRetryTest' --tests 'io.github.ole.agentsdk.android.DurableDiagnosticsInvocationTest'` — passed.
- `./gradlew :agent-sdk-android:testDebugUnitTest` — passed.
- `git diff --check` — passed.

## Deviations from Plan

### Auto-fixed Issues

**1. [Rule 1 - Build] Corrected the private discovery synchronization receiver after renaming the composition-local platform helper.**
- **Found during:** Task 2 verification.
- **Fix:** Retargeted the synchronization label to `AndroidDiscoveryPlatformSupport`.
- **Files modified:** `AndroidSdkClientComposition.kt`
- **Verification:** Focused and complete Android SDK unit suites passed.
- **Commit:** `9f87872`

## Known Stubs

None.

## Next Phase Readiness

Plan 23-05 can extend the artifact-denial inventory against the private composition and authority entry points while retaining the existing staged behavior regressions.

## Self-Check: PASSED
