---
phase: 18-public-contract-reset
plan: 06
subsystem: api
tags: [kotlin, staged-api, capability, abi, negative-compilation]
requires:
  - phase: 18-public-contract-reset
    provides: staged public host contract, issued Android witnesses, scripted support, and ABI validation
provides:
  - SDK-issued sealed staged authority handles that external Kotlin hosts cannot implement
  - Referential descriptor identity enforcement in scripted selection
  - Expected-negative hostile consumer compilation and rebaselined ABI contract
affects: [sdk-hosts, android-adapter, scripted-support, migration]
tech-stack:
  added: []
  patterns: [API-owned sealed capabilities, Kotlin compiler friend access, expected-negative consumer compilation]
key-files:
  created:
    - agent-sdk-api/src/main/kotlin/io/github/ole/agentsdk/api/internal/IssuedCapabilities.kt
    - agent-sdk-host-fixture/src/authority-forgery/kotlin/io/github/ole/agentsdk/hostfixture/ForgedAuthorityConsumer.kt
  modified:
    - agent-sdk-api/src/main/kotlin/io/github/ole/agentsdk/api/CapabilityModels.kt
    - agent-sdk-android/src/main/kotlin/io/github/ole/agentsdk/android/AppFunctionSdk.kt
    - agent-sdk-test-support/src/main/kotlin/io/github/ole/agentsdk/testsupport/ScriptedAppFunctionSdkClient.kt
    - agent-sdk-api/api/agent-sdk-api.api
    - docs/sdk-v2.3-migration.md
key-decisions:
  - "Staged authority is API-owned sealed state; only compiler-friend SDK artifacts can call internal issuance factories."
  - "Scripted selection accepts descriptor referential identity only, leaving copyable descriptors as presentation data."
  - "Host fixture validates the boundary with an expected-negative Kotlin compiler task against the released API JAR."
patterns-established:
  - "Authority issuance: bind behavior through API-internal callbacks and expose only sealed capability handles."
  - "Negative boundary proof: keep hostile source outside normal variants and require its compilation to fail in the fixture test lifecycle."
requirements-completed: [API-03]
coverage:
  - id: D1
    description: "SDK-issued sealed staged handles preserve discover → choose → prepare → invoke without public construction."
    requirement: API-03
    verification:
      - kind: integration
        ref: "./gradlew :agent-sdk-api:test :agent-sdk-android:test :agent-sdk-test-support:test"
        status: pass
    human_judgment: false
  - id: D2
    description: "External Kotlin object expressions for all staged authority types fail compilation while the normal host fixture remains executable."
    requirement: API-03
    verification:
      - kind: integration
        ref: "./gradlew :agent-sdk-host-fixture:test"
        status: pass
    human_judgment: false
  - id: D3
    description: "The ABI baseline and migration guide protect the corrected non-forgeable authority boundary."
    requirement: API-03
    verification:
      - kind: other
        ref: "./gradlew :agent-sdk-api:checkLegacyAbi"
        status: pass
    human_judgment: false
duration: 27min
completed: 2026-08-03
status: complete
---

# Phase 18 Plan 06: API-03 Authority Gap Closure Summary

**Non-forgeable Kotlin staged authority with identity-safe scripted selection, an external hostile-consumer compile proof, and an updated ABI contract.**

## Performance

- **Duration:** 27 min
- **Started:** 2026-08-03T05:19:00Z
- **Completed:** 2026-08-03T05:46:53Z
- **Tasks:** 2/2
- **Files modified:** 13

## Accomplishments

- Replaced forgeable public staged interfaces with API-owned sealed capability handles and internal issuance factories.
- Preserved Android's private witness dispatch path and made scripted selection reject equal copied descriptors by referential identity.
- Added a host-fixture expected-negative compilation check for object-expression forgery, regenerated the ABI baseline, and documented authority lifetimes.

## Task Commits

1. **Task 1: Issue non-forgeable staged authority through the production and scripted paths** - `37d13a3` (feat)
2. **Task 2: Prove the consumer construction boundary and rebaseline its public contract** - `974a0c1` (test)

## Files Created/Modified

