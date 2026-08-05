---
phase: 23-private-android-reliability
reviewed: 2026-08-05T06:26:27Z
depth: deep
files_reviewed: 21
files_reviewed_list:
  - agent-sdk-android/src/main/kotlin/io/github/ole/agentsdk/android/AppFunctionSdk.kt
  - agent-sdk-android/src/main/kotlin/io/github/ole/agentsdk/android/internal/AndroidSdkClientComposition.kt
  - agent-sdk-android/src/main/kotlin/io/github/ole/agentsdk/android/internal/authority/AndroidAuthorityRegistry.kt
  - agent-sdk-android/src/main/kotlin/io/github/ole/agentsdk/android/internal/authority/AndroidDiscoveryAuthority.kt
  - agent-sdk-android/src/main/kotlin/io/github/ole/agentsdk/android/internal/authority/AndroidDiscoverySupport.kt
  - agent-sdk-android/src/main/kotlin/io/github/ole/agentsdk/android/internal/invocation/AndroidInvocationCoordinator.kt
  - agent-sdk-android/src/main/kotlin/io/github/ole/agentsdk/android/internal/invocation/AndroidInvocationBridge.kt
  - agent-sdk-android/src/main/kotlin/io/github/ole/agentsdk/android/internal/diagnostics/DiagnosticController.kt
  - agent-sdk-android/src/main/kotlin/io/github/ole/agentsdk/android/internal/diagnostics/DiagnosticStore.kt
  - agent-sdk-android/src/main/kotlin/io/github/ole/agentsdk/android/internal/diagnostics/DiagnosticHistoryDatabase.kt
  - agent-sdk-android/src/test/kotlin/io/github/ole/agentsdk/android/AndroidAarConsumerCompileTest.kt
  - agent-sdk-android/src/test/kotlin/io/github/ole/agentsdk/android/AndroidSdkAbiTest.kt
  - agent-sdk-android/src/test/kotlin/io/github/ole/agentsdk/android/JavaBoundaryTest.kt
  - agent-sdk-android/src/test/kotlin/io/github/ole/agentsdk/android/StagedWorkflowTracerTest.kt
  - agent-sdk-android/src/test/kotlin/io/github/ole/agentsdk/android/AndroidInvocationBridgeTest.kt
  - agent-sdk-android/src/test/kotlin/io/github/ole/agentsdk/android/AndroidInvocationNoRetryTest.kt
  - agent-sdk-android/src/test/kotlin/io/github/ole/agentsdk/android/DurableDiagnosticsInvocationTest.kt
  - agent-sdk-android/src/test/kotlin/io/github/ole/agentsdk/android/DiagnosticControllerTest.kt
  - agent-sdk-android/src/test/kotlin/io/github/ole/agentsdk/android/TestInvocationPlatform.kt
  - agent-sdk-host-fixture/isolated-artifact-consumer/src/test/kotlin/io/github/ole/agentsdk/isolatedconsumer/IsolatedReleaseDiagnosticsRuntimeTest.kt
  - agent-sdk-host-fixture/isolated-artifact-consumer/build.gradle.kts
findings:
  critical: 1
  warning: 1
  info: 0
  total: 2
status: issues_found
verdict: BLOCK
---

# Phase 23: Code Review Report

**Reviewed:** 2026-08-05T06:26:27Z
**Depth:** deep  
**Files Reviewed:** 21
**Verdict:** BLOCK

## Summary

The public API is limited to the two required `AppFunctionSdk.create` factories. Identity-based authority issuance, copied-descriptor rejection, prepared-call admission, exact recheck, cancellation, terminal one-shot behavior, typed outcomes, and observational diagnostic failures remain wired through the staged path. The focused AAR/tracer/no-retry/diagnostics suite passed.

The approved JVM-public `DiagnosticHistoryDatabase` exception is correctly isolated in the AAR matrix and is not treated as a finding. The record also honestly defers the real installed-provider discovery → choose → prepare → invoke → diagnostic-readback journey to Phase 26; this review does not count that deferred acceptance proof as passed or as a Phase 23 defect.

