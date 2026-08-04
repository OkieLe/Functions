---
phase: 19-exact-invocation-reliability
verified: 2026-08-04T01:25:20Z
status: passed
score: 4/4 must-haves verified
behavior_unverified: 0
overrides_applied: 0
re_verification:
  previous_status: gaps_found
  previous_score: 8/9
  gaps_closed:
    - "SDK consumers use only the public host contract; Android permissions, raw metadata witnesses, callbacks, and transport details remain private behind testable implementation seams."
  gaps_remaining: []
  regressions: []
deferred:
  - truth: "Privileged API-36+ runtime proof of exact dispatch and cancellation"
    addressed_in: "Phase 21"
    evidence: "Phase 21 separates installed privileged-runtime evidence from local and artifact claims; Phase 19's reliability matrix explicitly records this as UNRUN — NOT RUNTIME-PROVEN."
---

# Phase 19: Exact Invocation Reliability Verification Report

**Phase Goal:** A confirmed host action reaches only its originally selected Android function at most once, with deterministic terminal behavior under platform change and cancellation.
**Verified:** 2026-08-04T01:25:20Z
**Status:** passed
**Re-verification:** Yes — after the approved D-18 Kotlin-boundary replan

## Goal Achievement

### Observable Truths

| # | Truth | Status | Evidence |
| --- | --- | --- | --- |
| 1 | Immediately before dispatch, the SDK revalidates the originally selected function and reports it as stale when it changed or disappeared, without choosing a substitute. | ✓ VERIFIED | `AndroidDiscoverySupport.recheckExact` filters only the issued package/function and returns `Stale` for zero/multiple/mismatched evidence; `AndroidInvocationCoordinator` dispatches only `ExactRecheck.Confirmed`. The rerun `AndroidInvocationBridgeTest` and `StagedWorkflowTracerTest` passed. |
| 2 | One confirmed host action causes no more than one platform dispatch; any failure after dispatch is reported as explicit uncertainty and is never retried or replayed by the SDK. | ✓ VERIFIED | Prepared authority is consumed by an `AtomicBoolean`; the sole production `executeAppFunction` call is in `ContextExecutor`; the bridge has a first-terminal atomic gate. Rerun no-retry, bridge, and staged-tracer tests passed. |
| 3 | When a host cancels its coroutine, the Android invocation boundary receives cancellation, the SDK records one deterministic terminal result, and the cancelled caller observes `CancellationException`. | ✓ VERIFIED | `invokeOnCancellation` cancels one bridge-owned `CancellationSignal`, then first-terminal-wins records `CancelledAfterDispatch` or `CancelledBeforeDispatch`; the named cancellation regression passed in `AndroidInvocationNoRetryTest`. |
| 4 | SDK consumers use only the public host contract; Android permissions, raw metadata witnesses, callbacks, and transport details remain private behind testable implementation seams. | ✓ VERIFIED | Under approved D-18, the supported Android surface is `AppFunctionSdk` with exactly `create(Context)` and `create(Context, DiagnosticsConfiguration)`, each returning `AppFunctionSdkClient`. Source/reflection and minified release-AAR facade checks passed. Kotlin-private/helper JVM visibility is explicitly unsupported implementation detail, not a bytecode-private claim. |

**Score:** 4/4 truths verified (0 present, behavior-unverified)

### Deferred Items

| # | Item | Addressed In | Evidence |
| --- | --- | --- | --- |
| 1 | Privileged API-36+ runtime proof | Phase 21 | The reliability matrix preserves `UNRUN — NOT RUNTIME-PROVEN`; roadmap Phase 21 owns separating local from installed privileged-runtime evidence. |

### Required Artifacts

| Artifact | Expected | Status | Details |
| --- | --- | --- | --- |
| `AppFunctionSdk.kt` | Exact recheck, one-shot coordination, cancellation bridge, and Kotlin-private seams | ✓ VERIFIED | Real coordinator rechecks before dependency dispatch; bridge has one production framework call and atomic terminal/cancellation controls. |
| `AndroidInvocationBridgeTest.kt` / `StagedWorkflowTracerTest.kt` | Exact issued-target, stale/no-substitute behavioral evidence | ✓ VERIFIED | Focused rerun passed. |
| `AndroidInvocationNoRetryTest.kt` | Cancellation, first-terminal diagnostics, no-replay evidence | ✓ VERIFIED | Focused rerun passed. |
| `AndroidSdkAbiTest.kt` | Release-AAR facade inspection | ✓ VERIFIED | Inspects only the D-18-supported `AppFunctionSdk` facade and asserts exactly two factory declarations. |
| `ApiCompatibilityTest.kt` | Source/reflection facade guard | ✓ VERIFIED | Verifies the two public static creates return the portable client and their signatures expose no transport/test authority. |
| `19-RELIABILITY-MATRIX.md` | Honest local/facade/runtime classification | ✓ VERIFIED | Explicitly retains the privileged runtime row as `UNRUN — NOT RUNTIME-PROVEN`. |
| `19-API37-PROBE.md` | Observed stable-field-only fingerprint rule | ✓ VERIFIED | Documents API-37 enabled-state evidence and no reliable revision token; source compares the private stable fingerprint and enabled witness. |

