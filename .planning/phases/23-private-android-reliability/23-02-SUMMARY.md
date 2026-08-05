---
phase: 23-private-android-reliability
plan: "02"
subsystem: android-sdk
tags: [android, invocation, cancellation, at-most-once]
requires:
  - phase: 23-01
    provides: identity-issued Android selection witnesses
provides:
  - Coordinator-owned prepared-call admission guard
  - Dedicated Android platform transport component
  - Regression coverage for exact recheck and terminal race behavior
affects: [23-03, android-sdk]
key-files:
  created:
    - agent-sdk-android/src/main/kotlin/io/github/ole/agentsdk/android/internal/invocation/AndroidInvocationCoordinator.kt
    - agent-sdk-android/src/main/kotlin/io/github/ole/agentsdk/android/internal/invocation/AndroidInvocationBridge.kt
  modified:
    - agent-sdk-android/src/main/kotlin/io/github/ole/agentsdk/android/AppFunctionSdk.kt
    - agent-sdk-android/src/test/kotlin/io/github/ole/agentsdk/android/AndroidInvocationBridgeTest.kt
    - agent-sdk-android/src/test/kotlin/io/github/ole/agentsdk/android/AndroidInvocationNoRetryTest.kt
    - agent-sdk-android/src/test/kotlin/io/github/ole/agentsdk/android/ApiCompatibilityTest.kt
key-decisions:
  - Each PreparedInvocation is created by the private coordinator with its own admission CAS.
  - Exact recheck occurs only after admission and immediately before the single private dispatch path.
  - The platform CancellationSignal and bridge terminal CAS remain independent from coordinator admission.
requirements-completed: [SDK-04]
duration: 24min
completed: 2026-08-05
status: complete
---

# Phase 23 Plan 02: Invocation Reliability Summary

**Prepared invocation admission is now coordinator-owned, while Android execution stays isolated behind a dedicated private platform bridge.**

## Accomplishments

- Moved the one-shot `AtomicBoolean` from the staged public-contract adapter into `AndroidInvocationCoordinator`; distinct preparations now create distinct guards.
- Kept exact witness recheck between successful admission and the only dependency dispatch path, preserving stale/policy mapping and zero dispatch on rejected evidence.
- Isolated the direct `AppFunctionManager.executeAppFunction` call in the private Android bridge and retained the existing cancellation signal, terminal-winner, watchdog, decoder, and typed-outcome behavior.
- Added assertions for one exact recheck per admitted/freshness-rejected invocation and independent rechecks for separately prepared calls.
- Extended private-boundary evidence to require the coordinator and bridge source files and their key implementation markers.

## Task Commits

1. **Task 1: Route prepared calls through coordinator admission and private Android bridge** — `623cd02` (refactor)
2. **Task 2: Lock coordinator admission and terminal-race regressions** — `188d97e` (test)
3. **Boundary regression follow-up** — `6ee6b8a` (test)

## Verification

- Focused tracer/bridge/no-retry suite — passed.
- Focused bridge/no-retry suite — passed.
- `./gradlew :agent-sdk-android:testDebugUnitTest` — passed.
- `git diff --check` — passed.

## Deviations from Plan

None.

## Next Phase Readiness

Plan 23-03 can focus on diagnostics fail-open behavior and the artifact-only consumer denial matrix; prepared-call admission and transport terminal behavior have focused regression coverage.

## Self-Check: PASSED
