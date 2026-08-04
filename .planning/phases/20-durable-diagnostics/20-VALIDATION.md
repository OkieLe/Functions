---
phase: 20
slug: durable-diagnostics
status: draft
nyquist_compliant: false
wave_0_complete: false
created: 2026-08-04
---

# Phase 20 — Validation Strategy

> Feedback contract for lifecycle-owned, fail-open Room diagnostics.

## Test Infrastructure

| Property | Value |
|---|---|
| **Framework** | JUnit 4, Robolectric 4.16.1, AndroidX instrumentation, Room `MigrationTestHelper` 2.8.4 |
| **Config file** | `agent-sdk-android/build.gradle.kts` |
| **Quick run command** | `./gradlew :agent-sdk-api:test :agent-sdk-android:testDebugUnitTest` |
| **Full suite command** | `./gradlew :agent-sdk-api:test :agent-sdk-android:testDebugUnitTest :agent-sdk-android:connectedDebugAndroidTest` |
| **Estimated runtime** | ~180 seconds, excluding emulator startup |

## Sampling Rate

- **After every task commit:** Run `./gradlew :agent-sdk-api:test :agent-sdk-android:testDebugUnitTest`
- **After every plan wave:** Run focused Room migration instrumentation tests on an API 36+ emulator.
- **Before `$gsd-verify-work`:** Run `./gradlew :agent-sdk-api:test :agent-sdk-android:testDebugUnitTest :agent-sdk-android:connectedDebugAndroidTest`.
- **Max feedback latency:** ~90 seconds for the quick suite.

## Per-Task Verification Map

| Task ID | Plan | Wave | Requirement | Threat Ref | Secure Behavior | Test Type | Automated Command | File Exists | Status |
|---|---|---|---|---|---|---|---|---|---|
| 20-01-01 | 01 | 1 | DIA-01 | T-20-01 | Disabled/default, client lifecycle, reconfiguration, and close cannot alter terminal invocation or dispatch count. | Robolectric integration | `./gradlew :agent-sdk-android:testDebugUnitTest --tests '*Diagnostic*' --tests '*AndroidInvocationNoRetryTest'` | ❌ W0 | ⬜ pending |
| 20-02-01 | 02 | 2 | DIA-02 | T-20-02 | Namespace-isolated bounded redacted history supports stable ordering, filters, authenticated query-bound cursor, and unavailable-store fail-open behavior. | Robolectric storage/integration | `./gradlew :agent-sdk-android:testDebugUnitTest --tests '*Diagnostic*'` | ❌ W0 | ⬜ pending |
| 20-03-01 | 03 | 3 | DIA-03 | T-20-03 | Every supported legacy schema migrates, reopens, and returns preserved valid redacted history; a forced failure preserves the old database and disables only diagnostics. | Instrumentation | `./gradlew :agent-sdk-android:connectedDebugAndroidTest --tests '*DiagnosticHistoryMigrationTest'` | ❌ W0 | ⬜ pending |

*Status: ⬜ pending · ✅ green · ❌ red · ⚠️ flaky*

## Wave 0 Requirements

- [ ] `agent-sdk-android/build.gradle.kts` — apply KSP; add Room runtime/ktx/compiler/testing dependencies and schema export configuration.
- [ ] `agent-sdk-android/schemas/` — checked-in Room schema assets for migration validation.
- [ ] `agent-sdk-android/src/test/.../Diagnostic*Test.kt` — controller/store and terminal-observer test fixtures.
- [ ] `agent-sdk-android/src/androidTest/.../DiagnosticHistoryMigrationTest.kt` — legacy v1/v2 seed, migration, reopen, preserved-data, and failure fixtures.

## Manual-Only Verifications

| Behavior | Requirement | Why Manual | Test Instructions |
|---|---|---|---|
| Bounded best-effort flush under a real host lifecycle | DIA-01 | Device scheduling can differ from deterministic test dispatchers. | Close a configured client after terminal calls; confirm the close returns promptly and subsequent reopened history contains only successfully flushed records. |

## Validation Sign-Off

- [ ] All tasks have `<automated>` verification or Wave 0 dependencies.
- [ ] Sampling continuity: no 3 consecutive tasks without automated verification.
- [ ] Wave 0 covers all missing references.
- [ ] No watch-mode flags.
- [ ] Feedback latency < 90 seconds for the quick suite.
- [ ] `nyquist_compliant: true` set after planned tasks and tests are validated.

**Approval:** pending
