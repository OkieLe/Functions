---
phase: 18-public-contract-reset
plan: "01"
subsystem: api
tags: [kotlin, android, app-functions, staged-workflow, serialization]
requires:
  - phase: 18-00
    provides: Kotlin ABI validation probe for the intentional v2.3 public break
provides:
  - Android-free staged SDK facade with opaque discovery, choice, and prepared-call capabilities
  - Serializable confirmation snapshots and closed recovery-oriented workflow outcomes
  - Android-backed exact-one-dispatch tracer for confirmed prepared invocations
affects: [public-sdk, host-fixture, migration-guide, ABI-baseline]
tech-stack:
  added: []
  patterns: [issued identity-bound capability handles, prepare-before-confirmation, consumed one-shot invocation]
key-files:
  created:
    - agent-sdk-api/src/main/kotlin/io/github/ole/agentsdk/api/AppFunctionSdkClient.kt
    - agent-sdk-api/src/main/kotlin/io/github/ole/agentsdk/api/CapabilityModels.kt
    - agent-sdk-api/src/main/kotlin/io/github/ole/agentsdk/api/ConfirmationSnapshot.kt
    - agent-sdk-api/src/main/kotlin/io/github/ole/agentsdk/api/WorkflowOutcomes.kt
    - agent-sdk-android/src/test/kotlin/io/github/ole/agentsdk/android/StagedWorkflowTracerTest.kt
  modified:
    - agent-sdk-android/src/main/kotlin/io/github/ole/agentsdk/android/AppFunctionSdk.kt
    - agent-sdk-api/src/main/kotlin/io/github/ole/agentsdk/api/InvocationModels.kt
    - agent-sdk-api/src/test/kotlin/io/github/ole/agentsdk/api/StagedWorkflowTest.kt
key-decisions:
  - "D-01 approved: v2.3 uses a clean staged facade without a deprecated public compatibility path."
  - "PreparedInvocation is the only public dispatch operation and is consumed before its exact Android recheck."
  - "Diagnostics configuration and bounded history remain on the single configured AppFunctionSdkClient."
patterns-established:
  - "Presentation values serialize; session, choice, and prepared authority remain in-memory SDK-issued handles."
  - "Host confirmation is rendered from an immutable canonical ConfirmationSnapshot after successful preflight."
requirements-completed: [API-01, API-02, API-03]
coverage:
  - id: D1
    description: "Confirmed issued capability reaches one Android platform dispatch through PreparedInvocation.invoke()."
    requirement: API-01
    verification:
      - kind: integration
        ref: "agent-sdk-android/src/test/kotlin/io/github/ole/agentsdk/android/StagedWorkflowTracerTest.kt#issuedDiscoveryChoiceAndPreparedConfirmationDispatchExactlyOnce"
        status: pass
    human_judgment: false
  - id: D2
    description: "Opaque authority and serializable confirmation/outcome values enforce staged host control flow."
    requirement: API-02
    verification:
      - kind: unit
        ref: "agent-sdk-api/src/test/kotlin/io/github/ole/agentsdk/api/StagedWorkflowTest.kt"
        status: pass
    human_judgment: false
  - id: D3
    description: "Configured facade owns diagnostics updates and bounded history beside discovery."
    requirement: API-03
    verification:
      - kind: unit
        ref: "./gradlew :agent-sdk-api:test :agent-sdk-android:test"
        status: pass
    human_judgment: false
duration: 18min
completed: 2026-08-03
status: complete
---

# Phase 18 Plan 01: Public Contract Reset Summary

**A staged Android-free SDK facade now issues opaque discovery, choice, and one-shot prepared-invocation authority while preserving serializable host confirmation and diagnostics.**

## Performance

- **Duration:** 18 min
- **Started:** 2026-08-03T03:25:53Z
- **Completed:** 2026-08-03T03:43:34Z
- **Tasks:** 2
- **Files modified:** 14

## Accomplishments

- Replaced the supported Android factory return type with `AppFunctionSdkClient`, whose staged path is discover → choose → prepare → host confirmation → invoke.
- Issued handles are identity-bound and non-serializable; `ConfirmationSnapshot` preserves the exact descriptor and canonical portable arguments for host rendering.
- A prepared call atomically consumes before passing the original selection through the existing exact-target Android coordinator, preventing retries and fallback dispatch.
- Added safe bounded terminal outcome data, including stale selection and uncertainty correlation, and kept diagnostics configuration/history on the configured client.

## Task Commits

1. **Task 1: Prove one confirmed Android invocation through issued staged authority** — `d73da1c` (RED), `fe89990` (implementation)
2. **Task 2: Define the stage-local outcome and preparation contract** — `f2d6252`
3. **Post-break regression coverage** — `8cb49a4`

## Files Created/Modified

- `agent-sdk-api/src/main/kotlin/io/github/ole/agentsdk/api/AppFunctionSdkClient.kt` — single configured staged facade with diagnostics operations.
- `agent-sdk-api/src/main/kotlin/io/github/ole/agentsdk/api/CapabilityModels.kt` — opaque stage-local authority contracts.
- `agent-sdk-api/src/main/kotlin/io/github/ole/agentsdk/api/ConfirmationSnapshot.kt` — immutable serializable confirmation data.
- `agent-sdk-api/src/main/kotlin/io/github/ole/agentsdk/api/WorkflowOutcomes.kt` — serializable stage-problem codes and summaries.
- `agent-sdk-api/src/main/kotlin/io/github/ole/agentsdk/api/InvocationModels.kt` — safe stale, availability, and uncertain-after-dispatch outcomes.
- `agent-sdk-android/src/main/kotlin/io/github/ole/agentsdk/android/AppFunctionSdk.kt` — private witness-backed staged Android implementation.
- `agent-sdk-android/src/test/kotlin/io/github/ole/agentsdk/android/StagedWorkflowTracerTest.kt` — confirmed one-dispatch production tracer.

## Decisions Made

- D-01’s approved one-way public break is implemented without a new deprecated public facade.
- The prepared authority consumes even when the Android recheck rejects before dispatch; a new preparation is required for another attempt.
- Assumption delta: no change — `choose` remains an explicit host selection transition, not an identity-model expansion.

## Deviations from Plan

### Auto-fixed Issues

**1. [Rule 1 - Regression] Updated Android factory contract assertions after the deliberate return-type break.**
- **Found during:** Plan-level verification
- **Issue:** Existing Android tests still expected the retired `AppFunctionClient` factory return type.
- **Fix:** Migrated the assertions to `AppFunctionSdkClient`.
- **Files modified:** Android discovery and ABI tests
- **Commit:** `8cb49a4`

**2. [Rule 3 - Verification] Used the Android debug unit-test task for focused tracer execution.**
- **Found during:** Task 1
- **Issue:** `:agent-sdk-android:test` does not accept Gradle `--tests` filtering in this project.
- **Fix:** Ran `:agent-sdk-android:testDebugUnitTest --tests '*StagedWorkflowTracerTest'`.

**Total deviations:** 2 auto-fixed.

## Verification

- `./gradlew :agent-sdk-api:test :agent-sdk-android:test` — passed after `8cb49a4`.
- Focused staged API and Android tracer tests passed during Task 1 and Task 2.

## Next Phase Readiness

The v2.3 public staged contract is ready for migration documentation, host fixture adoption, and ABI baseline capture. No stubs or additional threat surfaces were introduced.

## Self-Check: PASSED

Verified required staged API files, Android tracer test, and task commits `d73da1c`, `fe89990`, `f2d6252`, and `8cb49a4` exist.
