---
phase: 10-sanitized-durable-history
plan: "06"
subsystem: invocation-history
tags: [invocation, review, dispatch, history, checkpoint]
dependency_graph:
  requires: [10-05]
  provides: [form-review-confirm-dispatch-flow, terminal-history-recording]
  affects: [installed-verification]
tech_stack:
  added: []
  patterns: [single-flight-review, dispatching-to-terminal-history]
key_files:
  created: []
  modified:
    - explorer/src/main/java/io/github/ole/funcexplorer/MainActivity.kt
    - explorer/src/main/java/io/github/ole/funcexplorer/forms/FormScreen.kt
    - explorer/src/main/java/io/github/ole/funcexplorer/history/HistoryDao.kt
    - explorer/src/main/java/io/github/ole/funcexplorer/history/HistoryRepository.kt
    - explorer/src/main/java/io/github/ole/funcexplorer/invocation/InvocationIntegration.kt
    - explorer/src/main/java/io/github/ole/funcexplorer/platform/AppFunctionGateway.kt
    - explorer/src/test/java/io/github/ole/funcexplorer/invocation/InvocationIntegrationTest.kt
decisions:
  - Serialize canonical form arguments only after review confirmation and fresh target lookup.
  - Create one DISPATCHING history row before the platform call and conditionally complete it with bounded result summaries.
metrics:
  duration: pending
  completed_date: 2026-07-27
status: checkpoint
---

# Phase 10 Plan 6: Invocation-to-History Wiring Summary

Connected the manual form action to immutable review, one-time confirmation, platform dispatch, terminal outcome rendering, and sanitized durable history recording. The platform gateway now serializes canonical arguments from fresh metadata and emits only a bounded success marker to the UI/history boundary.

## Verification

- `./gradlew :explorer:testDebugUnitTest --no-daemon` — passed (121 tests).
- `./gradlew :explorer:compileDebugAndroidTestKotlin :explorer:assembleDebug --no-daemon` — passed; Android-test source set is `NO-SOURCE`.
- Focused integration test proves one terminal record, sanitized argument shape, and bounded result summary.
- No emulator, ADB, remote AOSP, or installed invocation was performed.

## Deviations from Plan

None for local/source execution. Installed verification is paused at the required human-verify checkpoint.

## Checkpoint: Installed End-to-End Verification Required

Fresh approval is required before any device action. Exact approval text:

> I approve exactly one harmless installed end-to-end invocation for Phase 10 Plan 10-06. You may open the newly visible form action, proceed through Review and Confirm once, inspect the resulting sanitized history record and bounded summaries, restart/recover if needed, and verify newest-first/filter/detail/clear/retention behavior. Do not invoke a second call, mutate unrelated provider state, or claim raw cross-app payload visibility. Stop after reporting history id, target/category/status, sanitized summaries, restart result, filter/detail/clear/retention observations, and backup/log authority.

## Installed Verification Status

Retry blocked before launch: the bounded package inspection exceeded its timeout and was terminated; it eventually reported both Explorer packages. No activity launch, form interaction, invocation, restart, or provider mutation occurred. No installed history evidence is claimed.

## Approved Deployment Evidence

Current source was built as `explorer-release-unsigned.apk` (input SHA-256 `10d22d52ce867c5e82030f18bbd5b65d9130cf2c5eb0d521702ac6365b244a63`), copied to `ubuntu:~/latest/packages/apps/funcexplorer/prebuilt/AppFunctionsExplorer-unsigned.apk`, and built with `lunch sdk_phone64_arm64-bp4a-userdebug` / `m AppFunctionsExplorer`. The resulting platform-signed artifact was copied to `/tmp/AppFunctionsExplorer-plan10-06.apk`, SHA-256 `a3551ad8ac95e8ba6b9758acf7046a84620df6bdc7e1ed63c0eb25480a57484a`, and installed on `emulator-5554` with `adb install -r` returning `Success`. No UI verification, invocation, or provider mutation was performed after installation.

## Self-Check: PASSED

All modified source/test files and this summary exist; local verification passed.

## Follow-up UI Bug Fix

History and invocation outcome roots now explicitly paint `MaterialTheme.colorScheme.background` via `Surface`, preventing the platform window's dark base theme from showing around Compose content when the system is in light mode. `:explorer:testDebugUnitTest` and `:explorer:assembleDebug` both pass after the fix.

## Approved Light-Mode Deployment

Unsigned release input SHA-256: `a342144aac8ddc4e5687af1d04950b0fb16459747aef64835f2a82c6dd2bb2b1`. Remote `sdk_phone64_arm64-bp4a-userdebug` / `m AppFunctionsExplorer` completed successfully. Platform-signed APK SHA-256: `0e6d10d392c9b2ed54e8b79222a6a164819ababd265ab0553edc84fe542379aa`; `adb -s emulator-5554 install -r` returned `Success`. No UI verification, invocation, or provider mutation was performed after installation.

## Manual Light-Mode Verification

The user manually verified the newly installed APK in system light mode. Invocation history and invocation result both rendered with the expected light styling. Result: PASS.
