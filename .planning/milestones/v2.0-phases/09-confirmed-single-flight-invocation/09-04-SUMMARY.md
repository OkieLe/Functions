---
phase: 09-confirmed-single-flight-invocation
plan: "04"
subsystem: invocation-results
tags: [bounded-results, typed-errors, no-retry]
dependency_graph:
  requires: [09-03]
  provides: [bounded-result-normalizer, typed-failure-presentation]
  affects: [09-05, phase-10-history]
tech_stack:
  added: []
  patterns: [bounded-result-tree, terminal-failure]
key_files:
  created:
    - explorer/src/main/java/io/github/ole/funcexplorer/invocation/InvocationResultModels.kt
    - explorer/src/main/java/io/github/ole/funcexplorer/invocation/InvocationResultNormalizer.kt
    - explorer/src/main/java/io/github/ole/funcexplorer/invocation/InvocationOutcomeScreen.kt
    - explorer/src/test/java/io/github/ole/funcexplorer/invocation/InvocationResultNormalizerTest.kt
    - explorer/src/test/java/io/github/ole/funcexplorer/invocation/InvocationNoRetryTest.kt
  modified: []
decisions:
  - Bound result depth and node count, emitting explicit Unsupported/Truncated nodes.
  - Terminal failure clears the old authorization; retry requires a fresh review cycle.
metrics:
  duration: pending
  completed_date: 2026-07-27
status: complete
---

# Phase 9 Plan 4: Bounded Results and No-Retry Summary

Added provider-neutral raw/result models and a bounded normalizer that sorts object fields, limits depth/nodes, and explicitly marks unsupported or truncated nodes. Added typed failure categories and an outcome surface that communicates fresh-review-only recovery without retrying the old authorization. Tests prove result bounds and terminal failure no-retry behavior.

## Verification

- `./gradlew :explorer:testDebugUnitTest` — BUILD SUCCESSFUL.
- Tests cover scalar/object mapping, deterministic paths, unsupported/depth and node-limit markers, and exactly one dispatch after terminal failure.
- No emulator, ADB, AOSP, provider, or installed invocation actions performed.

## Deviations from Plan

None — plan executed as written.

## Known Stubs

The outcome screen is a presentation seam; integration into the invocation route remains Plan 09-05 work.

## Self-Check: PASSED

All result models, normalizer, UI, tests, and summary exist; full unit suite passes.
