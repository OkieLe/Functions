---
phase: 20-durable-diagnostics
plan: "04"
subsystem: diagnostics
tags: [android, room, kotlin, robolectric, lifecycle, diagnostics]
requires:
  - phase: 20-durable-diagnostics
    provides: client-owned Room diagnostics, fail-open terminal observation, and explicit migration coverage
provides:
  - Staged invocation proof that failed enabled diagnostics are observational
  - Close-race proof that preserves a single staged terminal dispatch
  - Removal of obsolete SQLite diagnostic payload and cursor code
affects: [DIA-01, DIA-02, DIA-03, Android SDK diagnostics]
tech-stack:
  added: []
  patterns: [reflection-only test seam, terminal-drain barrier, staged close-race regression]
key-files:
  created:
    - agent-sdk-android/src/test/kotlin/io/github/ole/agentsdk/android/DurableDiagnosticsInvocationTest.kt
  modified:
    - agent-sdk-android/src/main/kotlin/io/github/ole/agentsdk/android/AppFunctionSdk.kt
    - agent-sdk-android/src/main/kotlin/io/github/ole/agentsdk/android/internal/diagnostics/DiagnosticController.kt
    - agent-sdk-android/src/test/kotlin/io/github/ole/agentsdk/android/TestInvocationPlatform.kt
key-decisions:
  - "The test-only factory injects diagnostics exclusively through private reflection wiring; public create overloads keep the normal Room factory."
  - "A terminal-drain callback is test-only evidence and stays downstream of terminal outcome selection."
requirements-completed: [DIA-01, DIA-02, DIA-03]
coverage:
  - id: D1
    description: Enabled failing diagnostics leave the staged terminal outcome and one dispatch unchanged, then expose typed unavailable history.
    requirement: DIA-01
    verification:
      - kind: integration
        ref: agent-sdk-android/src/test/kotlin/io/github/ole/agentsdk/android/DurableDiagnosticsInvocationTest.kt#failingEnabledDiagnosticsDoNotChangeStagedTerminalOutcomeOrDispatch
        status: pass
    human_judgment: false
  - id: D2
    description: Closing an enabled client during an in-flight staged invocation completes within the bounded deadline without a replay or changed terminal outcome.
    requirement: DIA-02
    verification:
      - kind: integration
        ref: agent-sdk-android/src/test/kotlin/io/github/ole/agentsdk/android/DurableDiagnosticsInvocationTest.kt#closingEnabledClientDuringStagedInvocationDoesNotChangeItsTerminalOutcomeOrDispatch
        status: pass
    human_judgment: false
  - id: D3
    description: Legacy diagnostics migration and reopen behavior remains available for API-36+ device execution.
    requirement: DIA-03
    verification:
      - kind: integration
        ref: ./gradlew :agent-sdk-android:connectedDebugAndroidTest -Pandroid.testInstrumentationRunnerArguments.class=io.github.ole.agentsdk.android.DiagnosticHistoryMigrationTest,io.github.ole.agentsdk.android.DiagnosticHistoryPersistenceTest
        status: unknown
    human_judgment: true
    rationale: No eligible API-36+ emulator or device was available; local compilation is not runtime migration proof.
metrics:
  duration: 18min
  completed: 2026-08-04
status: complete
---

# Phase 20 Plan 04: Durable Diagnostics Gap Closure Summary

**Staged Android invocation regressions now prove that failed diagnostics and client close remain observational, while obsolete SQLite payload history code is gone.**

## Accomplishments

- Added a private reflection-only tracer seam for configured diagnostics, forced store-open failure, and a terminal-drain barrier without changing the public SDK contract or normal Room construction.
- Proved both enabled failing-store and enabled close-during-in-flight scenarios dispatch exactly once and retain the same staged terminal outcome as a disabled control.
- Removed the superseded commented SQLite cursor/history implementation that retained legacy payload and provenance persistence semantics.

## Task Commits

1. **Task 1: Prove a failing enabled diagnostic store is observational for one staged invocation** — `aa17340` (RED test), `bb1ad04` (implementation)
2. **Task 2: Prove in-flight close isolation and delete superseded SQLite diagnostics code** — `36ad2f7` (test and cleanup)

## Verification

- `./gradlew :agent-sdk-android:testDebugUnitTest --tests 'io.github.ole.agentsdk.android.DurableDiagnosticsInvocationTest'` — passed after the Task 1 implementation.
- `./gradlew :agent-sdk-api:test :agent-sdk-android:testDebugUnitTest --tests 'io.github.ole.agentsdk.android.DurableDiagnosticsInvocationTest' --tests 'io.github.ole.agentsdk.android.DiagnosticControllerTest' --tests 'io.github.ole.agentsdk.android.DiagnosticHistoryStorageTest' --tests 'io.github.ole.agentsdk.android.AndroidInvocationNoRetryTest' :agent-sdk-android:compileDebugAndroidTestKotlin` — passed.
- Connected API-36+ migration/reopen suite — unrun. No eligible attached target was available; this remains manual evidence and is not represented as local unit proof.

## Decisions Made

- Keep all diagnostic injection and barrier hooks inside the private Android tracer path so host-facing SDK APIs remain Android-free and unchanged.
- Treat close-vs-terminal persistence as best effort only; the regression protects invocation outcome and dispatch count, not a record-admission guarantee after close.

## Deviations from Plan

### Auto-fixed Issues

1. **[Rule 1 - Cleanup build] Removed a residual comment opener after deleting the obsolete block.**
   - **Found during:** Task 2 verification.
   - **Issue:** The initial dead-block deletion retained its opening comment delimiter, preventing Android Kotlin compilation.
   - **Fix:** Removed the residual delimiter and now-unused legacy normalization import.
   - **Files modified:** `agent-sdk-android/src/main/kotlin/io/github/ole/agentsdk/android/AppFunctionSdk.kt`
   - **Verification:** Full focused local suite and Android-test source compilation passed.
   - **Commit:** `36ad2f7`

**Total deviations:** 1 auto-fixed (Rule 1). **Impact:** Cleanup-only correction; no behavioral or public-API expansion.

## Known Stubs

None.

## Next Phase Readiness

- The verifier's local failing-store and in-flight-close evidence gaps are covered by deterministic Robolectric tests.
- Run the existing API-36+ connected migration/reopen suite on an attached emulator or device before claiming runtime migration proof.

## Self-Check: PASSED

- Verified `DurableDiagnosticsInvocationTest.kt` and `AppFunctionSdk.kt` exist.
- Verified task commits `aa17340`, `bb1ad04`, and `36ad2f7` exist in git history.
