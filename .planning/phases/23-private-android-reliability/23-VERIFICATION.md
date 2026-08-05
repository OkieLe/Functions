---
phase: 23-private-android-reliability
verified: 2026-08-05T14:35:00+08:00
status: gaps_found
score: 4/5 must-haves verified
behavior_unverified: 0
overrides_applied: 0
gaps:
  - truth: "The Android adapter is decomposed into responsibility-focused private authority and invocation components, rather than retaining live discovery/recheck/bridge behavior in one oversized composition file."
    status: failed
    reason: "The actual discovery, exact-recheck, request encoding, terminal arbitration, cancellation, and result mapping implementations remain in AndroidSdkClientComposition.kt (1,325 lines). The new authority AndroidDiscoverySupport and invocation AndroidInvocationBridge files forward to those root declarations rather than owning the promised behavior."
    artifacts:
      - path: "agent-sdk-android/src/main/kotlin/io/github/ole/agentsdk/android/internal/AndroidSdkClientComposition.kt"
        issue: "Still declares AndroidDiscoveryPlatformSupport, ExactRecheck, AndroidInvocationDependencies, the full AndroidInvocationBridge, encoders/decoders, and the staged composition."
      - path: "agent-sdk-android/src/main/kotlin/io/github/ole/agentsdk/android/internal/authority/AndroidDiscoverySupport.kt"
        issue: "21-line forwarding wrapper around AndroidDiscoveryPlatformSupport in the composition root."
      - path: "agent-sdk-android/src/main/kotlin/io/github/ole/agentsdk/android/internal/invocation/AndroidInvocationBridge.kt"
        issue: "23-line direct-platform executor adapter; not the full bridge specified by Plan 23-04."
    missing:
      - "Move live Android discovery, raw-metadata capture, normalization, failure mapping, and exact recheck under internal/authority."
      - "Move the full invocation bridge contract and implementation (encoding, request/callback/cancellation/terminal arbitration, decoding, outcome mapping) under internal/invocation."
      - "Reduce AndroidSdkClientComposition to construction and staged adaptation, then update reflected test seams and source-derived AAR manifest."
---

# Phase 23: Private Android Reliability Verification Report

**Phase Goal:** The Android adapter privately owns authentic staged authority and retains its exact invocation guarantees after decomposition.
**Verified:** 2026-08-05T14:35:00+08:00
**Status:** gaps_found (FAIL)
**Re-verification:** No — initial verification

## Goal Achievement

### Observable Truths

| # | Truth | Status | Evidence |
| --- | --- | --- | --- |
| 1 | Only Android-private implementation can issue usable staged authority; ordinary consumers cannot access raw metadata, witnesses, transport, Room, or test controls. | ✓ VERIFIED | `AndroidAuthorityRegistry` uses `IdentityHashMap` for snapshot, descriptor, and issued-selection witnesses ([lines 19–44](../../agent-sdk-android/src/main/kotlin/io/github/ole/agentsdk/android/internal/authority/AndroidAuthorityRegistry.kt)). `AndroidAarConsumerCompileTest` derives a production private-type inventory and verifies public facade compilation plus denied consumer probes ([lines 22–62](../../agent-sdk-android/src/test/kotlin/io/github/ole/agentsdk/android/AndroidAarConsumerCompileTest.kt)). The focused test command passed. |
| 2 | A selected package function is freshly rechecked before dispatch and is never substituted. | ✓ VERIFIED | `AndroidInvocationCoordinator` is wired from preparation/dispatch; production dependency calls `AndroidDiscoverySupport.recheckExact` before the bridge ([composition lines 225–249 and 355–360](../../agent-sdk-android/src/main/kotlin/io/github/ole/agentsdk/android/internal/AndroidSdkClientComposition.kt)). Passing `StagedWorkflowTracerTest` includes copied-descriptor denial and stale-target/no-replacement coverage; `AndroidInvocationNoRetryTest` covers freshness failures. |
| 3 | An approved prepared invocation has at most one platform dispatch, propagates cancellation, and returns a closed typed outcome. | ✓ VERIFIED | The only `executeAppFunction` call is in `AndroidInvocationPlatformBridge` ([line 21](../../agent-sdk-android/src/main/kotlin/io/github/ole/agentsdk/android/internal/invocation/AndroidInvocationBridge.kt)). Passing `AndroidInvocationNoRetryTest` exercises cancellation, callback/decode races, consumed prepared calls, watchdog/freshness failures, and closed outcomes. |
| 4 | A diagnostic-store failure is observational: it does not alter the invocation result or trigger a retry. | ✓ VERIFIED | `DiagnosticController` observes post-terminal records through a bounded non-suspending queue and catches append failures ([lines 54–58 and 88–99](../../agent-sdk-android/src/main/kotlin/io/github/ole/agentsdk/android/internal/diagnostics/DiagnosticController.kt)). Passing `DurableDiagnosticsInvocationTest` compares complete outcomes and dispatch count for store-open and append failures. |
| 5 | The Android adapter has actually been decomposed into focused private authority and invocation owners. | ✗ FAILED | The composition root is 1,325 lines and still owns the real platform mechanics. `authority/AndroidDiscoverySupport.kt` is a 21-line forwarder and `invocation/AndroidInvocationBridge.kt` is a 23-line executor adapter, contrary to Plan 23-04’s required ownership split. |

