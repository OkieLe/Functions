---
phase: 24-clean-slate-sdk-diagnostics
plan: "02"
subsystem: testing
tags: [android, instrumentation, release-aar, diagnostics, room]
requires:
  - phase: 24-01
    provides: Clean SDK-owned Room v1 diagnostic history store
provides:
  - Public-only staged-AAR clean-history close/recreate regression
  - API 36 Todo-database isolation regression around obsolete diagnostic filenames
affects: [phase-25-explorer-migration, phase-26-provider-acceptance, release-readiness]
tech-stack:
  added: []
  patterns: [public-AAR diagnostic lifecycle probe, test-only cross-store instrumentation]
key-files:
  created:
    - app/src/androidTest/java/io/github/ole/todo/data/TodoDiagnosticStoreIsolationTest.kt
  modified:
    - agent-sdk-host-fixture/isolated-artifact-consumer/src/test/kotlin/io/github/ole/agentsdk/isolatedconsumer/IsolatedReleaseDiagnosticsRuntimeTest.kt
    - agent-sdk-host-fixture/build.gradle.kts
    - build.gradle.kts
    - app/build.gradle.kts
    - agent-sdk-android/build.gradle.kts
key-decisions:
  - "The isolated release-AAR host proves clean history and close/recreate with public SDK types only."
  - "The Todo app references the SDK solely from androidTest; obsolete SDK and Explorer files are ignored inputs."
requirements-completed: [DIA-01, DIA-02]
coverage:
  - id: D1
    description: Public staged release AAR returns a clean history page and remains usable after close/recreate.
    requirement: DIA-01
    verification:
      - kind: integration
        ref: "./gradlew :agent-sdk-host-fixture:phase24IsolatedReleaseDiagnosticsRuntimeProbe :agent-sdk-host-fixture:testDebugUnitTest"
        status: pass
      - kind: other
        ref: "./gradlew releaseReadinessCheck"
        status: pass
    human_judgment: false
  - id: D2
    description: Obsolete SDK and Explorer diagnostic filenames cannot change a persisted Todo row across SDK open/close and Todo database reopen.
    requirement: DIA-02
    verification:
      - kind: integration
        ref: "./gradlew :app:connectedDebugAndroidTest -Pandroid.testInstrumentationRunnerArguments.class=io.github.ole.todo.data.TodoDiagnosticStoreIsolationTest"
        status: pass
    human_judgment: false
duration: 26min
completed: 2026-08-05
status: complete
---

# Phase 24 Plan 02: External Clean-Store Diagnostics Summary

**A public-only staged-AAR clean-history restart probe and an API 36 regression proving SDK diagnostics cannot alter persisted Todo rows.**

## Accomplishments

- Replaced the old staged-AAR migration expectation with a public `AppFunctionSdk` clean-page and close/recreate regression, then registered it in release readiness.
- Added focused API 36 instrumentation that persists a complete Todo, places obsolete SDK and Explorer filenames beside it, opens/closes the configured SDK, and verifies the Todo is identical after reopening its Room database.
- Kept the Todo app's SDK edge strictly in `androidTestImplementation` and left Explorer production history untouched.

## Task Commits

1. **Task 1: Prove public release-AAR clean history and restart behavior** — `f33111b` (test), `b956871` (chore)
2. **Task 2: Prove obsolete diagnostic files cannot alter persisted Todo rows** — `d3dc3ac` (test), `88327fb` (fix)

## Verification

- `./gradlew :agent-sdk-host-fixture:phase24IsolatedReleaseDiagnosticsRuntimeProbe :agent-sdk-host-fixture:testDebugUnitTest` — passed.
- `./gradlew :agent-sdk-android:testDebugUnitTest :agent-sdk-host-fixture:testDebugUnitTest :agent-sdk-host-fixture:phase24IsolatedReleaseDiagnosticsRuntimeProbe` — passed.
- `./gradlew :app:connectedDebugAndroidTest -Pandroid.testInstrumentationRunnerArguments.class=io.github.ole.todo.data.TodoDiagnosticStoreIsolationTest` — passed on `Phone_API_36 (Android 16)`.
- `./gradlew releaseReadinessCheck` — passed and executed the Phase 24 clean-history probe.

## Decisions Made

- The release-AAR runtime assertion uses only `AppFunctionSdk` and public diagnostic API types; it has no SQLite setup, legacy fixture, or implementation-type dependency.
- The instrumentation test creates obsolete diagnostic filenames only as ignored filesystem inputs and never opens, deletes, imports, migrates, or writes either diagnostic store.

## Deviations from Plan

### Auto-fixed Issues

1. **[Rule 3 - Blocking] Published SDK API types to direct Android SDK project consumers**
   - **Found during:** Task 2
   - **Issue:** `agent-sdk-android` exposed `AppFunctionSdk` methods using API-module types but declared that module as an `implementation` dependency, so the planned test-only consumer could not compile `DiagnosticsConfiguration` or `AppFunctionSdkClient`.
   - **Fix:** Changed the SDK module dependency to `api(project(":agent-sdk-api"))`; the Todo app still depends on the SDK only from `androidTestImplementation`.
   - **Files modified:** `agent-sdk-android/build.gradle.kts`
   - **Commit:** `88327fb`

**Impact:** Required to compile the planned public-only test consumer; no production Todo or Explorer behavior changed.

## Known Stubs

None.

## Self-Check: PASSED

- The staged-AAR probe and Todo isolation instrumentation source files exist.
- All four task commits exist, and the release readiness plus focused API 36 instrumentation commands passed.

## Next Phase Readiness

Phase 25 can migrate Explorer-owned production history independently; Phase 26 can use the clean public diagnostics lifecycle as release acceptance evidence.
