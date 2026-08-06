---
phase: 22
slug: public-workflow-authority-reset
status: complete
nyquist_compliant: true
wave_0_complete: true
created: 2026-08-05
revised: 2026-08-05
---

# Phase 22 — Validation Strategy

> Per-phase validation contract for feedback sampling during execution. All ten implementation tasks, including the Wave 5 API-boundary gap closure in 22-05, have an executable automated command; task names are verified by their owning plan and execution evidence below.

## Test Infrastructure

| Property | Value |
|----------|-------|
| **Framework** | JUnit 4, Kotlin ABI validation, Robolectric, direct Kotlin compiler probes, and an isolated nested Gradle artifact consumer |
| **Config file** | `agent-sdk-api/build.gradle.kts`, `agent-sdk-host-fixture/build.gradle.kts`, `gradle.properties`, and root `build.gradle.kts` |
| **Quick run command** | `./gradlew :agent-sdk-api:test :agent-sdk-api:checkLegacyAbi` |
| **Full suite command** | `./gradlew releaseReadinessCheck` |
| **Estimated runtime** | ~90 seconds; the nested artifact-consumer probe may increase this on a cold Gradle cache |

## Sampling Rate

- **After 22-01-01:** Run `./gradlew :agent-sdk-android:testDebugUnitTest --tests 'io.github.ole.agentsdk.android.StagedWorkflowTracerTest' :agent-sdk-test-support:test`.
- **After 22-01-02:** Run `./gradlew :agent-sdk-api:updateLegacyAbi :agent-sdk-api:test :agent-sdk-api:checkLegacyAbi` and review the generated ABI diff before retaining it.
- **After 22-02-01:** Run `./gradlew :agent-sdk-api:test :agent-sdk-android:testDebugUnitTest --tests 'io.github.ole.agentsdk.android.ApiCompatibilityTest'`.
- **After 22-02-02:** Run `./gradlew :agent-sdk-host-fixture:testDebugUnitTest --tests 'io.github.ole.agentsdk.hostfixture.ReleaseReadinessDocumentationTest'`.
- **After 22-03-01:** Run `./gradlew :agent-sdk-host-fixture:testDebugUnitTest :agent-sdk-host-fixture:phase22VerifyUnauthorizedArtifactAccess :agent-sdk-host-fixture:phase22IsolatedArtifactConsumerProbe :agent-sdk-android:testDebugUnitTest --tests 'io.github.ole.agentsdk.android.AndroidInvocationNoRetryTest'`.
- **After 22-03-02 and before `$gsd-verify-work`:** Run `./gradlew releaseReadinessCheck`.
- **After 22-04-01:** Run `./gradlew :agent-sdk-android:testDebugUnitTest --tests 'io.github.ole.agentsdk.android.StagedWorkflowTracerTest'` to prove that only the discovered descriptor instance reaches Android selection and dispatch.
- **After 22-04-02:** Run `./gradlew :agent-sdk-test-support:test --tests 'io.github.ole.agentsdk.testsupport.ScriptedAppFunctionSdkClientTest'` to prove a prepared scripted call has exactly one concurrent success and complete, safe observation accounting.
- **After 22-04-03 and before re-verification:** Run `./gradlew :agent-sdk-host-fixture:phase22VerifyLegalPublicFakes :agent-sdk-host-fixture:phase22VerifyUnauthorizedArtifactAccess :agent-sdk-host-fixture:phase22IsolatedArtifactConsumerProbe releaseReadinessCheck` to prove the legal control and both separately diagnosed artifact denials remain part of the release gate.
- **After 22-05-01 and before re-verification:** Run `./gradlew :agent-sdk-api:test && ./gradlew :agent-sdk-api:test --tests 'io.github.ole.agentsdk.api.ApiBoundaryTest' && ./gradlew releaseReadinessCheck` to prove the API boundary guard derives the canonical `sdkArtifactVersion=2.4.0` fixture coordinate through `stagePhase22ArtifactRepository` and the nested artifact consumer, then restores the release aggregate.
- **Max feedback latency:** 120 seconds, except the explicitly nested artifact-consumer invocation when a cold cache exceeds it.

