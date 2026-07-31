---
phase: 15
slug: diagnostic-contract-safe-history-foundation
status: draft
nyquist_compliant: false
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
| **Quick run command** | `./gradlew :agent-sdk-api:test :agent-sdk-android:testDebugUnitTest` |
| **Full suite command** | `./gradlew :agent-sdk-api:test :agent-sdk-android:testDebugUnitTest :agent-sdk-android:connectedDebugAndroidTest` |
| **Estimated runtime** | ~90 seconds without device; device suite depends on emulator availability |

## Sampling Rate

- **After every task commit:** Run `./gradlew :agent-sdk-api:test :agent-sdk-android:testDebugUnitTest`
- **After every plan wave:** Run `./gradlew :agent-sdk-api:test :agent-sdk-android:testDebugUnitTest`
- **Before `$gsd-verify-work`:** Run `./gradlew :agent-sdk-api:test :agent-sdk-android:testDebugUnitTest :agent-sdk-android:connectedDebugAndroidTest`
- **Max feedback latency:** 120 seconds

## Per-Task Verification Map

| Task ID | Plan | Wave | Requirement | Threat Ref | Secure Behavior | Test Type | Automated Command | File Exists | Status |
|---------|------|------|-------------|------------|-----------------|-----------|-------------------|-------------|--------|
| 15-01-01 | 01 | 1 | SDKH-03, SDKP-01 | T-15-01 | Public models/configuration are serializable and Android-free; fake clients retain defaults | API unit/boundary | `./gradlew :agent-sdk-api:test` | ❌ Wave 0 | ⬜ pending |
| 15-01-02 | 01 | 1 | SDKH-01, SDKH-03 | T-15-01 | Private Room row stores only the allowlisted envelope and survives reopen | Robolectric Room integration | `./gradlew :agent-sdk-android:testDebugUnitTest` | ❌ Wave 0 | ⬜ pending |
| 15-02-01 | 02 | 2 | SDKH-01, SDKP-01 | T-15-02, T-15-03 | Terminal bridge observer records only dispatched calls, exactly once, without retry/replay or outcome changes | Android bridge regression | `./gradlew :agent-sdk-android:testDebugUnitTest` | ❌ Wave 0 | ⬜ pending |
| 15-02-02 | 02 | 2 | SDKH-01 | T-15-02 | Reopen/device persistence and newest-first bounded viewport behavior hold | Instrumented Room integration | `./gradlew :agent-sdk-android:connectedDebugAndroidTest` | ❌ Wave 0 | ⬜ pending |

## Wave 0 Requirements

- [ ] API diagnostics model and `AppFunctionClient` compatibility tests.
- [ ] Robolectric Room persistence/reopen fixture and Android bridge terminal-observer fixture.
- [ ] Instrumented Room persistence fixture for the device suite.

## Manual-Only Verifications

All Phase 15 behaviors have automated verification. The connected-device suite is an execution-time environment gate rather than a manual product interaction.

## Validation Sign-Off

- [ ] All tasks have automated verification or Wave 0 dependencies
- [ ] Sampling continuity: no 3 consecutive tasks without automated verify
- [ ] Wave 0 covers all missing references
- [ ] No watch-mode flags
- [ ] Feedback latency < 120 seconds
- [ ] `nyquist_compliant: true` set in frontmatter

**Approval:** pending
