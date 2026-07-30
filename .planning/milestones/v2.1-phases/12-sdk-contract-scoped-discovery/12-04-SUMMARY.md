---
phase: 12-sdk-contract-scoped-discovery
plan: "04"
subsystem: sdk-contract
tags: [kotlin, discovery, provenance, metadata, canonicalization]
requires:
  - phase: 12-03
    provides: snapshot membership selection and API-37 reconciliation
provides:
  - Client-owned SDK discovery witness validation for production selection
  - Pre-sort bounded metadata candidates and digest-backed enum truncation
affects: [phase-13, phase-14, agent-sdk-api, agent-sdk-android]
tech-stack:
  added: []
  patterns: [registry-bound discovery provenance, bounded canonical candidates, digest-backed loss evidence]
key-files:
  modified:
    - agent-sdk-api/src/main/kotlin/io/github/ole/agentsdk/api/AppFunctionClient.kt
    - agent-sdk-api/src/main/kotlin/io/github/ole/agentsdk/api/DiscoveryModels.kt
    - agent-sdk-api/src/main/kotlin/io/github/ole/agentsdk/api/MetadataNodes.kt
    - agent-sdk-api/src/main/kotlin/io/github/ole/agentsdk/api/CanonicalFingerprint.kt
    - agent-sdk-android/src/main/kotlin/io/github/ole/agentsdk/android/internal/AndroidDiscoveryClient.kt
    - agent-sdk-android/src/main/kotlin/io/github/ole/agentsdk/android/internal/AndroidMetadataNormalizer.kt
decisions:
  - "Production selection is authorized by the issuing AppFunctionClient's bounded witness registry, not public structural equality."
  - "Oversized enum values carry canonical retained-prefix, original-length, and SHA-256 evidence."
metrics:
  duration: 32min
  tasks: 2
  files: 11
completed: 2026-07-29
status: complete
---

# Phase 12 Plan 04: Final Gap Closure Summary

**SDK-issued discovery provenance for production selection, plus bounded canonical metadata candidates with collision-safe enum loss evidence.**

## Accomplishments

- Made `AppFunctionClient` the public selection authority so portable host fakes remain independent while Android selection validates an SDK-issued witness and exact discovery record.
- Added a bounded FIFO Android witness registry; absent, foreign, altered, or stale provenance produces a closed `ProvenanceUnavailable` result without provider data.
- Replaced raw scalar enum strings with typed complete/truncated representations; truncated values retain original length and lowercase SHA-256 digest in canonical fingerprints.
- Capped parameter, component, property, enum, and composition candidates before canonical sorting or output construction, preserving explicit omission evidence.

## Task Commits

1. Discovery witnesses — `3288949` (RED), `f476f08` (GREEN)
2. Metadata enum bounds — `2e06ca3` (RED), `b633438` (GREEN)

## Verification

- `./gradlew :agent-sdk-api:test --tests '*DiscoveryModelsTest' :agent-sdk-android:testDebugUnitTest --tests '*ApiCompatibilityTest'` — passed.
- `./gradlew :agent-sdk-api:test --tests '*CanonicalFingerprintTest' :agent-sdk-android:testDebugUnitTest --tests '*AndroidMetadataNormalizerTest' --tests '*ApiCompatibilityTest'` — passed.
- `./gradlew :agent-sdk-api:test :agent-sdk-android:testDebugUnitTest :explorer:testDebugUnitTest` — passed.

## Deviations from Plan

None - plan executed exactly as written.

## Known Stubs

None.

## Self-Check: PASSED

- All declared API, Android adapter, and test files exist.
- All four TDD commits exist.
