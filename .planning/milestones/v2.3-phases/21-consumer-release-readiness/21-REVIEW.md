---
phase: 21-consumer-release-readiness
reviewed: 2026-08-04T07:27:56Z
depth: standard
files_reviewed: 15
files_reviewed_list:
  - settings.gradle.kts
  - build.gradle.kts
  - agent-sdk-host-fixture/build.gradle.kts
  - agent-sdk-host-fixture/isolated-artifact-consumer/build.gradle.kts
  - agent-sdk-host-fixture/isolated-artifact-consumer/src/test/kotlin/io/github/ole/agentsdk/isolatedconsumer/IsolatedArtifactConsumerProbeTest.kt
  - agent-sdk-host-fixture/src/test/kotlin/io/github/ole/agentsdk/hostfixture/PublicHostFlowTest.kt
  - agent-sdk-host-fixture/src/test/kotlin/io/github/ole/agentsdk/hostfixture/ReleasedArtifactSmokeTest.kt
  - agent-sdk-host-fixture/src/test/kotlin/io/github/ole/agentsdk/hostfixture/ReleaseReadinessDocumentationTest.kt
  - agent-sdk-api/api/agent-sdk-api.api
  - agent-sdk-api/src/test/kotlin/io/github/ole/agentsdk/api/ApiBoundaryTest.kt
  - agent-sdk-android/src/test/kotlin/io/github/ole/agentsdk/android/AndroidSdkAbiTest.kt
  - agent-sdk-android/src/test/kotlin/io/github/ole/agentsdk/android/AndroidInvocationNoRetryTest.kt
  - agent-sdk-android/src/test/kotlin/io/github/ole/agentsdk/android/DurableDiagnosticsInvocationTest.kt
  - docs/sdk-release-evidence.md
  - docs/agent-sdk-explorer-adoption.md
findings:
  critical: 0
  warning: 2
  info: 0
  total: 2
status: issues_found
---

# Phase 21: Code Review Report

**Reviewed:** 2026-08-04T07:27:56Z  
**Depth:** standard  
**Files Reviewed:** 15  
**Status:** issues_found

## Summary

The staged nested build resolves and runs from the generated API JAR/AAR, and the selected Phase 21 Gradle checks completed successfully. However, the release guide overstates the runtime paths exercised by its fixture, and the staged API module is not consumable as a standalone Maven artifact because its POM omits required public runtime dependencies.

## Narrative Findings (AI reviewer)

## Warnings

### WR-01: Explorer-guide confirmation and invocation evidence is not exercised

**File:** `/Users/lxing/Projects/Functions/agent-sdk-host-fixture/src/test/kotlin/io/github/ole/agentsdk/hostfixture/PublicHostFlowTest.kt:31-42`  
**Issue:** `confirmationChooseAndPrepareScenario` and `invocationOneShotScenario` both only call `discover("not a package")` and assert `INVALID_PACKAGE`. Neither obtains a `DiscoverySession`, calls `choose`/`prepare`, or invokes a `PreparedInvocation`. Nevertheless, the guide calls these the five “checked public fixture flows” and describes Confirmation and Invocation as supported at [docs/agent-sdk-explorer-adoption.md](/Users/lxing/Projects/Functions/docs/agent-sdk-explorer-adoption.md:10) and [line 11](/Users/lxing/Projects/Functions/docs/agent-sdk-explorer-adoption.md:11). This produces false release evidence for the two highest-risk host paths; the documentation contract only checks method names, so it cannot detect the mismatch.

**Fix:** Either add an artifact-only integration environment that discovers a real descriptor and completes `choose → prepare → invoke`, then assert the resulting public outcomes, or mark Confirmation and Invocation as deferred/not exercised in the guide and change `ReleaseReadinessDocumentationTest` to enforce that qualified disposition. Do not present invalid-package rejection as confirmation or invocation coverage.

### WR-02: Staged API artifact POM drops its serialization runtime dependency

**File:** `/Users/lxing/Projects/Functions/agent-sdk-host-fixture/build.gradle.kts:82`  
**Issue:** The staged `agent-sdk-api` POM is written with an empty dependency body, while the API JAR exposes and generates `kotlinx.serialization` types (for example the public `*$$serializer` classes in `agent-sdk-api.api`) and the API module declares `kotlinx.serialization.core`. The isolated probe only consumes the Android AAR, whose hand-written POM happens to pull `kotlinx-serialization-json` transitively; it never validates direct consumption of `io.github.ole.agentsdk:agent-sdk-api:2.3.0`. A direct consumer can therefore resolve a nominally released API coordinate without the runtime it requires.

**Fix:** Generate/publish POM metadata from the actual module publication, or add the API module's runtime dependencies (at minimum `org.jetbrains.kotlinx:kotlinx-serialization-core:1.8.1`) to its staged POM. Add a separate nested direct-API consumer probe that calls a serialization-backed public API, so missing metadata fails the release gate.

---

_Reviewed: 2026-08-04T07:27:56Z_  
_Reviewer: the agent (gsd-code-reviewer)_  
_Depth: standard_
