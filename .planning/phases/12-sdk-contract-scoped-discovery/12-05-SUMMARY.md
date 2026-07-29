---
phase: 12-sdk-contract-scoped-discovery
plan: "05"
subsystem: sdk-contract
tags: [kotlin, abi, provenance, metadata, normalization]
requires:
  - phase: 12-04
    provides: registry-bound selection and bounded metadata candidates
provides:
  - ABI-private production discovery provenance bound to the issuing Android client
  - Per-normalization terminal output budget for metadata loss evidence
affects: [phase-13, phase-14, agent-sdk-api, agent-sdk-android]
tech-stack:
  added: []
  patterns: [identity-bound discovery authority, charged terminal metadata budget]
key-files:
  created:
    - agent-sdk-api/src/test/kotlin/io/github/ole/agentsdk/api/DiscoveryWitnessAbiTest.kt
  modified:
    - agent-sdk-api/src/main/kotlin/io/github/ole/agentsdk/api/DiscoveryModels.kt
    - agent-sdk-android/src/main/kotlin/io/github/ole/agentsdk/android/internal/AndroidDiscoveryClient.kt
    - agent-sdk-android/src/main/kotlin/io/github/ole/agentsdk/android/internal/AndroidMetadataNormalizer.kt
    - agent-sdk-android/src/test/kotlin/io/github/ole/agentsdk/android/AndroidMetadataNormalizerTest.kt
decisions:
  - "Production selection authority is an Android-client identity registry, not a serializable public witness value."
  - "Metadata conversion reserves its final capacity slot for one terminal node-budget marker."
requirements-completed: [SDKD-01, SDKD-02, SDKD-03, SDKI-05]
coverage:
  - id: D1
    description: "Only an exact completed discovery from its issuing Android client can produce a selection."
    requirement: SDKD-03
    verification:
      - kind: unit
        ref: "agent-sdk-api/src/test/kotlin/io/github/ole/agentsdk/api/DiscoveryWitnessAbiTest.kt; agent-sdk-android/src/test/kotlin/io/github/ole/agentsdk/android/ApiCompatibilityTest.kt"
        status: pass
    human_judgment: false
  - id: D2
    description: "Metadata normalization pre-caps collections and terminates under one shared budget."
    requirement: SDKD-01
    verification:
      - kind: unit
        ref: "agent-sdk-android/src/test/kotlin/io/github/ole/agentsdk/android/AndroidMetadataNormalizerTest.kt"
        status: pass
    human_judgment: false
metrics:
  duration: 7min
  tasks: 2
  files: 7
completed: 2026-07-29
status: complete
---

# Phase 12 Plan 05: ABI Provenance and Terminal Metadata Budget Summary

**Android-client identity-bound selection authority and a strict terminal budget for normalized metadata evidence.**

## Accomplishments

- Removed the public serializable discovery-witness type and bind production selections only to exact discovery and descriptor instances registered by the issuing Android client.
- Added compiled-ABI regression coverage proving no public witness construction, copy, token, or minting path remains, while portable fake clients and selection revalidation remain available.
- Added call-scoped metadata accounting that charges collection truncation, cycle, unsupported, and provider-text evidence and reserves one final node-budget marker.
- Added adversarial regression coverage for collection-loss exhaustion, active reference cycles, and repeated acyclic reference resolution.

## Task Commits

1. Task 12-05-01 — `ddbc529` (RED), `a3456ff` (GREEN)
2. Task 12-05-02 — `b3f0ed5` (RED), `23b5d23` (GREEN)

## Verification

- `./gradlew :agent-sdk-api:test --tests '*DiscoveryModelsTest' --tests '*DiscoveryWitnessAbiTest' :agent-sdk-android:testDebugUnitTest --tests '*ApiCompatibilityTest'` — passed.
- `./gradlew :agent-sdk-api:test :agent-sdk-android:testDebugUnitTest --tests '*AndroidMetadataNormalizerTest' --tests '*ApiCompatibilityTest'` — passed.
- `./gradlew :agent-sdk-api:test :agent-sdk-android:testDebugUnitTest :explorer:testDebugUnitTest` — passed.

## Decisions Made

- Production provenance is intentionally non-serializable authority: serialization preserves portable discovery data but cannot mint a production selection.
- A single normalization call reserves its final capacity for terminal node-budget evidence, so further traversal cannot emit normal or loss nodes.

## Deviations from Plan

None - plan executed exactly as written.

## Known Stubs

None.

## Self-Check: PASSED

- All declared implementation and test files exist.
- All four TDD commits exist.
