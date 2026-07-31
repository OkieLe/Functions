---
phase: 17
slug: explorer-adoption-seam-release-validation
status: refreshed
nyquist_compliant: true
wave_0_complete: false
created: 2026-07-31
---

# Phase 17 — Validation Strategy

> Per-phase validation contract for the public adoption seam and release-style proof.

## Validation Ownership

| Proof | Owner | Required execution | Boundary |
|-------|-------|--------------------|----------|
| Public future-host flow | `:agent-sdk-host-fixture` | `testDebugUnitTest` only | The fixture has no connected-test source set or device proof. [VERIFIED: orchestrator direction] |
| Fixture dependency/source isolation | `:agent-sdk-api` `ApiBoundaryTest` | `:agent-sdk-api:test` | The SDK API test reads the fixture build/source tree and exercises hostile fixtures. [VERIFIED: `17-02-PLAN.md`; VERIFIED: `ApiBoundaryTest.kt`] |
| Release binary compatibility | `:agent-sdk-android` `AndroidSdkAbiTest` | normally assemble `bundleReleaseAar`, then read-only inspection in `testDebugUnitTest` | No literal AAR consumer, substitution, rewrite, or transformation is permitted. [VERIFIED: orchestrator direction; VERIFIED: `AndroidSdkAbiTest.kt`] |
| v1→v2 schema migration | `:agent-sdk-android` `DiagnosticHistoryPersistenceTest` | `connectedDebugAndroidTest` on API 36 | This is the SDK-owned device migration gate; it is not fixture coverage. [VERIFIED: orchestrator direction; VERIFIED: `DiagnosticHistoryPersistenceTest.kt`] |

## Test Infrastructure

| Property | Value |
|----------|-------|
| **Framework** | JUnit 4, Robolectric, coroutines-test, AndroidX instrumented tests, and Room migration testing. [VERIFIED: `agent-sdk-android/build.gradle.kts`; VERIFIED: `DiagnosticHistoryPersistenceTest.kt`] |
| **Config file** | Module Gradle scripts; Room schemas are exported as Android-test assets. [VERIFIED: `agent-sdk-android/build.gradle.kts`; VERIFIED: `DiagnosticHistoryPersistenceTest.kt`] |
| **Quick run command** | `./gradlew :agent-sdk-host-fixture:testDebugUnitTest :agent-sdk-api:test :agent-sdk-android:testDebugUnitTest` |
| **Release-style non-device command** | `./gradlew :agent-sdk-host-fixture:testDebugUnitTest :agent-sdk-api:test :agent-sdk-android:bundleReleaseAar :agent-sdk-android:testDebugUnitTest` |
| **Phase gate** | `./gradlew :agent-sdk-host-fixture:testDebugUnitTest :agent-sdk-api:test :agent-sdk-android:bundleReleaseAar :agent-sdk-android:testDebugUnitTest :agent-sdk-android:connectedDebugAndroidTest` |
| **Environment gate** | An API-36 emulator/device must be available for the SDK-owned connected migration task. No unit-test result substitutes for this gate. [VERIFIED: `17-CONTEXT.md`; VERIFIED: `DiagnosticHistoryPersistenceTest.kt`] |

## Requirement → Test Map

| Req ID | Required behavior | Test owner/type | Automated command | File exists? |
|--------|-------------------|-----------------|-------------------|--------------|
| SDKE-01 | A future host can follow discovery → explicit selection → confirmation → exactly one invocation outcome → diagnostics policy → typed history viewport using public SDK types. | Fixture Robolectric/public-contract | `./gradlew :agent-sdk-host-fixture:testDebugUnitTest --tests 'io.github.ole.agentsdk.hostfixture.PublicHostFlowTest'` | ❌ Wave 0 |
| SDKE-01 | The published guide describes that same host-owned flow and forbids automatic selection, retry, replay, and SDK-owned UI/state. | Documentation presence + fixture contract | `./gradlew :agent-sdk-host-fixture:testDebugUnitTest --tests 'io.github.ole.agentsdk.hostfixture.PublicHostFlowTest' && test -s docs/agent-sdk-explorer-adoption.md` | ❌ Wave 0 |
| SDKE-02 | Fixture dependencies stay test-scoped and limited to public SDK modules; it has no production or connected-test source tree and no Explorer, Todo, Compose, Room/persistence, or internal-SDK imports. | SDK API unit/build-boundary, including hostile fixtures | `./gradlew :agent-sdk-api:test --tests 'io.github.ole.agentsdk.api.ApiBoundaryTest'` | ✅ extend existing in Plan 17-02 |
| SDKE-02 | Public API stays portable and the normal release AAR exposes the supported portable factory. | Android ABI/unit, read-only AAR inspection | `./gradlew :agent-sdk-android:bundleReleaseAar :agent-sdk-android:testDebugUnitTest --tests 'io.github.ole.agentsdk.android.AndroidSdkAbiTest'` | ✅ existing |
| SDKE-02 | Privacy-safe defaults, bounded/filtered cursor viewport behavior, and exact one-attempt invocation behavior remain unchanged. | SDK Android Robolectric/unit | `./gradlew :agent-sdk-android:testDebugUnitTest --tests 'io.github.ole.agentsdk.android.DiagnosticHistoryStorageTest' --tests 'io.github.ole.agentsdk.android.AndroidInvocationNoRetryTest'` | ✅ existing |
| SDKE-02 | v1 history migrates to v2 and preserves the safe envelope/payload provenance through reopen and continuation. | SDK Android instrumentation migration | `./gradlew :agent-sdk-android:connectedDebugAndroidTest --tests 'io.github.ole.agentsdk.android.DiagnosticHistoryPersistenceTest'` | ✅ existing; API-36 gate |

