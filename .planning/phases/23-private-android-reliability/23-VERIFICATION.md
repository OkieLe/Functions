---
phase: 23-private-android-reliability
verified: 2026-08-05T16:15:00+08:00
status: gaps_found
score: 5/6 must-haves verified
behavior_unverified: 0
overrides_applied: 0
re_verification:
  previous_status: gaps_found
  previous_score: 4/5
  gaps_closed:
    - "The Android adapter is decomposed into responsibility-focused private authority and invocation components, rather than retaining live discovery/recheck/bridge behavior in one oversized composition file."
  gaps_remaining:
    - "The final source-derived private AAR manifest excludes AndroidInvocationBridge$TerminalObserver because it does not parse Kotlin internal fun interface declarations."
  regressions: []
gaps:
  - truth: "The final source-derived private AAR manifest includes every private production declaration with its exact binary FQCN, so each declaration has release-bytecode and artifact-only consumer-denial evidence."
    status: failed
    reason: "The declaration parser does not recognize Kotlin `internal fun interface`; it omits the real nested `AndroidInvocationBridge$TerminalObserver` from both the source-derived inventory and PRIVATE_TYPE_MANIFEST. The passing consumer test consequently never inspects its bytecode or compiles its denial probe."
    artifacts:
      - path: "agent-sdk-android/src/test/kotlin/io/github/ole/agentsdk/android/AndroidAarConsumerCompileTest.kt"
        issue: "TYPE_DECLARATION at line 149 accepts class/interface/object only, while the manifest at lines 159-207 lacks AndroidInvocationBridge$TerminalObserver."
      - path: "agent-sdk-android/src/main/kotlin/io/github/ole/agentsdk/android/internal/invocation/AndroidInvocationBridge.kt"
        issue: "Declares internal fun interface TerminalObserver at line 168, which is a private production type excluded from the purported exhaustive inventory."
    missing:
      - "Extend the Kotlin private-declaration parser to recognize fun interface declarations."
      - "Add io.github.ole.agentsdk.android.internal.invocation.AndroidInvocationBridge$TerminalObserver to PRIVATE_TYPE_MANIFEST."
      - "Re-run AndroidAarConsumerCompileTest so source-to-manifest equality and the external javac denial cover the observer."
---

# Phase 23: Private Android Reliability Verification Report

**Phase Goal:** The Android adapter privately owns authentic staged authority and retains its exact invocation guarantees after decomposition.
**Verified:** 2026-08-05T16:15:00+08:00
**Status:** gaps_found
**Re-verification:** Yes — after Plan 23-06 gap closure

## Goal Achievement

### Observable Truths

| # | Truth | Status | Evidence |
| --- | --- | --- | --- |
| 1 | Only the Android-private implementation can issue usable staged authority; Explorer and ordinary hosts cannot access raw metadata, target witnesses, transport, Room, or test controls. | ✓ VERIFIED | `AndroidAuthorityRegistry` keeps snapshot/descriptor/selection witnesses in `IdentityHashMap`s. The release AAR currently contains no `io/github/ole/agentsdk/android/internal/` entries after R8; the public facade remains only the two `create` overloads. `StagedWorkflowTracerTest`, ABI, Java-boundary, and AAR consumer tests pass. |
| 2 | A selected package function is freshly rechecked before dispatch and is never substituted for a different target. | ✓ VERIFIED | `AndroidInvocationCoordinator.dispatch` invokes `dependencies.recheckExact` before bridge dispatch; `AndroidDiscoverySupport.recheckExact` owns the exact-target check. Passing tracer/bridge/no-retry tests cover copied-descriptor denial, stale evidence, and zero-dispatch no-substitution paths. |
| 3 | One approved prepared invocation makes at most one platform dispatch, propagates cancellation, and returns the appropriate closed typed outcome. | ✓ VERIFIED | The coordinator owns its admission guard and `AndroidInvocationBridge` owns `CancellationSignal`, terminal arbitration, codecs, and closed mappings; `AndroidInvocationPlatformBridge` is the only `executeAppFunction` caller. Passing no-retry and bridge tests exercise cancellation, terminal races, and one-dispatch behavior. |
| 4 | A diagnostic-store failure remains observational and does not change the invocation result or cause a retry. | ✓ VERIFIED | `DiagnosticController` uses generation-owned route snapshots; its deterministic delayed-old-generation failure regression passes, as do `DurableDiagnosticsInvocationTest` comparisons of outcome and dispatch counts under open/append failures. |
| 5 | The Android adapter is actually decomposed into focused private authority and invocation owners. | ✓ VERIFIED | The prior 1,325-line monolith is now a 284-line composition/adaptation/diagnostics file. Live discovery/recheck is in the 471-line `authority/AndroidDiscoverySupport.kt`, while transport/cancellation/terminal/codecs/outcomes are in the 739-line `invocation/AndroidInvocationBridge.kt`. The ownership source test passes. |
| 6 | The final source-derived private AAR manifest includes every private declaration with exact binary FQCN consumer-denial coverage. | ✗ FAILED | `TYPE_DECLARATION` skips `internal fun interface`; therefore `AndroidInvocationBridge$TerminalObserver` is absent from the derived set and manifest, and receives no individual bytecode or javac denial probe. The matrix's passing result is incomplete evidence. |

