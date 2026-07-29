---
phase: 11-independent-todo-verification
plan: "01"
subsystem: verification
tags: [independence, discovery, contract]
dependency_graph:
  requires: [10-06]
  provides: [local-provider-independence-proof]
  affects: [11-02]
tech_stack:
  added: []
  patterns: [source-boundary-contract-test]
key_files:
  created:
    - explorer/src/test/java/io/github/ole/funcexplorer/verification/IndependentTodoContractTest.kt
  modified: []
decisions:
  - Keep the six-function Todo inventory in verification tests/plans only; production Explorer remains provider-neutral.
metrics:
  duration: pending
  completed_date: 2026-07-27
status: complete
---

# Phase 11 Plan 1: Independent Todo Contract Summary

Added a local contract test that inventories the six provider functions and scans every Explorer production Kotlin source for provider package, DTO, and function-name coupling.

## Verification

- Focused `IndependentTodoContractTest` — passed.
- Full `./gradlew :explorer:testDebugUnitTest --no-daemon` — passed (123 tests).
- No ADB, emulator, SSH, remote AOSP, or code outside the test was changed.

## Self-Check: PASSED

The test and summary files exist, and only the planned test plus summary were added.
