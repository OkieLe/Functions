---
phase: 19-exact-invocation-reliability
plan: "04"
subsystem: android-sdk-release-abi
tags: [android, aar, r8, proguard, abi]
requires:
  - phase: 19-01
    provides: cancellation and terminal-outcome reliability coverage
  - phase: 19-02
    provides: exact-target recheck and one-shot dispatch coverage
  - phase: 19-03
    provides: Android invocation seam evidence
provides:
  - Release AAR that retains only documented AppFunctionSdk factory names
  - Archive-wide stable exported-signature ABI regression gate
affects: [android-sdk-consumers, release-publishing]
tech-stack:
  added: [R8 release minification]
  patterns: [keep only documented consumer facade names in the published AAR]
key-files:
  created: [agent-sdk-android/proguard-rules.pro]
  modified: [agent-sdk-android/build.gradle.kts, agent-sdk-android/src/test/kotlin/io/github/ole/agentsdk/android/AndroidSdkAbiTest.kt]
key-decisions:
  - "Use R8 publication shrinking with explicit facade keep rules, rather than Kotlin visibility annotations, to prevent internal seams from becoming stable consumer ABI."
requirements-completed: [RUN-04]
coverage:
  - id: D1
    description: Release AAR keeps only the supported portable AppFunctionSdk.create overloads in its stable consumer namespace.
    requirement: RUN-04
    verification:
      - kind: integration
        ref: ":agent-sdk-android:bundleReleaseAar :agent-sdk-android:testDebugUnitTest --tests io.github.ole.agentsdk.android.AndroidSdkAbiTest"
        status: pass
    human_judgment: false
  - id: D2
    description: Existing exact-target, cancellation, and no-retry behavior remains covered after release publication hardening.
    requirement: RUN-04
    verification:
      - kind: unit
        ref: ":agent-sdk-android:testDebugUnitTest --tests io.github.ole.agentsdk.android.AndroidInvocationBridgeTest --tests io.github.ole.agentsdk.android.AndroidInvocationNoRetryTest"
        status: pass
    human_judgment: false
duration: 25min
completed: 2026-08-03
status: complete
---

# Phase 19 Plan 04: Release AAR ABI Closure Summary

**R8-minified Android release AAR with only the two documented portable factories retained as stable consumer ABI.**

## Accomplishments

- Enabled release minification and retained only `AppFunctionSdk.create(Context)` and `create(Context, DiagnosticsConfiguration)` by stable name.
- Added the required optional AndroidX extension warning rule for reproducible R8 builds.
- Replaced the facade-only ABI check with an archive-wide `classes.jar` scan that reports owning stable declarations for Android invocation-control leaks.
- Re-ran focused invocation/no-retry tests and the full Phase 19 regression gate successfully.

## Task Commits

1. **Task 1: opaque release wiring** — `789423e` (RED), `d7c87a6` (GREEN)
2. **Task 2: complete release ABI gate** — `adc8562` (RED), `8f8eb89` (GREEN)

## Files Created/Modified

- `agent-sdk-android/build.gradle.kts` — enables R8 for release AARs.
- `agent-sdk-android/proguard-rules.pro` — keeps only supported factories and handles AndroidX's optional extension class.
- `agent-sdk-android/src/test/kotlin/io/github/ole/agentsdk/android/AndroidSdkAbiTest.kt` — scans archive entries and checks stable exported declarations.

## Decisions Made

- Used release-artifact shrinking instead of source-only Kotlin visibility. This makes hidden implementation symbols unavailable under stable consumer names without `@JvmSynthetic` source hiding.

## Deviations from Plan

### Auto-fixed Issues

**1. [Rule 3 - Blocking] Added the generated optional-extension R8 rule**
- **Found during:** Task 1
- **Issue:** R8 reported AndroidX's optional `com.android.extensions.appfunctions.ExecuteAppFunctionRequest` class as absent.
- **Fix:** Added the generated `-dontwarn` rule; the AndroidX runtime probe remains optional on API 36.
- **Files modified:** `agent-sdk-android/proguard-rules.pro`
- **Verification:** Release AAR assembly and full Phase 19 regression gate pass.

**Total deviations:** 1 auto-fixed.

## Self-Check: PASSED

- Required release configuration, ProGuard rules, ABI test, and task commits exist.
- The pre-existing untracked `19-VERIFICATION.md` was preserved.
