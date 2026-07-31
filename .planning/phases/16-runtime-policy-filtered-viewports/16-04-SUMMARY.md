---
phase: 16-runtime-policy-filtered-viewports
plan: 04
subsystem: android-sdk
tags: [android, room, diagnostics, cursor-pagination, hmac, security]
requires:
  - phase: 16-03
    provides: durable v2 diagnostic history records with insertion sequencing and safe payload provenance
provides:
  - Snapshot-bound, newest-first diagnostic history pages with opaque authenticated continuations
  - Exact AND metadata filters with inclusive terminal-time bounds
  - Durable cursor continuation and migration/reopen instrumentation coverage
affects: [diagnostic-history, sdk-diagnostics, host-history-ui]
tech-stack:
  added: []
  patterns: [HMAC-authenticated opaque cursors, Room keyset pagination, fixed insertion snapshots]
key-files:
  created:
    - agent-sdk-android/src/main/kotlin/io/github/ole/agentsdk/android/internal/DiagnosticCursorCodec.kt
  modified:
    - agent-sdk-android/src/main/kotlin/io/github/ole/agentsdk/android/AppFunctionSdk.kt
    - agent-sdk-android/src/main/kotlin/io/github/ole/agentsdk/android/internal/DiagnosticHistoryStorage.kt
    - agent-sdk-android/src/main/kotlin/io/github/ole/agentsdk/android/internal/DiagnosticHistoryDatabase.kt
    - agent-sdk-android/src/test/kotlin/io/github/ole/agentsdk/android/DiagnosticHistoryStorageTest.kt
    - agent-sdk-android/src/test/kotlin/io/github/ole/agentsdk/android/AndroidInvocationBridgeTest.kt
    - agent-sdk-android/src/androidTest/kotlin/io/github/ole/agentsdk/android/DiagnosticHistoryPersistenceTest.kt
key-decisions:
  - "Continuation cursors contain a version, normalized-filter fingerprint, insertion snapshot, and keyset seek tuple authenticated by a private persisted HMAC key."
  - "History pagination uses bounded limit-plus-one Room queries and excludes every row inserted after the first page snapshot."
requirements-completed: [SDKH-02]
coverage:
  - id: D1
    description: Hosts receive deterministic newest-first pages with exact AND metadata filters, inclusive time bounds, and no duplicate or skipped timestamp ties.
    requirement: SDKH-02
    verification:
      - kind: unit
        ref: ./gradlew :agent-sdk-api:test :agent-sdk-android:testDebugUnitTest :agent-sdk-android:compileDebugAndroidTestKotlin
        status: pass
    human_judgment: false
  - id: D2
    description: Cursor continuations survive private storage recreation and v2 history reopen while rejecting malformed, tampered, version-invalid, and mismatched-filter tokens.
    requirement: SDKH-02
    verification:
      - kind: integration
        ref: ./gradlew :agent-sdk-android:connectedDebugAndroidTest
        status: pass
    human_judgment: false
duration: 14min
completed: 2026-07-31
status: complete
---

# Phase 16 Plan 04: Filtered Diagnostic Viewports Summary

**Durable Android diagnostic history now supports exact metadata filters and snapshot-bound newest-first pages through private HMAC-authenticated continuation cursors.**

## Performance

- **Duration:** 14 min
- **Started:** 2026-07-31T06:21:59Z
- **Completed:** 2026-07-31T06:35:47Z
- **Tasks:** 2/2
- **Files modified:** 8

## Accomplishments

- Added private, versioned Base64URL cursor encoding authenticated with a persisted HMAC key and tied to normalized filters, snapshot sequence, and keyset seek position.
- Added bounded limit-plus-one Room history paging with newest-first `(terminalCompletedAtEpochMillis, recordId)` ordering, inclusive time filters, exact AND semantics, and fixed first-page membership.
- Proved cursor misuse rejection, tie ordering, late-insert isolation, bridge capture-path preservation, storage recreation, migration reopen, and continuation on the API-36 emulator.

## Task Commits

1. **Task 1: Deliver one package-filtered newest-first cursor sequence** - `8a79a5b` (test), `46991c8` (feat)
2. **Task 2: Expand adversarial filters, cursor rejection, and durable query proof** - `565136d` (test)

## Files Created/Modified

- `agent-sdk-android/src/main/kotlin/io/github/ole/agentsdk/android/internal/DiagnosticCursorCodec.kt` - Private authenticated cursor protocol and persisted signing key.
- `agent-sdk-android/src/main/kotlin/io/github/ole/agentsdk/android/internal/DiagnosticHistoryStorage.kt` - Normalized, snapshot-bounded Room keyset history queries.
- `agent-sdk-android/src/main/kotlin/io/github/ole/agentsdk/android/internal/DiagnosticHistoryDatabase.kt` - DAO support for insertion-snapshot paging.
- `agent-sdk-android/src/main/kotlin/io/github/ole/agentsdk/android/AppFunctionSdk.kt` - Public typed history query routing.
- `agent-sdk-android/src/test/kotlin/io/github/ole/agentsdk/android/DiagnosticHistoryStorageTest.kt` - Filter, cursor, ordering, and recreation regressions.
- `agent-sdk-android/src/test/kotlin/io/github/ole/agentsdk/android/AndroidInvocationBridgeTest.kt` - Capture terminal-observation regression.
- `agent-sdk-android/src/androidTest/kotlin/io/github/ole/agentsdk/android/DiagnosticHistoryPersistenceTest.kt` - Instrumented migration/reopen continuation proof.

## Decisions Made

- Authenticated opaque tokens provide tamper detection and query binding, without treating the continuation protocol as a confidentiality boundary.
- The maximum persisted insertion sequence fixes a cursor sequence; records written later never enter it, regardless of terminal timestamp.

## Deviations from Plan

None - plan executed exactly as written.

## Issues Encountered

- The restricted sandbox could not access the local Gradle cache or ADB socket; the approved local execution environment ran all required verification successfully on `emulator-5554`.

## Known Stubs

None.

## Next Phase Readiness

- SDKH-02 now has automated unit and API-36 instrumented coverage for filter, cursor, persistence, and migration behavior.
- The history API remains read-only and does not expose payload search, deletion, expiry, retention, health, export, retry, replay, batching, or fallback behavior.

## Self-Check: PASSED

- Found all planned production, unit, and instrumented-test files.
- Found task commits `8a79a5b`, `46991c8`, and `565136d` in Git history.
