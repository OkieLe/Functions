---
phase: 23-private-android-reliability
reviewed: 2026-08-05T05:15:00Z
depth: deep
files_reviewed: 16
findings:
  critical: 2
  warning: 0
  info: 0
  total: 2
status: issues_found
verdict: BLOCK
---

# Phase 23: Code Review Report

**Reviewed:** 2026-08-05T05:15:00Z  
**Depth:** deep  
**Files Reviewed:** 16  
**Verdict:** BLOCK

## Summary

The public factory shape, identity-witnessed selection, coordinator-owned per-prepared-call admission guard, exact recheck, terminal cancellation behavior, and fail-open diagnostic tests remain sound. The focused Android tests for AAR consumer denial, invocation races, and diagnostic failure isolation passed.

However, the implementation does not complete the required decomposition. The oversized facade still contains the actual discovery support and full invocation bridge, while the new invocation bridge file contains only a 23-line platform executor. This leaves the maintenance goal and the plan's explicit component ownership unachieved. The artifact-denial inventory also excludes the root-package implementation types that were widened to `internal` for this extraction, so it cannot certify the required private-boundary matrix.

## Critical Findings

### CR-01: The facade still owns the full invocation bridge and discovery implementation

**Classification:** CRITICAL  
**Files:** `agent-sdk-android/src/main/kotlin/io/github/ole/agentsdk/android/AppFunctionSdk.kt:367`, `agent-sdk-android/src/main/kotlin/io/github/ole/agentsdk/android/AppFunctionSdk.kt:526`, `agent-sdk-android/src/main/kotlin/io/github/ole/agentsdk/android/internal/invocation/AndroidInvocationBridge.kt:13`

`AppFunctionSdk.kt` remains 1,324 lines and still defines `AndroidDiscoverySupport`, the whole 300+ line `AndroidInvocationBridge` (argument encoding, request construction, cancellation, terminal arbitration, result decoding and outcome mapping), and the production invocation dependencies. The newly named internal `AndroidInvocationBridge.kt` holds only `AndroidInvocationPlatformBridge`, which directly calls the platform API but does not own the bridge behavior described in Plan 23-02. This conflicts with D-23-01 and SDK-04: discovery/authority, invocation/transport, and diagnostics must be focused private components, with the facade acting as composition only.

**Required fix:** Move `AndroidDiscoverySupport` and the actual `AndroidInvocationBridge` implementation (including its private support types) out of `AppFunctionSdk.kt` into the ownership packages named by the plan. Keep `AppFunctionSdk.kt` to public factories and private composition/staged adaptation only, then update the reflective test fixture to target the moved types.

### CR-02: The staged AAR denial matrix omits root-package implementation types widened by this phase

**Classification:** CRITICAL  
**Files:** `agent-sdk-android/src/main/kotlin/io/github/ole/agentsdk/android/AppFunctionSdk.kt:341`, `agent-sdk-android/src/main/kotlin/io/github/ole/agentsdk/android/AppFunctionSdk.kt:355`, `agent-sdk-android/src/main/kotlin/io/github/ole/agentsdk/android/AppFunctionSdk.kt:516`, `agent-sdk-android/src/main/kotlin/io/github/ole/agentsdk/android/AppFunctionSdk.kt:526`, `agent-sdk-android/src/test/kotlin/io/github/ole/agentsdk/android/AndroidAarConsumerCompileTest.kt:79`

Plan 23-03 requires the declared-private-type inventory and denial probes to cover every extracted authority, witness, coordinator, bridge/transport helper, diagnostics/Room, and test-control type. The test scans only the three `internal/*` packages. It therefore omits `AndroidInvocationDependencies`, `ProductionAndroidInvocationDependencies`, `ExactRecheck`, and the actual root-package `AndroidInvocationBridge` plus its nested transport/terminal types. These are precisely the types changed from `private` to `internal` in the Phase 23 extraction. Passing compiler-denial probes for the small new files does not prove these still-hidden implementation surfaces are inaccessible from the final AAR.

**Required fix:** Complete CR-01 so those types reside in the phase-owned private packages, then derive the inventory from every extraction source file (including nested declarations) and add their exact FQCNs to the denial manifest. The positive consumer control and an explicit no-project-output classpath should remain unchanged.

---

_Reviewer: gsd-code-reviewer_  
_Tests observed: `./gradlew :agent-sdk-android:testDebugUnitTest --tests io.github.ole.agentsdk.android.AndroidAarConsumerCompileTest --tests io.github.ole.agentsdk.android.AndroidInvocationNoRetryTest --tests io.github.ole.agentsdk.android.DurableDiagnosticsInvocationTest` (passed)_
