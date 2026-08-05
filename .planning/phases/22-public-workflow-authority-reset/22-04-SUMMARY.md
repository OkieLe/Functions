---
phase: 22-public-workflow-authority-reset
plan: "04"
subsystem: sdk-authority-boundary
tags: [kotlin, android, concurrency, artifact-consumer, gradle, security]
requires:
  - phase: 22-public-workflow-authority-reset
    provides: public v2.4 staged interfaces and packaged artifact release gates
provides:
  - Exact-instance Android descriptor authority from discovery through selection
  - Atomic, concurrency-safe scripted prepared invocation behavior
  - Independently diagnosed binary-boundary denials for API issuance and Android minting
affects: [23-private-android-reliability, 25-public-sdk-explorer-migration, 26-release-acceptance]
tech-stack:
  added: []
  patterns:
    - Snapshot descriptor identity is checked before entering the Android legacy-selection seam.
    - Artifact negative probes pair required compilation failure with an intended-symbol diagnostic assertion.
key-files:
  created:
    - agent-sdk-host-fixture/src/authority-forgery/kotlin/io/github/ole/agentsdk/hostfixture/UnauthorizedApiIssuerAccessConsumer.kt
    - agent-sdk-host-fixture/src/authority-forgery/kotlin/io/github/ole/agentsdk/hostfixture/UnauthorizedAndroidMinterAccessConsumer.kt
    - .planning/phases/22-public-workflow-authority-reset/22-04-SUMMARY.md
  modified:
    - agent-sdk-android/src/main/kotlin/io/github/ole/agentsdk/android/AppFunctionSdk.kt
    - agent-sdk-test-support/src/main/kotlin/io/github/ole/agentsdk/testsupport/ScriptedAppFunctionSdkClient.kt
    - agent-sdk-host-fixture/build.gradle.kts
key-decisions:
  - "D-22-01: only the descriptor object issued in a discovery snapshot can reach Android-private selection authority."
  - "D-22-01: scripted prepared invocations model Android's at-most-once authority semantics under concurrent use."
  - "D-22-03: artifact boundary evidence must prove each intended inaccessible symbol, not merely any compiler failure."
patterns-established:
  - "Identity authority pattern: public descriptor equality is insufficient; issued snapshot objects are the authority witnesses."
  - "Diagnostic denial pattern: pair a successful legal public fake with one source and captured compiler diagnostic per forbidden seam."
requirements-completed: [SDK-02, SDK-05]
coverage:
  - id: D1
    description: Exact issued Android descriptors can proceed, while equal reconstructed copies stop before legacy selection and dispatch.
    requirement: SDK-02
    verification:
      - kind: integration
        ref: "./gradlew :agent-sdk-android:testDebugUnitTest --tests 'io.github.ole.agentsdk.android.StagedWorkflowTracerTest'"
        status: pass
    human_judgment: false
  - id: D2
    description: Scripted prepared calls issue one configured terminal outcome under concurrent contention and retain complete observations.
    requirement: SDK-02
    verification:
      - kind: unit
        ref: "./gradlew :agent-sdk-test-support:test --tests 'io.github.ole.agentsdk.testsupport.ScriptedAppFunctionSdkClientTest'"
        status: pass
    human_judgment: false
  - id: D3
    description: Artifact consumers can compile legal public fakes but separately receive named denials for removed API issuance and Android-private minting.
    requirement: SDK-05
    verification:
      - kind: integration
        ref: "./gradlew :agent-sdk-host-fixture:phase22VerifyLegalPublicFakes :agent-sdk-host-fixture:phase22VerifyUnauthorizedArtifactAccess :agent-sdk-host-fixture:phase22IsolatedArtifactConsumerProbe releaseReadinessCheck"
        status: pass
    human_judgment: false
duration: 7min
completed: 2026-08-05
status: complete
---

# Phase 22 Plan 04: Authority Gap Closure Summary

**Exact Android descriptor witnesses, atomic scripted calls, and symbol-specific artifact denials restore the staged workflow authority boundary.**

## Performance

- **Duration:** 7 min
- **Started:** 2026-08-05T02:22:11Z
- **Completed:** 2026-08-05T02:29:27Z
- **Tasks:** 3/3
- **Files modified:** 10