## Per-Task Verification Map

| Task ID | Plan | Wave | Requirement | Threat Ref | Secure Behavior | Test Type | Automated Command | Planned Target | Status |
|---------|------|------|-------------|------------|-----------------|-----------|-------------------|----------------|--------|
| 22-01-01 | 01 | 1 | SDK-01, SDK-02 | T-22-01, T-22-02 | Android-private issued handles traverse discovery → selection → preparation → confirmation → invocation with stale-target rejection and at-most-once dispatch; public declarations retain root-package workflow placement. | Robolectric + JVM | `./gradlew :agent-sdk-android:testDebugUnitTest --tests 'io.github.ole.agentsdk.android.StagedWorkflowTracerTest' :agent-sdk-test-support:test` | `StagedWorkflowTracerTest`, `ScriptedAppFunctionSdkClient` | ⬜ pending |
| 22-01-02 | 01 | 1 | SDK-01, SDK-02 | T-22-01, T-22-03 | Public staged interfaces are Android-free, have no API issuer/constructor/token/dispatch seam, and the reviewed ABI records the v2.4 interface boundary. | JVM + ABI | `./gradlew :agent-sdk-api:updateLegacyAbi :agent-sdk-api:test :agent-sdk-api:checkLegacyAbi` | `StagedWorkflowTest`, `DiscoveryWitnessAbiTest`, `ApiBoundaryTest`, `agent-sdk-api.api` | ⬜ pending |
| 22-02-01 | 02 | 2 | SDK-01 | T-22-04 | Retired compatibility sources, migration guide, and compatibility-only assertions are removed while current Android-free/public-boundary guards remain. | JVM + Robolectric | `./gradlew :agent-sdk-api:test :agent-sdk-android:testDebugUnitTest --tests 'io.github.ole.agentsdk.android.ApiCompatibilityTest'` | API inventory guards and `ApiCompatibilityTest` | ⬜ pending |
| 22-02-02 | 02 | 2 | SDK-01, SDK-02 | T-22-05, T-22-06 | Consumer documents and documentation tests verify discovery → selection → preparation → confirmation → invocation → diagnostics on one configured public client, without private-helper leakage or Explorer/AOSP scope expansion. | Robolectric documentation test | `./gradlew :agent-sdk-host-fixture:testDebugUnitTest --tests 'io.github.ole.agentsdk.hostfixture.ReleaseReadinessDocumentationTest'` | `sdk-release-evidence.md`, adoption guide, `ReleaseReadinessDocumentationTest` | ⬜ pending |
| 22-03-01 | 03 | 3 | SDK-02, SDK-05 | T-22-07, T-22-08 | The single locally derived `sdkArtifactVersion=2.4.0` drives staged artifacts; a legal fake compiles, while packaged-artifact compilation rejects both the removed API issuer and Android-private staged minting path. | Kotlin compiler + nested artifact consumer + Robolectric | `./gradlew :agent-sdk-host-fixture:testDebugUnitTest :agent-sdk-host-fixture:phase22VerifyUnauthorizedArtifactAccess :agent-sdk-host-fixture:phase22IsolatedArtifactConsumerProbe :agent-sdk-android:testDebugUnitTest --tests 'io.github.ole.agentsdk.android.AndroidInvocationNoRetryTest'` | `gradle.properties`, fixture compiler sources, Phase 22 staging/probe tasks | ⬜ pending |
| 22-03-02 | 03 | 3 | SDK-02, SDK-05 | T-22-09 | The aggregate executes ABI, API, Android, legal/unauthorized artifact compiler, and isolated consumer gates through the Phase 22 staged repository. | Gradle aggregate | `./gradlew releaseReadinessCheck` | root `releaseReadinessCheck` | ⬜ pending |
| 22-04-01 | 04 | 4 | SDK-02 | T-22-10 | Only the exact `FunctionDescriptor` object published by a discovery snapshot can receive Android-private selection authority; an equal copied descriptor yields `SelectionOutcome.NotIssued` before legacy selection or platform dispatch. This closes the ASVS L1 authority-enforcement gap at the public-descriptor → Android-registry boundary. | Robolectric + JVM tracer regression | `./gradlew :agent-sdk-android:testDebugUnitTest --tests 'io.github.ole.agentsdk.android.StagedWorkflowTracerTest'` | `CapabilityRegistry` identity witness, `StagedWorkflowTracerTest`, `TestInvocationPlatform` observations | ⬜ pending |
| 22-04-02 | 04 | 4 | SDK-02 | T-22-11 | A single scripted `PreparedInvocation` admits exactly one configured concurrent terminal outcome; every other contender receives `PREPARED_CALL_UNAVAILABLE`, and calls plus attempts exactly match the contender count. This closes the ASVS L1 integrity/concurrency gap at the host-test invocation boundary. | JVM deterministic concurrency regression | `./gradlew :agent-sdk-test-support:test --tests 'io.github.ole.agentsdk.testsupport.ScriptedAppFunctionSdkClientTest'` | atomic prepared-call gate and concurrent call/attempt accounting in `ScriptedAppFunctionSdkClientTest` | ⬜ pending |
| 22-04-03 | 04 | 4 | SDK-02, SDK-05 | T-22-12, T-22-13 | A legal artifact-only public fake is a successful control, while isolated packaged compiler probes independently reject removed API issuance and Android-private minting and diagnose `StagedWorkflowIssuer` and `StagedAndroidClient` respectively. The release aggregate must include all controls, closing the ASVS L1 private-authority boundary and release-evidence gaps. | Kotlin compiler probes + nested artifact consumer + Gradle release aggregate | `./gradlew :agent-sdk-host-fixture:phase22VerifyLegalPublicFakes :agent-sdk-host-fixture:phase22VerifyUnauthorizedArtifactAccess :agent-sdk-host-fixture:phase22IsolatedArtifactConsumerProbe releaseReadinessCheck` | legal fake control, individual captured compiler diagnostics, extracted AAR `classes.jar`, root `releaseReadinessCheck` | ⬜ pending |
| 22-05-01 | 05 | 5 | SDK-02, SDK-05 | T-22-14 | API boundary guards derive the canonical `sdkArtifactVersion=2.4.0` coordinate and prove the Phase 22 staging task plus nested consumer use that one property-driven artifact contract; the complete API suite, focused boundary class, and release aggregate completed. | JVM boundary regression + Gradle release aggregate | `./gradlew :agent-sdk-api:test && ./gradlew :agent-sdk-api:test --tests 'io.github.ole.agentsdk.api.ApiBoundaryTest' && ./gradlew releaseReadinessCheck` | `ApiBoundaryTest`, `gradle.properties`, Phase 22 fixture staging build, nested artifact consumer, root `releaseReadinessCheck` | ✅ green |