## Per-Task Verification Map

| Task ID | Plan | Wave | Requirements | Test(s) / evidence | Automated command | Status |
|---------|------|------|--------------|--------------------|-------------------|--------|
| 17-01-01 | 01 | 1 | SDKE-01, SDKE-02 | `PublicHostFlowTest`; fixture uses normal test-scoped project variants and has no connected test. | `./gradlew :agent-sdk-host-fixture:testDebugUnitTest --tests 'io.github.ole.agentsdk.hostfixture.PublicHostFlowTest'` | ⬜ pending |
| 17-01-02 | 01 | 1 | SDKE-01 | Adoption-guide presence plus `PublicHostFlowTest` alignment. | `./gradlew :agent-sdk-host-fixture:testDebugUnitTest --tests 'io.github.ole.agentsdk.hostfixture.PublicHostFlowTest' && test -s docs/agent-sdk-explorer-adoption.md` | ⬜ pending |
| 17-02-01 | 02 | 2 | SDKE-02 | Extended `ApiBoundaryTest` validates the real fixture and hostile dependency/import/source fixtures; fixture isolation has no separate fixture test class. | `./gradlew :agent-sdk-api:test --tests 'io.github.ole.agentsdk.api.ApiBoundaryTest'` | ⬜ pending |
| 17-02-02 | 02 | 2 | SDKE-02 | `scripts/verify-phase-17.sh` preserves fixture, API, normal release-AAR inspection, Android unit, and SDK-owned API-36 migration layers. | Non-device: `./gradlew :agent-sdk-host-fixture:testDebugUnitTest :agent-sdk-api:test :agent-sdk-android:bundleReleaseAar :agent-sdk-android:testDebugUnitTest && test -x scripts/verify-phase-17.sh`; phase gate: `scripts/verify-phase-17.sh` on API 36 | ⬜ pending |

## Sampling Rate

- **After 17-01-01 / 17-01-02:** Run the named fixture `testDebugUnitTest` command; do not run or create a fixture connected test. [VERIFIED: orchestrator direction]
- **After 17-02-01:** Run the named `ApiBoundaryTest` command, which is the fixture-isolation regression suite.
- **After 17-02-02:** Run the non-device release-style matrix. Run `scripts/verify-phase-17.sh` only with an API-36 emulator/device available; the connected migration result is a release gate, not manual-only evidence.
- **Before `$gsd-verify-work`:** The phase-gate command must pass, including `DiagnosticHistoryPersistenceTest` on API 36.

## Wave 0 Requirements

- [ ] Add `agent-sdk-host-fixture/build.gradle.kts` with test-scoped normal project-variant dependencies and no production or connected-test source configuration.
- [ ] Add `PublicHostFlowTest.kt` under the fixture's unit-test tree; no fixture isolation test class is needed.
- [ ] Add `docs/agent-sdk-explorer-adoption.md` matching the fixture's public protocol.
- [ ] Extend `ApiBoundaryTest.kt` with real-tree plus hostile-fixture isolation assertions.
- [ ] Add executable `scripts/verify-phase-17.sh` with the qualified matrix and API-36 precondition.

## Validation Sign-Off

- [x] Every execution task has a concrete automated command or an explicit API-36 environment-gated phase command.
- [x] Fixture isolation is owned by `ApiBoundaryTest`, avoiding an unplanned second fixture test implementation.
- [x] The fixture is constrained to `testDebugUnitTest`; device proof remains SDK-owned.
- [x] Release proof uses project variants plus normal read-only AAR inspection, with no literal AAR consumer.
- [x] `nyquist_compliant: true` is set in frontmatter.

**Approval:** pending
