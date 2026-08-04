---
phase: 20-durable-diagnostics
plan: "01"
subsystem: diagnostics
tags: [android, room, kotlin, diagnostics, lifecycle]
requires:
  - phase: 19-exact-invocation-reliability
    provides: first-terminal-wins invocation outcomes and correlation IDs
provides:
  - Explicit client-owned, opt-in diagnostic lifecycle
  - Private Room-backed fixed-redacted terminal history
  - Legacy v1/v2 schema fixture inputs for migration work
affects: [20-02, 20-03, Android SDK public contract]
tech-stack:
  added: [AndroidX Room 2.8.4, KSP]
  patterns: [non-suspending fail-open terminal observation, client namespace digest]
key-files:
  created:
    - agent-sdk-android/src/main/kotlin/io/github/ole/agentsdk/android/internal/diagnostics/DiagnosticController.kt
    - agent-sdk-android/src/main/kotlin/io/github/ole/agentsdk/android/internal/diagnostics/DiagnosticHistoryDatabase.kt
    - agent-sdk-android/src/main/kotlin/io/github/ole/agentsdk/android/internal/diagnostics/DiagnosticStore.kt
  modified:
    - agent-sdk-api/src/main/kotlin/io/github/ole/agentsdk/api/DiagnosticModels.kt
    - agent-sdk-android/src/main/kotlin/io/github/ole/agentsdk/android/AppFunctionSdk.kt
key-decisions:
  - "Diagnostics are disabled without a client namespace and store only its SHA-256 digest."
  - "Terminal observation admits a fixed-redacted envelope without awaiting persistence."
  - "The legacy filename and reserved legacy namespace remain inputs to explicit Room migrations."
requirements-completed: [DIA-01]
metrics:
  duration: 24min
  completed: 2026-08-04
status: complete
---

# Phase 20 Plan 01: Durable Diagnostics Summary

**An opt-in, client-owned Room history now records one fixed-redacted terminal envelope without affecting invocation completion.**

## Accomplishments

- Added Android-free configuration, history, record, and unavailable-result contracts plus bounded client close.
- Routed the Phase 19 terminal winner into a private capacity-64 Room writer with fixed redaction, namespace hashing, and fail-open failure handling.
- Captured independent v1/v2 legacy database DDL assets and retained the shipped database filename for later migration validation.

## Task Commits

1. **Task 1: Trace one opted-in terminal invocation into private durable history** — `d7809c6` (RED test), `55e76ed` (implementation)
2. **Task 2: Preserve legacy database identity and retire the Java implementation** — `e24c0cf` (fixtures), `ea4e26b` (boundary regression updates)

## Verification

- `./gradlew :agent-sdk-api:test --tests 'io.github.ole.agentsdk.api.InvocationModelsTest' :agent-sdk-android:testDebugUnitTest --tests 'io.github.ole.agentsdk.android.DiagnosticControllerTest' --tests 'io.github.ole.agentsdk.android.AndroidInvocationNoRetryTest'` — passed.
- `./gradlew :agent-sdk-android:testDebugUnitTest --tests 'io.github.ole.agentsdk.android.DiagnosticControllerTest' :agent-sdk-android:compileDebugAndroidTestKotlin` — passed.
- `./gradlew :agent-sdk-api:test :agent-sdk-android:testDebugUnitTest` — passed.

## Deviations from Plan

### Auto-fixed Issues

1. **[Rule 3 - Blocking build migration] Retired the Java writer during Task 1.**
   - The new privacy-safe public record removed legacy payload fields, making the now-unused Java writer uncompilable before Task 1 verification.
   - Deleted it with the Room migration and preserved its exact v1/v2 DDL independently in Task 2.

2. **[Rule 3 - Blocking test migration] Updated obsolete API and instrumentation boundary tests.**
   - Tests asserted retired payload-capture fields and the deleted Java store.
   - Replaced them with fixed-redaction, facade-boundary, and legacy-fixture coverage.

## Known Stubs

None.

## Self-Check: PASSED

- Verified private diagnostics sources and exported Room schema exist.
- Verified task commits `d7809c6`, `55e76ed`, `e24c0cf`, and `ea4e26b` exist in git history.
