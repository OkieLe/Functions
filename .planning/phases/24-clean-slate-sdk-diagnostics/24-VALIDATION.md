---
phase: 24
slug: clean-slate-sdk-diagnostics
status: validated
nyquist_compliant: true
wave_0_complete: true
created: 2026-08-05
---

# Phase 24 — Validation Strategy

> Per-phase validation contract for feedback sampling during execution.

## Test Infrastructure

| Property | Value |
|----------|-------|
| **Framework** | JUnit 4, Robolectric, AndroidX instrumentation, and Room (existing project tooling) |
| **Config file** | Module Gradle Kotlin scripts; SDK Room schemas under `agent-sdk-android/schemas` |
| **Quick run command** | `./gradlew :agent-sdk-android:testDebugUnitTest --tests 'io.github.ole.agentsdk.android.Diagnostic*'` |
| **Full suite command** | First run `./gradlew :agent-sdk-android:testDebugUnitTest :agent-sdk-host-fixture:testDebugUnitTest :agent-sdk-host-fixture:phase24IsolatedReleaseDiagnosticsRuntimeProbe`; then run `./gradlew :app:connectedDebugAndroidTest --tests 'io.github.ole.todo.data.TodoDiagnosticStoreIsolationTest'`. |
| **Estimated runtime** | ~10 minutes with an Android emulator/device |

## Sampling Rate

- **After every task commit:** Run the task's focused unit, artifact, or instrumentation command.
- **After Wave 1:** Run `./gradlew :agent-sdk-android:testDebugUnitTest :agent-sdk-android:connectedDebugAndroidTest`.
- **After Wave 2:** First run the SDK/host full-suite invocation above, then the filtered Todo connected-test invocation above; afterward run `./gradlew releaseReadinessCheck`.
- **Before `$gsd-verify-work`:** Both full-suite invocations, in that order, and the source/schema guards must be green.
- **Max feedback latency:** 10 minutes for connected-device checks.

## Per-Task Verification Map

| Task ID | Plan | Wave | Requirement | Threat Ref | Secure Behavior | Test Type | Automated Command | File Exists | Status |
|---------|------|------|-------------|------------|-----------------|-----------|-------------------|-------------|--------|
| 24-01-01 | 01 | 1 | DIA-01, DIA-02 | T-24-01, T-24-02 | Fixed-redacted, bounded, signed newest-first SDK history remains usable after reopen. | unit | `./gradlew :agent-sdk-android:testDebugUnitTest --tests 'io.github.ole.agentsdk.android.DiagnosticHistoryStorageTest'` | ✅ | ✅ green |
| 24-01-02 | 01 | 1 | DIA-01, DIA-02 | T-24-03 | A fresh public SDK store ignores legacy SDK/Explorer files without migration or cleanup. | instrumentation | `./gradlew :agent-sdk-android:connectedDebugAndroidTest --tests 'io.github.ole.agentsdk.android.DiagnosticHistoryPersistenceTest'` | ✅ | ✅ green |
| 24-01-03 | 01 | 1 | DIA-01 | T-24-03 | No legacy migration declarations, fixtures, or diagnostic schema exports remain. | source/schema guard | `./gradlew :agent-sdk-android:assembleDebug` plus targeted `rg` and schema-count assertions | ✅ | ✅ green |
| 24-02-01 | 02 | 2 | DIA-01, DIA-02 | T-24-05 | A staged AAR consumer accesses clean reopened history through public APIs only. | artifact unit | `./gradlew :agent-sdk-host-fixture:phase24IsolatedReleaseDiagnosticsRuntimeProbe :agent-sdk-host-fixture:testDebugUnitTest` | ✅ | ✅ green |
| 24-02-02 | 02 | 2 | DIA-02 | T-24-06, T-24-07 | Obsolete diagnostic filenames cannot alter a persisted Todo after database reopen. | instrumentation | `./gradlew :app:connectedDebugAndroidTest --tests 'io.github.ole.todo.data.TodoDiagnosticStoreIsolationTest'` | ✅ | ✅ green + UAT |

## Wave 0 Requirements

- [ ] Replace `DiagnosticHistoryMigrationTest` and legacy SQL assets with a clean-store/reopen/no-import Android instrumentation test.
- [ ] Add source/schema assertions that reject legacy migration declarations, fixtures, and schema exports while allowing deliberately ignored test input files.
- [ ] Replace the isolated AAR v3-migration probe with a public-only clean-store restart probe.
- [ ] Add the targeted Todo-store independence instrumentation regression.

## Manual-Only Verifications

| Behavior | Requirement | Why Manual | Test Instructions |
|----------|-------------|------------|-------------------|
| Installed provider invocation appends then reopens SDK history | DIA-02 | Phase 26 owns the authorized AOSP provider journey. | Execute Phase 26's Android 16+/AOSP acceptance flow; do not substitute this storage regression. |

## Validation Sign-Off

- [x] All tasks have automated verification or a Wave 0 dependency.
- [x] Sampling continuity: no three consecutive tasks lack automated verification.
- [x] The SDK/host full-suite invocation and the filtered Todo connected-test invocation both pass in the documented order.
- [x] Wave 0 covers all missing test references.
- [x] No watch-mode flags are used.
- [x] Feedback latency remains below 10 minutes.
- [x] `nyquist_compliant: true` is set after execute-phase proves this strategy.

**Approval:** validated 2026-08-05

## Validation Audit 2026-08-05

| Metric | Count |
|--------|-------|
| Gaps found | 0 |
| Resolved | 0 |
| Escalated | 0 |
