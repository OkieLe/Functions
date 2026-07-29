---
phase: 09-confirmed-single-flight-invocation
plan: "01"
subsystem: invocation-review
tags: [immutable-review, confirmation, compose]
dependency_graph:
  requires: [08-02, 08-03]
  provides: [reviewed-invocation-contract, review-screen]
  affects: [09-02, 09-03]
tech_stack:
  added: []
  patterns: [ephemeral-review-token, bounded-shape-summary]
key_files:
  created:
    - explorer/src/main/java/io/github/ole/funcexplorer/invocation/InvocationModels.kt
    - explorer/src/main/java/io/github/ole/funcexplorer/invocation/InvocationReviewViewModel.kt
    - explorer/src/main/java/io/github/ole/funcexplorer/invocation/InvocationReviewScreen.kt
    - explorer/src/test/java/io/github/ole/funcexplorer/invocation/InvocationReviewViewModelTest.kt
    - explorer/src/test/java/io/github/ole/funcexplorer/invocation/InvocationReviewScreenTest.kt
  modified: []
decisions:
  - Keep review authorization tokens ephemeral and in-memory; dispatch remains a later plan.
  - Display only presence, canonical type, and bounded shape summaries, never raw argument values.
metrics:
  duration: pending
  completed_date: 2026-07-27
status: complete
---

# Phase 9 Plan 1: Immutable Reviewed Invocation Summary

Implemented the provider-neutral immutable review contract and Compose review surface. A valid canonical argument set can be frozen into a `ReviewedInvocation` containing the exact `FunctionKey`, canonical arguments, and ephemeral token. The review screen displays package/function identity and bounded field summaries with explicit Back and Confirm controls, without dispatch capability or raw serialized payloads.

## Verification

- `./gradlew :explorer:testDebugUnitTest` — BUILD SUCCESSFUL.
- ViewModel tests prove review freezing, one review transition, token creation, and discard/edit return.
- Compose tests prove exact target and bounded presence/type/shape summaries plus Confirm reachability.
- No emulator, ADB, AOSP, provider, or invocation actions performed.

## Deviations from Plan

None — plan executed as written.

## Known Stubs

None. Confirm is intentionally an inert callback until Plan 09-03 wires the single-flight dispatcher.

## Self-Check: PASSED

All five implementation/test files exist and the full Explorer unit suite passes.
