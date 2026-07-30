---
phase: 12-sdk-contract-scoped-discovery
plan: "06"
subsystem: sdk-contract
tags: [kotlin, android, metadata, abi, aar, javap]
requires:
  - phase: 12-05
    provides: identity-bound selection provenance and bounded metadata candidates
provides:
  - Call-scoped terminal metadata exhaustion that omits every later sibling after one loss marker
  - Explicit, fingerprinted bounded provider-text loss evidence retained before terminal exhaustion
  - Release-AAR ABI protection that leaves AppFunctionSdk.create(Context) as the only external Java construction path
affects: [phase-13, phase-14, agent-sdk-api, agent-sdk-android]
tech-stack:
  added: []
  patterns: [terminal omission state, release AAR javap ABI regression, file-private Android implementation]
key-files:
  created:
    - agent-sdk-android/src/test/kotlin/io/github/ole/agentsdk/android/AndroidSdkAbiTest.kt
  modified:
    - agent-sdk-android/src/main/kotlin/io/github/ole/agentsdk/android/internal/AndroidMetadataNormalizer.kt
    - agent-sdk-android/src/main/kotlin/io/github/ole/agentsdk/android/AppFunctionSdk.kt
    - agent-sdk-android/src/main/kotlin/io/github/ole/agentsdk/android/internal/AndroidDiscoveryClient.kt
    - agent-sdk-android/src/main/kotlin/io/github/ole/agentsdk/android/internal/PlatformGateway.kt
    - agent-sdk-api/src/test/kotlin/io/github/ole/agentsdk/api/CanonicalFingerprintTest.kt
decisions:
  - "D-23 terminal exhaustion returns a marker once, then all later traversal helpers omit their branches."
  - "Concrete Android client and gateway classes are file-private; factory/test wiring uses JVM-synthetic bridges unavailable to Java source callers."
requirements-completed: [SDKD-01, SDKD-03, SDKI-05]
coverage:
  - id: D1
    description: "One terminal metadata marker suppresses all later siblings while preserving earlier bounded provider-text loss evidence."
    requirement: SDKD-01
    verification:
      - kind: unit
        ref: "agent-sdk-android/src/test/kotlin/io/github/ole/agentsdk/android/AndroidMetadataNormalizerTest.kt#terminalBudgetMarkerStopsLaterMetadataSiblingsButRetainsEarlierTextLoss"
        status: pass
    human_judgment: false
  - id: D2
    description: "The assembled release Android AAR exposes no external Java construction route for concrete client or gateway implementations."
    requirement: SDKD-03
    verification:
      - kind: unit
        ref: "agent-sdk-android/src/test/kotlin/io/github/ole/agentsdk/android/AndroidSdkAbiTest.kt#releaseAarHidesGatewayInjectedMintingFromJava"
        status: pass
    human_judgment: false
  - id: D3
    description: "Portable API contracts and downstream Explorer tests remain independent of Android implementation types."
    requirement: SDKI-05
    verification:
      - kind: unit
        ref: "./gradlew :agent-sdk-api:test :agent-sdk-android:testDebugUnitTest :explorer:testDebugUnitTest"
        status: pass
    human_judgment: false
metrics:
  duration: 11min
  tasks: 2
  files: 10
completed: 2026-07-29
status: complete
---

# Phase 12 Plan 06: Terminal Metadata Loss and Android ABI Summary

**Terminal loss-aware metadata normalization and a release-AAR Java boundary that permits production client construction only through `AppFunctionSdk.create(Context)`.**

## Accomplishments

- Replaced post-exhaustion marker fabrication with call-scoped terminal omission across parameters, response, components, objects, and composition children.
- Preserved bounded provider-text truncation evidence before later terminal exhaustion and verified that retained text changes the canonical fingerprint.
- Made concrete Android discovery and gateway implementations file-private, with synthetic Kotlin-only wiring, and added a `javap` inspection of the assembled release AAR.

## Task Commits

1. Task 12-06-01 — `b37d1ad` (RED), `e95709e` (GREEN)
2. Task 12-06-02 — `93cf63a` (RED), `cd6e8b0` (GREEN)

## Verification

- `./gradlew :agent-sdk-api:test --tests '*CanonicalFingerprintTest' :agent-sdk-android:testDebugUnitTest --tests '*AndroidMetadataNormalizerTest'` — passed.
- `./gradlew :agent-sdk-android:testDebugUnitTest --tests '*AndroidSdkAbiTest' --tests '*AndroidDiscoveryClientTest' --tests '*ApiCompatibilityTest'` — passed.
- `./gradlew :agent-sdk-api:test :agent-sdk-android:testDebugUnitTest :explorer:testDebugUnitTest` — passed.

## Decisions Made

- D-23 terminal state is represented once at the exhaustion point; every subsequent sibling is absent rather than represented with another loss node.
- Release implementation details are package-private to Java consumers. The internal Kotlin factory bridges are marked synthetic so they cannot become an alternate Java minting route.

## Deviations from Plan

None - plan executed exactly as written.

## Known Stubs

None.

## Self-Check: PASSED

- All ten declared implementation and test files exist.
- All four TDD commits exist.
