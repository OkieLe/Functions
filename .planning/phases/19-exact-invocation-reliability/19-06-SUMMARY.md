---
phase: 19-exact-invocation-reliability
plan: "06"
subsystem: android-diagnostics
tags: [java, sqlite, diagnostics, jvm-boundary]
requires:
  - phase: 19-04
    provides: facade-only Android SDK migration baseline
provides:
  - package-private Java SQLite diagnostic history store
  - reflection-only JVM visibility regression coverage
affects: [19-07, 19-08, release-abi]
tech-stack:
  added: [Java package-private implementation]
  patterns: ["Kotlin facade delegates to Java package-private persistence", "test-source reflection for bytecode visibility"]
key-files:
  created:
    - agent-sdk-android/src/main/java/io/github/ole/agentsdk/android/JavaDiagnosticHistoryStore.java
    - agent-sdk-android/src/test/kotlin/io/github/ole/agentsdk/android/JavaBoundaryTest.kt
  modified:
    - agent-sdk-android/src/main/kotlin/io/github/ole/agentsdk/android/AppFunctionSdk.kt
    - agent-sdk-android/src/test/kotlin/io/github/ole/agentsdk/android/DiagnosticHistoryStorageTest.kt
key-decisions:
  - "Diagnostics SQLite, cursor signing, redaction, and row mapping live in package-private Java bytecode."
  - "Tests inspect implementation visibility via reflection without adding a consumer-callable seam."
metrics:
  duration: 18m
  completed: 2026-08-03
status: complete
---

# Phase 19 Plan 06: Java Diagnostics Boundary Summary

Java package-private SQLite diagnostics preserve persisted redacted history, signed cursor paging, and fail-open observation behind the portable client facade.

## Accomplishments

- Migrated the dirty consolidation's compiled diagnostics implementation to `JavaDiagnosticHistoryStore` with private nested database and cursor helpers.
- Retained database naming, schema upgrade, newest-first snapshot paging, query-bound cursors, payload redaction, bounded history, and fail-open handling.
- Added persistence/reopen and reflection-only bytecode-boundary coverage.

## Task Commits

- `0d736e3` — feat(19-06): move diagnostics behind Java boundary
- `542d2c7` — test(19-06): enforce Java diagnostic boundary

## Verification

- `./gradlew :agent-sdk-android:testDebugUnitTest --tests 'io.github.ole.agentsdk.android.DiagnosticHistoryStorageTest' --tests 'io.github.ole.agentsdk.android.AndroidInvocationNoRetryTest'` — passed.
- `./gradlew :agent-sdk-android:testDebugUnitTest --tests 'io.github.ole.agentsdk.android.JavaBoundaryTest' --tests 'io.github.ole.agentsdk.android.DiagnosticHistoryStorageTest'` — passed.
- `git diff --check` — passed.

## Deviations from Plan

None - Plan 19-05's uncommitted consolidation was treated only as the required migration baseline and was not executed or credited.

## Known Stubs

None.

## Self-Check: PASSED

- Required Java store and reflection test exist.
- Task commits `0d736e3` and `542d2c7` exist.