## Accomplishments

- Bound Android raw metadata to identity-keyed snapshot descriptors and rejected copies before legacy selection or platform dispatch.
- Made scripted prepared invocations atomic with synchronized concurrent call, history, and attempt observations.
- Split artifact authority probes into API issuer and Android minter sources, requiring the respective compiler diagnostic while preserving the legal fake control.

## Task Commits

1. **Task 1: Reject reconstructed descriptors before Android selection** — `6f23874` (test), `0753b6d` (fix)
2. **Task 2: Make scripted prepared calls atomic under concurrent invocation** — `d72f9fd` (test), `e794f46` (fix)
3. **Task 3: Diagnose each packaged authority-access denial independently** — `608d9a1` (test)

Additional directly affected regression alignment: `616a563` (test) updates durable-diagnostics tests to select their exact discovered descriptor instances.

## Files Created/Modified

- `agent-sdk-android/src/main/kotlin/io/github/ole/agentsdk/android/AppFunctionSdk.kt` — identity-backed registry witnesses and pre-legacy descriptor gate.
- `agent-sdk-android/src/test/kotlin/io/github/ole/agentsdk/android/StagedWorkflowTracerTest.kt` — public copied-descriptor authority regression.
- `agent-sdk-test-support/src/main/kotlin/io/github/ole/agentsdk/testsupport/ScriptedAppFunctionSdkClient.kt` — atomic consumption and synchronized accounting.
- `agent-sdk-test-support/src/test/kotlin/io/github/ole/agentsdk/testsupport/ScriptedAppFunctionSdkClientTest.kt` — deterministic concurrent contender proof.
- `agent-sdk-host-fixture/build.gradle.kts` — independent compiler invocations and named-diagnostic assertions.
- `agent-sdk-host-fixture/src/authority-forgery/kotlin/io/github/ole/agentsdk/hostfixture/UnauthorizedApiIssuerAccessConsumer.kt` — API issuance denial source.
- `agent-sdk-host-fixture/src/authority-forgery/kotlin/io/github/ole/agentsdk/hostfixture/UnauthorizedAndroidMinterAccessConsumer.kt` — Android minting denial source.

## Decisions Made

- Checked descriptor identity both at the public staged adapter boundary and in the registry metadata witness so copies cannot reach legacy selection or acquire raw metadata.
- Retained the legal public-fake compilation as a prerequisite of both negative artifact checks, preventing a broken positive control from being misread as security evidence.

## Deviations from Plan

### Auto-fixed Issues

**1. [Rule 1 - Regression compatibility] Updated durable diagnostics tests for exact descriptor authority**
- **Found during:** Task 3 release-readiness verification.
- **Issue:** Existing diagnostics tests selected newly constructed, equal descriptors and therefore correctly failed after identity enforcement.
- **Fix:** Selected the descriptor instance published by each discovery snapshot.
- **Files modified:** `agent-sdk-android/src/test/kotlin/io/github/ole/agentsdk/android/DurableDiagnosticsInvocationTest.kt`
- **Verification:** `./gradlew releaseReadinessCheck` passed.
- **Committed in:** `616a563`

**Total deviations:** 1 auto-fixed (1 Rule 1). **Impact:** Aligns directly affected existing regression coverage with the locked descriptor-identity contract; no public API changed.

## Issues Encountered

The original broad release gate exposed the directly affected diagnostics regressions after the focused tracer had passed. Updating those tests to use the discovered instance restored the intended invariant and the aggregate passed.

## User Setup Required

None - no external service configuration required.

## Next Phase Readiness

- Phase 23 can decompose Android-private implementation while preserving exact descriptor witnesses and one-shot invocation semantics.
- Release acceptance retains independently diagnosed packaged-binary proof for both private authority seams.

## Self-Check: PASSED

- Confirmed Android authority, scripted invocation, and both independent artifact-probe files exist.
- Confirmed commits `6f23874`, `0753b6d`, `d72f9fd`, `e794f46`, `616a563`, and `608d9a1` exist in Git history.
- Passed focused Android and test-support suites plus legal/negative artifact probes, the isolated consumer probe, and `releaseReadinessCheck`.