**Score:** 5/6 truths verified (0 present, behavior-unverified)

## Required Artifacts

| Artifact | Expected | Status | Details |
| --- | --- | --- | --- |
| `internal/AndroidSdkClientComposition.kt` | Thin private composition/adaptation owner | ✓ VERIFIED | 284 lines; constructs staged path, diagnostics, authority, and coordinator dependencies without platform discovery or bridge mechanics. |
| `internal/authority/AndroidDiscoverySupport.kt` | Live discovery, metadata normalization, and exact recheck owner | ✓ VERIFIED | 471 substantive lines and referenced by `AndroidDiscoveryAuthority` and invocation dependencies. |
| `internal/invocation/AndroidInvocationBridge.kt` | Sole transport, cancellation, terminal, codecs, and outcome mapping owner | ✓ VERIFIED | 739 substantive lines; production sole dispatch path remains `AndroidInvocationPlatformBridge.executeAppFunction`. |
| `internal/diagnostics/DiagnosticController.kt` | Fail-open, generation-owned diagnostic observation | ✓ VERIFIED | 130 substantive lines; terminal observer feeds route-generation snapshots into queued diagnostic writes. |
| `AndroidAarConsumerCompileTest.kt` | Exact source-derived AAR privacy manifest and consumer denials | ✗ STUB/WIRING FAILURE | It is wired and passes, but its declaration parser omits `fun interface`, leaving a real private declaration outside its exact inventory and denial matrix. |

## Key Link Verification

| From | To | Via | Status | Details |
| --- | --- | --- | --- | --- |
| `AppFunctionSdk.create` | `AndroidSdkClientComposition` | Both documented factories delegate directly | ✓ WIRED | Facade public surface remains two factories returning `AppFunctionSdkClient`. |
| Staged choice | authority-issued witness | exact descriptor reference → identity registry | ✓ WIRED | `StagedAndroidClient` uses `===`; authority resolves only registry-issued selections. |
| Prepared invocation | coordinator → exact recheck → bridge → platform dispatch | admission guard and `AndroidInvocationDependencies` | ✓ WIRED | Coordinator rechecks before bridge dispatch; bridge reaches the sole direct platform executor. |
| Terminal winner | `DiagnosticController` route generation | private terminal observer → queued append | ✓ WIRED | Old-generation failure cannot mark a reconfigured route unavailable; focused regression passes. |
| Private source declarations | AAR manifest → bytecode check → external javac denial | `declaredPrivateSourceTypes()` and `PRIVATE_TYPE_MANIFEST` | ✗ NOT_WIRED COMPLETELY | Parser excludes `fun interface`, so TerminalObserver never reaches the matrix. |

## Data-Flow Trace (Level 4)

