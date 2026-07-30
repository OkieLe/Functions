---
phase: 14-exact-explicit-invocation
plan: "07"
subsystem: agent-sdk-invocation
tags: [kotlin, android, app-functions, robolectric, callback-testing]
requires:
  - phase: 14-06
    provides: Kotlin factory-owned selection witness and exact invocation path
provides:
  - Internal production/test invocation dependency boundary
  - Factory-issued callback dispatch and zero-dispatch regressions
affects: [phase-14-validation, phase-14-no-retry-tests]
tech-stack:
  added: []
  patterns: [internal-dependency-injection, deterministic-callback-platform, factory-issued-test-witness]
key-files:
  created:
    - agent-sdk-android/src/test/kotlin/io/github/ole/agentsdk/android/TestInvocationPlatform.kt
  modified:
    - agent-sdk-android/src/main/kotlin/io/github/ole/agentsdk/android/AppFunctionSdk.kt
    - agent-sdk-android/src/main/kotlin/io/github/ole/agentsdk/android/internal/AndroidInvocationBridge.kt
    - agent-sdk-android/src/test/kotlin/io/github/ole/agentsdk/android/AndroidInvocationBridgeTest.kt
key-decisions:
  - "Keep production recheck and dispatch behind one internal dependency while public create(Context) always uses the real Android support and manager adapter."
  - "Use factory-issued synthetic discovery witnesses only in the internal Android test factory, preserving identity-bound selection and raw metadata authority."
requirements-completed: [SDKI-01, SDKI-02, SDKI-04]
coverage:
  - id: D1
    description: Factory-issued confirmed selections dispatch exactly the original package/function once and deliver a portable callback success.
    requirement: SDKI-01
    verification:
      - kind: integration
        ref: agent-sdk-android/src/test/kotlin/io/github/ole/agentsdk/android/AndroidInvocationBridgeTest.kt#factoryIssuedSelectionDispatchesOnlyItsOriginalTargetAndReturnsCallbackSuccess
        status: pass
    human_judgment: false
  - id: D2
    description: Unsafe fresh evidence, foreign selections, and invalid arguments return closed outcomes without executing or substituting a target.
    requirement: SDKI-02
    verification:
      - kind: integration
        ref: agent-sdk-android/src/test/kotlin/io/github/ole/agentsdk/android/AndroidInvocationBridgeTest.kt#rejectedFreshEvidenceNeverDispatchesOrSubstitutesTarget
        status: pass
      - kind: integration
        ref: agent-sdk-android/src/test/kotlin/io/github/ole/agentsdk/android/AndroidInvocationBridgeTest.kt#malformedForeignAndInvalidInputsHaveZeroDispatches
        status: pass
    human_judgment: false
  - id: D3
    description: An executor failure before execute returns is classified as a one-attempt pre-dispatch system failure.
    requirement: SDKI-04
    verification:
      - kind: integration
        ref: agent-sdk-android/src/test/kotlin/io/github/ole/agentsdk/android/AndroidInvocationBridgeTest.kt#executorThrowBeforeReturnIsOneAttemptedPreDispatchSystemFailure
        status: pass
    human_judgment: false
metrics:
  duration: 18min
  completed: 2026-07-30
status: complete
---

# Phase 14 Plan 07: Exact Dispatch Callback Regression Summary

**The Android SDK now proves factory-issued exact callback dispatch, closed zero-dispatch rejections, and pre-boundary system failure mapping through a controllable internal platform.**

## Accomplishments

- Added internal production dependencies for exact recheck and dispatch; public `create(Context)` still exclusively uses Android discovery support and the platform manager adapter.
- Added a deterministic test platform that captures identity, cancellation signal, callback, call count, and watchdog without waiting for real time.
- Proved confirmed exact dispatch once, stale/foreign/malformed/availability rejection with zero calls, invalid argument rejection, and synchronous pre-return system failure.

## Task Commits

1. **Task 1: Drive one bridge callback through a controllable internal platform seam** — `734a58a` (test), `a12ef78` (feat)
2. **Task 2: Prove rejected fresh evidence cannot execute or substitute a target** — `d933636` (test)

## Verification

- `./gradlew :agent-sdk-android:testDebugUnitTest --tests '*AndroidInvocationBridgeTest'` — passed.
- `./gradlew :agent-sdk-android:testDebugUnitTest --tests '*AndroidInvocationBridgeTest' --tests '*AndroidDiscoveryClientTest'` — passed.
- `./gradlew :agent-sdk-api:test :agent-sdk-android:testDebugUnitTest --tests '*AndroidInvocationBridgeTest' --tests '*AndroidDiscoveryClientTest'` — passed.
- `git diff --check` — passed.

## Decisions Made

- The test seam is internal and only test construction can supply it; the public SDK surface and production dispatch authority stay unchanged.
- Test discovery records preserve the same factory client identity/witness flow, rather than using `TestDiscoveryClient` or structural selections.

## Deviations from Plan

None - plan executed exactly as written.

## Known Stubs

None.

## Self-Check: PASSED

- Confirmed all four planned implementation/test files exist.
- Confirmed commits `734a58a`, `a12ef78`, and `d933636` exist in git history.

## Next Phase Readiness

The deterministic callback fixture is ready for Plan 14-08 cancellation, duplicate-callback, and watchdog-race coverage.
