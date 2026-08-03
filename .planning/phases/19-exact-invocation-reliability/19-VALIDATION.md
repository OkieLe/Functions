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
