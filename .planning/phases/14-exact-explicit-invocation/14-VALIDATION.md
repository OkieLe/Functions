---
phase: 14
slug: exact-explicit-invocation
status: draft
nyquist_compliant: true
wave_0_complete: false
created: 2026-07-30
---

# Phase 14 — Validation Strategy

> Per-phase validation contract for feedback sampling during execution. Each row below maps one actual planned task to its plan, wave, requirements, threat controls, and runnable automated check.

## Test Infrastructure

| Property | Value |
|---|---|
| Framework | JUnit 4, Robolectric, and `kotlinx-coroutines-test` in the existing API and Android SDK module suites. |
| Config files | `agent-sdk-api/build.gradle.kts` and `agent-sdk-android/build.gradle.kts`. |
| Fast phase command | `./gradlew :agent-sdk-api:test :agent-sdk-android:testDebugUnitTest --tests '*Invocation*'` |
| Full phase gate | `./gradlew :agent-sdk-api:test :agent-sdk-android:bundleReleaseAar :agent-sdk-android:testDebugUnitTest` |
| Expected feedback target | Focused task commands should finish within 60 seconds after Gradle warm-up; run the full phase gate once per completed wave. |

No framework or dependency installation is required. New tests are created by the tasks they verify, so all rows begin pending rather than claiming pre-existing coverage.

## Sampling Rate

- After each task commit, run that task's exact automated command.
- After Wave 1, run `./gradlew :agent-sdk-api:test :agent-sdk-android:testDebugUnitTest`.
- After Wave 2, run `./gradlew :agent-sdk-api:test :agent-sdk-android:testDebugUnitTest`.
- After the D-11 closure plan and before `$gsd-verify-work`, run the full phase gate including `:agent-sdk-android:bundleReleaseAar`.
- Do not advance a task whose command is red; retain the failing output in its summary and correct the implementation before the next task.

## Per-Task Verification Map

