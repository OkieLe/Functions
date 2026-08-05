---
phase: 23-private-android-reliability
reviewed: 2026-08-05T07:58:02Z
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

# Phase 23: Final Code Review Report

**Reviewed:** 2026-08-05T07:58:02Z
**Depth:** deep
**Files Reviewed:** 18
**Status:** issues_found

## Summary

Plan 23-08 correctly closes the previously reported current-source omissions: `PackageEvidence`, both private companions, and `TerminalObserver` are now derived with their exact JVM binary names and listed in the manifest. The matrix then requires an exact current-release R8 usage/mapping record for every missing class entry and runs a direct-import/class-literal `javac` denial probe per manifest FQCN. The focused AAR matrix passed against the staged release AAR.

The prior ownership and diagnostics regressions also pass: the public facade remains two `create` overloads, authority/recheck and bridge ownership stay private, and the generation-owned diagnostics tests retain fail-open recovery semantics. The approved Phase 26 real-provider acceptance disposition and the JVM-public `DiagnosticHistoryDatabase` Room exception remain respected.

The parser nevertheless does not meet its stated fail-closed contract for valid local Kotlin class declarations. A future local class can emit an inaccessible JVM type while silently escaping the source inventory, manifest, R8 evidence, and consumer-denial matrix.

## Critical Issues

### CR-01: Valid local Kotlin classes silently bypass the claimed fail-closed privacy inventory

**File:** `agent-sdk-android/src/test/kotlin/io/github/ole/agentsdk/android/AndroidAarConsumerCompileTest.kt:198-210`

**Issue:** The reader rejects a declaration under a non-owner scope only when `effectivePrivate` is true. A valid Kotlin local declaration such as `fun outer() { class Local }` has no `private`/`internal` modifier, so `effectivePrivate` is false. `readDeclaration()` recognizes it, neither adds nor rejects it, and advances past it. Local classes are inaccessible outside their enclosing function and can emit a JVM class, so this contradicts the documented promise to fail closed for local declarations and leaves no exact FQCN/release-R8/`javac` evidence for a future such type. The existing regression at lines 96-99 uses `private class Local`, which is not the valid local-class form and therefore does not cover the bypass.

**Fix:** Treat any named class-like declaration below a `FunctionOrAccessor`, `Lambda`, `ObjectExpression`, or `OrdinaryBlock` scope as unsupported and fail with the source location before deciding visibility; do not condition that branch on a source visibility modifier. Replace the invalid fixture with a valid local class and assert rejection. For example:

```kotlin
val hasNonOwnerScope = scopes.any { it !is TypeOwner }
if (hasNonOwnerScope) {
    fail(token.offset, "class-like declaration ${declaration.name} is local or expression-scoped")
}
val effectivePrivate = declaration.directNonPublic ||
    scopes.filterIsInstance<TypeOwner>().any { it.effectiveNonPublic }
```

Add `fun outer() { class Local }` to the negative fixtures, and make unsupported class-like headers fail whenever a non-public modifier is present rather than recognizing only `record class`. This preserves the valid choice not to invent unstable local binary names while ensuring the gate fails until the declaration is explicitly handled.

---

_Reviewed: 2026-08-05T07:58:02Z_
_Reviewer: the agent (gsd-code-reviewer)_
_Depth: deep_
