---
phase: 20-durable-diagnostics
plan: "03"
subsystem: diagnostics
tags: [android, room, kotlin, migrations, instrumentation, privacy]
requires:
  - phase: 20-durable-diagnostics
    provides: private Room diagnostic history, fixed-redacted envelope, and legacy v1/v2 SQL fixtures
provides:
  - Explicit v1/v2-to-current preservation migrations over the shipped database filename
  - Migrate-close-reopen public-query and namespace-isolation instrumentation coverage
  - Forced-open failure coverage that preserves legacy SQLite data and reports diagnostics unavailable
affects: [Android SDK diagnostics, DIA-03 verification]
tech-stack:
  added: []
  patterns: [direct legacy-to-current Room migrations, safe-envelope-only migration, fail-open migration evidence]
key-files:
  created:
    - agent-sdk-android/src/androidTest/kotlin/io/github/ole/agentsdk/android/DiagnosticHistoryMigrationTest.kt
  modified:
    - agent-sdk-android/src/main/kotlin/io/github/ole/agentsdk/android/internal/diagnostics/DiagnosticHistoryDatabase.kt
    - agent-sdk-android/src/main/kotlin/io/github/ole/agentsdk/android/internal/diagnostics/DiagnosticStore.kt
    - agent-sdk-android/src/androidTest/kotlin/io/github/ole/agentsdk/android/DiagnosticHistoryPersistenceTest.kt
key-decisions:
  - "Preserve v1 and v2 via direct, explicit forward migrations into the current safe envelope."
  - "A failed diagnostic open remains client-local and leaves the original legacy SQLite database untouched."
requirements-completed: [DIA-03]
coverage:
  - id: D1
    description: "Valid v1 and v2 histories migrate under the original filename, close, reopen, and remain reachable only in the reserved legacy namespace."
    requirement: DIA-03
    verification:
      - kind: integration
        ref: agent-sdk-android/src/androidTest/kotlin/io/github/ole/agentsdk/android/DiagnosticHistoryMigrationTest.kt
        status: unknown
    human_judgment: true
    rationale: "Instrumentation APK compiles, but no API-36+ Android device or emulator was attached to execute it."
  - id: D2
    description: "Forced legacy-store open failure preserves the original row and returns typed diagnostic unavailability without exposing sensitive fields."
    requirement: DIA-03
    verification:
      - kind: integration
        ref: agent-sdk-android/src/androidTest/kotlin/io/github/ole/agentsdk/android/DiagnosticHistoryMigrationTest.kt#forcedOpenFailureLeavesV1DatabaseUntouchedAndDiagnosticsUnavailable
        status: unknown
      - kind: unit
        ref: "./gradlew :agent-sdk-api:test :agent-sdk-android:testDebugUnitTest"
        status: pass
    human_judgment: true
    rationale: "The forced-failure instrumentation assertion compiles but needs an attached API-36+ target for execution."
metrics:
  duration: 5min
  completed: 2026-08-04
status: complete
---

# Phase 20 Plan 03: Preservation-First Diagnostics Migration Summary

**Legacy diagnostic databases now migrate directly from v1 or v2 into the current fixed-redacted Room envelope, with public reopen and fail-open failure evidence ready for API-36+ execution.**

## Accomplishments

- Registered direct, explicit v1-to-v4 and v2-to-v4 migrations under `agent-sdk-diagnostic-history.db`; no destructive fallback is configured.
- Added `MigrationTestHelper` coverage that seeds each retained legacy fixture, migrates, closes, recreates the public client, and verifies reserved-namespace-only access.
- Added a forced-open failure assertion that keeps the legacy source database readable while diagnostics returns `Unavailable`; the public-record surface is checked to exclude payload and provenance fields.

## Task Commits

1. **Task 1: Implement explicit legacy-to-current Room migrations** — `ad0e32b` (`feat`)
2. **Task 2: Instrument v1/v2 migrate, reopen, preserve, and forced-failure evidence** — `3d7b070` (`test`)

## Verification

- `./gradlew :agent-sdk-android:compileDebugAndroidTestKotlin` — passed.
- `./gradlew :agent-sdk-android:compileDebugAndroidTestKotlin :agent-sdk-api:test :agent-sdk-android:testDebugUnitTest` — passed.
- `./gradlew :agent-sdk-android:connectedDebugAndroidTest -Pandroid.testInstrumentationRunnerArguments.class=io.github.ole.agentsdk.android.DiagnosticHistoryMigrationTest,io.github.ole.agentsdk.android.DiagnosticHistoryPersistenceTest` — unrun: no connected devices.
- Full phase gate `./gradlew :agent-sdk-api:test :agent-sdk-android:testDebugUnitTest :agent-sdk-android:connectedDebugAndroidTest` — API/unit checks passed; connected test was unrun because no device was attached.

## Deviations from Plan

### Auto-fixed Issues

1. **[Rule 1 - Verification command] Corrected the connected-test filter.**
   - **Found during:** Task 2 verification.
   - **Issue:** Android's `connectedDebugAndroidTest` task does not support Gradle's `--tests` option.
   - **Fix:** Used the Android instrumentation runner `class` argument to select the required tests.
   - **Verification:** The APK built and Gradle reached device execution, then accurately reported no connected devices.

2. **[Rule 2 - Missing critical evidence] Added explicit forced-open failure proof.**
   - **Found during:** Task 2.
   - **Issue:** Existing recovery coverage did not prove that a seeded legacy source remained readable after forced open failure.
   - **Fix:** Used the existing test-only store factory seam to force opening failure and then queried the original v1 SQLite row directly.
   - **Verification:** Android test sources compile; API/unit gate passes.

3. **[Rule 3 - Plan/schema drift] Targeted the checked-in current Room schema v4.**
   - **Found during:** Task 1.
   - **Issue:** The plan names a version-3 schema artifact, but Plans 01/02 had already advanced the current Room database and export to v4.
   - **Fix:** Registered v1/v2 migrations directly to v4 and retained the existing v4 export rather than reverting current diagnostics features.
   - **Verification:** `compileDebugAndroidTestKotlin` passed and the migration test validates version 4.

**Total deviations:** 3 auto-fixed (Rule 1: 1, Rule 2: 1, Rule 3: 1). **Impact:** Essential preservation and evidence corrections only; no public API expansion or destructive migration path.

## Known Stubs

None.

## Issues Encountered

- No Android device or API-36+ emulator was attached. Connected migration instrumentation remains unrun and must be executed before treating device evidence as complete.

## Next Phase Readiness

- DIA-03 code and instrumentation coverage are ready for an API-36+ emulator/device run.
- Do not claim migration runtime proof until the connected tests are executed on that target.

## Self-Check: PASSED

- Verified the migration test and current Room v4 schema export exist.
- Verified task commits `ad0e32b` and `3d7b070` exist in git history.
