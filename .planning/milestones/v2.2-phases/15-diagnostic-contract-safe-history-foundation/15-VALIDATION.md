---
phase: 15
slug: diagnostic-contract-safe-history-foundation
status: draft
nyquist_compliant: true
wave_0_complete: false
created: 2026-07-31
---

# Phase 15 — Validation Strategy

> Per-phase validation contract for feedback sampling during execution.

## Test Infrastructure

| Property | Value |
|----------|-------|
| **Framework** | JUnit 4, Robolectric, coroutines-test, Android instrumented tests |
| **Config file** | Module Gradle scripts; no separate test config |
| **Routine diagnostic smoke command** | `./gradlew :agent-sdk-api:test --tests 'io.github.ole.agentsdk.api.InvocationModelsTest' --tests 'io.github.ole.agentsdk.api.ApiBoundaryTest' && ./gradlew :agent-sdk-android:testDebugUnitTest --tests 'io.github.ole.agentsdk.android.DiagnosticHistoryStorageTest'` |
| **Quick run command** | `./gradlew :agent-sdk-api:test :agent-sdk-android:testDebugUnitTest` |
| **Full suite command** | `./gradlew :agent-sdk-api:test :agent-sdk-android:testDebugUnitTest :agent-sdk-android:connectedDebugAndroidTest` |
| **Estimated runtime** | Targeted smoke: ≤60 seconds after a warm incremental build; full unit suite: ~90 seconds; device suite depends on emulator availability |

## Sampling Rate

- **After every task commit:** Run the task's focused `--tests` command from the verification map; use the routine diagnostic API/Room smoke command when a task touches both modules.
- **After every plan wave:** Run `./gradlew :agent-sdk-api:test :agent-sdk-android:testDebugUnitTest`
- **Before `$gsd-verify-work`:** Run `./gradlew :agent-sdk-api:test :agent-sdk-android:testDebugUnitTest :agent-sdk-android:connectedDebugAndroidTest`
- **Max routine feedback latency:** 60 seconds after a warm incremental build

## Per-Task Verification Map

| Task ID | Plan | Wave | Requirement | Threat Ref | Secure Behavior | Test Type | Automated Command | File Exists | Status |
|---------|------|------|-------------|------------|-----------------|-----------|-------------------|-------------|--------|
| 15-01-01 | 01 | 1 | SDKH-01, SDKH-03, SDKP-01 | T-15-01, T-15-02 | Public models/configuration are serializable and Android-free; fake clients retain defaults; history defaults to 20, caps at 100, normalizes non-positive requests to 20 and oversized requests to 100; every existing InvocationOutcome family maps to the fixed category vocabulary and exact InvocationCode | API unit/boundary | `./gradlew :agent-sdk-api:test --tests 'io.github.ole.agentsdk.api.InvocationModelsTest' --tests 'io.github.ole.agentsdk.api.ApiBoundaryTest'` | ❌ Wave 0 | ⬜ pending |
| 15-02-01 | 02 | 2 | SDKH-01, SDKH-03 | T-15-03, T-15-04, T-15-05 | Private Room row stores only the allowlisted envelope; reopen/order and the shared 20/100 limit normalization hold; storage failures return safe diagnostic absence | Robolectric Room integration | `./gradlew :agent-sdk-android:testDebugUnitTest --tests 'io.github.ole.agentsdk.android.DiagnosticHistoryStorageTest'` | ❌ Wave 0 | ⬜ pending |
| 15-02-02 | 02 | 2 | SDKH-01 | T-15-05 | Reopen/device persistence, newest-first order, and bounded viewport behavior hold against the exported v1 schema | Instrumented Room integration | `./gradlew :agent-sdk-android:connectedDebugAndroidTest --tests 'io.github.ole.agentsdk.android.DiagnosticHistoryPersistenceTest'` | ❌ Wave 0 | ⬜ pending |
| 15-03-01 | 03 | 3 | SDKH-01, SDKP-01 | T-15-04, T-15-09 | Safe-default and configured factories preserve ABI; updates are Unit/idempotent/prospective; in-flight calls retain their snapshot; Android queries apply the documented 20/100 normalization and fail open | Android client/ABI regression | `./gradlew :agent-sdk-android:testDebugUnitTest --tests 'io.github.ole.agentsdk.android.AndroidDiscoveryClientTest' --tests 'io.github.ole.agentsdk.android.AndroidSdkAbiTest'` | ❌ Wave 0 | ⬜ pending |
| 15-03-02 | 03 | 3 | SDKH-01, SDKH-03 | T-15-06, T-15-07, T-15-08 | Only dispatched calls record once at the bridge winner; cancellation and duplicate/late callbacks do not duplicate records; recorder failure preserves terminal result and one execute call; records retain only the allowlist and fixed category/code vocabulary | Android bridge/no-retry regression | `./gradlew :agent-sdk-android:testDebugUnitTest --tests 'io.github.ole.agentsdk.android.AndroidInvocationBridgeTest' --tests 'io.github.ole.agentsdk.android.AndroidInvocationNoRetryTest'` | ❌ Wave 0 | ⬜ pending |

## Wave 0 Requirements

- [ ] Plan 15-01 Task 1 creates API diagnostics model, exact limit-normalization, outcome-category mapping, and `AppFunctionClient` compatibility tests.
- [ ] Plan 15-02 Task 1 creates the Robolectric Room persistence/reopen/failure fixture; Task 2 creates the instrumented persistence fixture.
- [ ] Plan 15-03 Task 1 creates Android factory/configuration/ABI coverage; Task 2 creates the bridge terminal-observer/no-retry fixture.

## Manual-Only Verifications

All Phase 15 behaviors have automated verification. The connected-device suite is an execution-time environment gate rather than a manual product interaction.

## Validation Sign-Off

- [x] All executable tasks have automated verification and their missing test files are declared as Wave 0 work
- [x] Sampling continuity: no 3 consecutive tasks without automated verify
- [x] Wave 0 covers all missing references
- [x] No watch-mode flags
- [x] Routine feedback latency targets ≤60 seconds after a warm incremental build
- [x] `nyquist_compliant: true` set in frontmatter

**Approval:** pending
