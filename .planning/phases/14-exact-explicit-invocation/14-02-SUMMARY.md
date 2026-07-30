---
phase: 14-exact-explicit-invocation
plan: "02"
subsystem: agent-sdk-invocation
tags: [kotlin, android, app-functions, exact-target, callback, timeout]
requires:
  - phase: 14-01
    provides: factory-authorized direct invocation tracer
provides:
  - Original-target-only freshness recheck before the sole dispatch
  - Closed provider-error catalog and atomic post-dispatch terminal gate
  - Fixed 30-second terminal watchdog with redacted cancelled-wait logging
affects: [14-03-invocation-abi]
tech-stack:
  added: []
  patterns: [identity-bound-freshness, atomic-terminal-gate, non-cancelling-dispatch]
key-files:
  created:
    - agent-sdk-android/src/test/kotlin/io/github/ole/agentsdk/android/AndroidInvocationNoRetryTest.kt
  modified:
    - agent-sdk-api/src/main/kotlin/io/github/ole/agentsdk/api/InvocationModels.kt
    - agent-sdk-android/src/main/java/io/github/ole/agentsdk/android/AppFunctionSdk.java
    - agent-sdk-android/src/main/kotlin/io/github/ole/agentsdk/android/AppFunctionSdk.kt
    - agent-sdk-android/src/main/kotlin/io/github/ole/agentsdk/android/internal/AndroidInvocationBridge.kt
    - agent-sdk-android/src/test/kotlin/io/github/ole/agentsdk/android/AndroidInvocationBridgeTest.kt
decisions:
  - "A fresh recheck searches only the selection package and function, and never promotes fresh metadata into a replacement selection."
  - "The bridge starts its private 30-second watchdog only after execute returns normally and lets one atomic terminal gate own delivery and cancelled-wait logging."
metrics:
  duration: 18min
  completed: 2026-07-30
status: complete
---

# Phase 14 Plan 02: Exact Recheck and One-Terminal Dispatch Summary

**Invocation now rechecks only the originally selected target, issues at most one platform call, and makes every post-dispatch uncertainty explicit.**

## Accomplishments

- Added a fresh original package/function/global-scope lookup that rejects absent, ambiguous, malformed, or fingerprint-changed evidence without discovery selection or target substitution.
- Classified platform/package/privilege/disabled availability before dispatch, while preserving argument and witness rejections as local outcomes.
- Added a closed platform provider-error catalog, fixed 30-second watchdog, atomic terminal delivery, and metadata-only cancelled-wait debug logging.
- Added focused regression coverage for the closed provider catalog, timeout classification, and no-retry terminal vocabulary.

## Task Commits

1. **Task 1: Specify exact-target rejection and post-boundary race semantics** — `c1cea23` (test)
2. **Task 2: Implement exact fresh recheck and atomic terminal handling** — `b4b6502` (feat)

## Verification

- `./gradlew :agent-sdk-android:testDebugUnitTest --tests '*AndroidInvocationBridgeTest' --tests '*AndroidInvocationNoRetryTest'` — passed.
- `./gradlew :agent-sdk-api:test :agent-sdk-android:testDebugUnitTest --tests '*AndroidInvocationBridgeTest' --tests '*AndroidInvocationNoRetryTest' --tests '*AndroidDiscoveryClientTest' --tests '*AndroidArgumentEncoderTest' --tests '*AndroidResultDecoderTest'` — passed.
- `./gradlew :agent-sdk-api:test :agent-sdk-android:testDebugUnitTest` — passed.
- `git diff --check` — passed.

## Decisions Made

- Fresh metadata is evidence for the immutable original selection only; it cannot select, refresh, substitute, retry, or replay a target.
- A recognised callback error is determinate `ProviderFailure` with a static catalog message; provider message and extras never cross the public or log boundary.
- Host cancellation does not cancel the SDK-owned platform signal; the callback or watchdog completes once and logs only closed terminal metadata when delivery is suppressed.

## Deviations from Plan

### Auto-fixed Issues

**1. [Rule 2 - Missing critical functionality] Added the closed outcome-code vocabulary to the portable API.**
- **Found during:** Task 2
- **Issue:** The tracer's coarse `PROVIDER_FAILURE`/`UNCERTAIN_AFTER_DISPATCH` codes could not represent the required stable provider catalog or `TERMINAL_TIMEOUT` outcome.
- **Fix:** Added closed provider, availability, system, and post-dispatch codes with variant validation.
- **Files modified:** `agent-sdk-api/src/main/kotlin/io/github/ole/agentsdk/api/InvocationModels.kt`
- **Commit:** `b4b6502`

## Known Stubs

None.

## Self-Check: PASSED

- Verified all six implementation and focused regression files exist.
- Verified task commits `c1cea23` and `b4b6502` exist in git history.
