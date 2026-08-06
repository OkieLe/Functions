---
phase: 22-public-workflow-authority-reset
plan: "01"
subsystem: api
tags: [kotlin, android, staged-workflow, abi]
requires:
  - phase: 21-consumer-release-readiness
    provides: staged SDK baseline and ABI validation infrastructure
provides:
  - Root-package public discovery, selection, preparation, and invocation interfaces
  - Android-private and test-support-private staged-handle issuance
  - Reviewed v2.4 interface ABI baseline
affects: [22-02, 22-03, explorer-migration]
tech-stack:
  added: []
  patterns:
    - Public staged types are interfaces; authentic authority is minted only by private implementations.
    - Package snapshots use descriptor identity for selection and deterministic ordering.
key-files:
  created:
    - agent-sdk-api/src/main/kotlin/io/github/ole/agentsdk/api/PreparationModels.kt
    - .planning/phases/22-public-workflow-authority-reset/22-01-SUMMARY.md
  modified:
    - agent-sdk-android/src/main/kotlin/io/github/ole/agentsdk/android/AppFunctionSdk.kt
    - agent-sdk-test-support/src/main/kotlin/io/github/ole/agentsdk/testsupport/ScriptedAppFunctionSdkClient.kt
    - agent-sdk-api/api/agent-sdk-api.api
key-decisions:
  - "D-22-01: staged host handles are public interfaces with Android-private authority issuance."
  - "D-22-02: all supported workflow types remain in io.github.ole.agentsdk.api."
  - "D-22-03: v2.4 ABI records abstract interfaces with no staged-handle constructors."
patterns-established:
  - "Private issuer pattern: authentic stages close over private selection state and delegate only after validation."
  - "API-only fake pattern: consumers can implement public interfaces without acquiring dispatch authority."
requirements-completed: [SDK-01, SDK-02]
coverage:
  - id: D1
    description: Android-issued discovery-to-invocation workflow preserves identity validation, stale rejection, and one-shot dispatch.
    requirement: SDK-01
    verification:
      - kind: integration
        ref: "./gradlew :agent-sdk-android:testDebugUnitTest --tests 'io.github.ole.agentsdk.android.StagedWorkflowTracerTest' :agent-sdk-test-support:test"
        status: pass
    human_judgment: false
  - id: D2
    description: Public root-package staged interfaces and the checked v2.4 ABI have no API-side authority issuer or constructors.
    requirement: SDK-02
    verification:
      - kind: unit
        ref: "./gradlew :agent-sdk-api:updateLegacyAbi; ./gradlew :agent-sdk-api:test; ./gradlew :agent-sdk-api:checkLegacyAbi"
        status: pass
    human_judgment: false
duration: 6min
completed: 2026-08-05
status: complete
---

# Phase 22 Plan 01: Public Workflow Authority Reset Summary

**A root-package, interface-only discovery → selection → preparation → invocation workflow with Android-private issuance and a reviewed v2.4 ABI boundary.**

## Performance

- **Duration:** 6 min
- **Started:** 2026-08-05T01:42:54Z
- **Completed:** 2026-08-05T01:48:43Z
- **Tasks:** 2/2
- **Files modified:** 12

## Accomplishments

- Replaced sealed staged handles and the API-side issuer with root-package interfaces plus Android/test-support private implementations.
- Preserved descriptor identity selection, argument validation, stale-target rejection, and AtomicBoolean one-shot dispatch before legacy invocation.
- Added public fake-interface, empty-snapshot, adjacency, ordering, and reflection/source-boundary coverage; regenerated the interface-only ABI baseline.

## Task Commits

1. **Task 1: Traverse one Android-issued public workflow end to end** — `349d4d2` (feat)
2. **Task 2: Lock public interface surface and reset the checked ABI** — `29924b5` (test), `f374567` (feat)

## Files Created/Modified

- `agent-sdk-api/src/main/kotlin/io/github/ole/agentsdk/api/DiscoveryModels.kt` — `DiscoverySession` and deterministic package snapshots.
- `agent-sdk-api/src/main/kotlin/io/github/ole/agentsdk/api/SelectionModels.kt` — public `ChosenFunction` contract.
- `agent-sdk-api/src/main/kotlin/io/github/ole/agentsdk/api/PreparationModels.kt` — public `PreparedInvocation` contract.
- `agent-sdk-android/src/main/kotlin/io/github/ole/agentsdk/android/AppFunctionSdk.kt` — private Android-issued handles preserving legacy delegation.
- `agent-sdk-test-support/src/main/kotlin/io/github/ole/agentsdk/testsupport/ScriptedAppFunctionSdkClient.kt` — private scripted handles for deterministic host tests.
- `agent-sdk-api/api/agent-sdk-api.api` — generated v2.4 interface ABI baseline.

## Decisions Made

- Kept public interfaces limited to display state and the next workflow operation; no API minting, token, witness, serialization, or dispatch seam was added.
- Used local fake implementations in API tests to establish that interface implementation does not grant Android dispatch authority.

## Deviations from Plan

### Auto-fixed Issues

**1. [Rule 3 - Blocking] Repaired stale test-support diagnostics compatibility while relocating its issuer**
- **Found during:** Task 1
- **Issue:** `ScriptedAppFunctionSdkClient` no longer implemented `AppFunctionSdkClient.close()` and still constructed the retired diagnostics configuration shape, preventing the planned test-support verification from compiling.
- **Fix:** Added no-op `close()`, updated its diagnostics helper to namespace-based configuration, and updated the affected scripted-client test.
- **Files modified:** `agent-sdk-test-support/src/main/kotlin/io/github/ole/agentsdk/testsupport/ScriptedAppFunctionSdkClient.kt`, `agent-sdk-test-support/src/test/kotlin/io/github/ole/agentsdk/testsupport/ScriptedAppFunctionSdkClientTest.kt`
- **Verification:** Task 1 focused Gradle suite passed.
- **Committed in:** `349d4d2`

**2. [Rule 3 - Blocking] Updated the obsolete discovery marker assertion**
- **Found during:** Task 2 RED gate
- **Issue:** `DiscoveryModelsTest` still referenced the retired `SelectionModelsMarker`, blocking API test compilation after the selection-stage source became public.
- **Fix:** Replaced the marker assertion with the public `ChosenFunction` interface assertion.
- **Files modified:** `agent-sdk-api/src/test/kotlin/io/github/ole/agentsdk/api/DiscoveryModelsTest.kt`
- **Verification:** API tests and ABI check passed.
- **Committed in:** `29924b5`

**Total deviations:** 2 auto-fixed (2 Rule 3). **Impact:** Required compatibility repairs only; no scope expansion or architectural change.

## Issues Encountered

- Gradle 9.5 reports an implicit task-dependency validation error when `updateLegacyAbi` and `checkLegacyAbi` are requested in the same invocation. Ran the planned ABI update, test, and check as separate invocations; all completed successfully.

## User Setup Required

None - no external service configuration required.

## Next Phase Readiness

Phase 22 plans 02 and 03 can remove remaining compatibility/documentation artifacts and update isolated artifact checks against the finalized public interface ABI.

## Self-Check: PASSED

- Verified all listed staged-workflow sources and the ABI baseline exist.
- Verified task commits `349d4d2`, `29924b5`, and `f374567` exist in Git history.
