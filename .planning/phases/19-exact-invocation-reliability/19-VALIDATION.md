---
phase: 19
slug: exact-invocation-reliability
status: draft
nyquist_compliant: false
wave_0_complete: false
created: 2026-08-03
---

# Phase 19 — Validation Strategy

## Test Infrastructure

| Property | Value |
|----------|-------|
| **Framework** | JUnit 4, kotlinx-coroutines-test, Robolectric for Android construction and invocation seams |
| **Quick run command** | `./gradlew :agent-sdk-api:test :agent-sdk-android:testDebugUnitTest` |
| **Full suite command** | `./gradlew :agent-sdk-api:test :agent-sdk-host-fixture:testDebugUnitTest :agent-sdk-android:bundleReleaseAar :agent-sdk-android:testDebugUnitTest` |
| **Estimated runtime** | Under 60 seconds for focused commands; run the full suite after each wave |

## Sampling Rate

- **After every task commit:** Run its listed automated command.
- **After every plan wave:** Run the full suite command.
- **Before `$gsd-verify-work`:** Run the full suite and inspect the API-37 probe and reliability matrix.
- **Max feedback latency:** Use the focused Gradle test filters during a task; broader verification runs after each wave.

## Per-Task Verification Map

| Task ID | Plan | Wave | Requirement | Threat Ref | Secure Behavior | Test Type | Automated Command | File Exists | Status |
|---------|------|------|-------------|------------|-----------------|-----------|-------------------|-------------|--------|
| 19-00-01 | 00 | 0 | RUN-01, RUN-04 | T-19-00 | The observed API-37 surface selects a private token branch or D-17 stable-field-only branch before exactness code begins. | build/API probe | `test -s .planning/phases/19-exact-invocation-reliability/19-API37-PROBE.md && rg -n "^(Inspected API-37 surface|Availability result|Fingerprint rule|Compile command|Observed artifact)" .planning/phases/19-exact-invocation-reliability/19-API37-PROBE.md && ./gradlew :agent-sdk-android:compileDebugUnitTestKotlin` | planned | ⬜ pending |
| 19-01-01 | 01 | 1 | RUN-02, RUN-03 | T-19-01, T-19-02 | A cancelled host call throws CancellationException after signal delivery while the first terminal result is recorded internally; every post-dispatch terminal branch has a correlation ID and no branch redispatches. | Robolectric/race | `./gradlew :agent-sdk-android:testDebugUnitTest --tests 'io.github.ole.agentsdk.android.AndroidInvocationNoRetryTest'` | ✅ | ⬜ pending |
| 19-01-02 | 01 | 1 | RUN-04 | T-19-03 | Closed public models remain serializable and Android transport/race controls stay private. | unit/API-boundary | `./gradlew :agent-sdk-api:test --tests 'io.github.ole.agentsdk.api.InvocationModelsTest' --tests 'io.github.ole.agentsdk.api.ApiBoundaryTest'` | ✅ | ⬜ pending |
| 19-02-01 | 02 | 2 | RUN-01, RUN-02, RUN-04 | T-19-04, T-19-05 | Only one unchanged issued target crosses to dispatch; ambiguous, malformed, changed, or unavailable exact proof is stale and sends zero substitute requests. | Robolectric/unit | `./gradlew :agent-sdk-android:testDebugUnitTest --tests 'io.github.ole.agentsdk.android.AndroidInvocationBridgeTest'` | ✅ | ⬜ pending |
| 19-02-02 | 02 | 2 | RUN-01, RUN-02, RUN-04 | T-19-06 | A stale prepared call is consumed and cannot rediscover, retry, replay, or substitute a target. | Robolectric/unit | `./gradlew :agent-sdk-android:testDebugUnitTest --tests 'io.github.ole.agentsdk.android.AndroidInvocationNoRetryTest' --tests 'io.github.ole.agentsdk.android.AndroidInvocationBridgeTest'` | ✅ | ⬜ pending |
| 19-03-01 | 03 | 2 | RUN-04 | T-19-07 | Public source and the assembled release AAR expose no Android transport or deterministic control seam. | API-boundary/artifact | `./gradlew :agent-sdk-api:test --tests 'io.github.ole.agentsdk.api.ApiBoundaryTest' :agent-sdk-android:bundleReleaseAar :agent-sdk-android:testDebugUnitTest --tests 'io.github.ole.agentsdk.android.AndroidSdkAbiTest'` | ✅ | ⬜ pending |
| 19-03-02 | 03 | 2 | RUN-04 | T-19-08 | Local, artifact, and live-runtime evidence are classified without promoting unrun API-36+ proof. | source | `test -f .planning/phases/19-exact-invocation-reliability/19-RELIABILITY-MATRIX.md && rg -F 'UNRUN — NOT RUNTIME-PROVEN' .planning/phases/19-exact-invocation-reliability/19-RELIABILITY-MATRIX.md && rg -F 'API-36+' .planning/phases/19-exact-invocation-reliability/19-RELIABILITY-MATRIX.md` | planned | ⬜ pending |
| 19-06-01 | 06 | 4 | RUN-04 | T-19-16, T-19-17 | The preserved dirty Plan 19-05 experiment is incrementally migrated, without crediting or executing that failed plan; a Java package-private store retains diagnostic persistence, cursor, redaction, and fail-open behavior. | unit/Robolectric | `./gradlew :agent-sdk-android:testDebugUnitTest --tests 'io.github.ole.agentsdk.android.DiagnosticHistoryStorageTest' --tests 'io.github.ole.agentsdk.android.AndroidInvocationNoRetryTest'` | ✅ | ⬜ pending |
| 19-06-02 | 06 | 4 | RUN-04 | T-19-17 | Test-source reflection locates the Java diagnostic store while its top-level and nested bytecode declarations have no public/protected access and the supported client diagnostics contract remains portable. | reflection/API-boundary | `./gradlew :agent-sdk-android:testDebugUnitTest --tests 'io.github.ole.agentsdk.android.JavaBoundaryTest' --tests 'io.github.ole.agentsdk.android.DiagnosticHistoryStorageTest'` | planned | ⬜ pending |
| 19-07-01 | 07 | 5 | RUN-01, RUN-04 | T-19-18, T-19-19 | One issued selection is discovered, selected, and prepared through Java package-private metadata authority; changed, ambiguous, malformed, or unavailable proof has zero substitute requests. | Robolectric/reflection | `./gradlew :agent-sdk-android:testDebugUnitTest --tests 'io.github.ole.agentsdk.android.AndroidDiscoveryClientTest' --tests 'io.github.ole.agentsdk.android.AndroidInvocationBridgeTest' --tests 'io.github.ole.agentsdk.android.JavaBoundaryTest'` | ✅ | ⬜ pending |
| 19-07-02 | 07 | 5 | RUN-04 | T-19-20 | Java-private conversion and normalization preserve portable results while raw App Function metadata and data objects cannot be reached from consumer bytecode. | unit/reflection | `./gradlew :agent-sdk-android:testDebugUnitTest --tests 'io.github.ole.agentsdk.android.AndroidArgumentEncoderTest' --tests 'io.github.ole.agentsdk.android.AndroidMetadataNormalizerTest' --tests 'io.github.ole.agentsdk.android.JavaBoundaryTest'` | ✅ | ⬜ pending |
| 19-08-01 | 08 | 6 | RUN-01, RUN-02, RUN-03, RUN-04 | T-19-21, T-19-22, T-19-23 | Java package-private runtime owns the sole exact invocation path, request, signal, callback, terminal arbiter, result decoder, and diagnostic observation; cancellation and no-retry behavior remain deterministic. | Robolectric/race | `./gradlew :agent-sdk-android:testDebugUnitTest --tests 'io.github.ole.agentsdk.android.AndroidInvocationBridgeTest' --tests 'io.github.ole.agentsdk.android.AndroidInvocationNoRetryTest' --tests 'io.github.ole.agentsdk.android.StagedWorkflowTracerTest'` | ✅ | ⬜ pending |
| 19-08-02 | 08 | 6 | RUN-04 | T-19-21 | Reflection and a Java consumer fixture prove only the two approved AppFunctionSdk.create overloads are consumer-callable and deterministic transport controls remain test-source-only. | reflection/consumer fixture | `./gradlew :agent-sdk-android:testDebugUnitTest --tests 'io.github.ole.agentsdk.android.JavaBoundaryTest' --tests 'io.github.ole.agentsdk.android.AndroidInvocationBridgeTest'` | planned | ⬜ pending |
| 19-09-01 | 09 | 7 | RUN-04 | T-19-24, T-19-25, T-19-26 | A rebuilt ordinary minified release AAR is scanned archive-wide, including R8 short names; every public/protected declaration must be on the exact facade allowlist and any violation identifies its binary owner. | release artifact/ABI | `./gradlew :agent-sdk-android:bundleReleaseAar :agent-sdk-android:testDebugUnitTest --tests 'io.github.ole.agentsdk.android.AndroidSdkAbiTest'` | ✅ | ⬜ pending |
| 19-09-02 | 09 | 7 | RUN-01, RUN-02, RUN-03, RUN-04 | T-19-24, T-19-25, T-19-26 | The full behavioral matrix and rebuilt-AAR archive-wide positive-allowlist gate pass together; API-36+ privileged runtime proof remains explicitly unrun. | full regression/artifact | `./gradlew :agent-sdk-api:test :agent-sdk-host-fixture:testDebugUnitTest :agent-sdk-android:bundleReleaseAar :agent-sdk-android:testDebugUnitTest` | ✅ | ⬜ pending |

## Wave 0 Requirements

- [ ] Plan 19-00 records a successful API-37 probe before Plans 19-01 through 19-03 begin.
- [ ] `19-API37-PROBE.md` names the observed surface, artifact, compile command, availability result, and private fingerprint rule.
- [ ] A missing API-37 method is a recorded D-17 stable-field-only result, not a successful guessed-token result.

## Manual-Only Verifications

| Behavior | Requirement | Why Manual | Test Instructions |
|----------|-------------|------------|-------------------|
| Installed API-36+ privileged App Functions behavior | RUN-01, RUN-03 | The phase explicitly defers live device/emulator proof. | Keep the reliability matrix live-runtime row unrun; later run it only against a qualifying API-36+ device/emulator and privileged host boundary. |

## Validation Sign-Off

- [x] Every planned task has an automated verification entry.
- [x] Sampling continuity has no three consecutive tasks without automated verification.
- [x] Wave 0 is structurally ordered before token-sensitive exactness work.
- [ ] Wave 0 probe has executed successfully and its recorded compile command passes.
- [ ] All task commands pass after implementation.
- [ ] `nyquist_compliant: true` is set only after the preceding execution evidence is recorded.

**Approval:** pending execution evidence
