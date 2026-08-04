---
phase: 19-exact-invocation-reliability
plan: "02"
subsystem: android-invocation
tags: [android, app-functions, exactness, stale-selection]
requires:
  - phase: 19-00
    provides: stable-field-only API-37 fingerprint decision
  - phase: 19-01
    provides: staged one-shot invocation and terminal reliability boundary
provides:
  - fresh exact-target proof immediately before the sole Android dispatch
  - closed stale-selection outcome for ambiguous or changed fresh evidence
  - consumed prepared authority after stale rejection
affects: [AndroidInvocationCoordinator, CapabilityRegistry, AndroidInvocationBridge]
tech-stack:
  added: []
  patterns:
    - Fresh metadata is proof-only; dispatch uses the issued raw witness.
    - API-37 enabled state is checked privately without a fabricated version token.
key-files:
  created: []
  modified:
    - agent-sdk-android/src/main/kotlin/io/github/ole/agentsdk/android/AppFunctionSdk.kt
    - agent-sdk-android/src/main/kotlin/io/github/ole/agentsdk/android/internal/CapabilityRegistry.kt
    - agent-sdk-android/src/test/kotlin/io/github/ole/agentsdk/android/AndroidInvocationBridgeTest.kt
    - agent-sdk-android/src/test/kotlin/io/github/ole/agentsdk/android/AndroidInvocationNoRetryTest.kt
    - agent-sdk-android/src/test/kotlin/io/github/ole/agentsdk/android/TestInvocationPlatform.kt
decisions:
  - Stale exactness failures use STALE_SELECTION, while genuine availability and permission states retain their closed availability mappings.
  - The API-37 state query validates enabled state only; no platform revision token is invented.
metrics:
  duration: 16m
  completed: 2026-08-03
status: complete
---

# Phase 19 Plan 02: Exact Freshness Recheck Summary

**Confirmed Android calls now dispatch only after fresh proof of the originally issued target, with all ambiguity closed as stale and consumed.**

## Accomplishments

- Added a private exact-recheck result that distinguishes stale proof from real availability or policy outcomes.
- Rechecked the issued package/function only, canonical stable metadata fingerprint, scope, and enabled state; API 37 also validates one current enabled-state witness.
- Kept fresh metadata as authorization evidence only: the single bridge dispatch receives the originally issued raw witness.
- Proved stale attempts make zero platform requests, do not rediscover or substitute a target, and consume the prepared call before recheck completion.

## Verification

- `./gradlew :agent-sdk-android:testDebugUnitTest --tests 'io.github.ole.agentsdk.android.AndroidInvocationBridgeTest'` — passed
- `./gradlew :agent-sdk-android:testDebugUnitTest --tests 'io.github.ole.agentsdk.android.AndroidInvocationNoRetryTest' --tests 'io.github.ole.agentsdk.android.AndroidInvocationBridgeTest'` — passed
- `./gradlew :agent-sdk-api:test :agent-sdk-android:testDebugUnitTest` — passed
- `git diff --check` — passed

## Task Commits

1. `15bb3dd` — `test(19-02): add stale selection recheck coverage`
2. `3935f2c` — `feat(19-02): recheck issued Android target before dispatch`
3. `a0ccea4` — `test(19-02): prove stale attempts remain one-shot`

## Decisions Made

- Map disappearance, duplicates, malformed evidence, and all stable-field mismatches to `STALE_SELECTION` with no dispatch.
- Retain disabled/package/platform/permission conditions as their existing closed availability or policy outcomes.
- Require one matching API-37 enabled-state witness, but never add a guessed state-version token.

## Deviations from Plan

### Auto-fixed Issues

1. [Rule 3 - Blocking issue] Updated an internal selection fixture for the issued enabled-state witness.
- **Found during:** Task 1
- **Issue:** `AndroidDiscoveryClientTest` directly constructed `IssuedSelection`, so adding the private issued enabled-state field otherwise broke the test compilation.
- **Fix:** Passed the descriptor's `enabledAtDiscovery` value into the internal fixture.
- **Files modified:** `agent-sdk-android/src/test/kotlin/io/github/ole/agentsdk/android/AndroidDiscoveryClientTest.kt`
- **Commit:** `3935f2c`

## Known Stubs

None.

## Self-Check: PASSED

- All five primary implementation and test files exist.
- All three task commits are present in git history.
