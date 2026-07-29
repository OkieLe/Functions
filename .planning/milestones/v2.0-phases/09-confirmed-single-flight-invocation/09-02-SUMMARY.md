---
phase: 09-confirmed-single-flight-invocation
plan: "02"
subsystem: invocation-revalidation
tags: [metadata, enabled-state, stale-review]
dependency_graph:
  requires: [09-01]
  provides: [fresh-contract-revalidation]
  affects: [09-03]
tech_stack:
  added: []
  patterns: [provider-neutral-revalidation, fail-closed-review]
key_files:
  created:
    - explorer/src/main/java/io/github/ole/funcexplorer/invocation/InvocationRevalidator.kt
    - explorer/src/test/java/io/github/ole/funcexplorer/invocation/InvocationRevalidatorTest.kt
  modified:
    - explorer/src/main/java/io/github/ole/funcexplorer/invocation/InvocationModels.kt
    - explorer/src/main/java/io/github/ole/funcexplorer/invocation/InvocationReviewViewModel.kt
    - explorer/src/test/java/io/github/ole/funcexplorer/invocation/InvocationReviewViewModelTest.kt
decisions:
  - Bind an optional normalized contract fingerprint to the immutable review and block changed contracts.
  - Missing, disabled, or changed targets clear the review and require a fresh editing/review cycle.
metrics:
  duration: pending
  completed_date: 2026-07-27
status: complete
---

# Phase 9 Plan 2: Fresh Contract Revalidation Summary

Added a provider-neutral `InvocationRevalidator` that checks target presence, normalized contract fingerprint, and enabled state immediately before future dispatch. Stale or unavailable targets return typed blocking reasons. The review ViewModel now carries the contract fingerprint and exposes a stale-review transition back to editing; no dispatch wiring was added.

## Verification

- `./gradlew :explorer:testDebugUnitTest` — BUILD SUCCESSFUL.
- Tests cover unchanged enabled contracts, changed schema, missing target, disabled target, and stale-review clearing.
- No emulator, ADB, AOSP, provider, or invocation actions performed.

## Deviations from Plan

None — plan executed as written.

## Known Stubs

None. Dispatcher integration remains intentionally deferred to Plan 09-03.

## Self-Check: PASSED

All modified/created files exist and the full Explorer unit suite passes.
