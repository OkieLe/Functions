---
phase: 22-public-workflow-authority-reset
reviewed: 2026-08-05T02:53:28Z
depth: standard
files_reviewed: 11
files_reviewed_list:
  - agent-sdk-api/src/test/kotlin/io/github/ole/agentsdk/api/ApiBoundaryTest.kt
  - agent-sdk-android/src/main/kotlin/io/github/ole/agentsdk/android/AppFunctionSdk.kt
  - agent-sdk-android/src/test/kotlin/io/github/ole/agentsdk/android/StagedWorkflowTracerTest.kt
  - agent-sdk-android/src/test/kotlin/io/github/ole/agentsdk/android/TestInvocationPlatform.kt
  - agent-sdk-android/src/test/kotlin/io/github/ole/agentsdk/android/DurableDiagnosticsInvocationTest.kt
  - agent-sdk-test-support/src/main/kotlin/io/github/ole/agentsdk/testsupport/ScriptedAppFunctionSdkClient.kt
  - agent-sdk-test-support/src/test/kotlin/io/github/ole/agentsdk/testsupport/ScriptedAppFunctionSdkClientTest.kt
  - agent-sdk-host-fixture/build.gradle.kts
  - agent-sdk-host-fixture/isolated-artifact-consumer/build.gradle.kts
  - agent-sdk-host-fixture/src/authority-forgery/kotlin/io/github/ole/agentsdk/hostfixture/UnauthorizedApiIssuerAccessConsumer.kt
  - agent-sdk-host-fixture/src/authority-forgery/kotlin/io/github/ole/agentsdk/hostfixture/UnauthorizedAndroidMinterAccessConsumer.kt
findings:
  critical: 0
  warning: 1
  info: 0
  total: 1
status: issues_found
---

# Phase 22: Code Review Report

**Reviewed:** 2026-08-05T02:53:28Z
**Depth:** standard
**Files Reviewed:** 11
**Status:** issues_found

## Summary

Wave 5 correctly replaces the retired v2.3/Phase 21 assertions with the current v2.4 property-driven contract. `ApiBoundaryTest` reads `sdkArtifactVersion` from `gradle.properties`, checks its canonical `2.4.0` value, and verifies propagation through the Phase 22 artifact staging task and the nested artifact-only consumer. Existing checks for source-project isolation, serialization metadata, and all three public host scenarios remain present. The focused boundary suite passed.

The prior authority fixes also remain intact: Android selection uses exact descriptor identity before legacy delegation, Android and scripted prepared calls use atomic one-shot consumption, and the packaged negative probes remain independently scoped. No new blocker or warning was introduced by Wave 5. One previously identified concurrent-observation warning remains unresolved.

## Narrative Findings (AI reviewer)

## Warnings

### WR-01: Concurrent observation lists remain unsafe for external readers

**Classification:** WARNING

**File:** `agent-sdk-test-support/src/main/kotlin/io/github/ole/agentsdk/testsupport/ScriptedAppFunctionSdkClient.kt:44-45,111`

**Issue:** Writers append to `calls` and `historyQueries` under `observationLock`, but both public properties expose their backing mutable `ArrayList`s directly. A host test that inspects or iterates either list while a concurrent invocation is recording can race with `ArrayList` mutation, yielding inconsistent observations or `ConcurrentModificationException`. The existing contention regression reads only after all contenders finish, so it does not establish safe live observation.

**Fix:** Keep mutable lists private and expose lock-protected immutable snapshots (and add a concurrent-reader regression). For example:

```kotlin
private val recordedCalls = mutableListOf<Call>()
val calls: List<Call>
    get() = synchronized(observationLock) { recordedCalls.toList() }
```

Apply the same pattern to `historyQueries`.

---

_Reviewed: 2026-08-05T02:53:28Z_
_Reviewer: the agent (gsd-code-reviewer)_
_Depth: standard_
