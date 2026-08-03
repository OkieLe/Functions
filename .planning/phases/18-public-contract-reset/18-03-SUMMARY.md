---
phase: 18-public-contract-reset
plan: 03
subsystem: agent-sdk-android
tags: [android, app-functions, capabilities, staged-api, diagnostics]
requires: [18-00, 18-02]
provides:
  - Factory-owned private Android capability registry
  - Staged prepared-call consumption regression coverage
affects: [agent-sdk-android, phase-18-public-contract-reset]
tech-stack:
  added: []
  patterns: [identity-backed witness registry, bounded witness eviction, atomic prepared-call consumption]
key-files:
  created:
    - agent-sdk-android/src/main/kotlin/io/github/ole/agentsdk/android/internal/CapabilityRegistry.kt
  modified:
    - agent-sdk-android/src/main/kotlin/io/github/ole/agentsdk/android/AppFunctionSdk.kt
    - agent-sdk-android/src/test/kotlin/io/github/ole/agentsdk/android/StagedWorkflowTracerTest.kt
    - agent-sdk-android/src/test/kotlin/io/github/ole/agentsdk/android/AndroidInvocationNoRetryTest.kt
decisions:
  - Keep Android raw metadata factory-owned and identity-bound to issued snapshot and selection instances.
  - Consume every PreparedInvocation before the existing exact-target recheck and bridge dispatch path.
metrics:
  duration: 12min
  completed: 2026-08-03
  tasks_completed: 2
  files_changed: 4
status: complete
---

# Phase 18 Plan 03: Android Staged Capability Migration Summary

The Android factory now keeps platform metadata in a bounded private registry while its staged facade proves each prepared authority is one-shot before the unchanged recheck-and-bridge dispatch chokepoint.

## Completed Tasks

1. **Move Android witness authority behind issued capabilities** — `edc3f03`
   - Added a factory-owned `CapabilityRegistry` with identity-only snapshots, selections, raw metadata, and bounded eviction.
   - Kept public descriptors as display data while issuance preserves private Android witnesses.
   - Verified independent prepare calls issue distinct staged capabilities.

2. **Consume before recheck and retain one existing dispatch chokepoint** — `d91688a`
   - Migrated no-retry coverage from the retired internal direct flow to the public staged facade.
   - Proved stale exact-target rejection consumes the prepared call, then returns `PREPARED_CALL_UNAVAILABLE` on retry without a platform call.
   - Proved concurrent invocations enter the coordinator once and leave the second attempt with a closed unavailable outcome.

## Verification

- `./gradlew :agent-sdk-android:testDebugUnitTest --tests '*StagedWorkflowTracerTest' --tests '*AndroidDiscoveryClientTest'`
- `./gradlew :agent-sdk-android:testDebugUnitTest --tests '*AndroidInvocationNoRetryTest' --tests '*StagedWorkflowTracerTest' --tests '*AndroidSdkAbiTest'`
- `./gradlew :agent-sdk-android:test`

All passed. The focused commands use `testDebugUnitTest`: this Android Gradle project does not accept Gradle's `--tests` selector on its aggregate `:agent-sdk-android:test` task.

## Deviations from Plan

### Auto-fixed Issues

1. **[Rule 3 - Blocking issue] Used the Android variant test task for focused filtering**
   - **Found during:** Task 1 verification
   - **Issue:** `:agent-sdk-android:test --tests ...` fails because the aggregate Android task does not expose Gradle test filtering.
   - **Fix:** Ran equivalent focused verification through `:agent-sdk-android:testDebugUnitTest`; retained aggregate `:agent-sdk-android:test` for full-suite verification.
   - **Files modified:** None

2. **[Rule 1 - Bug] Restored a required discovery-result test import**
   - **Found during:** Task 2 compilation
   - **Issue:** The staged test migration still constructs scripted `DiscoveryResult.Success` values.
   - **Fix:** Restored the required import and reran the focused suite successfully.
   - **Files modified:** `agent-sdk-android/src/test/kotlin/io/github/ole/agentsdk/android/AndroidInvocationNoRetryTest.kt`

## Known Stubs

None.

## Self-Check: PASSED

- Confirmed `CapabilityRegistry.kt` exists.
- Confirmed commits `edc3f03` and `d91688a` exist in Git history.
