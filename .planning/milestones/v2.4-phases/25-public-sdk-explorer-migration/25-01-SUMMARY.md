---
phase: 25-public-sdk-explorer-migration
plan: 01
subsystem: explorer workflow
tags: [android, compose, public-sdk, diagnostics, staged-invocation]
requires:
  - phase: 24-clean-slate-diagnostics
    provides: durable public SDK diagnostic history
provides:
  - public-SDK package-to-terminal Explorer tracer
  - stable composed Explorer diagnostics namespace and recreation proof
affects: [25-02, 25-03, 25-04, 25-05, 26]
tech-stack:
  added: [agent-sdk-android]
  patterns: [ephemeral public staged handles, exact-issued descriptor selection, synchronous one-shot confirmation]
key-files:
  created:
    - explorer/src/main/java/io/github/ole/funcexplorer/ExplorerSdkComposition.kt
    - explorer/src/main/java/io/github/ole/funcexplorer/workflow/ExplorerWorkflowViewModel.kt
    - explorer/src/main/java/io/github/ole/funcexplorer/workflow/ExplorerWorkflowScreen.kt
    - explorer/src/test/java/io/github/ole/funcexplorer/ExplorerSdkDiagnosticsRecreationTest.kt
  modified:
    - explorer/src/main/java/io/github/ole/funcexplorer/MainActivity.kt
    - explorer/build.gradle.kts
key-decisions:
  - "Explorer holds only SDK-issued staged handles in ViewModel memory and clears prepared authority before invoke."
  - "Explorer uses the fixed io.github.ole.funcexplorer.sdk-history.v1 public diagnostics namespace."
patterns-established:
  - "Public composition: construct AppFunctionSdkClient only through ExplorerSdkComposition."
  - "One-shot approval: clear PreparedInvocation synchronously before launching invocation work."
requirements-completed: [EXP-01, EXP-02, EXP-03, EXP-05]
coverage:
  - id: D1
    description: Explicit package discovery through exact issued selection, prepared review, and one terminal approval.
    requirement: EXP-03
    verification:
      - kind: unit
        ref: explorer/src/test/java/io/github/ole/funcexplorer/workflow/ExplorerWorkflowViewModelTest.kt#exactPackageFlowUsesIssuedDescriptorAndInvokesOnlyOnce
        status: pass
    human_judgment: false
  - id: D2
    description: A recreated composed public client reads the fixed-redacted terminal diagnostic record under Explorer's stable namespace.
    requirement: EXP-05
    verification:
      - kind: unit
        ref: explorer/src/test/java/io/github/ole/funcexplorer/ExplorerSdkDiagnosticsRecreationTest.kt#stableCompositionNamespaceReturnsTerminalCorrelationAfterClientRecreation
        status: pass
    human_judgment: false
duration: 18min
completed: 2026-08-06
status: complete
---

# Phase 25 Plan 01: Public SDK Package-to-Terminal Tracer Summary

**Explorer now drives an explicit package-scoped SDK discovery, immutable staged review, and one-shot terminal invocation through the supported public client.**

## Performance

- **Duration:** 18 min
- **Tasks:** 2/2
- **Files modified:** 7
- **Verification:** `./gradlew :explorer:testDebugUnitTest` passed.

## Accomplishments

- Replaced MainActivity's visible journey with a public `AppFunctionSdkClient` workflow.
- Kept discovery/session/choice/prepared-call witnesses ephemeral, using only the exact SDK-issued descriptor instance.
- Added a fixed diagnostics namespace plus a public-only close/recreate regression that verifies the correlation ID survives.

## Task Commits

1. **Task 1: Deliver the public-SDK package-to-terminal tracer** — `2e705e6` (red test), `ac82c3c` (implementation)
2. **Task 2: Prove composed public diagnostics append and survive recreation** — `d03d17d` (red test), `798a86f` (implementation)

## Decisions Made

- The sole production client factory is `ExplorerSdkComposition`, configured with the opaque stable Explorer diagnostics namespace.
- Approval synchronously clears the prepared invocation before launching work, so repeated confirmations cannot replay it.

## Deviations from Plan

None - plan executed exactly as written.

## Known Stubs

The temporary single `title` tracer argument is intentional. Plan 25-02 replaces it with the bounded supported metadata/form projection; no empty or placeholder UI data is rendered.

## Next Phase Readiness

Plan 25-02 can expand the tracer into the supported metadata form subset and closed recovery states. Phase 26 remains the owner of privileged provider/device acceptance.

## Self-Check: PASSED

- Confirmed all public workflow, composition, and recreation-test files exist.
- Confirmed commits `2e705e6`, `ac82c3c`, `d03d17d`, and `798a86f` exist.
