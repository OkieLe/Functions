---
phase: 24-clean-slate-sdk-diagnostics
plan: "01"
subsystem: database
tags: [android, room, diagnostics, cursor, privacy]
requires:
  - phase: 23-private-android-reliability
    provides: private SDK diagnostics with public history contracts
provides:
  - Clean SDK-owned Room v1 diagnostic history store
  - Bounded, redacted, cursor-stable diagnostic history and clean reopen proof
  - V1-only diagnostic schema and retired migration artifacts guard
affects: [phase-24-plan-02, phase-26-provider-acceptance]
tech-stack:
  added: []
  patterns: [clean-store Room identity, scoped cursor key rotation, source-artifact guard]
key-files:
  created:
    - agent-sdk-android/schemas/io.github.ole.agentsdk.android.internal.diagnostics.DiagnosticHistoryDatabase/1.json
  modified:
    - agent-sdk-android/src/main/kotlin/io/github/ole/agentsdk/android/internal/diagnostics/DiagnosticStore.kt
    - agent-sdk-android/src/androidTest/kotlin/io/github/ole/agentsdk/android/DiagnosticHistoryPersistenceTest.kt
    - agent-sdk-android/build.gradle.kts
key-decisions:
  - "D-02 confirmed: legacy SDK and Explorer diagnostic files are ignored without migration, import, cleanup, or dual-write."
  - "Cursor state uses the v1 preference/key namespace and payload version 2, so legacy cursors are unsupported."
patterns-established:
  - "SDK Room diagnostics use one distinct clean database identity and a bare Room builder."
  - "Artifact guards verify active source, fixtures, and schemas rather than preserving retired migration evidence."
requirements-completed: [DIA-01, DIA-02]
coverage:
  - id: D1
    description: Clean SDK Room v1 history remains bounded, redacted, cursor-stable, and usable after reopen.
    requirement: DIA-01
    verification:
      - kind: unit
        ref: "./gradlew :agent-sdk-android:testDebugUnitTest"
        status: pass
    human_judgment: false
  - id: D2
    description: Public configured SDK clients ignore obsolete SDK and Explorer database names and reopen the clean store.
    requirement: DIA-02
    verification:
      - kind: integration
        ref: "./gradlew :agent-sdk-android:connectedDebugAndroidTest"
        status: pass
      - kind: other
        ref: "./gradlew :agent-sdk-android:assembleDebug :agent-sdk-android:verifyCleanDiagnosticHistoryArtifacts"
        status: pass
    human_judgment: false
duration: 34min
completed: 2026-08-05
status: complete
---

# Phase 24 Plan 01: Clean SDK Diagnostics Summary

**A private Room v1 diagnostics store with redacted, bounded cursor history that cleanly reopens while ignoring legacy SDK and Explorer files.**

## Accomplishments

- Replaced the retired diagnostic migration graph with `agent-sdk-diagnostic-history-v1.db` and v1-scoped cursor authentication.
- Preserved privacy-at-write, per-namespace retention, snapshot cursor paging, typed cursor rejection, and public history contracts.
- Replaced migration fixture instrumentation with public clean-open/reopen coverage and generated the sole supported Room schema artifact.

## Task Commits

1. **Task 1: Clean v1 Room tracer** — `b551962`, `83f6c38`
2. **Task 3: Clean-store instrumentation and fixture retirement** — `36062d2`
3. **Task 4: V1 schema and artifact guard** — `daf3bc0`
4. **Verification repair:** `ec40c3b`

## Verification

- `./gradlew :agent-sdk-android:testDebugUnitTest` — passed.
- `./gradlew :agent-sdk-android:connectedDebugAndroidTest` — passed on `Phone_API_36 (Android 16)`.
- `./gradlew :agent-sdk-android:assembleDebug :agent-sdk-android:verifyCleanDiagnosticHistoryArtifacts` — passed.

## Decisions Made

- Confirmed the D-02 clean-store boundary before deleting migration fixtures: historical SDK and Explorer files remain unobserved and untouched.
- Kept all public diagnostic result/query models, fail-open observation, and Explorer production code unchanged.

## Deviations from Plan

### Auto-fixed Issues

1. **[Rule 3 - Blocking] Used Gradle's supported instrumentation filter**
   - The planned `connectedDebugAndroidTest --tests` form is unsupported by Android Gradle tasks.
   - Re-ran it with `-Pandroid.testInstrumentationRunnerArguments.class=io.github.ole.agentsdk.android.DiagnosticHistoryPersistenceTest`.

2. **[Rule 1 - Bug] Corrected the staged-AAR class-file access check**
   - Removing the migration-only database companion changed the constant-pool layout and exposed a test that read the constant-pool count as access flags.
   - The test now parses class-file access flags after the constant pool and removes the retired companion from its private-type manifest.
   - Committed in `ec40c3b`.

## Self-Check: PASSED

- The sole schema exists at `agent-sdk-android/schemas/io.github.ole.agentsdk.android.internal.diagnostics.DiagnosticHistoryDatabase/1.json`.
- All listed implementation commits exist and the active diagnostic source/asset/schema guard passes.

## Next Phase Readiness

Plan 02 can rely on the clean SDK history identity; Phase 26 remains responsible for the real installed provider discovery-to-invocation append journey.
