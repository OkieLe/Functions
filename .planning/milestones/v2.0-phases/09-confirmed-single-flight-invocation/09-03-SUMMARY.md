---
phase: 09-confirmed-single-flight-invocation
plan: "03"
subsystem: invocation-single-flight
tags: [cas, concurrency, duplicate-prevention]
dependency_graph:
  requires: [09-02]
  provides: [single-flight-invocation-coordinator]
  affects: [09-04, 09-05]
tech_stack:
  added: []
  patterns: [compare-and-set-state-machine, ephemeral-token]
key_files:
  created:
    - explorer/src/main/java/io/github/ole/funcexplorer/invocation/InvocationStateMachine.kt
    - explorer/src/test/java/io/github/ole/funcexplorer/invocation/InvocationStateMachineTest.kt
  modified: []
decisions:
  - Consume the review token before revalidation/dispatch using atomic state transitions.
  - Restored coordinators start Idle and hold no review token or replayable dispatch state.
metrics:
  duration: pending
  completed_date: 2026-07-27
status: complete
---

# Phase 9 Plan 3: CAS Single-Flight Dispatch Summary

Added a provider-neutral CAS-protected invocation coordinator. Review tokens are consumed before suspension, revalidation precedes dispatch, and only the frozen `ReviewedInvocation` reaches the dispatcher. Concurrent confirms produce one dispatcher call; changed contracts block without dispatch; restored coordinators contain no authorization token.

## Verification

- `./gradlew :explorer:testDebugUnitTest` — BUILD SUCCESSFUL.
- Tests cover eight concurrent confirmation attempts, stale contract blocking, exact one-call dispatch, and restored-state safety.
- No emulator, ADB, AOSP, provider, or installed invocation actions performed.

## Deviations from Plan

None — plan executed as written.

## Known Stubs

The dispatcher outcome is intentionally minimal until Plan 09-04 adds bounded result/error normalization.

## Self-Check: PASSED

Coordinator, tests, and summary exist; full Explorer unit suite passes.
