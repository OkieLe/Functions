---
phase: 12-sdk-contract-scoped-discovery
plan: "07"
subsystem: sdk-contract
tags: [kotlin, android, metadata, canonical-fingerprint, aar, javap]
requires:
  - phase: 12-06
    provides: terminal metadata-budget handling and initial release AAR ABI coverage
provides:
  - Explicit serializable evidence for nonblank provider text lost after global budget exhaustion
  - Canonical fingerprints that distinguish absent, retained, truncated, and exhausted provider text
  - Private AppFunctionSdk production wiring with release-AAR inspection and test-only discovery fixtures
affects: [phase-13, phase-14, agent-sdk-api, agent-sdk-android]
tech-stack:
  added: []
  patterns: [bounded loss evidence, canonical tagged encoding, private Android factory wiring, AAR-wide javap inspection]
key-files:
  created: []
  modified:
    - agent-sdk-api/src/main/kotlin/io/github/ole/agentsdk/api/MetadataNodes.kt
    - agent-sdk-api/src/main/kotlin/io/github/ole/agentsdk/api/CanonicalFingerprint.kt
    - agent-sdk-android/src/main/kotlin/io/github/ole/agentsdk/android/AppFunctionSdk.kt
    - agent-sdk-android/src/test/kotlin/io/github/ole/agentsdk/android/AndroidSdkAbiTest.kt
key-decisions:
  - "Nonblank text at terminal capacity is represented by original length and SHA-256 evidence, never NotAdvertised."
  - "Only AppFunctionSdk owns production gateway/client construction; test gateways remain in test sources."
patterns-established:
  - "ProviderText loss variants must carry bounded, canonicalized evidence when the original provider value cannot be retained."
  - "Release-AAR capability tests enumerate classes.jar and inspect JVM declarations, not Kotlin source visibility alone."
requirements-completed: [SDKD-01, SDKD-03, SDKI-05]
coverage:
  - id: D1
    description: "Budget-exhausted nonblank provider text remains observable and changes the callable fingerprint."
    requirement: SDKD-01
    verification:
      - kind: unit
        ref: "agent-sdk-api/src/test/kotlin/io/github/ole/agentsdk/api/CanonicalFingerprintTest.kt#exhaustedProviderTextIsDistinctAndAllBoundedEvidenceIsFingerprinted"
        status: pass
      - kind: unit
        ref: "agent-sdk-android/src/test/kotlin/io/github/ole/agentsdk/android/AndroidMetadataNormalizerTest.kt#nonblankTextAtGlobalBudgetExhaustionRetainsExplicitBoundedLossEvidence"
        status: pass
    human_judgment: false
  - id: D2
    description: "Release Android AAR exposes AppFunctionSdk.create(Context) as its only production client-construction route."
    requirement: SDKD-03
    verification:
      - kind: unit
        ref: "agent-sdk-android/src/test/kotlin/io/github/ole/agentsdk/android/AndroidSdkAbiTest.kt#releaseAarHasNoClientMintingOrGatewayInjectionCapabilityBeyondFactory"
        status: pass
    human_judgment: false
  - id: D3
    description: "The public Android-free AppFunctionClient remains usable for host fakes and downstream consumers."
    requirement: SDKI-05
    verification:
      - kind: unit
        ref: "./gradlew :agent-sdk-api:test :agent-sdk-android:testDebugUnitTest :explorer:testDebugUnitTest"
        status: pass
    human_judgment: false
metrics:
  duration: 9min
  tasks: 2
  files: 10
completed: 2026-07-29
status: complete
---

# Phase 12 Plan 07: Explicit Provider-Text Exhaustion and Sealed Android Minting Summary

**Bounded provider-text exhaustion evidence and a release-AAR construction boundary that leaves `AppFunctionSdk.create(Context)` as the production entry point.**

## Accomplishments

- Added `ProviderText.Exhausted`, retaining original length and SHA-256 evidence when nonblank provider text cannot consume another global-budget slot.
- Added a distinct canonical fingerprint tag for exhausted text and adversarial normalization coverage for terminal text loss.
- Moved Android gateway/client production wiring under `AppFunctionSdk` private ownership, removed released internal factories, and replaced injected test wiring with test-source fixtures.
- Strengthened release AAR verification to enumerate `classes.jar` and inspect declarations with `javap`.

## Task Commits

1. Task 12-07-01 — `50044f5` (RED), `f074df1` (GREEN)
2. Task 12-07-02 — `53d6ac1` (RED), `7a37f6e` (GREEN)

## Verification

- `./gradlew :agent-sdk-api:test --tests '*CanonicalFingerprintTest' :agent-sdk-android:testDebugUnitTest --tests '*AndroidMetadataNormalizerTest'` — passed.
- `./gradlew :agent-sdk-android:bundleReleaseAar :agent-sdk-android:testDebugUnitTest --tests '*AndroidSdkAbiTest' --tests '*AndroidDiscoveryClientTest' --tests '*ApiCompatibilityTest'` — passed.
- `./gradlew :agent-sdk-api:test :agent-sdk-android:testDebugUnitTest :explorer:testDebugUnitTest` — passed.

## Decisions Made

- Exhausted provider text is a loss-aware portable value, not an absent-provider value.
- Production discovery construction is private to the Android factory; package-local gateway injection is test-only.

## Deviations from Plan

None - plan executed exactly as written.

## Known Stubs

None.

## Self-Check: PASSED

- All declared source and test changes are present, including the intentional removal of released factory files.
- All four TDD commits exist and the full SDK/Explorer regression suite passes.