However, the required private decomposition is still incomplete: the actual discovery/recheck and full invocation bridge implementations remain in the 1,325-line composition file. The new authority and invocation files are forwarding wrappers / the direct platform executor only. This violates SDK-04 and the explicit closure criteria of Plan 23-04.

## Narrative Findings (AI reviewer)

## Critical Issues

### CR-01: Required authority and invocation ownership was not actually extracted

**Classification:** BLOCKER
**Files:** `agent-sdk-android/src/main/kotlin/io/github/ole/agentsdk/android/internal/AndroidSdkClientComposition.kt:341`, `agent-sdk-android/src/main/kotlin/io/github/ole/agentsdk/android/internal/AndroidSdkClientComposition.kt:368`, `agent-sdk-android/src/main/kotlin/io/github/ole/agentsdk/android/internal/AndroidSdkClientComposition.kt:519`, `agent-sdk-android/src/main/kotlin/io/github/ole/agentsdk/android/internal/AndroidSdkClientComposition.kt:527`, `agent-sdk-android/src/main/kotlin/io/github/ole/agentsdk/android/internal/authority/AndroidDiscoverySupport.kt:12`, `agent-sdk-android/src/main/kotlin/io/github/ole/agentsdk/android/internal/invocation/AndroidInvocationBridge.kt:13`

**Issue:** Plan 23-04 requires the full discovery/metadata/recheck implementation to be authority-owned and the full request encoding, callback/cancellation, terminal arbitration, and result mapping bridge to be invocation-owned. Instead, `AndroidSdkClientComposition.kt` still declares `AndroidDiscoveryPlatformSupport`, `ExactRecheck`, `AndroidInvocationDependencies`, and the full `AndroidInvocationBridge`; it also contains the associated codecs. `authority/AndroidDiscoverySupport.kt` merely delegates to that root implementation, while `invocation/AndroidInvocationBridge.kt` is only the 23-line `executeAppFunction` adapter. The public facade is thin, but the oversized Android implementation was relocated wholesale rather than decomposed into the promised focused private components. This leaves SDK-04 and Plan 23-04's acceptance criterion unmet.

**Fix:** Move `AndroidDiscoveryPlatformSupport`, `ExactRecheck`, normalizer/failure mapping, and raw-metadata handling into the authority ownership path. Move the full `AndroidInvocationBridge` plus its dependency contract, encoder/decoder, terminal helpers, and capture types into `internal/invocation`. Keep `AndroidSdkClientComposition` to construction and the private staged adapter, update the reflected test driver FQCNs, and make the existing source-derived AAR manifest follow the moved declarations.

## Warnings

### WR-01: A stale failed diagnostic write can cancel a later explicit recovery

**Classification:** WARNING
**File:** `agent-sdk-android/src/main/kotlin/io/github/ole/agentsdk/android/internal/diagnostics/DiagnosticController.kt:45`

**Issue:** `reconfigure` clears `unavailable` under `lock`, but the writer processes queued terminal records outside that lock and sets `unavailable = true` on failure at line 95. An old-route record can therefore fail after a host reconfigures to recover diagnostics, making the newly configured route immediately return `Unavailable`. This contradicts the implementation comment that explicit reconfiguration is the recovery boundary; it is also untested.

**Fix:** Associate queue work and failure state with a monotonically increasing configuration generation (or drain/cancel prior-generation records before clearing the state). Only let a failure mark diagnostics unavailable when it belongs to the current generation, and add a regression that queues a failing old-route append, reconfigures, then verifies a new-route record/history succeeds.

---

_Reviewed: 2026-08-05T06:26:27Z_
_Reviewer: gsd-code-reviewer_  
_Depth: deep_
_Observed tests: `./gradlew :agent-sdk-android:testDebugUnitTest --tests io.github.ole.agentsdk.android.AndroidAarConsumerCompileTest --tests io.github.ole.agentsdk.android.StagedWorkflowTracerTest --tests io.github.ole.agentsdk.android.AndroidInvocationNoRetryTest --tests io.github.ole.agentsdk.android.DurableDiagnosticsInvocationTest` (passed)_
