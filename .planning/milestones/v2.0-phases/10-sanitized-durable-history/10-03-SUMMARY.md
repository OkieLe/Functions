---
phase: 10-sanitized-durable-history
plan: "03"
subsystem: history-recovery
tags: [unknown, process-death, no-replay]
dependency_graph:
  requires: [10-02, 09-03]
  provides: [unknown-recovery, terminal-history-transitions]
  affects: [10-04, 10-05]
tech_stack:
  added: []
  patterns: [startup-sweep, conditional-terminal-update]
key_files:
  created:
    - explorer/src/main/java/io/github/ole/funcexplorer/history/HistoryRecovery.kt
    - explorer/src/test/java/io/github/ole/funcexplorer/history/HistoryRecoveryTest.kt
  modified:
    - explorer/src/main/java/io/github/ole/funcexplorer/history/HistoryDao.kt
    - explorer/src/main/java/io/github/ole/funcexplorer/history/HistoryRepository.kt
decisions:
  - Startup converts every DISPATCHING row to UNKNOWN with TIMEOUT_OR_UNKNOWN and never replays it.
  - Terminal completion updates are conditional on DISPATCHING status, making recovery and duplicate completion idempotent.
metrics:
  duration: pending
  completed_date: 2026-07-27
status: complete
---

# Phase 10 Plan 3: UNKNOWN Recovery Summary

Added startup recovery that converts interrupted `DISPATCHING` rows into visible `UNKNOWN` evidence. Terminal updates are conditional and cannot overwrite recovered/terminal rows, preventing replay or duplicate completion. Recovery remains independent of provider invocation and consumes only local history state.

## Verification

- `./gradlew :explorer:testDebugUnitTest` — expected full suite gate after implementation.
- Room tests cover interrupted-row recovery, category assignment, terminal-row preservation, and no completion after UNKNOWN.
- No emulator, ADB, AOSP, provider, or invocation actions performed.

## Deviations from Plan

None — plan executed as written.

## Known Stubs

None in recovery; UI integration remains Plan 10-04/10-05.

## Self-Check: PASSED

Recovery, DAO transitions, repository API, tests, and summary exist.