- `agent-sdk-api/src/main/kotlin/io/github/ole/agentsdk/api/CapabilityModels.kt` - Sealed public staged authority hierarchy.
- `agent-sdk-api/src/main/kotlin/io/github/ole/agentsdk/api/internal/IssuedCapabilities.kt` - Internal SDK issuance factories and concrete handles.
- `agent-sdk-android/src/main/kotlin/io/github/ole/agentsdk/android/AppFunctionSdk.kt` - Callback-backed Android stages retaining private capability witnesses.
- `agent-sdk-test-support/src/main/kotlin/io/github/ole/agentsdk/testsupport/ScriptedAppFunctionSdkClient.kt` - Identity-safe scripted staged workflow.
- `agent-sdk-host-fixture/build.gradle.kts` - Expected-negative hostile Kotlin compiler task wired to fixture tests.
- `agent-sdk-api/api/agent-sdk-api.api` - Reviewed sealed authority ABI baseline.
- `docs/sdk-v2.3-migration.md` - Display-data versus issued-authority migration guidance.

## Decisions Made

- Public snapshots and descriptors remain immutable presentation data; only the SDK can issue selection or dispatch authority.
- Internal factory access is limited to the Android adapter and pure-Kotlin scripted support through Kotlin compiler friend paths.
- The hostile consumer must fail on sealed-class inheritance for every stage, not on missing runtime dependencies.

## Verification

- `./gradlew :agent-sdk-api:test --tests '*StagedWorkflowTest' :agent-sdk-android:testDebugUnitTest --tests '*StagedWorkflowTracerTest' :agent-sdk-test-support:test --tests '*ScriptedAppFunctionSdkClientTest'` — passed.
- `./gradlew :agent-sdk-host-fixture:test` — passed; hostile consumer reported sealed-class errors for `DiscoverySession`, `ChosenFunction`, and `PreparedInvocation` as expected.
- `./gradlew :agent-sdk-api:updateLegacyAbi && ./gradlew :agent-sdk-api:checkLegacyAbi` — passed in separate invocations.
- `./gradlew :agent-sdk-api:test :agent-sdk-android:test :agent-sdk-test-support:test :agent-sdk-host-fixture:test && ./gradlew :agent-sdk-api:checkLegacyAbi` — passed.

## Deviations from Plan

### Auto-fixed Issues

**1. [Rule 3 - Blocking] Configured Kotlin friend access with the API JAR rather than classes output**
- **Found during:** Task 1
- **Issue:** The initial friend path did not grant internal visibility to the Android and scripted artifacts.
- **Fix:** Used each producer's API JAR as the compiler friend path.
- **Files modified:** `agent-sdk-android/build.gradle.kts`, `agent-sdk-test-support/build.gradle.kts`
- **Verification:** Focused API, Android, and scripted workflow tests passed.
- **Committed in:** `37d13a3`

**2. [Rule 2 - Missing Critical] Updated boundary assertions for sealed synthetic constructors and fixture-only tooling references**
- **Found during:** Task 2
- **Issue:** Existing reflection and fixture-isolation tests treated Kotlin synthetic sealed constructors and the new verification task reference as public construction or product dependencies.
- **Fix:** Asserted sealed status with no non-synthetic public constructors and kept the compiler task's API lookup outside dependency declarations.
- **Files modified:** `agent-sdk-api/src/test/kotlin/io/github/ole/agentsdk/api/DiscoveryWitnessAbiTest.kt`, `agent-sdk-host-fixture/build.gradle.kts`
- **Verification:** Complete API and host-fixture suites passed.
- **Committed in:** `974a0c1`

**Total deviations:** 2 auto-fixed (Rule 2: 1; Rule 3: 1).

## Known Stubs

None.

## Issues Encountered

None remaining. The expected-negative compiler task deliberately prints the three sealed inheritance errors while succeeding only when compilation fails.

## User Setup Required

None - no external service configuration required.

## Next Phase Readiness

API-03's authority boundary is protected by runtime workflow tests, an external Kotlin compile failure, and ABI validation. Hosts can retain display snapshots but must reacquire all staged authority through discovery.

## Self-Check: PASSED

- Created issuance factory and hostile consumer source exist.
- Task commits `37d13a3` and `974a0c1` exist.