**Score:** 4/5 truths verified (0 present, behavior-unverified)

## Required Artifacts

| Artifact | Expected | Status | Details |
| --- | --- | --- | --- |
| `AppFunctionSdk.kt` | Two-factory supported facade | ✓ VERIFIED | 19 lines; exactly `create(Context)` and `create(Context, DiagnosticsConfiguration)`, both returning `AppFunctionSdkClient`. |
| `internal/authority/AndroidAuthorityRegistry.kt` | Identity-backed private issuance | ✓ VERIFIED | 52 substantive lines; registry is used by `AndroidDiscoveryAuthority`. |
| `internal/authority/AndroidDiscoverySupport.kt` | Authority-owned live discovery/recheck | ✗ STUB/WIRING FAILURE | Exists and is used, but delegates every operation to `AndroidDiscoveryPlatformSupport` in the composition root. |
| `internal/invocation/AndroidInvocationCoordinator.kt` | One-shot admission and recheck coordination | ✓ VERIFIED | Substantive private coordinator, wired from `AndroidDiscoveryClient`. |
| `internal/invocation/AndroidInvocationBridge.kt` | Full private invocation bridge | ✗ STUB/WIRING FAILURE | Only wraps `executeAppFunction`; the complete bridge is still root-package `AndroidInvocationBridge` in the composition file. |
| `internal/diagnostics/DiagnosticController.kt` | Post-terminal fail-open diagnostic observation | ✓ VERIFIED | Substantive queue/store implementation, wired through terminal observer. |

## Key Link Verification

| From | To | Via | Status | Details |
| --- | --- | --- | --- | --- |
| `AppFunctionSdk.create` | `AndroidSdkClientComposition` | Both facade factory calls | ✓ WIRED | Direct delegations at `AppFunctionSdk.kt:14,18`. |
| Staged selection | private authority registry | descriptor reference identity → issued selection | ✓ WIRED | `StagedAndroidClient` requires `===`; `AndroidDiscoveryAuthority.issue` delegates to identity registry. |
| Prepared invocation | coordinator → exact recheck → transport | coordinator dispatch pipeline | ✓ WIRED | Executable tracer/no-retry tests passed. |
| Authority package | live discovery/recheck implementation | `AndroidDiscoverySupport` | ✗ NOT OWNED | Wrapper calls back into composition-root `AndroidDiscoveryPlatformSupport`. |
| Invocation package | full bridge implementation | `AndroidInvocationBridge` | ✗ NOT OWNED | Full bridge declaration and support types remain at composition lines 527 onward. |

## Data-Flow Trace (Level 4)

