---
phase: 14
slug: exact-explicit-invocation
status: gap_closure_planned
nyquist_compliant: false
wave_0_complete: true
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
- After Plan 14-07, run its focused bridge/discovery suite; after Plan 14-08, run the full phase gate and re-run Phase 14 verification.
- Do not advance a task whose command is red; retain the failing output in its summary and correct the implementation before the next task.

## Per-Task Verification Map

| Task ID | Plan | Wave | Requirement | Threat Ref | Secure behavior proven | Test type | Automated command | File status | Status |
|---|---|---:|---|---|---|---|---|---|---|
| 14-01-01 | 14-01 Task 1 | 1 | SDKI-01, SDKI-04 | T-14-01, T-14-02, T-14-03 | Factory-issued identity resolves to exactly one original-target request; direct success decodes to portable `Success(ResultEnvelope)` without leaking transport. | Robolectric end-to-end bridge | `./gradlew :agent-sdk-android:testDebugUnitTest --tests '*AndroidInvocationBridgeTest'` | `AndroidInvocationBridgeTest.kt` | passed |
| 14-01-02 | 14-01 Task 2 | 1 | SDKI-04 | T-14-03 | Invocation algebra serializes as closed Android-free data; bounded catalog text excludes throwable and payload details. | JVM unit/API boundary | `./gradlew :agent-sdk-api:test --tests '*InvocationModelsTest' --tests '*ApiBoundaryTest'` | `InvocationModelsTest.kt`; `ApiBoundaryTest.kt` | passed |
| 14-02-01 | 14-02 Task 1 | 2 | SDKI-01, SDKI-02, SDKI-03, SDKI-04 | T-14-04 through T-14-08 | Exact recheck, closed provider mapping, post-boundary uncertainty, cancellation, and race handling never replay. | Deterministic Robolectric/coroutine regression | `./gradlew :agent-sdk-android:testDebugUnitTest --tests '*AndroidInvocationBridgeTest' --tests '*AndroidInvocationNoRetryTest'` | Invocation regression suites | passed |
| 14-02-02 | 14-02 Task 2 | 2 | SDKI-01, SDKI-02, SDKI-03, SDKI-04 | T-14-04 through T-14-08 | Production recheck preserves original identity, one dispatch, signal independence, atomic terminal ownership, and fixed timeout classification. | API + Android regression suite | `./gradlew :agent-sdk-api:test :agent-sdk-android:testDebugUnitTest --tests '*AndroidInvocationBridgeTest' --tests '*AndroidInvocationNoRetryTest' --tests '*AndroidDiscoveryClientTest' --tests '*AndroidArgumentEncoderTest' --tests '*AndroidResultDecoderTest'` | Factory and invocation suites | passed |
| 14-03 | superseded | 3 | SDKI-01, SDKI-03, SDKI-04 | historical | Strict release-ABI and exact-package adversary checks are superseded by D-11 and are not acceptance criteria. | historical | n/a | superseded |
| 14-04 | superseded | 4 | SDKI-01, SDKI-02, SDKI-03, SDKI-04 | T-14-13 through T-14-18 | The attempted partial removal was reverted by `6caf5f8` and `dc62c5f` after behavior regression; it supplies no completion evidence. | historical | n/a | superseded |
| 14-05 | superseded | 5 | SDKI-01, SDKI-02, SDKI-03, SDKI-04 | historical | Strict private-ABI migration and factory-only proof are superseded by D-11; their behavior evidence remains covered by the surviving suites. | historical | n/a | superseded |
| 14-06-01 | 14-06 Task 1 | 3 | SDKI-01, SDKI-02, SDKI-03, SDKI-04 | T-14-24, T-14-25, T-14-26 | Kotlin `AppFunctionSdk.create(Context)` retains the issuing-client identity witness, original-target recheck, one direct dispatch, cancelled-wait delivery suppression, closed/redacted outcomes, and loss-aware success behavior after Java factory deletion. | API + Robolectric behavior regression | `./gradlew :agent-sdk-api:test :agent-sdk-android:testDebugUnitTest --tests '*AndroidDiscoveryClientTest' --tests '*AndroidInvocationBridgeTest' --tests '*AndroidInvocationNoRetryTest'` | Kotlin factory and invocation behavior suites | passed |
| 14-06-02 | 14-06 Task 2 | 3 | SDKI-01, SDKI-03, SDKI-04 | T-14-24, T-14-26, T-14-27 | Public client/outcome types stay portable and the normally built AAR is inspected read-only; strict private-nestmate and exact-package adversary requirements are retired under D-11. | JVM API + release-AAR regression | `./gradlew :agent-sdk-api:test :agent-sdk-android:bundleReleaseAar :agent-sdk-android:testDebugUnitTest --tests '*ApiBoundaryTest' --tests '*AndroidSdkAbiTest' --tests '*AndroidDiscoveryClientTest' --tests '*AndroidInvocationBridgeTest' --tests '*AndroidInvocationNoRetryTest'` | Adapted API/AAR suites; retired `PackageSpoofAdversaryTest.kt` | passed |
| 14-06-03 | 14-06 Task 3 | 3 | SDKI-01, SDKI-02, SDKI-03, SDKI-04 | T-14-24 through T-14-27 | Phase validation and roadmap state reflect D-11 without claiming strict ABI or package-spoof resistance as an acceptance criterion. | full phase verification + docs consistency | `./gradlew :agent-sdk-api:test :agent-sdk-android:bundleReleaseAar :agent-sdk-android:testDebugUnitTest && git diff --check` | Validation and roadmap reconciliation | passed |
| 14-07-01 | 14-07 Task 1 | 4 | SDKI-01, SDKI-04 | T-14-28 through T-14-30 | Factory-issued discovery, selection witness, exact recheck, and bridge dispatch use an injected internal dependency only in tests; exact identity and one call are observed. | Robolectric integration | `./gradlew :agent-sdk-android:testDebugUnitTest --tests '*AndroidInvocationBridgeTest'` | TestInvocationPlatform.kt; AndroidInvocationBridgeTest.kt | passed |
| 14-07-02 | 14-07 Task 2 | 4 | SDKI-02 | T-14-28, T-14-29 | Unsafe evidence/arguments have zero execution and a synchronous pre-boundary executor throw maps to SystemFailure. | Robolectric integration | `./gradlew :agent-sdk-android:testDebugUnitTest --tests '*AndroidInvocationBridgeTest' --tests '*AndroidDiscoveryClientTest'` | AndroidInvocationBridgeTest.kt | passed |
| 14-08-01 | 14-08 Task 1 | 5 | SDKI-01, SDKI-03, SDKI-04 | T-14-31 through T-14-34 | Factory-issued callback cancellation retains the SDK signal, duplicate callbacks use one terminal gate, decode failure returns closed uncertainty, and the +29,999/+1-ms watchdog suppresses late callbacks. | Robolectric/coroutine integration | `./gradlew :agent-sdk-android:testDebugUnitTest --tests '*AndroidInvocationNoRetryTest'` | AndroidInvocationNoRetryTest.kt | passed |
| 14-08-02 | 14-08 Task 2 | 5 | SDKI-01, SDKI-03, SDKI-04 | T-14-31 through T-14-34 | Provider failure, uncertainty, and cancelled waiter remain one request; only a later explicit call produces request two. | Full regression + docs | `./gradlew :agent-sdk-api:test :agent-sdk-android:bundleReleaseAar :agent-sdk-android:testDebugUnitTest --tests '*AndroidInvocationBridgeTest' --tests '*AndroidInvocationNoRetryTest' --tests '*AndroidDiscoveryClientTest' && git diff --check` | no-retry suite; validation; roadmap | passed |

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
- [x] Plans 14-07 and 14-08 add callback-driven exact-dispatch, zero-dispatch, cancellation, race, and watchdog evidence.
- [x] All behavior tests and the D-11-aligned portable/read-only-AAR tests pass after gap closure.
- [x] Full release-AAR gate is green after gap closure.
- [x] Prior Wave 3 and Wave 5 strict private-ABI/package-spoof rows are superseded by D-11 and cannot be used as current acceptance criteria.
- [x] Task 14-06 proves Kotlin factory continuity, preserved client-witness behavior, portable API independence, and no AAR rewrite/post-processing.

**Approval:** approved — Plans 14-07 and 14-08 closed the callback-driven behavior evidence gaps on 2026-07-30. D-11 remains limited to the portable/read-only-AAR boundary; no strict ABI, package-spoof, factory-only, or artifact-rewrite gate was restored.
