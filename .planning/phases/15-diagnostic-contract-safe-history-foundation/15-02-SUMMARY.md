---
phase: 15-diagnostic-contract-safe-history-foundation
plan: 02
subsystem: database
tags: [android, room, ksp, diagnostics, persistence]
requires:
  - phase: 15-01
    provides: Android-free safe diagnostic envelope and bounded viewport contract
provides:
  - Private Room v1 persistence for the D-03 diagnostic envelope
  - Generated schema and reopen/order persistence coverage
affects: [15-03, diagnostic history, Android SDK invocation recording]
tech-stack:
  added: [AndroidX Room 2.8.4, KSP]
  patterns: [private fail-open diagnostics repository, generated Room schema export]
key-files:
  created:
    - agent-sdk-android/src/main/kotlin/io/github/ole/agentsdk/android/internal/DiagnosticHistoryStorage.kt
    - agent-sdk-android/src/main/kotlin/io/github/ole/agentsdk/android/internal/DiagnosticHistoryDatabase.kt
    - agent-sdk-android/schemas/io.github.ole.agentsdk.android.internal.DiagnosticHistoryDatabase/1.json
  modified:
    - agent-sdk-android/build.gradle.kts
key-decisions:
  - "Persist only the D-03 envelope as scalar Room columns; scope and outcome enums use their stable names."
  - "Storage construction, writes, reads, mappings, and close operations fail open to an empty diagnostic viewport."
patterns-established:
  - "Diagnostics Room storage is internal and contains no retention, cleanup, delete, health, or destructive-migration API."
requirements-completed: [SDKH-01, SDKH-03]
coverage:
  - id: D1
    description: Private Room v1 storage retains only safe envelopes with deterministic bounded newest-first queries.
    requirement: SDKH-01
    verification:
      - kind: unit
        ref: agent-sdk-android/src/test/kotlin/io/github/ole/agentsdk/android/DiagnosticHistoryStorageTest.kt
        status: pass
    human_judgment: false
  - id: D2
    description: Device-level reopen behavior and packaged schema-asset privacy checks are ready for an API-36+ device.
    requirement: SDKH-01
    verification:
      - kind: integration
        ref: agent-sdk-android/src/androidTest/kotlin/io/github/ole/agentsdk/android/DiagnosticHistoryPersistenceTest.kt
        status: unknown
    human_judgment: true
    rationale: Connected verification could not run because the attached device is API 35 and the SDK minSdk is 36.
duration: 9min
completed: 2026-07-31
status: complete
---

# Phase 15 Plan 02: Private Room Safe-Envelope Persistence Summary

**Private Room v1 storage persists only the approved diagnostic envelope with restart-safe bounded ordering and silent fail-open behavior.**

## Performance

- **Duration:** 9 min
- **Started:** 2026-07-31T02:56:09Z
- **Completed:** 2026-07-31T03:05:03Z
- **Tasks:** 2/2
- **Files modified:** 6

## Accomplishments

- Added KSP-configured Room v1 storage to `agent-sdk-android` only and committed its generated schema.
- Persisted the exact D-03 envelope, including `FunctionScope` and availability-only Boolean detail metadata, with no raw or surrogate provider/exception data.
- Added unit and connected-device reopen/schema tests for deterministic ordering and bound normalization.

## Task Commits

1. **Task 1: create an internal Room v1 safe-envelope repository and schema export** - `a3da5e9` (test), `dac8e04` (feat)
2. **Task 2: prove device reopen persistence and schema-ready migration discipline** - `0231ed8` (test)

## Files Created/Modified

- `agent-sdk-android/build.gradle.kts` - Enables KSP, Room dependencies, schema export, test assets, and instrumentation tests.
- `agent-sdk-android/src/main/kotlin/io/github/ole/agentsdk/android/internal/DiagnosticHistoryStorage.kt` - Internal entity/DAO/repository with bounded safe mapping and failure isolation.
- `agent-sdk-android/src/main/kotlin/io/github/ole/agentsdk/android/internal/DiagnosticHistoryDatabase.kt` - Private Room v1 database factory without destructive migration fallback.
- `agent-sdk-android/schemas/io.github.ole.agentsdk.android.internal.DiagnosticHistoryDatabase/1.json` - KSP-generated baseline schema.
- `agent-sdk-android/src/test/kotlin/io/github/ole/agentsdk/android/DiagnosticHistoryStorageTest.kt` - Unit coverage for reopen, scope, Boolean, tie-break ordering, and bounds.
- `agent-sdk-android/src/androidTest/kotlin/io/github/ole/agentsdk/android/DiagnosticHistoryPersistenceTest.kt` - API-36+ device persistence and schema-asset coverage.

## Decisions Made

- Enum values are persisted as their stable names, keeping the table limited to the approved envelope fields.
- Any storage failure yields diagnostic absence; it neither logs unsafe data nor changes dispatch behavior.

## Deviations from Plan

None - plan implementation executed as written.

## Issues Encountered

- `:agent-sdk-android:connectedDebugAndroidTest` could not run because the sole attached device is API 35 while the Android module requires API 36+. The connected test compiled successfully and remains ready for compatible-device verification.

## User Setup Required

None - no external service configuration required.

## Next Phase Readiness

Plan 15-03 can decorate the Android invocation bridge with this private, fail-open storage. Run the connected test on an API-36+ emulator/device before release validation.

## Self-Check: PASSED

- All six planned implementation/test/schema files exist.
- Task commits `a3da5e9`, `dac8e04`, and `0231ed8` exist in git history.

---
*Phase: 15-diagnostic-contract-safe-history-foundation*
*Completed: 2026-07-31*