| Task ID | Plan | Wave | Requirement | Threat Ref | Secure behavior proven | Test type | Automated command | File status | Status |
|---|---|---:|---|---|---|---|---|---|---|
| 14-01-01 | 14-01 Task 1 | 1 | SDKI-01, SDKI-04 | T-14-01, T-14-02, T-14-03 | Factory-issued identity resolves to exactly one original-target request; direct success decodes to portable `Success(ResultEnvelope)` without leaking transport. | Robolectric end-to-end bridge | `./gradlew :agent-sdk-android:testDebugUnitTest --tests '*AndroidInvocationBridgeTest'` | Create `AndroidInvocationBridgeTest.kt` | pending |
| 14-01-02 | 14-01 Task 2 | 1 | SDKI-04 | T-14-03 | Invocation algebra serializes as closed Android-free data; bounded catalog text excludes throwable and payload details. | JVM unit/API boundary | `./gradlew :agent-sdk-api:test --tests '*InvocationModelsTest' --tests '*ApiBoundaryTest'` | Create `InvocationModelsTest.kt`; extend `ApiBoundaryTest.kt` | pending |
| 14-02-01 | 14-02 Task 1 | 2 | SDKI-01, SDKI-02, SDKI-03, SDKI-04 | T-14-04, T-14-05, T-14-06, T-14-07, T-14-08 | Exact recheck rejects stale/foreign/disabled evidence before dispatch; each recognized terminal provider error response becomes ProviderFailure with a closed code and static bounded non-sensitive message; observed pre-boundary errors are `SystemFailure`; only callback exceptions, decode failure, duplicate/lost completion, and the fixed 30-second `TERMINAL_TIMEOUT` after boundary are `UncertainAfterDispatch`; cancellation and races never replay. | Deterministic Robolectric/coroutine regression | `./gradlew :agent-sdk-android:testDebugUnitTest --tests '*AndroidInvocationBridgeTest' --tests '*AndroidInvocationNoRetryTest'` | Extend `AndroidInvocationBridgeTest.kt`; create `AndroidInvocationNoRetryTest.kt` | pending |
| 14-02-02 | 14-02 Task 2 | 2 | SDKI-01, SDKI-02, SDKI-03, SDKI-04 | T-14-04, T-14-05, T-14-06, T-14-07, T-14-08 | Production recheck preserves original identity, one dispatch, signal independence, atomic terminal ownership, determinate closed provider-error mapping, and fixed internal timeout classification. | API + Android regression suite | `./gradlew :agent-sdk-api:test :agent-sdk-android:testDebugUnitTest --tests '*AndroidInvocationBridgeTest' --tests '*AndroidInvocationNoRetryTest' --tests '*AndroidDiscoveryClientTest' --tests '*AndroidArgumentEncoderTest' --tests '*AndroidResultDecoderTest'` | Extend factory/bridge and the two invocation suites | pending |
| 14-03-01 | 14-03 Task 1 | 3 | SDKI-01, SDKI-03, SDKI-04 | T-14-09, T-14-10, T-14-11, T-14-12 | Read-only release-AAR inspection and same-package hostile compilation reject every alternate bridge, callback, signal, raw transport, witness, and test-control authority path. | Release ABI + JavaCompiler adversary | `./gradlew :agent-sdk-android:bundleReleaseAar :agent-sdk-android:testDebugUnitTest --tests '*AndroidSdkAbiTest' --tests '*PackageSpoofAdversaryTest'` | Extend `AndroidSdkAbiTest.kt` and `PackageSpoofAdversaryTest.kt` | pending |
| 14-03-02 | 14-03 Task 2 | 3 | SDKI-01, SDKI-03, SDKI-04 | T-14-09, T-14-10, T-14-11, T-14-12 | Public invoke/outcome types remain portable and serializable, while compiled AAR inspection remains read-only and preserves the sole factory authority. | JVM API boundary + release ABI/adversary | `./gradlew :agent-sdk-api:test :agent-sdk-android:bundleReleaseAar :agent-sdk-android:testDebugUnitTest --tests '*ApiBoundaryTest' --tests '*AndroidSdkAbiTest' --tests '*PackageSpoofAdversaryTest'` | Extend `ApiBoundaryTest.kt`, `AndroidSdkAbiTest.kt`, and `PackageSpoofAdversaryTest.kt` | pending |
| 14-04 | superseded | 4 | SDKI-01, SDKI-02, SDKI-03, SDKI-04 | T-14-13 through T-14-18 | The attempted partial removal was reverted by `6caf5f8` and `dc62c5f` after behavior regression; it supplies no completion evidence. | historical | n/a | superseded |
| 14-05-01 | 14-05 Task 1 | 5 | SDKI-01, SDKI-02, SDKI-03, SDKI-04 | T-14-19, T-14-21, T-14-22 | Golden discovery/normalizer/encoder/decoder/invocation regressions remain green; the unweakened ABI/adversary inventory is a known red staging signal while legacy Kotlin raw owners coexist. | behavior regression + expected-red ABI | `./gradlew :agent-sdk-api:test :agent-sdk-android:testDebugUnitTest --tests '*AndroidDiscoveryClientTest' --tests '*AndroidMetadataNormalizerTest' --tests '*AndroidArgumentEncoderTest' --tests '*AndroidResultDecoderTest' --tests '*AndroidInvocationBridgeTest' --tests '*AndroidInvocationNoRetryTest'` | Existing RED evidence in `10af022`; behavior suite verified green and ABI/adversary verified intentionally red on 2026-07-30 | passed (staging) |
| 14-05-02 | 14-05 Task 2 | 5 | SDKI-01, SDKI-02, SDKI-03, SDKI-04 | T-14-19, T-14-20, T-14-21, T-14-22 | Complete private Java replacements compile alongside the live Kotlin path and all golden behavior remains green; ABI/adversary remains expected red until the one final cutover. | behavior regression + compilation | `./gradlew :agent-sdk-api:test :agent-sdk-android:testDebugUnitTest --tests '*AndroidDiscoveryClientTest' --tests '*AndroidMetadataNormalizerTest' --tests '*AndroidArgumentEncoderTest' --tests '*AndroidResultDecoderTest' --tests '*AndroidInvocationBridgeTest' --tests '*AndroidInvocationNoRetryTest'` | Extend `AppFunctionSdk.java` private nestmates and retain golden tests | pending |
| 14-05-03 | 14-05 Task 3 | 5 | SDKI-01, SDKI-02, SDKI-03, SDKI-04 | T-14-19, T-14-20, T-14-21, T-14-22, T-14-23 | Atomic factory cutover preserves all golden behavior and makes release raw ownership factory-nestmate-only; every exact-package hostile route fails while the factory-only host control compiles. | full behavior + release ABI/adversary | `./gradlew :agent-sdk-api:test :agent-sdk-android:bundleReleaseAar :agent-sdk-android:testDebugUnitTest --tests '*AndroidDiscoveryClientTest' --tests '*AndroidMetadataNormalizerTest' --tests '*AndroidArgumentEncoderTest' --tests '*AndroidResultDecoderTest' --tests '*AndroidInvocationBridgeTest' --tests '*AndroidInvocationNoRetryTest' --tests '*AndroidSdkAbiTest' --tests '*PackageSpoofAdversaryTest'` | Remove all Kotlin raw owners and adapt tests to factory/private behavior | pending |
| 14-06-01 | 14-06 Task 1 | 3 | SDKI-01, SDKI-02, SDKI-03, SDKI-04 | T-14-24, T-14-25, T-14-26 | Kotlin `AppFunctionSdk.create(Context)` retains the issuing-client identity witness, original-target recheck, one direct dispatch, cancelled-wait delivery suppression, closed/redacted outcomes, and loss-aware success behavior after Java factory deletion. | API + Robolectric behavior regression | `./gradlew :agent-sdk-api:test :agent-sdk-android:testDebugUnitTest --tests '*AndroidDiscoveryClientTest' --tests '*AndroidInvocationBridgeTest' --tests '*AndroidInvocationNoRetryTest'` | Replace `AppFunctionSdk.java`; extend existing factory/invocation behavior tests | pending |
| 14-06-02 | 14-06 Task 2 | 3 | SDKI-01, SDKI-03, SDKI-04 | T-14-24, T-14-26, T-14-27 | Public client/outcome types stay portable and the normally built AAR is inspected read-only; strict private-nestmate and exact-package adversary requirements are retired under D-11. | JVM API + release-AAR regression | `./gradlew :agent-sdk-api:test :agent-sdk-android:bundleReleaseAar :agent-sdk-android:testDebugUnitTest --tests '*ApiBoundaryTest' --tests '*AndroidSdkAbiTest' --tests '*AndroidDiscoveryClientTest' --tests '*AndroidInvocationBridgeTest' --tests '*AndroidInvocationNoRetryTest'` | Adapt API/AAR tests; retire `PackageSpoofAdversaryTest.kt` if it has no D-11-valid check | pending |
| 14-06-03 | 14-06 Task 3 | 3 | SDKI-01, SDKI-02, SDKI-03, SDKI-04 | T-14-24 through T-14-27 | Phase validation and roadmap state reflect D-11 without claiming strict ABI or package-spoof resistance as an acceptance criterion. | full phase verification + docs consistency | `./gradlew :agent-sdk-api:test :agent-sdk-android:bundleReleaseAar :agent-sdk-android:testDebugUnitTest && git diff --check` | Update Phase 14 validation and roadmap only | pending |

