---
phase: 16-runtime-policy-filtered-viewports
plan: 05
subsystem: android-sdk
tags: [android, diagnostics, room, coroutines, runtime-policy, regression-test]
requires:
  - phase: 16-04
    provides: durable diagnostic history with bounded captured-payload provenance
provides:
  - Deterministic real-client proof that diagnostics policy updates affect only later invocations
  - Internal test-only scheduling and completion control for terminal diagnostic Room writes
affects: [sdk-diagnostics, diagnostic-history, phase-17-release-validation]
tech-stack:
  added: []
  patterns: [invocation-start policy snapshot, test-owned diagnostic dispatcher, durable terminal-work barrier]
key-files:
  created: []
  modified:
    - agent-sdk-android/src/main/kotlin/io/github/ole/agentsdk/android/AppFunctionSdk.kt
    - agent-sdk-android/src/test/kotlin/io/github/ole/agentsdk/android/AndroidInvocationBridgeTest.kt
key-decisions:
  - "The internal diagnostics factory alone accepts a test dispatcher and terminal-work completion callback; public factories retain IO-backed diagnostics scheduling."
  - "The policy transition regression observes durable records through the public client history API instead of injecting a capture plan."
requirements-completed: [SDKP-02]
coverage:
  - id: D1
    description: "A held invocation retains Disabled provenance and no payloads after capture is enabled before its terminal callback."
    requirement: SDKP-02
    verification:
      - kind: unit
        ref: "AndroidInvocationBridgeTest#heldInvocationKeepsStartTimePolicyWhileLaterInvocationCapturesThroughDurableHistory"
        status: pass
    human_judgment: false
  - id: D2
    description: "A later successful invocation persists an in-bound canonical request/result pair and both invocations dispatch exactly once."
    requirement: SDKP-02
    verification:
      - kind: unit
        ref: "./gradlew :agent-sdk-api:test :agent-sdk-android:testDebugUnitTest --tests io.github.ole.agentsdk.android.AndroidInvocationBridgeTest"
        status: pass
      - kind: integration
        ref: "./gradlew :agent-sdk-android:connectedDebugAndroidTest"
        status: pass
    human_judgment: false
duration: 6min
completed: 2026-07-31
status: complete
---

# Phase 16 Plan 05: Prospective Policy Verification Summary

**A deterministic held-callback regression now proves that a disabled invocation remains payload-free after a runtime enablement, while the next successful invocation captures a bounded JSON pair through Room history.**

## Performance

- **Duration:** 6 min
- **Started:** 2026-07-31T06:55:00Z
- **Completed:** 2026-07-31T07:01:44Z
- **Tasks:** 1/1
- **Files modified:** 2

## Accomplishments

- Added a real `AppFunctionSdk` → coordinator → bridge → terminal observer → Room held-path regression, without supplying a prebuilt capture plan.
- Kept the first invocation unresolved across `updateDiagnosticsConfiguration`, then verified its durable record remains `Disabled` with both payload fields absent.
- Verified the post-update invocation is `Captured` with both payload JSON values present and that the fake platform observes exactly two dispatches.
- Ran API, focused Android unit, and API-36 connected persistence verification successfully.

## Task Commits

1. **Task 1: Prove a held invocation keeps its original policy while the next call captures** - `704354f` (test), `1a320d2` (feat)

## Files Created/Modified

- `agent-sdk-android/src/main/kotlin/io/github/ole/agentsdk/android/AppFunctionSdk.kt` - Adds internal-only diagnostic dispatcher and completion controls while retaining IO-backed public construction.
- `agent-sdk-android/src/test/kotlin/io/github/ole/agentsdk/android/AndroidInvocationBridgeTest.kt` - Adds deterministic two-call policy-transition coverage using uniquely named Room storage.

## Decisions Made

- The terminal-work completion callback is exposed only by the existing internal diagnostics factory, so the test can await a real Room enqueue without altering host-facing API behavior.
- The test uses valid empty arguments and verifies the actual canonical JSON presence rather than relying on a synthetic capture plan.

## Deviations from Plan

### Auto-fixed Issues

**1. [Rule 1 - Bug] Use the connected Android task without unsupported test filtering.**
- **Found during:** Task 1 verification
- **Issue:** `connectedDebugAndroidTest` rejects Gradle's `--tests` option.
- **Fix:** Ran the supported full connected suite on the API-36 emulator; it executed both instrumented tests successfully.
- **Files modified:** None
- **Verification:** `./gradlew :agent-sdk-android:connectedDebugAndroidTest` passed on `emulator-5554`.
- **Committed in:** Not applicable (verification-only correction)

---

**Total deviations:** 1 auto-fixed (Rule 1 verification correction).
**Impact on plan:** The required API-36 persistence evidence was run more broadly; no product scope changed.

## Issues Encountered

- Initial sandboxed Gradle and ADB access could not create local cache/socket locks; the approved local execution environment completed all required verification.

## Known Stubs

None.

## Next Phase Readiness

- SDKP-02's in-flight policy transition is now covered by an automated durable-history regression.
- Phase 17 can treat Phase 16's privacy-safe prospective capture behavior as fully verified.

## Self-Check: PASSED

- Found both modified Android SDK/test files.
- Found TDD commits `704354f` and `1a320d2` in Git history.