### Key Link Verification

| From | To | Via | Status | Details |
| --- | --- | --- | --- | --- |
| Prepared invocation | `AndroidInvocationCoordinator.invoke` | Consumed staged authority | WIRED | `issuedPrepared` atomically consumes the call, then invokes the private client path. |
| Coordinator | `AndroidDiscoverySupport.recheckExact` | Fresh issued-target evidence before dispatch | WIRED | Only `ExactRecheck.Confirmed` reaches `dependencies.dispatch`; stale/availability return closed outcomes. |
| Production coordinator | `AndroidInvocationBridge.invoke` | Production dependency singleton | WIRED | One production dependency delegates to the bridge; `ContextExecutor` contains the single direct `executeAppFunction` site. |
| Host cancellation | `CancellationSignal` | `invokeOnCancellation` | WIRED | One idempotent signal cancellation and first-terminal gate are in the bridge. |
| D-18 facade contract | Release `classes.jar` | `javap` of `AppFunctionSdk` only | WIRED | Test passes against the minified release AAR without a misleading whole-AAR invisibility assertion. |

### Data-Flow Trace (Level 4)

| Artifact | Data Variable | Source | Produces Real Data | Status |
| --- | --- | --- | --- | --- |
| Exact recheck | Fresh target evidence | Scoped manager lookup plus API-37 enabled-state reader | Yes | FLOWING |
| Terminal diagnostics | Terminal observation/correlation ID | First winning `InvocationOutcome` feeds the fail-open observer | Yes | FLOWING |

### Behavioral Spot-Checks

| Behavior | Command | Result | Status |
| --- | --- | --- | --- |
| Exactness, stale rejection, one dispatch, cancellation/no-replay, and facade test classes | `./gradlew :agent-sdk-android:compileDebugUnitTestKotlin :agent-sdk-android:testDebugUnitTest --tests '...StagedWorkflowTracerTest' --tests '...AndroidInvocationBridgeTest' --tests '...AndroidInvocationNoRetryTest' --tests '...AndroidSdkAbiTest' --tests '...ApiCompatibilityTest'` | BUILD SUCCESSFUL; focused classes passed | ✓ PASS |
| Portable API, hostile authority fixture, minified release artifact, and Android unit matrix | `./gradlew :agent-sdk-api:test :agent-sdk-host-fixture:testDebugUnitTest :agent-sdk-android:bundleReleaseAar :agent-sdk-android:testDebugUnitTest` | BUILD SUCCESSFUL; intentional hostile-fixture compiler errors were accepted by its verification task | ✓ PASS |

### Requirements Coverage

| Requirement | Source Plans | Description | Status | Evidence |
| --- | --- | --- | --- | --- |
| RUN-01 | 19-00, 19-02, 19-10 | Revalidate the exact selection with no replacement | SATISFIED | Source flow and focused exactness/stale tests. |
| RUN-02 | 19-01, 19-02, 19-10 | At most one dispatch; explicit uncertainty; no retry/replay | SATISFIED | Atomic prepared/terminal gates, one production execution site, and rerun no-retry tests. |
| RUN-03 | 19-01, 19-10 | Cancellation reaches Android with deterministic terminal result | SATISFIED | Bridge-owned signal, cancellation listener, and rerun cancellation test. |
| RUN-04 | 19-10, 19-11 | Supported host contract confines Android implementation details | SATISFIED | D-18 facade-only source/reflection/AAR checks; helpers honestly documented as unsupported details. |

### Anti-Patterns Found

| File | Line | Pattern | Severity | Impact |
| --- | --- | --- | --- |
| Phase artifacts and active implementation/tests | — | No unreferenced `TBD`, `FIXME`, `XXX`, placeholder, empty user-visible implementation, or hardcoded empty-data stub found. | Info | No debt-marker or stub blocker. |

### Privileged Runtime Evidence

The privileged API-36+ Android App Functions boundary was not run. This is not represented as local or artifact proof: [`19-RELIABILITY-MATRIX.md`](19-RELIABILITY-MATRIX.md) says **UNRUN — NOT RUNTIME-PROVEN** and the roadmap assigns installed privileged-runtime evidence separation to Phase 21. It is therefore deferred evidence, not a claimed Phase 19 runtime pass.

### Gaps Summary

None under the revised D-18 Kotlin boundary. The previous whole-AAR bytecode-visibility failure is intentionally not a RUN-04 failure: its criterion was retired because Kotlin-private/internal helpers can be JVM-visible while remaining unsupported. The supported facade is now independently protected and tested.

---

_Verified: 2026-08-04T01:25:20Z_
_Verifier: the agent (gsd-verifier)_
