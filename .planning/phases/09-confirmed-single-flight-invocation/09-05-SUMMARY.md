---
phase: 09-confirmed-single-flight-invocation
plan: "05"
subsystem: invocation-integration
tags: [phase-integration, review-boundary, local-gate]
dependency_graph:
  requires: [09-01, 09-02, 09-03, 09-04]
  provides: [validated-to-review-integration-seam]
  affects: [installed-verification]
tech_stack:
  added: []
  patterns: [closed-validation-to-review-seam]
key_files:
  created:
    - explorer/src/main/java/io/github/ole/funcexplorer/invocation/InvocationIntegration.kt
    - explorer/src/test/java/io/github/ole/funcexplorer/invocation/InvocationIntegrationTest.kt
  modified: []
decisions:
  - Invalid or unsupported Phase 8 validation cannot create a review request.
  - Keep provider invocation wiring behind the existing dispatcher seam; installed execution remains a separately approved checkpoint.
metrics:
  duration: pending
  completed_date: 2026-07-27
status: checkpoint
---

# Phase 9 Plan 5: Local Integration Summary

Added the closed integration seam from Phase 8 `FormValidationResult.Valid` into immutable Phase 9 `ReviewedInvocation` requests. Invalid and unsupported validation results are blocked before review. The seam preserves FunctionKey, canonical arguments, and contract fingerprint without exposing raw payloads.

## Verification

- `./gradlew :explorer:testDebugUnitTest` — run after local integration changes.
- Tests cover valid canonical preparation and invalid/unsupported blocking.
- No emulator, ADB, AOSP, provider, or installed invocation actions performed.

## Installed Checkpoint

Fresh approval is required before any installed invocation verification. The approved sequence must inspect one supported FunctionKey, review exact target/arguments, confirm once, verify revalidation and one bounded result/error, and prove no duplicate or automatic retry. No second invocation is permitted.

## Self-Check: PASSED

Integration source/test files and summary are present; installed authority remains pending.
