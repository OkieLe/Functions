---
phase: 18
slug: public-contract-reset
status: draft
nyquist_compliant: false
wave_0_complete: false
created: 2026-08-03
---

# Phase 18 — Validation Strategy

## Test Infrastructure

| Property | Value |
|----------|-------|
| **Framework** | JUnit 4, kotlinx-coroutines-test, Robolectric where Android construction is exercised |
| **Config file** | Gradle module build files and root version catalog |
| **Quick run command** | `./gradlew :agent-sdk-api:test :agent-sdk-host-fixture:test` |
| **Full suite command** | `./gradlew :agent-sdk-api:test :agent-sdk-android:test :agent-sdk-test-support:test :agent-sdk-host-fixture:test` |
| **Estimated runtime** | ~60 seconds |

## Sampling Rate

- **After every task commit:** Run the task's listed automated command.
- **After every plan wave:** Run `./gradlew :agent-sdk-api:test :agent-sdk-android:test :agent-sdk-test-support:test :agent-sdk-host-fixture:test` once the applicable modules exist.
- **Before `$gsd-verify-work`:** Run the full suite plus the Wave 0-recorded ABI check command.
- **Max feedback latency:** 30 seconds for task-scoped `--tests` commands; the broader ~60-second module suite runs only after each wave.

## Per-Task Verification Map

| Task ID | Plan | Wave | Requirement | Threat Ref | Secure Behavior | Test Type | Automated Command | File Exists | Status |
|---------|------|------|-------------|------------|-----------------|-----------|-------------------|-------------|--------|
| 18-00-01 | 00 | 0 | API-04 | T-18-00 | An observed Kotlin ABI task, configuration, and checked-in baseline path are recorded before the one-way public reset. | build/source | `test -s .planning/phases/18-public-contract-reset/18-ABI-PROBE.md && rg -n "^(Generation command|Check command|Baseline path|Gradle task|Configuration)" .planning/phases/18-public-contract-reset/18-ABI-PROBE.md` | planned | ⬜ pending |
| 18-01-01 | 01 | 1 | API-01, API-02, API-03 | T-18-01 | Issued opaque capabilities drive the tracer; snapshots/outcomes and D-20 client diagnostics remain Android-free. | unit/API-boundary | `./gradlew :agent-sdk-api:test :agent-sdk-android:test --tests '*StagedWorkflowTest' --tests '*StagedWorkflowTracerTest'` | ✅ | ⬜ pending |
| 18-01-02 | 01 | 1 | API-01, API-02 | T-18-02 | Preparation produces immutable confirmation, with typed closed stage outcomes. | unit | `./gradlew :agent-sdk-api:test --tests '*StagedWorkflowTest' --tests '*InvocationModelsTest' --tests '*DiscoveryModelsTest'` | ✅ | ⬜ pending |
| 18-02-01 | 02 | 2 | API-01, API-02, API-03 | T-18-03 | Direct v2.2 authority is retired; sessions issue only independent, typed staged outcomes. | unit | `./gradlew :agent-sdk-api:test --tests '*StagedWorkflowTest' --tests '*DiscoveryModelsTest' --tests '*InvocationModelsTest'` | ✅ | ⬜ pending |
| 18-02-02 | 02 | 2 | API-01, API-03 | T-18-01 | Boundary/ABI checks protect opaque authority and retain diagnostics configuration/history on AppFunctionSdkClient beside discover. | API-boundary | `./gradlew :agent-sdk-api:test --tests '*ApiBoundaryTest' --tests '*DiscoveryWitnessAbiTest' --tests '*StagedWorkflowTest'` | ✅ | ⬜ pending |
| 18-03-01 | 03 | 3 | API-01, API-03 | T-18-07 | The Android factory owns private witnesses and D-20 client diagnostics while issuing staged capabilities. | Robolectric/unit | `./gradlew :agent-sdk-android:test --tests '*StagedWorkflowTracerTest' --tests '*SupportedFactoryConstructionTest'` | ✅ | ⬜ pending |
| 18-03-02 | 03 | 3 | API-01, API-02 | T-18-08 | A prepared call is consumed before recheck/dispatch and enters the sole existing dispatch route at most once. | Robolectric/unit | `./gradlew :agent-sdk-android:test --tests '*AndroidInvocationNoRetryTest' --tests '*StagedWorkflowTracerTest' --tests '*AndroidSdkAbiTest'` | ✅ | ⬜ pending |
| 18-04-01 | 04 | 3 | API-01, API-02, API-03 | T-18-10 | Pure-Kotlin test support scripts staged calls and D-20 diagnostics without Android authority. | unit/module | `./gradlew :agent-sdk-test-support:test` | planned | ⬜ pending |
| 18-04-02 | 04 | 3 | API-01, API-02, API-03, API-04 | T-18-11 | Public fixture proves confirmation, one-shot behavior, and that discarded-client authority cannot advance a replacement client before rediscovery. | unit/consumer | `./gradlew :agent-sdk-test-support:test :agent-sdk-host-fixture:test :agent-sdk-api:test --tests '*PublicHostFlowTest' --tests '*ApiBoundaryTest'` | ✅ | ⬜ pending |
| 18-05-01 | 05 | 4 | API-04 | T-18-13 | The Wave 0-proven mechanism configures, generates, checks in, and verifies the intentional ABI baseline, including D-20 client diagnostics. | build/source | Wave 0-recorded ABI check command | planned | ⬜ pending |
| 18-05-02 | 05 | 4 | API-04 | T-18-14 | Migration guidance maps every retired operation and keeps D-20 diagnostics on the configured discover client. | source/consumer | `./gradlew :agent-sdk-host-fixture:test :agent-sdk-api:test --tests '*PublicHostFlowTest' --tests '*ApiBoundaryTest'` plus Wave 0-recorded ABI check command | planned | ⬜ pending |

## Wave 0 Requirements

- [ ] Plan 18-00 completes its recorded successful ABI probe before Plans 18-01 through 18-05 begin; all ABI-dependent plans list `18-00` as a dependency.
- [ ] `18-ABI-PROBE.md` states the observed Gradle task, configuration, baseline path, generation command, and check command.
- [ ] The Wave 0 task does not treat a missing task or executor halt as completion.

## Manual-Only Verifications

| Behavior | Requirement | Why Manual | Test Instructions |
|----------|-------------|------------|-------------------|
| Migration guide readability | API-04 | The guide’s operation mapping and host flow need a human source review. | Compare every retired `AppFunctionClient` operation to the documented v2.3 staged equivalent; confirm D-20 diagnostics remain on the same configured client and no compatibility shim is advertised. |

## Validation Sign-Off

- [x] Every planned task has an automated verification entry; ABI delivery is gated on the completed Wave 0 recorded command.
- [x] Sampling continuity has no three consecutive tasks without automated verification.
- [x] Wave 0 is structurally ordered before all ABI-sensitive public-contract work.
- [x] Task-scoped commands target a 30-second feedback loop; no watch-mode flags are used.
- [ ] Wave 0 probe has executed successfully and its recorded ABI command passes.
- [ ] All task commands pass after implementation.
- [ ] `nyquist_compliant: true` is set only after the preceding execution evidence is recorded.

**Approval:** pending execution evidence
