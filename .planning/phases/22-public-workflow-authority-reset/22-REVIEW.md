---
phase: 22-public-workflow-authority-reset
reviewed: 2026-08-05T00:00:00Z
depth: standard
files_reviewed: 10
files_reviewed_list:
  - agent-sdk-android/src/main/kotlin/io/github/ole/agentsdk/android/AppFunctionSdk.kt
  - agent-sdk-android/src/test/kotlin/io/github/ole/agentsdk/android/StagedWorkflowTracerTest.kt
  - agent-sdk-android/src/test/kotlin/io/github/ole/agentsdk/android/TestInvocationPlatform.kt
  - agent-sdk-android/src/test/kotlin/io/github/ole/agentsdk/android/DurableDiagnosticsInvocationTest.kt
  - agent-sdk-test-support/src/main/kotlin/io/github/ole/agentsdk/testsupport/ScriptedAppFunctionSdkClient.kt
  - agent-sdk-test-support/src/test/kotlin/io/github/ole/agentsdk/testsupport/ScriptedAppFunctionSdkClientTest.kt
  - agent-sdk-host-fixture/build.gradle.kts
  - agent-sdk-host-fixture/src/authority-forgery/kotlin/io/github/ole/agentsdk/hostfixture/UnauthorizedApiIssuerAccessConsumer.kt
  - agent-sdk-host-fixture/src/authority-forgery/kotlin/io/github/ole/agentsdk/hostfixture/UnauthorizedAndroidMinterAccessConsumer.kt
  - agent-sdk-host-fixture/src/authority-forgery/kotlin/io/github/ole/agentsdk/hostfixture/UnauthorizedArtifactAccessConsumer.kt
findings:
  critical: 0
  warning: 1
  info: 0
  total: 1
status: issues_found
---

# Phase 22: Code Review Report

**Reviewed:** 2026-08-05T00:00:00Z
**Depth:** standard
**Files Reviewed:** 10
**Status:** issues_found

## Summary

The gap-closure implementation fixes the prior authority and artifact-evidence blockers. `StagedAndroidClient` rejects an equal copied descriptor before it can call legacy selection, and `CapabilityRegistry` preserves the same identity rule for its raw-metadata witness. Scripted prepared invocations use an atomic one-shot gate; the contention regression verifies one success, all remaining unavailable outcomes, and complete final accounting. The packaged-artifact probes now compile separate sources, require failure, and assert the intended inaccessible symbol for each denial; the legal public fake remains a prerequisite.

Focused Android, scripted-client, legal-fake, negative-probe, and isolated-artifact verification tasks passed. One robustness defect remains in the concurrent test-observation surface.

## Narrative Findings (AI reviewer)

## Warnings

### WR-01: Concurrent observation lists remain unsafe for external readers

**Classification:** WARNING

**File:** `agent-sdk-test-support/src/main/kotlin/io/github/ole/agentsdk/testsupport/ScriptedAppFunctionSdkClient.kt:44-45,111`

**Issue:** Writers append to `calls` and `historyQueries` under `observationLock`, but both public properties expose their backing mutable `ArrayList`s directly. A host test that inspects or iterates either list while a concurrent invocation is recording can race with `ArrayList` mutation (including inconsistent observations or `ConcurrentModificationException`). This falls short of the phase's concurrency-safe observation-accounting contract even though the current regression reads only after every contender finishes.

**Fix:** Do not expose the mutable backing lists. Keep private synchronized state and expose lock-protected immutable snapshots, or use a concurrency-safe collection together with snapshot accessors. For example:

```kotlin
private val recordedCalls = mutableListOf<Call>()
val calls: List<Call>
    get() = synchronized(observationLock) { recordedCalls.toList() }
```

Apply the same pattern to `historyQueries` and add a regression that reads observations while contenders invoke the prepared call.

---

_Reviewed: 2026-08-05T00:00:00Z_
_Reviewer: the agent (gsd-code-reviewer)_
_Depth: standard_
