---
phase: quick
plan: 260807-jkd
subsystem: android-sdk-diagnostics
tags: [android, room, diagnostics, persistence, instrumentation]
requires: []
provides:
  - diagnostic-history.db as the sole canonical SDK diagnostics Room database filename
affects: [agent-sdk-api, app]
tech-stack:
  added: []
  patterns:
    - Treat retired database filenames only as ignored instrumentation fixtures; do not add compatibility storage paths
key-files:
  created: []
  modified:
    - agent-sdk-api/src/main/kotlin/io/github/ole/agentsdk/android/internal/diagnostics/DiagnosticStore.kt
    - agent-sdk-api/src/test/kotlin/io/github/ole/agentsdk/android/DiagnosticHistoryStorageTest.kt
    - agent-sdk-api/src/androidTest/kotlin/io/github/ole/agentsdk/android/DiagnosticHistoryPersistenceTest.kt
    - app/src/androidTest/java/io/github/ole/todo/data/TodoDiagnosticStoreIsolationTest.kt
key-decisions:
  - Rename diagnostics storage as a fresh canonical Room database without migration, import, dual-read, fallback, or aliases.
  - Keep the v1 SDK and Explorer database names only as obsolete ignored or cleanup fixtures.
duration: 7min
completed: 2026-08-07
status: complete
---

# Quick Task 260807-jkd: Rename Persisted Diagnostics Database Summary

**SDK diagnostic history now opens only `diagnostic-history.db`; superseded SDK v1 and Explorer files remain ignored test-only inputs.**

## Performance

- **Tasks:** 1
- **Files modified:** 4

## Accomplishments

- Changed `DiagnosticStore.DATABASE_NAME` and its canonical unit assertion to `diagnostic-history.db`.
- Retained close/reopen persistence coverage while ensuring the v1 SDK filename is seeded only as an obsolete input.
- Updated Todo isolation cleanup to retain the canonical SDK database and clean only obsolete SDK v1 and Explorer files.

## Task Commit

1. **Task 1: Rename the canonical store and preserve persistence/isolation contracts** — `361887b` (refactor)

## Decisions Made

- The database rename intentionally starts a fresh SDK history database; no migration, import, dual-read, fallback, or compatibility alias was added.
- `agent-sdk-diagnostic-history-v1.db` is now confined to obsolete-fixture and cleanup contexts.

## Deviations from Plan

None - plan executed exactly as written.

## Verification

- `./gradlew :agent-sdk-api:testDebugUnitTest` — PASS (`BUILD SUCCESSFUL`; 59 actionable tasks).
- `./gradlew :agent-sdk-api:connectedDebugAndroidTest :app:connectedDebugAndroidTest` — PASS on Android 16 / API 36 emulator: SDK persistence 1/1 and app instrumentation 45/45, with zero failures, errors, or skips.
- Source scan for `agent-sdk-diagnostic-history-v1.db`, `agent-sdk-diagnostic-history.db`, and `diagnostic-history.db` — PASS: canonical name occurs only in the production default and exact canonical assertions; v1 occurs only in obsolete fixture/cleanup contexts; pre-v1 has no source match.
- Focused documentation scan — PASS: no exact SDK database filename reference in README/docs/Explorer documentation.
- `git diff --check` — PASS.

## Known Stubs

None.

## Self-Check: PASSED

- Commit `361887b` exists in Git history.
- All four planned production/test files exist with the canonical name and fixture boundaries intact.
- No tracked files were deleted.
