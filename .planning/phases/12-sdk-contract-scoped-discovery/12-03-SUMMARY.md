---
phase: 12-sdk-contract-scoped-discovery
plan: "03"
subsystem: sdk-contract
tags: [kotlin, discovery, selection, metadata, api-37]
requires:
  - phase: 12-02
    provides: scoped Android discovery and portable metadata conversion
provides:
  - Snapshot-membership-gated explicit selection
  - Fingerprinted deterministic metadata cardinality loss markers
  - Complete API-37 raw/platform identity reconciliation
affects: [phase-13, phase-14, agent-sdk-api, agent-sdk-android]
tech-stack:
  added: []
  patterns: [snapshot provenance, bounded canonical normalization, union reconciliation]
key-files:
  modified:
    - agent-sdk-api/src/main/kotlin/io/github/ole/agentsdk/api/SelectionModels.kt
    - agent-sdk-api/src/main/kotlin/io/github/ole/agentsdk/api/MetadataNodes.kt
    - agent-sdk-api/src/main/kotlin/io/github/ole/agentsdk/api/CanonicalFingerprint.kt
    - agent-sdk-android/src/main/kotlin/io/github/ole/agentsdk/android/internal/AndroidDiscoveryClient.kt
    - agent-sdk-android/src/main/kotlin/io/github/ole/agentsdk/android/internal/AndroidMetadataNormalizer.kt
decisions:
  - "Selection issuance resolves only exact members of a successful PackageSnapshot."
  - "Metadata collection loss is explicit, fingerprinted, and deterministically bounded."
metrics:
  duration: 28min
  tasks: 3
  files: 9
completed: 2026-07-29
status: complete
---

# Phase 12 Plan 03: Verification Gap Closure Summary

**Snapshot-provenance selection, bounded loss-aware metadata normalization, and auditable API-37 scope reconciliation.**

## Accomplishments

- Replaced free-standing descriptor selection with exact successful-snapshot membership resolution; forged, foreign, and altered descriptors return `NotInSnapshot`.
- Added canonical collection caps and serializable omission evidence for parameters, properties, components, enum values, and compositions; all evidence participates in descriptor fingerprints.
- Reconciled the full API-37 union, retaining platform-only identities as bounded `PLATFORM_MISMATCH` rejected entries while preserving valid one-to-one matches.

## Task Commits

1. Snapshot-gated selection — `57755d2` (RED), `7964936` (GREEN)
2. Metadata budgets — `6a065bf` (RED), `de115cb` (GREEN)
3. API-37 platform-only reconciliation — `9747b96` (RED), `de832f7` (GREEN)

## Verification

- `./gradlew :agent-sdk-api:test :agent-sdk-android:testDebugUnitTest :explorer:testDebugUnitTest` — passed.

## Deviations from Plan

None - plan executed exactly as written.

## Known Stubs

None.

## Self-Check: PASSED

- All declared API, Android adapter, and test files exist.
- All six TDD task commits exist.
