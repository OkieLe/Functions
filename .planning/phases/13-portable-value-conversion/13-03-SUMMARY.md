---
phase: 13-portable-value-conversion
plan: "03"
subsystem: android-adapter
tags: [kotlin, android, appfunctions, portable-values, preflight]
requires:
  - phase: 13-02
    provides: Portable schema validation and Android-free preflight outcomes
provides:
  - Issuer-bound alpha10 argument preflight using bounded discovery metadata witnesses
  - Private typed conversion of validated portable values without retaining transport data
affects: [13-04-result-decoding, phase-14-invocation]
tech-stack:
  added: []
  patterns: [identity-bound metadata witness, validate-before-builder, typed alpha10 setters]
key-files:
  created:
    - agent-sdk-android/src/main/kotlin/io/github/ole/agentsdk/android/internal/AndroidArgumentEncoder.kt
    - agent-sdk-android/src/test/kotlin/io/github/ole/agentsdk/android/AndroidArgumentEncoderTest.kt
  modified:
    - agent-sdk-android/src/main/java/io/github/ole/agentsdk/android/AppFunctionSdk.java
    - agent-sdk-android/src/main/kotlin/io/github/ole/agentsdk/android/AppFunctionSdk.kt
decisions:
  - "Preflight resolves only the issuing client's identity-bound selection witness and evicts selections with the 64-snapshot witness lifecycle."
  - "Android conversion checks all explicit null nodes before constructing a builder, preserving omission while rejecting null transport values."
metrics:
  duration: 24min
  completed: 2026-07-30
status: complete
---

# Phase 13 Plan 03: Private Android Argument Encoding Summary

**Issuer-bound alpha10 preflight preserves exact portable types, omitted fields, and explicit-null rejection without retaining prepared transport data.**

## Accomplishments

- Retained exact raw alpha10 metadata only beside the factory's bounded discovery identity witnesses.
- Added typed scalar, byte-array, nested-object, and supported homogeneous-array encoding behind the Android adapter.
- Made `validateArguments` validate portable schema first, then run and discard Android transport conversion compatibility checks.
- Added Robolectric coverage for exact setters, omitted fields, and explicit-null diagnostics.

## Task Commits

1. **Task 1: Specify private metadata authority and alpha10 encoding behavior** — `e6f2bc8` (test)
2. **Task 2: Implement issuer-bound argument encoding with no public transport leakage** — `297263a` (feat)

## Verification

- `./gradlew :agent-sdk-api:test :agent-sdk-android:bundleReleaseAar :agent-sdk-android:testDebugUnitTest --tests '*AndroidArgumentEncoderTest' --tests '*AndroidSdkAbiTest' --tests '*PackageSpoofAdversaryTest'` — passed.
- `./gradlew :agent-sdk-api:test :agent-sdk-android:testDebugUnitTest` — passed.
- `git diff --check` — passed.

## Deviations from Plan

None - plan executed exactly as written.

## Known Stubs

None.

## Self-Check: PASSED

- Verified `AndroidArgumentEncoder.kt` and `AndroidArgumentEncoderTest.kt` exist.
- Verified commits `e6f2bc8` and `297263a` exist in git history.
