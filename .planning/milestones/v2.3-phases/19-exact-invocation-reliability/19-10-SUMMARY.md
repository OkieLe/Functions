---
phase: 19-exact-invocation-reliability
plan: "10"
subsystem: android-invocation
tags: [kotlin, android, app-functions, cancellation, diagnostics, test]
requires:
  - phase: 19-06
    provides: package-private persistent diagnostic storage
provides:
  - Kotlin-private exact recheck and one-shot Android dispatch orchestration
  - Reflection-only deterministic controls for race and stale-evidence tests
  - Local proof of cancellation, first-terminal diagnostics, and no replay
affects: [19-11, release-contract, reliability-matrix]
tech-stack:
  added: []
  patterns: ["facade-only supported host API", "test-source reflection for Kotlin-private Android seams", "first-terminal fail-open diagnostics"]
key-files:
  created: []
  modified:
    - agent-sdk-android/src/main/kotlin/io/github/ole/agentsdk/android/AppFunctionSdk.kt
    - agent-sdk-android/src/test/kotlin/io/github/ole/agentsdk/android/TestInvocationPlatform.kt
    - agent-sdk-android/src/test/kotlin/io/github/ole/agentsdk/android/StagedWorkflowTracerTest.kt
    - agent-sdk-android/src/test/kotlin/io/github/ole/agentsdk/android/AndroidInvocationNoRetryTest.kt
key-decisions:
  - "The supported public contract is only the two AppFunctionSdk.create facade overloads; Kotlin helper JVM visibility is explicitly unsupported."
  - "Fresh evidence is proof for the issued target only; stale evidence consumes authority and makes no substitute request."
  - "A cancelled waiter receives CancellationException while the bridge records one fail-open diagnostic terminal result."
patterns-established:
  - "Use private reflection/proxies from test source to exercise Android transport races without publishing host configuration controls."
requirements-completed: [RUN-01, RUN-02, RUN-03, RUN-04]
coverage:
  - id: D1
    description: Exact issued-target recheck rejects stale evidence without dispatch or replacement.
    requirement: RUN-01
    verification:
      - kind: integration
        ref: "StagedWorkflowTracerTest#staleIssuedTargetIsRejectedWithoutReplacementDispatch"
        status: pass
    human_judgment: false
  - id: D2
    description: One-shot prepared calls cancel the Android signal and require fresh preparation for later dispatch.
    requirement: RUN-02
    verification:
      - kind: integration
        ref: "AndroidInvocationNoRetryTest#consumedStaleCallCannotRetryAndFreshPreparationIsTheOnlyNewDispatch"
        status: pass
    human_judgment: false
  - id: D3
    description: Cancelled calls retain one correlated terminal diagnostic without changing the cancelled caller semantics.
    requirement: RUN-03
    verification:
      - kind: integration
        ref: "AndroidInvocationNoRetryTest#cancelledWaitCancelsSignalAndRecordsOneTerminalEvent"
        status: pass
    human_judgment: false
  - id: D4
    description: Public construction remains constrained to the documented facade while test controls stay test-source-only.
    requirement: RUN-04
    verification:
      - kind: unit
        ref: "AndroidInvocationBridgeTest#hostFacadeDeclaresOnlyDocumentedCreateOverloads"
        status: pass
    human_judgment: false
metrics:
  duration: 15m
  completed: 2026-08-03
status: complete
---

# Phase 19 Plan 10: Kotlin Invocation Reliability Summary

Kotlin-private Android orchestration now preserves issued-target-only rechecks, one dispatch, cancellation signaling, and fail-open persistent diagnostics behind the two supported facade factories.

## Accomplishments

- Consolidated the retained Kotlin experiment into `AppFunctionSdk.kt`, removing the superseded internal Kotlin source files while retaining the committed Java diagnostic store.
- Kept the supported host surface facade-only; reflection/proxy drivers exist exclusively under test sources and no test claims Kotlin helpers are JVM-invisible.
- Added focused proof that stale issued evidence consumes the prepared call with zero platform requests, and that any later dispatch requires a newly prepared call.

## Task Commits

1. **Task 1: Stabilize one confirmed Kotlin host path through exact recheck and dispatch** — `6600de0` (`feat`)
2. **Task 2: Preserve cancellation, first-terminal diagnostics, and explicit no-replay behavior** — `1e69dd5` (`test`)

## Verification

- `./gradlew :agent-sdk-android:compileDebugUnitTestKotlin :agent-sdk-android:testDebugUnitTest --tests 'io.github.ole.agentsdk.android.StagedWorkflowTracerTest' --tests 'io.github.ole.agentsdk.android.AndroidInvocationBridgeTest'` — passed.
- `./gradlew :agent-sdk-android:testDebugUnitTest --tests 'io.github.ole.agentsdk.android.AndroidDiscoveryClientTest' --tests 'io.github.ole.agentsdk.android.AndroidInvocationNoRetryTest' --tests 'io.github.ole.agentsdk.android.StagedWorkflowTracerTest'` — passed.
- `git diff --check` — passed.

## Decisions Made

- D-18 applies at the documented facade boundary, not as a false JVM-invisibility guarantee for Kotlin-private implementation helpers.
- The bridge owns cancellation and first-terminal recording; diagnostics remain observational and fail open.

## Deviations from Plan

None - the retained consolidation was the plan's explicit baseline and was integrated incrementally without resetting or discarding it.

## TDD Gate Compliance

The retained uncommitted consolidation already implemented the planned behavior, so a new red test would have passed unexpectedly. Focused assertions were added and verified against that preserved baseline; no false RED commit was created.

## Known Stubs

None.

## Next Phase Readiness

Plan 19-11 can evaluate the facade/API boundary and evidence matrix. The privileged API-36+ runtime proof remains deliberately unrun.

## Self-Check: PASSED

- Required Kotlin facade and focused test fixtures exist.
- Task commits `6600de0` and `1e69dd5` exist.