## Wave 0 Requirements

- [ ] `agent-sdk-api/src/test/kotlin/io/github/ole/agentsdk/api/InvocationModelsTest.kt` — serialization, stable-code, bounded-message, and redaction evidence for the closed outcome algebra.
- [ ] `agent-sdk-android/src/test/kotlin/io/github/ole/agentsdk/android/AndroidInvocationBridgeTest.kt` — exact success, one terminal gate, cancellation, post-boundary classification, and virtual-time watchdog coverage.
- [ ] `agent-sdk-android/src/test/kotlin/io/github/ole/agentsdk/android/AndroidInvocationNoRetryTest.kt` — original-target-only recheck, zero-dispatch rejection, no substitution/replay, and callback-race coverage.
- [ ] Retain `agent-sdk-api/src/test/kotlin/io/github/ole/agentsdk/api/ApiBoundaryTest.kt` and adapt `AndroidSdkAbiTest.kt` for the portable invoke and read-only release-artifact boundary; no adversary test is required by D-11.

## Manual-Only Verification

No manual-only check is required to establish the Phase 14 contract. The fixed watchdog, closed terminal-provider-error mapping, outcome classification, and bytecode authority boundary are all deterministic local test responsibilities. Device/OEM behavior is deliberately normalized by the determinate ProviderFailure catalog or the reserved post-boundary `UncertainAfterDispatch` contract rather than accepted as an untested alternate outcome.

## Validation Sign-Off

- [x] Every actual planned task has an automated command, requirement slice, and threat reference.
- [x] The validation map has no invented Wave 0 task IDs; it references only actual Phase 14 tasks through 14-05.
- [x] The 30-second watchdog is covered by deterministic virtual-time evidence at 29,999 and exactly 30,000 milliseconds after the dispatch boundary.
- [x] Sampling continuity has a focused command after every task and a full command after every wave.
- [x] Commands use no watch-mode flags and require no new package installation.
- [ ] All behavior tests and the D-11-aligned portable/read-only-AAR tests exist and pass.
- [ ] Full release-AAR gate is green.
- [ ] Prior Wave 3 and Wave 5 strict private-ABI/package-spoof rows are superseded by D-11 and cannot be used as current acceptance criteria.
- [ ] Task 14-06 proves Kotlin factory continuity, preserved client-witness behavior, portable API independence, and no AAR rewrite/post-processing.

**Approval:** pending
