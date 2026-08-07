---
phase: quick
plan: 260807-iw3
subsystem: android-sdk
tags: [android, sdk, private-api, aar, reflection]
requires: []
provides:
  - Truthful private Android workflow names without compatibility aliases
  - Release-AAR privacy probes for the renamed binary names
affects: [agent-sdk-api, agent-sdk-host-fixture, release-evidence]
tech-stack:
  added: []
  patterns:
    - Keep Android workflow implementation types private and validate their AAR absence by exact JVM binary name
key-files:
  created: []
  modified:
    - agent-sdk-api/src/main/kotlin/io/github/ole/agentsdk/android/internal/AndroidSdkClientComposition.kt
    - agent-sdk-api/src/test/kotlin/io/github/ole/agentsdk/android/AndroidAarConsumerCompileTest.kt
    - agent-sdk-api/src/test/kotlin/io/github/ole/agentsdk/android/TestInvocationPlatform.kt
    - agent-sdk-host-fixture/build.gradle.kts
key-decisions:
  - Preserve the two AppFunctionSdk.create signatures while renaming only private Android workflow internals.
  - Keep the staged external-consumer probe failing against the renamed private adapter.
duration: 12min
completed: 2026-08-07
status: complete
---

# Quick Task 260807-iw3: Rename Private Android Workflow Internals Summary

**Private Android workflow types now accurately identify their backend, selection resolution, engine, and staged-client adapter roles while the released SDK factories and AAR privacy boundary remain unchanged.**

## Performance

- **Tasks:** 2
- **Files modified:** 9

## Accomplishments

- Renamed `LegacyAndroidClient`, `LegacySelection`, nested `AndroidDiscoveryClient`, and `StagedAndroidClient` to their agreed private workflow names.
- Updated reflection construction, workflow tests, KDoc, release evidence, and exact AAR binary-name inventory.
- Preserved the intentionally failing staged-AAR consumer probe and updated it to require the renamed adapter in its compiler diagnostic.

## Task Commits

1. **Task 1: Rename private workflow backend, resolution, engine, and adapter** — `4f9a107` (refactor)
2. **Task 2: Prove renamed Android internals stay private** — `aa77fe8` (test)

## Decisions Made

- `AppFunctionSdk.create(Context)` and `AppFunctionSdk.create(Context, DiagnosticsConfiguration)` remain the only released construction surface.
- No compatibility aliases were retained because the renamed symbols are private implementation details.

## Deviations from Plan

None - plan executed exactly as written.

## Verification

- `./gradlew :agent-sdk-api:testDebugUnitTest --tests 'io.github.ole.agentsdk.android.AndroidWorkflowEngineTest' --tests 'io.github.ole.agentsdk.android.StagedWorkflowTracerTest' --tests 'io.github.ole.agentsdk.android.AndroidAuthorityRegistryTest' --tests 'io.github.ole.agentsdk.android.AndroidSdkAbiTest'` — PASS.
- Source/docs scan for all four retired names — PASS (no matches).
- `./gradlew :agent-sdk-api:testDebugUnitTest --tests 'io.github.ole.agentsdk.android.AndroidAarConsumerCompileTest' :agent-sdk-host-fixture:phase22VerifyUnauthorizedArtifactAccess :agent-sdk-host-fixture:phase22IsolatedArtifactConsumerProbe --no-daemon` — PASS.
- `git diff --check` — PASS before each task commit.

## Known Stubs

None.

## Self-Check: PASSED

- Both task commits exist in Git history.
- The renamed composition, reflection harness, AAR manifest, and negative consumer probe are present.
- No tracked file deletions were included in either task commit.