*Status: ⬜ pending · ✅ green · ❌ red · ⚠️ flaky*

## Wave 0 Requirements

- Existing JUnit, Robolectric, Kotlin ABI, compiler, and nested Gradle infrastructure covers every planned task.
- No Wave 0 scaffold is missing. The Phase 22 compiler probe task and its unauthorized source are implementation outputs of 22-03-01 and are intentionally pending until that task runs; 22-04 extends that existing infrastructure with focused identity, concurrency, and separately diagnosed denial coverage.

## Manual-Only Verifications

All phase behaviors have automated verification. A maintainer must review the `updateLegacyAbi` diff before accepting the new ABI baseline; that review complements, but does not replace, the automated ABI check.

## Validation Sign-Off

- [x] All ten submitted tasks have an automated verification command.
- [x] Sampling continuity: no task lacks a post-task automated verify.
- [x] Wave 0 covers all missing references.
- [x] No watch-mode flags.
- [x] The validation map reflects all five plans, ten tasks, waves, requirements, ASVS/release threat coverage, evidence targets, and commands.
- [x] `nyquist_compliant: true` reflects all ten planned tasks; 22-05-01 execution evidence is green.

**Approval:** Wave 5 recorded; the final API suite, focused boundary regression, and release-readiness aggregate are green.
