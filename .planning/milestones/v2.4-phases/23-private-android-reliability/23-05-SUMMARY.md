---
phase: 23-private-android-reliability
plan: "05"
subsystem: android-sdk
tags: [android, aar, privacy, room, release-readiness]
requires:
  - phase: 23-04
    provides: thin Android facade and private composition/discovery ownership
provides:
  - exhaustive staged-AAR Java privacy-denial matrix
  - isolated public-SDK Room open, v3 migration, and reopen runtime evidence
  - release-readiness dependency on the isolated packaged-AAR runtime probe
affects: [phase-23, phase-26, android-sdk]
tech-stack:
  added: []
  patterns: [source-derived private inventory, artifact-only Java denial, public-only isolated Room runtime]
key-files:
  created:
    - agent-sdk-host-fixture/isolated-artifact-consumer/src/test/kotlin/io/github/ole/agentsdk/isolatedconsumer/IsolatedReleaseDiagnosticsRuntimeTest.kt
  modified:
    - agent-sdk-android/src/test/kotlin/io/github/ole/agentsdk/android/AndroidAarConsumerCompileTest.kt
    - agent-sdk-host-fixture/build.gradle.kts
    - agent-sdk-host-fixture/isolated-artifact-consumer/build.gradle.kts
    - build.gradle.kts
    - .planning/phases/23-private-android-reliability/23-VALIDATION.md
    - .planning/WINDOWS.md
key-decisions:
  - "Keep validated packaged-AAR privacy and public Room-runtime scope in Phase 23; defer only the real Android provider discovery→choose→prepare→invoke diagnostic-append proof to Phase 26's authorized Android 16+/AOSP environment."
  - "Do not add private provider/test infrastructure to the isolated Robolectric consumer merely to simulate the deferred acceptance proof."
metrics:
  duration: 16min
  completed: 2026-08-05
status: complete
---

# Phase 23 Plan 05: AAR Privacy and Room Runtime Summary

**The staged release AAR now has exhaustive Java privacy-denial evidence and a public-only Room open/migrate/reopen probe, while the real-provider diagnostic append journey remains explicitly deferred to Phase 26.**

## Accomplishments

- Derived the Android-private FQCN inventory from all production source paths, including nested declarations, and required exact manifest parity before compiler probes run.
- Kept the supported `AppFunctionSdk` / `AppFunctionSdkClient` Java facade control compilable while direct import/class-literal probes for private entries fail against the staged AAR.
- Verified the R8-processed staged artifact can open an empty public history, migrate a seeded v3 diagnostic database, and retain that record after a fresh public client reopens it.
- Registered the isolated staged-AAR runtime probe in `releaseReadinessCheck` and re-ran the focused boundary suite, Android unit suite, and release gate.

## Task Commits

1. **Task 1: Prove staged-AAR privacy and diagnostic Room behavior in an isolated consumer** — `fb430f1` (test), `1fcaec4` (feature)
2. **Task 2: Reconfirm the final public ABI and behavior-to-boundary contract** — `1fcaec4` (release-readiness integration and verification)

## Verification

- `./gradlew :agent-sdk-android:testDebugUnitTest --tests 'io.github.ole.agentsdk.android.AndroidAarConsumerCompileTest' :agent-sdk-host-fixture:phase23IsolatedReleaseDiagnosticsRuntimeProbe` — passed.
- Focused ABI, Java boundary, AAR, staged workflow, no-retry, durable diagnostics, and isolated runtime suite — passed.
- `./gradlew :agent-sdk-android:testDebugUnitTest` — passed.
- `./gradlew releaseReadinessCheck` — passed; it executed `:agent-sdk-host-fixture:phase23IsolatedReleaseDiagnosticsRuntimeProbe`.
- `git diff --check` — passed.

## Coverage Disposition

### Verified in Phase 23

- The staged AAR privacy matrix covers the source-derived private manifest, checks each release `classes.jar` entry is absent or non-public, and rejects each direct Java import/class-literal reference while retaining a public facade control.
- The nested artifact-only consumer resolves staged SDK coordinates only and its runtime source imports public SDK and diagnostic DTO types only.
- The public Room runtime probe opens an empty history, migrates its consumer-seeded v3 database, and closes/reopens a public client with the retained legacy record visible through `diagnosticHistory`.

### Deferred to Phase 26 — not passed in Phase 23

The isolated Robolectric consumer does **not** prove a real Android provider discovery → choose → prepare → invoke path that appends a new diagnostic record and reads it back. That proof requires the authorized Android 16+/AOSP provider environment and is deliberately deferred to **Phase 26: Release & Privileged Acceptance**. Adding private provider/test infrastructure to fake this proof would invalidate the consumer-boundary scope, so no production behavior or consumer visibility was changed to force it locally.

## Deviations from Plan

### Approved Scope Disposition

**1. [Approved disposition] Deferred real-provider diagnostic-append acceptance to Phase 26.**
- **Found during:** Plan 23-05 closure review.
- **Rationale:** The isolated Robolectric consumer can honestly validate packaged-AAR privacy plus public Room open/migration/reopen behavior, but cannot host the real Android provider discovery and invocation path without forbidden private test infrastructure.
- **Verified evidence retained:** `AndroidAarConsumerCompileTest`, `phase23IsolatedReleaseDiagnosticsRuntimeProbe`, the focused boundary suite, full Android unit suite, and `releaseReadinessCheck` all passed on 2026-08-05.
- **Deferred proof:** Real provider discovery → choose → prepare → invoke → diagnostic append/readback in Phase 26's authorized Android 16+/AOSP environment. This proof is not claimed as passed here.
- **Files modified:** `23-VALIDATION.md`, `23-05-SUMMARY.md`.

## Known Stubs

None.

## Self-Check: PASSED
