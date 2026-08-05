---
phase: 23-private-android-reliability
reviewed: 2026-08-05T07:31:42Z
depth: deep
files_reviewed: 18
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
  - agent-sdk-android/proguard-rules.pro
  - agent-sdk-android/src/test/kotlin/io/github/ole/agentsdk/android/AndroidAarConsumerCompileTest.kt
  - agent-sdk-android/src/test/kotlin/io/github/ole/agentsdk/android/ApiCompatibilityTest.kt
  - agent-sdk-android/src/test/kotlin/io/github/ole/agentsdk/android/AndroidSdkAbiTest.kt
  - agent-sdk-android/src/test/kotlin/io/github/ole/agentsdk/android/JavaBoundaryTest.kt
  - agent-sdk-android/src/test/kotlin/io/github/ole/agentsdk/android/TestInvocationPlatform.kt
  - agent-sdk-android/src/test/kotlin/io/github/ole/agentsdk/android/DiagnosticControllerTest.kt
  - agent-sdk-android/src/test/kotlin/io/github/ole/agentsdk/android/DurableDiagnosticsInvocationTest.kt
findings:
  critical: 1
  warning: 0
  info: 0
  total: 1
status: issues_found
---

# Phase 23: Code Review Report

**Reviewed:** 2026-08-05T07:31:42Z
**Depth:** deep
**Files Reviewed:** 18
**Status:** issues_found

## Summary

The ownership extraction is substantive: the two public `AppFunctionSdk.create` factories remain the supported facade, authority issuance uses identity witnesses, the coordinator retains the one-shot admission/recheck boundary, and bridge/diagnostic responsibilities are separate. The diagnostics controller's generation comparison correctly prevents a delayed old-route failure from disabling a reconfigured route. The Room public-JVM exception and the real-provider Phase 26 deferral are stated honestly.

Plan 23-07 fixes the previously reported `internal fun interface` blind spot: the inventory now derives and probes `AndroidInvocationBridge$TerminalObserver`, and the public Java facade control still compiles. The artifact matrix is nevertheless still not exhaustive: its grammar omits `private enum class` and private companion objects. It therefore continues to make an untrue source-derived, per-declaration privacy claim.

## Critical Issues

### CR-01: The claimed exhaustive private-AAR inventory still omits private Kotlin declaration forms

**File:** `agent-sdk-android/src/test/kotlin/io/github/ole/agentsdk/android/AndroidAarConsumerCompileTest.kt:157`

**Issue:** `TYPE_DECLARATION` accepts only optional `data`, `sealed`, `abstract`, and `fun` modifiers before `class`, `interface`, or `object`. It does not recognize `private enum class` or `private companion object`. Consequently, the source/manifest equality at line 34 never includes the real private declaration `AndroidDiscoverySupport.PackageEvidence` at `AndroidDiscoverySupport.kt:105` (binary name `io.github.ole.agentsdk.android.internal.authority.AndroidDiscoverySupport$PackageEvidence`), nor the private companion-object declarations at `AndroidAuthorityRegistry.kt:51` and `DiagnosticController.kt:122`. None receives the intended per-type release-bytecode check or artifact-only Java denial probe. The current release happens to shrink the affected implementation classes, but that is not the promised guard and a future retention/visibility regression can evade this test.

**Fix:** Make the inventory parser cover the Kotlin declaration grammar it claims to certify, then add exact binary names for the currently omitted declarations to `PRIVATE_TYPE_MANIFEST`. Add focused regressions for an enum and a companion object alongside the functional-interface regression. For example:

```kotlin
private val TYPE_DECLARATION = Regex(
    "^\\s*(?:internal|private)\\s+(?:(?:data|sealed|abstract|enum|annotation|value)\\s+)?(?:fun\\s+)?(?:class|interface|object)\\s+(\\w+)",
)
// Handle `private companion object` explicitly as its JVM `$Companion` binary name.
```

Keep the source-set/manifest set-equality assertion and run each added FQCN through `assertAbsentOrNonPublic` plus the isolated `javac` denial matrix. The phase must not be marked privacy-certified until all declared private production type forms are either covered or explicitly justified as non-emitting.

---

_Reviewed: 2026-08-05T07:31:42Z_
_Reviewer: the agent (gsd-code-reviewer)_
_Depth: deep_
