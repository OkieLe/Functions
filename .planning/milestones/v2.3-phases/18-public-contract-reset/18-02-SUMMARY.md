---
phase: 18-public-contract-reset
plan: "02"
subsystem: public-sdk-api
tags: [kotlin, staged-workflow, api-boundary, abi]
requires:
  - phase: 18-01
    provides: staged public SDK facade
provides:
  - retired v2.2 direct selection and invocation authority
  - public ABI guards for opaque staged handles
affects: [agent-sdk-android, host-fixture, abi-baseline]
tech-stack:
  added: []
  patterns: [android-private legacy transport seams, reflection API opacity checks]
key-files:
  created: []
  modified:
    - agent-sdk-api/src/main/kotlin/io/github/ole/agentsdk/api/AppFunctionClient.kt
    - agent-sdk-api/src/main/kotlin/io/github/ole/agentsdk/api/SelectionModels.kt
    - agent-sdk-api/src/test/kotlin/io/github/ole/agentsdk/api/ApiBoundaryTest.kt
    - agent-sdk-api/src/test/kotlin/io/github/ole/agentsdk/api/DiscoveryWitnessAbiTest.kt
    - agent-sdk-android/src/main/kotlin/io/github/ole/agentsdk/android/AppFunctionSdk.kt
decisions:
  - "Retired public structural selection authority is represented only by Android-internal issued witnesses for legacy transport tests."
metrics:
  tasks_completed: 2
status: complete
---

# Phase 18 Plan 02: Public Model Reset Summary

The public SDK now exposes only staged, opaque authority; v2.2 direct selection and invocation values are retired.

## Accomplishments

- Removed the public `AppFunctionClient`, `SelectedFunction`, `SelectionResult`, and revalidation surface.
- Kept Android's old witness flow internal as `IssuedSelection`/`LegacyAndroidClient`, so it cannot mint host authority.
- Added reflection and source guards for opaque handles, absent retired types, Android-free declarations, direct-operation removal, and client-owned diagnostics.
- Expanded staged tests for independent preparations, immutable confirmations, terminal consumption, and closed safe outcomes.

## Task Commits

1. **Retire structural selection authority and cover staged branches** — `8c882a1`
2. **Enforce public opacity and Android-free boundary guarantees** — `dab98ac`
3. **[Rule 1 - Build regression] Migrate coupled Android transport tests to internal witnesses** — `3979849`

## Deviations from Plan

### Auto-fixed Issues

**1. [Rule 3 - Blocking issue] Expanded to directly coupled Android implementation and test files.**
- **Found during:** Task 1
- **Issue:** Removing the required public v2.2 authority types left `AppFunctionSdk` and Android transport tests with uncompilable imports.
- **Fix:** Moved those implementation-only witnesses behind Android-internal types and migrated coupled tests.
- **Files modified:** `agent-sdk-android/src/main/kotlin/io/github/ole/agentsdk/android/AppFunctionSdk.kt`, `agent-sdk-android/src/main/kotlin/io/github/ole/agentsdk/android/internal/AndroidInvocationBridge.kt`, and coupled Android tests.
- **Commit:** `8c882a1`, `3979849`

## Verification

- `./gradlew :agent-sdk-api:test` — passed.
- `./gradlew :agent-sdk-api:test --tests '*ApiBoundaryTest' --tests '*DiscoveryWitnessAbiTest' --tests '*StagedWorkflowTest'` — passed.
- `./gradlew :agent-sdk-android:test` — passed.
- `git diff --check` — passed.

## Self-Check: PASSED

Verified API retirement and boundary commits `8c882a1`, `dab98ac`, and `3979849` exist; required summary is present. No stubs or new public trust surfaces were introduced.
