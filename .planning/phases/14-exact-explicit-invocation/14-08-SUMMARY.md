---
phase: 14-exact-explicit-invocation
plan: "08"
subsystem: agent-sdk-invocation
tags: [kotlin, android, robolectric, coroutines, callback-races, virtual-time]
requires:
  - phase: 14-07
    provides: Internal factory-issued callback execution dependency and retained selection witness
provides:
  - Deterministic cancellation, duplicate-callback, decode-failure, and watchdog regressions
  - Count-based proof that retries occur only on a later explicit host call
affects: [phase-14-validation, invocation-no-retry, sdk-verification]
tech-stack:
  added: []
  patterns: [atomic-terminal-gate, virtual-clock-scheduler, redacted-cancelled-wait-log]
key-files:
  created: []
  modified:
    - agent-sdk-android/src/main/kotlin/io/github/ole/agentsdk/android/internal/AndroidInvocationBridge.kt
    - agent-sdk-android/src/test/kotlin/io/github/ole/agentsdk/android/TestInvocationPlatform.kt
    - agent-sdk-android/src/test/kotlin/io/github/ole/agentsdk/android/AndroidInvocationNoRetryTest.kt
    - .planning/phases/14-exact-explicit-invocation/14-VALIDATION.md
    - .planning/ROADMAP.md
key-decisions:
  - "Keep the bridge-owned CancellationSignal independent of cancelled host waiters and log only redacted terminal metadata."
  - "Use a test-only virtual elapsed clock and scheduler to prove the exact 30-second watchdog boundary without real-time waits."
requirements-completed: [SDKI-01, SDKI-03, SDKI-04]
coverage:
  - id: D1
    description: "Cancelled host waits, duplicate callbacks, decode failure, timeout, and late callback delivery retain one request and one terminal effect."
    requirement: SDKI-03
    verification:
      - kind: integration
        ref: agent-sdk-android/src/test/kotlin/io/github/ole/agentsdk/android/AndroidInvocationNoRetryTest.kt#cancelledWaitKeepsPlatformSignalActiveAndLogsOneRedactedTerminalEvent
        status: pass
      - kind: integration
        ref: agent-sdk-android/src/test/kotlin/io/github/ole/agentsdk/android/AndroidInvocationNoRetryTest.kt#watchdogWaitsExactlyThirtySecondsThenSuppressesLateCallback
        status: pass
    human_judgment: false
  - id: D2
    description: "Provider failure, uncertain timeout, and cancelled waiter require a later explicit host call before a second dispatch."
    requirement: SDKI-01
    verification:
      - kind: integration
        ref: agent-sdk-android/src/test/kotlin/io/github/ole/agentsdk/android/AndroidInvocationNoRetryTest.kt#onlyLaterExplicitInvocationProducesSecondRequestAfterProviderFailureUncertaintyOrCancelledWait
        status: pass
    human_judgment: false
metrics:
  duration: 15min
  completed: 2026-07-30
status: complete
---

# Phase 14 Plan 08: Callback Lifecycle No-Retry Summary

**Factory-issued Android invocations now have deterministic proof of post-dispatch cancellation, callback-race, decode-failure, exact-watchdog, and later-call-only behavior.**

## Accomplishments

- Proved that cancelling the host waiter after dispatch leaves the SDK cancellation signal active, emits exactly one redacted terminal event, and never executes another request.
- Added deterministic duplicate callback, decode-failure, lost callback, +29,999/+1-ms watchdog, and late callback suppression coverage through the real bridge.
- Proved provider failure, uncertainty, and a cancelled waiter each remain one dispatch until an independent later host call creates request two.
- Reconciled Phase 14 validation and roadmap evidence without restoring D-11-retired ABI, spoofing, factory-only, or artifact-rewrite gates.

## Task Commits

1. **Task 1: Execute cancellation, callback races, and watchdog timing through the real bridge** — `4b474e8` (test)
2. **Task 2: Prove later-call-only dispatch and update Phase 14 verification records** — `6b4d2ee` (test)

## Verification

- `./gradlew :agent-sdk-android:testDebugUnitTest --tests '*AndroidInvocationNoRetryTest'` — passed.
- `./gradlew :agent-sdk-api:test :agent-sdk-android:bundleReleaseAar :agent-sdk-android:testDebugUnitTest --tests '*AndroidInvocationBridgeTest' --tests '*AndroidInvocationNoRetryTest' --tests '*AndroidDiscoveryClientTest'` — passed.
- `git diff --check` — passed.

## Decisions Made

- The test seam supplies clock and decoder controls only to the existing internal bridge; production remains context-backed.
- A bridge that reaches a synchronous terminal callback does not retain an unnecessary watchdog task.

## Deviations from Plan

### Auto-fixed Issues

**1. [Rule 1 - Bug] Suppressed stale watchdog scheduling after a synchronous callback terminal**
- **Found during:** Task 1
- **Issue:** The bridge scheduled its watchdog after `execute` returned even when a synchronous callback had already completed the invocation.
- **Fix:** Schedule the watchdog only while the atomic terminal gate remains unresolved.
- **Files modified:** `AndroidInvocationBridge.kt`
- **Verification:** Focused callback lifecycle suite and full Phase 14 gate passed.
- **Committed in:** `4b474e8`

**Total deviations:** 1 auto-fixed (Rule 1).

## Known Stubs

None.

## Self-Check: PASSED

- Confirmed all five modified implementation, test, validation, and roadmap files exist.
- Confirmed commits `4b474e8` and `6b4d2ee` exist in git history.

## Next Phase Readiness

Phase 14 now has deterministic behavioral evidence for its remaining no-retry lifecycle truths. No new public authority or D-11 acceptance gate was introduced.
