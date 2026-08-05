---
phase: 22-public-workflow-authority-reset
reviewed: 2026-08-05T00:00:00Z
depth: standard
files_reviewed: 23
files_reviewed_list:
  - agent-sdk-android/src/main/kotlin/io/github/ole/agentsdk/android/AppFunctionSdk.kt
  - agent-sdk-android/src/test/kotlin/io/github/ole/agentsdk/android/ApiCompatibilityTest.kt
  - agent-sdk-api/api/agent-sdk-api.api
  - agent-sdk-api/src/main/kotlin/io/github/ole/agentsdk/api/DiscoveryModels.kt
  - agent-sdk-api/src/main/kotlin/io/github/ole/agentsdk/api/PreparationModels.kt
  - agent-sdk-api/src/main/kotlin/io/github/ole/agentsdk/api/SelectionModels.kt
  - agent-sdk-api/src/test/kotlin/io/github/ole/agentsdk/api/ApiBoundaryTest.kt
  - agent-sdk-api/src/test/kotlin/io/github/ole/agentsdk/api/DiscoveryModelsTest.kt
  - agent-sdk-api/src/test/kotlin/io/github/ole/agentsdk/api/DiscoveryWitnessAbiTest.kt
  - agent-sdk-api/src/test/kotlin/io/github/ole/agentsdk/api/StagedWorkflowTest.kt
  - agent-sdk-host-fixture/build.gradle.kts
  - agent-sdk-host-fixture/isolated-artifact-consumer/build.gradle.kts
  - agent-sdk-host-fixture/isolated-artifact-consumer/settings.gradle.kts
  - agent-sdk-host-fixture/src/authority-forgery/kotlin/io/github/ole/agentsdk/hostfixture/ForgedAuthorityConsumer.kt
  - agent-sdk-host-fixture/src/authority-forgery/kotlin/io/github/ole/agentsdk/hostfixture/UnauthorizedArtifactAccessConsumer.kt
  - agent-sdk-host-fixture/src/test/kotlin/io/github/ole/agentsdk/hostfixture/ReleaseReadinessDocumentationTest.kt
  - agent-sdk-test-support/src/main/kotlin/io/github/ole/agentsdk/testsupport/ScriptedAppFunctionSdkClient.kt
  - agent-sdk-test-support/src/test/kotlin/io/github/ole/agentsdk/testsupport/ScriptedAppFunctionSdkClientTest.kt
  - build.gradle.kts
  - docs/agent-sdk-explorer-adoption.md
  - docs/sdk-release-evidence.md
  - gradle.properties
  - settings.gradle.kts
findings:
  critical: 2
  warning: 1
  info: 0
  total: 3
status: issues_found
---

# Phase 22: Code Review Report

**Reviewed:** 2026-08-05T00:00:00Z
**Depth:** standard
**Files Reviewed:** 23
**Status:** issues_found

## Summary

The public-interface/ABI reset and artifact-only wiring compile, and the focused Gradle suite completed successfully. However, the Android issuer no longer enforces the required descriptor *instance* identity, and the scripted issuer can issue more than one successful invocation under concurrent calls. The negative artifact probe also accepts any compiler failure, so it can pass without proving both intended denials.

## Narrative Findings (AI reviewer)

## Critical Issues

### CR-01: Android session accepts copied descriptors as authentic selections

**File:** `agent-sdk-android/src/main/kotlin/io/github/ole/agentsdk/android/AppFunctionSdk.kt:870-881`

**Issue:** `CapabilityRegistry.record` copies metadata into a value-keyed `HashMap`, and `issue` retrieves it with `witness.metadata[descriptor]`. `FunctionDescriptor` is a data class, so a caller can pass `session.snapshot.functions.first().copy()` and receive the same raw metadata and an `IssuedSelection`. This contradicts Phase 22's opaque, exact-issued-descriptor selection contract; the public session can no longer distinguish its issued object from a reconstructed portable value.

**Fix:** Retain descriptor witnesses in an `IdentityHashMap<FunctionDescriptor, AppFunctionMetadata>` and populate it only from the exact descriptor instances in `snapshot.functions` (matching raw entries by identity). Use that identity map in `issue`, and add an Android-path regression asserting that a copied descriptor returns `SelectionOutcome.NotIssued` and never reaches `legacy.select`/dispatch.

### CR-02: Scripted prepared invocations are not one-shot under concurrent use

**File:** `agent-sdk-test-support/src/main/kotlin/io/github/ole/agentsdk/testsupport/ScriptedAppFunctionSdkClient.kt:69-79`

**Issue:** The private issuer uses a plain mutable `Boolean` for `consumed`. Concurrent callers can both observe `false`, then both set it to `true` and return the scripted success outcome. This violates the phase's promised one-shot staged behavior and makes test-support unable to safely model the Android authority boundary. `attempts` and `calls` are also mutated concurrently without synchronization.

**Fix:** Replace `consumed` with `AtomicBoolean` and gate the successful path with `compareAndSet(false, true)`. Make recorded calls/attempt counts concurrency-safe (for example, synchronize their update/read paths or use concurrent collections), then add a multi-threaded/coroutine test proving exactly one success and one or more `PREPARED_CALL_UNAVAILABLE` outcomes.

## Warnings

### WR-01: Unauthorized-artifact probe passes for unrelated compilation failures

**File:** `agent-sdk-host-fixture/build.gradle.kts:108-123`

**Issue:** The task is successful whenever the compiler returns any non-zero exit code. It neither verifies that diagnostics name both `StagedWorkflowIssuer` and `StagedAndroidClient` nor isolates the two attempted access paths. A broken Kotlin compiler/classpath, syntax error, or only one missing symbol would therefore be reported as proof that both authority boundaries are inaccessible.

**Fix:** Compile separate otherwise-valid sources for the API issuer and Android minter (or inspect compiler output), require each compilation to fail, and assert its diagnostic references the corresponding symbol. Keep the legal fake compilation as a control in the same task chain.

---

_Reviewed: 2026-08-05T00:00:00Z_
_Reviewer: the agent (gsd-code-reviewer)_
_Depth: standard_
