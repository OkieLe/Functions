---
phase: 15-diagnostic-contract-safe-history-foundation
plan: 03
subsystem: android-sdk
tags: [android, app-functions, diagnostics, room, cancellation]
requires:
  - phase: 15-01
    provides: portable D-03 diagnostic envelope and fake-safe client defaults
  - phase: 15-02
    provides: private fail-open Room diagnostic history storage
provides:
  - configured Android SDK factory with prospective safe diagnostics configuration
  - exact-once bridge terminal observation for dispatched calls only
  - fail-open asynchronous Room recording that preserves no-retry and cancellation behavior
affects: [16-runtime-policy-filtered-viewports, 17-explorer-adoption]
tech-stack:
  added: []
  patterns: [atomic terminal observer, allowlisted terminal envelope, prospective configuration snapshot]
key-files:
  created: []
  modified:
    - agent-sdk-android/src/main/kotlin/io/github/ole/agentsdk/android/AppFunctionSdk.kt
    - agent-sdk-android/src/main/kotlin/io/github/ole/agentsdk/android/internal/AndroidInvocationBridge.kt
    - agent-sdk-android/src/test/kotlin/io/github/ole/agentsdk/android/AndroidInvocationBridgeTest.kt
    - agent-sdk-android/src/test/kotlin/io/github/ole/agentsdk/android/AndroidSdkAbiTest.kt
key-decisions:
  - "The bridge's existing AtomicBoolean winner is the sole terminal observation point."
  - "Diagnostics queue work is fail-open and receives only an allowlisted terminal envelope."
  - "The public create(Context) ABI delegates to a configured factory while retaining its original signature."
requirements-completed: [SDKH-01, SDKH-03, SDKP-01]
coverage:
  - id: D1
    description: Exact-dispatch terminal observation emits one allowlisted scope/detail-availability envelope and ignores duplicate callbacks.
    requirement: SDKH-01
    verification:
      - kind: unit
        ref: agent-sdk-android/src/test/kotlin/io/github/ole/agentsdk/android/AndroidInvocationBridgeTest.kt#terminalObserverReceivesOnlyOneSafeEnvelopeFromTheWinningCallback
        status: pass
    human_judgment: false
  - id: D2
    description: Configured public Android factory retains the original Java ABI and supplies a bounded safe history viewport.
    requirement: SDKP-01
    verification:
      - kind: unit
        ref: ./gradlew :agent-sdk-api:test :agent-sdk-android:testDebugUnitTest
        status: pass
    human_judgment: false
  - id: D3
    description: Device-level Room persistence remains ready for API-36+ verification.
    requirement: SDKH-03
    verification:
      - kind: integration
        ref: ./gradlew :agent-sdk-android:connectedDebugAndroidTest
        status: unknown
    human_judgment: true
    rationale: The connected device is API 35 while this Android 16+ SDK requires API 36.
duration: 9min
completed: 2026-07-31
status: complete
---

# Phase 15 Plan 03: Exact-Dispatch Diagnostic Recording Summary

**Android terminal diagnostics now record one privacy-safe D-03 envelope only after exact platform dispatch, without changing callback, timeout, cancellation, or retry semantics.**

## Performance

- **Duration:** 9 min
- **Started:** 2026-07-31T03:05:57Z
- **Completed:** 2026-07-31T03:14:52Z
- **Tasks:** 2/2
- **Files modified:** 5

## Accomplishments

- Preserved `create(Context)` and added a Java-callable configured factory with an immutable, prospective diagnostics snapshot and bounded one-shot history query.
- Wired the private Room recorder through a terminal observer invoked only by the bridge's winning `AtomicBoolean` completion gate.
- Recorded only opaque IDs, identity, scope, category/code, terminal time, disabled provenance, and Boolean detail availability; the observer never sees request/result/provider/exception text or a surrogate.
- Proved duplicate callbacks and observer failures preserve exactly one platform execute call and the original terminal outcome.

## Task Commits

1. **Task 1: add prospective diagnostics configuration and one-shot history to the Android client** - `5f50054` (test), `705312c` (feat)
2. **Task 2: observe the atomic terminal winner exactly once and preserve no-retry behavior** - `5facd03` (test), `da9fc88` (feat)

## Files Created/Modified

- `agent-sdk-android/src/main/kotlin/io/github/ole/agentsdk/android/AppFunctionSdk.kt` - safe/default and configured factories, prospective snapshot, terminal-to-Room adapter.
- `agent-sdk-android/src/main/kotlin/io/github/ole/agentsdk/android/internal/AndroidInvocationBridge.kt` - exact-once safe terminal observer at the existing winner.
- `agent-sdk-android/src/test/kotlin/io/github/ole/agentsdk/android/AndroidInvocationBridgeTest.kt` - duplicate callback and recorder-failure regressions.
- `agent-sdk-android/src/test/kotlin/io/github/ole/agentsdk/android/AndroidSdkAbiTest.kt` - release AAR ABI check for both public factory forms.
- `agent-sdk-android/src/test/kotlin/io/github/ole/agentsdk/android/TestInvocationPlatform.kt` - observer-capable test dispatch seam.

## Decisions Made

- Used the existing completion gate instead of a second diagnostic gate, guaranteeing one observer notification for the terminal winner only.
- Kept diagnostic enqueue asynchronous and catch-all so recorder failures are invisible to invocation outcomes and cannot trigger retries.
- Preserved only the Boolean that indicates transient provider/exception detail availability; no detail text, source/type, length, hash, or transformed value is retained.

## Deviations from Plan

### Auto-fixed Issues

**1. [Rule 1 - Compatibility] Preserved the existing internal test-factory call shape**
- **Found during:** Task 1
- **Issue:** Adding optional diagnostics parameters after the trailing test-discovery lambda made existing internal test-factory calls ambiguous.
- **Fix:** Retained the three-argument internal factory and added a distinct extended diagnostics factory.
- **Files modified:** `agent-sdk-android/src/main/kotlin/io/github/ole/agentsdk/android/AppFunctionSdk.kt`
- **Verification:** `./gradlew :agent-sdk-android:testDebugUnitTest`
- **Committed in:** `705312c`

---

**Total deviations:** 1 auto-fixed (Rule 1 compatibility)
**Impact on plan:** Required to retain the existing test seam; no public API or scope expansion.

## Issues Encountered

- The full connected-device gate compiled but could not execute: the only attached device runs API 35, below this module's API-36 minimum.

## Known Stubs

None.

## Next Phase Readiness

- Phase 16 can build filtered/viewed diagnostics on top of private bounded history without gaining payload or replay authority.
- Run `:agent-sdk-android:connectedDebugAndroidTest` on an API-36+ emulator or device before release validation.

## Self-Check: PASSED

- Confirmed all five modified source/test files exist and task commits `5f50054`, `705312c`, `5facd03`, and `da9fc88` are present in Git history.

