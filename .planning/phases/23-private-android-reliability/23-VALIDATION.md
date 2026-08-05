---
phase: 23
slug: private-android-reliability
status: draft
nyquist_compliant: false
wave_0_complete: false
created: 2026-08-05
---

# Phase 23 — Validation Strategy

## Test Infrastructure

| Property | Value |
|----------|-------|
| Framework | Kotlin/JUnit with Robolectric and Gradle |
| Config file | `agent-sdk-android/build.gradle.kts` |
| Quick run command | `./gradlew :agent-sdk-android:testDebugUnitTest` |
| Full suite command | `./gradlew :agent-sdk-android:testDebugUnitTest :agent-sdk-api:test :agent-sdk-host-fixture:testDebugUnitTest` |
| Estimated runtime | ~30 seconds |

## Sampling Rate

- After every task commit: run the focused Android unit test named by the task.
- After every plan wave: run `./gradlew :agent-sdk-android:testDebugUnitTest`.
- Before verification: run `./gradlew releaseReadinessCheck`.

## Per-Task Verification Map

| Task ID | Plan | Wave | Requirement | Threat Ref | Secure Behavior | Test Type | Automated Command | File Exists | Status |
|---------|------|------|-------------|------------|-----------------|-----------|-------------------|-------------|--------|
| 23-01-01 | 01 | 1 | SDK-03 | T-23-01 | Only private Android authority mints usable selections and preserves identity witnesses | unit/boundary | `./gradlew :agent-sdk-android:testDebugUnitTest --tests '*StagedWorkflowTracerTest*'` | ✅ | ⬜ pending |
| 23-01-02 | 01 | 1 | SDK-04 | T-23-02 | Exact recheck and one transport admission preserve typed outcomes | unit | `./gradlew :agent-sdk-android:testDebugUnitTest --tests '*AndroidInvocationNoRetryTest*'` | ✅ | ⬜ pending |
| 23-02-01 | 02 | 2 | SDK-04 | T-23-03 | Cancellation and terminal arbitration make at most one platform dispatch | unit | `./gradlew :agent-sdk-android:testDebugUnitTest --tests '*AndroidInvocationBridgeTest*' --tests '*AndroidInvocationNoRetryTest*'` | ✅ | ⬜ pending |
| 23-02-02 | 02 | 2 | SDK-03, SDK-04 | T-23-04 | Failed diagnostic writes are observational and never retry or alter terminal result | unit/boundary | `./gradlew :agent-sdk-android:testDebugUnitTest --tests '*DurableDiagnosticsInvocationTest*' --tests '*JavaBoundaryTest*'` | ✅ | ⬜ pending |

## Wave 0 Requirements

Existing Android test infrastructure covers all phase requirements.

## Manual-Only Verifications

All phase behaviors have automated verification.

## Validation Sign-Off

- [ ] All final plan tasks map to focused automated checks.
- [ ] Sampling continuity has no three-task gap.
- [ ] Release readiness is green before verification.
- [ ] `nyquist_compliant: true` set after validate-phase review.

