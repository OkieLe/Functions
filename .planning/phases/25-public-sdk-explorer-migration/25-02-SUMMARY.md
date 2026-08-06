---
phase: 25-public-sdk-explorer-migration
plan: 02
subsystem: explorer workflow
tags: [android, compose, public-sdk, metadata, recovery]
requires: [25-01]
provides: [scoped discovery states, safe metadata form projection, terminal recovery mapping]
affects: [25-03, 25-04, 25-05, 26]
tech-stack:
  added: []
  patterns: [allow-listed metadata projection, fresh-flow terminal recovery]
key-files:
  created:
    - explorer/src/main/java/io/github/ole/funcexplorer/forms/PublicMetadataForm.kt
    - explorer/src/main/java/io/github/ole/funcexplorer/invocation/PublicInvocationOutcome.kt
  modified:
    - explorer/src/main/java/io/github/ole/funcexplorer/workflow/ExplorerWorkflowViewModel.kt
    - explorer/src/main/java/io/github/ole/funcexplorer/workflow/ExplorerWorkflowScreen.kt
    - explorer/src/test/java/io/github/ole/funcexplorer/workflow/ExplorerWorkflowViewModelTest.kt
    - explorer/src/test/java/io/github/ole/funcexplorer/forms/PublicMetadataFormTest.kt
    - explorer/src/test/java/io/github/ole/funcexplorer/invocation/PublicInvocationOutcomeTest.kt
key-decisions:
  - "Explorer renders only finite public scalar/object metadata and routes every lossy or unsupported form to an unavailable state."
  - "Terminal recovery never retains a PreparedInvocation; only argument rejection may return to editing."
metrics:
  duration: 22m
  tasks_completed: 2
  files_modified: 7
completed: 2026-08-06
status: complete
---

# Phase 25 Plan 02: Scoped Discovery and Safe Forms Summary

**Explorer now exposes typed package-scoped discovery, bounded public metadata forms, and one-shot terminal recovery without replay authority.**

## Accomplishments

- Added a distinct empty snapshot and typed discovery-problem presentation, with retry restricted to the submitted package.
- Projected only finite scalar and object metadata to canonical `PortableValue.Object` arguments; arrays, references, unions, parcelables, cycles, truncation, and unknown scalars remain explicitly unavailable.
- Mapped every public SDK terminal result to presentation guidance, allowing edit only for local argument rejection and fresh flow otherwise.

## Verification

- `./gradlew :explorer:testDebugUnitTest --tests io.github.ole.funcexplorer.workflow.ExplorerWorkflowViewModelTest --tests io.github.ole.funcexplorer.forms.PublicMetadataFormTest`
- `./gradlew :explorer:testDebugUnitTest --tests io.github.ole.funcexplorer.workflow.ExplorerWorkflowViewModelTest --tests io.github.ole.funcexplorer.invocation.PublicInvocationOutcomeTest`
- `./gradlew :explorer:testDebugUnitTest`

All passed.

## Task Commits

1. **Render exhaustive scoped discovery and supported public metadata forms** — `d151e9d` (red tests), `c0821da` (implementation)
2. **Render every terminal SDK outcome with fresh-flow recovery only** — `d0e0b86` (terminal-outcome coverage)

## Decisions Made

- Metadata is treated as untrusted descriptive input: any shape outside the finite allow-list is unavailable rather than rendered lossily.
- Terminal UI stores presentation data only. It never stores, reconstructs, or re-invokes a prepared SDK call.

## Deviations from Plan

### Auto-fixed Issues

**1. [Rule 3 - Blocking] Shared terminal presentation mapping was needed by the workflow state introduced for Task 1.**
- **Fix:** Added `PublicInvocationOutcome` with the discovery/form implementation so the intermediate commit remains buildable; completed exhaustive terminal mapping coverage in Task 2.
- **Commit:** `c0821da`, `d0e0b86`

## Known Stubs

None.

## Self-Check: PASSED

- Confirmed public form and terminal-presentation sources exist.
- Confirmed commits `d151e9d`, `c0821da`, and `d0e0b86` exist.
