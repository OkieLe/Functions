---
phase: 25
slug: public-sdk-explorer-migration
status: planned
nyquist_compliant: true
wave_0_complete: false
created: 2026-08-05
---

# Phase 25 — Validation Strategy

## Test Infrastructure

| Property | Value |
|----------|-------|
| Framework | JUnit 4, Robolectric, Compose UI tests, coroutine tests, and API-36 instrumentation |
| Config | `explorer/build.gradle.kts` |
| Quick command | `./gradlew :explorer:testDebugUnitTest` |
| Full command | `./gradlew :explorer:testDebugUnitTest :agent-sdk-api:test :agent-sdk-android:testDebugUnitTest` |

## Sampling Rate

- After each task: run its `<verify>` command.
- After Waves 1–4: run `./gradlew :explorer:testDebugUnitTest`.
- After Wave 5 and before `$gsd-verify-work`: run the full command above plus the focused API-36 ExplorerDiagnosticsPersistenceTest command.
- Phase 26 alone owns artifact-style consumer validation, AOSP assets/permissions, and installed privileged package-entry-to-reopened-history acceptance.

## Per-Task Verification Map

| Task | Plan | Wave | Requirements | Evidence | Command |
|------|------|------|--------------|----------|---------|
| 25-01-01 | 01 | 1 | EXP-01, EXP-02, EXP-03 | explicit package tracer; exact issued selection; immutable review; one invoke | `./gradlew :explorer:testDebugUnitTest --tests io.github.ole.funcexplorer.workflow.ExplorerWorkflowViewModelTest` |
| 25-01-02 | 01 | 1 | EXP-03, EXP-04 | stable nonblank diagnostics namespace remains public-history-enabled after close/recreate | `./gradlew :explorer:connectedDebugAndroidTest -Pandroid.testInstrumentationRunnerArguments.class=io.github.ole.funcexplorer.ExplorerDiagnosticsPersistenceTest` |
| 25-02-01 | 02 | 2 | EXP-01, EXP-02 | distinct discovery states and resolved safe Todo metadata subset | `./gradlew :explorer:testDebugUnitTest --tests io.github.ole.funcexplorer.forms.PublicMetadataFormTest --tests io.github.ole.funcexplorer.workflow.ExplorerWorkflowViewModelTest` |
| 25-02-02 | 02 | 2 | EXP-03 | closed terminal recovery and no replay/reconstruction | `./gradlew :explorer:testDebugUnitTest --tests io.github.ole.funcexplorer.workflow.ExplorerWorkflowViewModelTest` |
| 25-03-01 | 03 | 3 | EXP-04 | bounded SDK history pages, empty/unavailable/invalid-cursor states | `./gradlew :explorer:testDebugUnitTest --tests io.github.ole.funcexplorer.history.SdkDiagnosticHistoryViewModelTest` |
| 25-03-02 | 03 | 3 | EXP-04 | theme remains after readiness extraction | `./gradlew :explorer:testDebugUnitTest --tests io.github.ole.funcexplorer.ui.ExplorerThemeTest` |
| 25-04-01 | 04 | 4 | EXP-04, EXP-05 | exact deletion manifest and Phase 26 asset fence | `test -f .planning/phases/25-public-sdk-explorer-migration/25-DELETION-MANIFEST.md` |
| 25-04-02 | 04 | 4 | EXP-03, EXP-04, EXP-05 | legacy authority/history/smoke code and tests retired | `./gradlew :explorer:testDebugUnitTest` |
| 25-05-01 | 05 | 5 | EXP-04, EXP-05 | dependency removal occurs after manifest completion | `./gradlew :explorer:assembleDebug :explorer:testDebugUnitTest --tests io.github.ole.funcexplorer.ExplorerIndependenceTest` |
| 25-05-02 | 05 | 5 | EXP-05 | exhaustive source/build public-boundary mutations | `./gradlew :explorer:testDebugUnitTest --tests io.github.ole.funcexplorer.ExplorerPublicSdkBoundaryTest --tests io.github.ole.funcexplorer.ExplorerIndependenceTest :agent-sdk-api:test :agent-sdk-android:testDebugUnitTest` |

## Wave 0 Requirements

- Add public workflow, metadata, outcome, SDK history, theme, diagnostics recreation, and public-boundary tests as their owning tasks create the new sources.
- Replace every legacy source test in `25-DELETION-MANIFEST.md` with the mapped public-surface test before deleting it.

## Manual-Only Verifications

| Behavior | Requirement | Owner |
|----------|-------------|-------|
| Real authorized Android 16+/AOSP Todo call appends a record visible after Explorer reopen | EXP-04 / AOSP-02 | Phase 26 |

## Validation Sign-Off

- [x] Every task has an automated command.
- [x] Sampling is continuous through all five waves.
- [x] The instrumentation recreation check is additive and does not replace Phase 26 privileged acceptance.
