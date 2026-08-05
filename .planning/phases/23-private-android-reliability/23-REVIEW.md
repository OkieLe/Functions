---
phase: 23-private-android-reliability
reviewed: 2026-08-05T07:12:42Z
depth: deep
files_reviewed: 9
files_reviewed_list:
  - agent-sdk-android/src/main/kotlin/io/github/ole/agentsdk/android/internal/AndroidSdkClientComposition.kt
  - agent-sdk-android/src/main/kotlin/io/github/ole/agentsdk/android/internal/authority/AndroidDiscoverySupport.kt
  - agent-sdk-android/src/main/kotlin/io/github/ole/agentsdk/android/internal/invocation/AndroidInvocationBridge.kt
  - agent-sdk-android/src/main/kotlin/io/github/ole/agentsdk/android/internal/invocation/AndroidInvocationCoordinator.kt
  - agent-sdk-android/src/main/kotlin/io/github/ole/agentsdk/android/internal/diagnostics/DiagnosticController.kt
  - agent-sdk-android/src/test/kotlin/io/github/ole/agentsdk/android/TestInvocationPlatform.kt
  - agent-sdk-android/src/test/kotlin/io/github/ole/agentsdk/android/AndroidInvocationBridgeTest.kt
  - agent-sdk-android/src/test/kotlin/io/github/ole/agentsdk/android/DiagnosticControllerTest.kt
  - agent-sdk-android/src/test/kotlin/io/github/ole/agentsdk/android/AndroidAarConsumerCompileTest.kt
findings:
  critical: 1
  warning: 0
  info: 0
  total: 1
status: issues_found
---

# Phase 23: Code Review Report

**Reviewed:** 2026-08-05T07:12:42Z
**Depth:** deep
**Files Reviewed:** 9
**Status:** issues_found

## Summary

Plan 23-06 closes the prior ownership blocker in the production path: `AndroidSdkClientComposition` now composes the staged client and diagnostics while live discovery/recheck is implemented in `AndroidDiscoverySupport` and transport, cancellation, terminal arbitration, codecs, and closed outcome mapping are implemented in `AndroidInvocationBridge`. The generation-tagged diagnostics change also correctly prevents an old queued failure from changing the current route's availability.

However, the final claim that the release-AAR test derives and denies *every* private declaration is false. Its parser skips Kotlin `fun interface` declarations, leaving a new nested bridge type untracked. That invalidates the Phase 23 privacy-certification guard and must be fixed before the phase is accepted.

## Critical Issues

### CR-01: The exhaustive private-AAR inventory skips `fun interface` declarations

**File:** `agent-sdk-android/src/test/kotlin/io/github/ole/agentsdk/android/AndroidAarConsumerCompileTest.kt:149`

**Issue:** `TYPE_DECLARATION` only permits `class`, `interface`, or `object` immediately after the optional modifiers. It does not match `internal fun interface`. Consequently, the source-derived set at lines 68-91 does not include the real private declaration `AndroidInvocationBridge.TerminalObserver` at `AndroidInvocationBridge.kt:168`, and the maintained manifest at lines 159-207 does not include its binary name `io.github.ole.agentsdk.android.internal.invocation.AndroidInvocationBridge$TerminalObserver`. The test therefore passes without inspecting that declaration's release-bytecode visibility or compiling a consumer denial case, contrary to Plan 23-06's required exact nested-name inventory.

**Fix:** Extend the Kotlin declaration parser to allow `fun interface`, add the exact nested binary FQCN to `PRIVATE_TYPE_MANIFEST`, and retain the set-equality assertion so the test fails if either side omits it. For example:

```kotlin
private val TYPE_DECLARATION = Regex(
    "^\\s*(?:internal|private)\\s+(?:data\\s+|sealed\\s+|abstract\\s+)?(?:fun\\s+)?(?:class|interface|object)\\s+(\\w+)",
)
// ... manifest:
io.github.ole.agentsdk.android.internal.invocation.AndroidInvocationBridge$TerminalObserver
```

Then rerun the release-AAR consumer test to prove the nested type is absent or Java-non-public and cannot be imported by an artifact-only consumer.

---

_Reviewed: 2026-08-05T07:12:42Z_
_Reviewer: the agent (gsd-code-reviewer)_
_Depth: deep_
