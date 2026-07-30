---
phase: 14-exact-explicit-invocation
plan: "01"
subsystem: agent-sdk-invocation
tags: [kotlin, android, app-functions, portable-api, callback]
requires:
  - phase: 13-04
    provides: bounded portable argument/result conversion
provides:
  - Closed Android-free invocation outcome algebra
  - Factory-authorized direct callback invocation bridge
  - Portable default invocation behavior for custom client fakes
affects: [14-02-invocation-rejections, 14-03-invocation-abi]
tech-stack:
  added: []
  patterns: [identity-bound-witness, one-dispatch-callback, redacted-terminal-outcomes]
key-files:
  created:
    - agent-sdk-api/src/main/kotlin/io/github/ole/agentsdk/api/InvocationModels.kt
    - agent-sdk-android/src/main/kotlin/io/github/ole/agentsdk/android/internal/AndroidInvocationBridge.kt
    - agent-sdk-api/src/test/kotlin/io/github/ole/agentsdk/api/InvocationModelsTest.kt
    - agent-sdk-android/src/test/kotlin/io/github/ole/agentsdk/android/AndroidInvocationBridgeTest.kt
  modified:
    - agent-sdk-api/src/main/kotlin/io/github/ole/agentsdk/api/AppFunctionClient.kt
    - agent-sdk-android/src/main/java/io/github/ole/agentsdk/android/AppFunctionSdk.java
    - agent-sdk-api/src/test/kotlin/io/github/ole/agentsdk/api/ApiBoundaryTest.kt
decisions:
  - "The invocation default remains closed unavailable behavior so portable fakes gain no Android authority."
  - "The SDK-owned platform CancellationSignal is not coupled to host-wait cancellation."
metrics:
  duration: 30min
  completed: 2026-07-30
status: complete
---

# Phase 14 Plan 01: Exact Invocation Tracer Summary

**Factory-authorized portable invocation now reaches one direct callback bridge and returns a closed, serializable Android-free outcome.**

## Accomplishments

- Added `AppFunctionClient.invoke` with a source-compatible closed default for portable fakes.
- Added serializable success, local rejection, availability/policy, provider, system, and post-dispatch-uncertain outcomes with bounded catalog text.
- Connected the Java-private factory witness registry to Phase 13 schema validation, one argument encoding, and the sole platform callback execute route.
- Preserved decoder loss evidence inside `InvocationOutcome.Success(ResultEnvelope)` and added focused portable/API boundary coverage.

## Task Commits

1. **Task 1: Deliver one exact successful invocation from portable host call through direct callback dispatch** — `e6bb6bc` (feat)
2. **Task 2: Lock the closed portable invocation algebra and API boundary** — `36390c1` (test)

## Verification

- `./gradlew :agent-sdk-android:testDebugUnitTest --tests '*AndroidInvocationBridgeTest'` — passed.
- `./gradlew :agent-sdk-api:test --tests '*InvocationModelsTest' --tests '*ApiBoundaryTest'` — passed.
- `./gradlew :agent-sdk-api:test :agent-sdk-android:testDebugUnitTest` — passed.
- `git diff --check` — passed.

## Decisions Made

- Factory clients require identity-map selection authority and retained raw metadata before request construction.
- Caller cancellation does not cancel the SDK-created platform signal after the dispatch boundary.

## Deviations from Plan

None - plan executed exactly as written.

## Known Stubs

None.

## Self-Check: PASSED

- Verified the invocation model, bridge, and both focused test files exist.
- Verified task commits `e6bb6bc` and `36390c1` exist in git history.