| Artifact | Data Variable | Source | Produces Real Data | Status |
| --- | --- | --- | --- | --- |
| Staged client/authority | discovered snapshot and raw metadata | platform discovery or test discovery → identity registry | Yes; registry records exact descriptor/metadata witnesses | ✓ FLOWING |
| Invocation/diagnostics | terminal diagnostic | bridge terminal winner → `DiagnosticController` → `DiagnosticStore`/Room | Yes; passing fail-open tests exercise terminal observation and later history behavior | ✓ FLOWING |

## Behavioral Spot-Checks

| Behavior | Command | Result | Status |
| --- | --- | --- | --- |
| Identity issuance, exact recheck/no substitution, cancellation/at-most-once, typed outcomes, fail-open diagnostics, and AAR boundary | `./gradlew :agent-sdk-android:testDebugUnitTest --tests StagedWorkflowTracerTest --tests AndroidInvocationNoRetryTest --tests DurableDiagnosticsInvocationTest --tests AndroidAarConsumerCompileTest --tests AndroidSdkAbiTest --tests JavaBoundaryTest` | `BUILD SUCCESSFUL` (61 tasks; 1 executed) | ✓ PASS |
| Artifact-only private visibility | same command, `AndroidAarConsumerCompileTest` | Passed | ✓ PASS |

## Requirements Coverage

| Requirement | Source Plan | Description | Status | Evidence |
| --- | --- | --- | --- | --- |
| SDK-03 | 23-01, 23-03, 23-04, 23-05 | Private Android code alone mints authority; internal implementation/test controls stay inaccessible. | ✓ SATISFIED | Identity registry, two-factory facade, and passing staged-AAR compiler denial matrix. The approved JVM-public `DiagnosticHistoryDatabase` exception is explicitly asserted and limited to Room generated runtime lookup, not treated as a leak. |
| SDK-04 | 23-01 through 23-05 | Decompose oversized implementation without changing recheck, cancellation, at-most-once, typed outcomes, or fail-open diagnostics. | ✗ BLOCKED | Behavioral preservation is tested and passed, but the promised decomposition is not implemented: live mechanics remain in `AndroidSdkClientComposition.kt`. |

## Anti-Patterns Found

| File | Line | Pattern | Severity | Impact |
| --- | --- | --- | --- | --- |
| `AndroidSdkClientComposition.kt` | 368, 519, 527 | Live discovery/recheck and full bridge retained in 1,325-line composition root | 🛑 BLOCKER | Violates the required responsibility decomposition and SDK-04. |
| `AndroidDiscoverySupport.kt` | 12–20 | Forwarding wrapper | 🛑 BLOCKER | Does not become the required authority owner. |
| `internal/invocation/AndroidInvocationBridge.kt` | 13–22 | Direct executor wrapper only | 🛑 BLOCKER | Does not own encoding, callback/cancellation, terminal arbitration, decoding, or outcome mapping. |
| `DiagnosticController.kt` | 45–51, 88–96 | Pre-reconfiguration queued append may later set `unavailable` | ⚠️ WARNING | An old diagnostic failure can defeat a later explicit recovery; no generation/race regression exists. It does not change an invocation outcome or dispatch count, so it is not used as the Phase 23 blocker. |

## Approved Dispositions

- `DiagnosticHistoryDatabase` remains JVM-public solely because Room’s generated runtime lookup requires it. `AndroidAarConsumerCompileTest` names it as the single `PUBLIC_JVM_EXCEPTIONS` entry, checks its public classfile status, and excludes it from private direct-reference denial. This approved, bounded exception does not invalidate SDK-03.
- Real installed-provider discovery → choose → prepare → invoke → diagnostic-append/readback is explicitly deferred to Phase 26’s authorized Android 16+/AOSP acceptance environment. Phase 23 does not claim this as passed and it is not reported as a Phase 23 gap.

## Gaps Summary

The behavioral reliability contracts are currently evidenced by focused passing tests, and the shipped AAR boundary is materially private. But the phase goal couples those guarantees to a genuine decomposition. The current source does not deliver that: the apparent authority/invocation split is largely a set of wrappers over a still-monolithic composition file. This is an observable, unresolved SDK-04 failure and blocks Phase 23 completion.

_Verified: 2026-08-05T14:35:00+08:00_
_Verifier: the agent (gsd-verifier)_