| Artifact | Data Variable | Source | Produces Real Data | Status |
| --- | --- | --- | --- | --- |
| Authority/selection | raw metadata and issued witness | platform/test discovery → `AndroidDiscoveryAuthority` → identity registry | Yes | ✓ FLOWING |
| Invocation/diagnostics | selected terminal envelope | bridge terminal winner → route-generation snapshot → `DiagnosticStore`/Room | Yes; failing-store and recovered-route tests exercise the path | ✓ FLOWING |
| AAR privacy matrix | private type FQCNs | production Kotlin declarations → parser → maintained manifest | No, for the omitted `TerminalObserver` declaration | ✗ DISCONNECTED for `TerminalObserver` |

## Behavioral Spot-Checks

| Behavior | Command | Result | Status |
| --- | --- | --- | --- |
| Identity issuance, recheck/no substitution, one dispatch, cancellation/typed outcome, diagnostics, ABI, and AAR boundary | `./gradlew :agent-sdk-android:testDebugUnitTest --tests AndroidAarConsumerCompileTest --tests AndroidInvocationBridgeTest --tests AndroidInvocationNoRetryTest --tests DiagnosticControllerTest --tests DurableDiagnosticsInvocationTest --tests StagedWorkflowTracerTest --tests AndroidSdkAbiTest --tests JavaBoundaryTest` | `BUILD SUCCESSFUL` (61 tasks; 1 executed) | ✓ PASS |
| Current release AAR treatment of omitted observer | Inspect `classes.jar` from `agent-sdk-android-release.aar` for `AndroidInvocationBridge$TerminalObserver` | No class entry; R8 currently strips it | ✓ PASS, but not a substitute for the required per-declaration guard |

## Requirements Coverage

| Requirement | Source Plan | Description | Status | Evidence |
| --- | --- | --- | --- | --- |
| SDK-03 | 23-01, 23-03, 23-05, 23-06 | Android-private code alone mints authority and private implementation/test controls remain inaccessible. | ✗ BLOCKED | Current AAR behavior and authority tests are good, but Phase 23's required exhaustive privacy certification is false: one private declaration receives no source-derived manifest, bytecode, or consumer-denial evidence. This must be repaired before SDK-03 is certified complete. |
| SDK-04 | 23-01 through 23-06 | Focused private decomposition preserves exact recheck, cancellation, at-most-once dispatch, typed outcomes, and fail-open diagnostics. | ✓ SATISFIED | Live ownership extraction is substantive and the focused behavior suite passes. The manifest defect does not reintroduce the prior decomposition or invocation-behavior failure. |

## Anti-Patterns Found

| File | Line | Pattern | Severity | Impact |
| --- | --- | --- | --- | --- |
| `AndroidAarConsumerCompileTest.kt` | 149, 159-207 | Parser/manifest blind spot for `internal fun interface` | 🛑 BLOCKER | A declaration can silently evade the exact source-derived AAR privacy and consumer-denial gate. |
| `AndroidSdkClientComposition.kt` | 280-284 | Orphaned trailing comments after end of file | ℹ️ Info | Harmless documentation residue; no execution or visibility impact. |

## Approved Dispositions

- `DiagnosticHistoryDatabase` remains the sole JVM-public exception required for Room-generated runtime lookup. It remains explicitly audited in `PUBLIC_JVM_EXCEPTIONS`; this is not the gap.
- The real installed-provider discovery → choose → prepare → invoke → diagnostic-readback proof remains deferred to Phase 26's authorized Android 16+/AOSP environment. That later phase does not cover the source-manifest omission, so this gap is not deferred.

## Gaps Summary

Plan 23-06 genuinely closes the previous SDK-04 ownership gap: the decomposition is substantive and the staged reliability regressions pass. The phase still cannot be accepted because its final AAR privacy gate claims source-derived exhaustive coverage while overlooking a Kotlin `internal fun interface`. Although the current R8 release AAR strips `AndroidInvocationBridge$TerminalObserver`, the guard must prove that fact and detect future visibility regressions for every declaration. Extend the parser, add the exact nested FQCN, and rerun the consumer matrix before certifying SDK-03 and Phase 23 complete.

_Verified: 2026-08-05T16:15:00+08:00_
_Verifier: the agent (gsd-verifier)_
