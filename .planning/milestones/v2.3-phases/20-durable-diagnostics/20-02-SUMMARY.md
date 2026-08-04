---
phase: 20-durable-diagnostics
plan: "02"
subsystem: diagnostics
tags: [android, room, kotlin, diagnostics, cursor, privacy]
requires:
  - phase: 20-durable-diagnostics
    provides: client-owned opt-in diagnostics controller and Room history foundation
provides:
  - Transactional 500-record per-namespace diagnostic retention
  - SQL-filtered snapshot paging with HMAC-authenticated cursors
  - Typed cursor rejection and client-local unavailable diagnostics recovery
affects: [20-03, Android SDK diagnostics]
tech-stack:
  added: []
  patterns: [namespace-scoped Room predicates, fixed-redacted envelope mapping, authenticated cursor seek]
key-files:
  created:
    - agent-sdk-android/src/main/kotlin/io/github/ole/agentsdk/android/internal/diagnostics/DiagnosticCursorCodec.kt
    - agent-sdk-android/src/test/kotlin/io/github/ole/agentsdk/android/DiagnosticHistoryStorageTest.kt
  modified:
    - agent-sdk-android/src/main/kotlin/io/github/ole/agentsdk/android/internal/diagnostics/DiagnosticHistoryDatabase.kt
    - agent-sdk-android/src/main/kotlin/io/github/ole/agentsdk/android/internal/diagnostics/DiagnosticStore.kt
    - agent-sdk-android/src/main/kotlin/io/github/ole/agentsdk/android/internal/diagnostics/DiagnosticController.kt
key-decisions:
  - "Cursor HMAC binds the namespace digest, normalized selectors, page size, snapshot, and stable seek key."
  - "Reconfiguration is the sole diagnostics recovery boundary; invocation never retries or changes outcome."
requirements-completed: [DIA-02]
coverage:
  - id: D1
    description: Bounded namespace-isolated history uses stable filtered snapshot pages and rejects cursor abuse.
    requirement: DIA-02
    verification:
      - kind: integration
        ref: agent-sdk-android/src/test/kotlin/io/github/ole/agentsdk/android/DiagnosticHistoryStorageTest.kt
        status: pass
    human_judgment: false
  - id: D2
    description: Diagnostic storage failure remains unavailable and fail-open until explicit reconfiguration.
    requirement: DIA-02
    verification:
      - kind: integration
        ref: agent-sdk-android/src/test/kotlin/io/github/ole/agentsdk/android/DiagnosticControllerTest.kt
        status: pass
      - kind: unit
        ref: agent-sdk-android/src/test/kotlin/io/github/ole/agentsdk/android/AndroidInvocationNoRetryTest.kt
        status: pass
    human_judgment: false
metrics:
  duration: 18min
  completed: 2026-08-04
status: complete
---

# Phase 20 Plan 02: Deterministic Diagnostic History Summary

**Room-backed diagnostics now retain a fixed-redacted, namespace-isolated 500-record history with deterministic filtered paging and authenticated cursors.**

## Accomplishments

- Added transactional per-namespace insert/trim, stable sequence ordering, and SQL-level AND filtering for bounded diagnostic history.
- Added HMAC-authenticated cursor snapshots that reject malformed, expired, MAC-invalid, version-invalid, namespace-invalid, and query-mismatched tokens as `InvalidCursor`.
- Kept diagnostics observational: forced store failures return `Unavailable` and recover only on explicit reconfiguration without changing invocation dispatch semantics.

## Task Commits

1. **Task 1: Make namespace retention and paged history deterministic** — `7763f9d` (RED), `d93c370` (implementation)
2. **Task 2: Prove privacy and diagnostic failure isolation at the public boundary** — `c900db3` (RED), `b67b4b1` (implementation)
3. **Verification completion:** `3a3a8c2` (concurrent retention and complete cursor-rejection coverage)

## Verification

- `./gradlew :agent-sdk-api:test --tests 'io.github.ole.agentsdk.api.InvocationModelsTest' :agent-sdk-android:testDebugUnitTest --tests 'io.github.ole.agentsdk.android.DiagnosticHistoryStorageTest'` — passed.
- `./gradlew :agent-sdk-api:test :agent-sdk-android:testDebugUnitTest --tests 'io.github.ole.agentsdk.android.DiagnosticHistoryStorageTest' --tests 'io.github.ole.agentsdk.android.DiagnosticControllerTest' --tests 'io.github.ole.agentsdk.android.AndroidInvocationNoRetryTest'` — passed.
- `./gradlew :agent-sdk-api:test :agent-sdk-android:testDebugUnitTest` — passed.

## Deviations from Plan

### Auto-fixed Issues

1. **[Rule 2 - Missing critical verification] Added concurrency and complete invalid-cursor regression coverage.**
   - **Found during:** Task 2 verification.
   - **Issue:** The initial storage tests did not directly prove concurrent same-namespace retention or each required cursor rejection category.
   - **Fix:** Added concurrent writer coverage and independently authenticated version/expiry test cursors alongside malformed, MAC, namespace, and selector mismatch checks.
   - **Files modified:** `agent-sdk-android/src/test/kotlin/io/github/ole/agentsdk/android/DiagnosticHistoryStorageTest.kt`
   - **Verification:** Focused storage test passed.
   - **Commit:** `3a3a8c2`

**Total deviations:** 1 auto-fixed (Rule 2). **Impact:** Essential proof expansion only; no public API or architectural scope change.

## Known Stubs

None.

## Self-Check: PASSED

- Verified the cursor codec, Room schema v4, and storage regression test exist.
- Verified commits `7763f9d`, `d93c370`, `c900db3`, `b67b4b1`, and `3a3a8c2` exist in git history.
