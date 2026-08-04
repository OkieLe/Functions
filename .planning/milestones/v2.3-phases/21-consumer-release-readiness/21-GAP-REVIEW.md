---
phase: 21-consumer-release-readiness
reviewed: 2026-08-04T07:54:20Z
depth: standard
files_reviewed: 7
files_reviewed_list:
  - agent-sdk-host-fixture/build.gradle.kts
  - agent-sdk-host-fixture/isolated-artifact-consumer/build.gradle.kts
  - agent-sdk-host-fixture/isolated-artifact-consumer/src/test/kotlin/io/github/ole/agentsdk/isolatedconsumer/IsolatedArtifactConsumerProbeTest.kt
  - agent-sdk-api/src/test/kotlin/io/github/ole/agentsdk/api/ApiBoundaryTest.kt
  - agent-sdk-host-fixture/src/test/kotlin/io/github/ole/agentsdk/hostfixture/PublicHostFlowTest.kt
  - agent-sdk-host-fixture/src/test/kotlin/io/github/ole/agentsdk/hostfixture/ReleaseReadinessDocumentationTest.kt
  - docs/agent-sdk-explorer-adoption.md
findings:
  critical: 0
  warning: 3
  info: 0
  total: 3
status: issues_found
---

# Phase 21: Gap-Closure Code Review Report

**Reviewed:** 2026-08-04T07:54:20Z  
**Depth:** standard  
**Files Reviewed:** 7  
**Status:** issues_found

## Summary

The staged API POM currently publishes the necessary serialization and coroutine runtime entries, and the narrowed artifact, API-boundary, and documentation tests passed. The guide truthfully defers Confirmation and Invocation and preserves the no-Explorer-migration and privileged-AOSP fences. However, the new tests do not remain correct if public descriptor support becomes available, and the staged metadata has two sources of version truth with a guard that can pass while checking itself.

## Narrative Findings (AI reviewer)

## Warnings

### WR-01: Documentation contract permanently rejects a future behavior-backed workflow

**File:** `agent-sdk-host-fixture/src/test/kotlin/io/github/ole/agentsdk/hostfixture/ReleaseReadinessDocumentationTest.kt:78-81`  
**Issue:** The contract unconditionally requires Confirmation and Invocation to be `deferred/out of scope`. This contradicts the intended behavior-or-disposition rule: once an authorized provider yields a public descriptor and the fixture exercises the workflow, a `directly supported` row must be accepted. The current test makes that legitimate evidence fail the release gate instead of verifying it, so it will preserve stale deferrals and can force future owners to weaken/delete the guard.

**Fix:** Branch by disposition: retain the current prerequisite/no-link requirements for `deferred/out of scope`, and for `directly supported` parse the linked test and require the public `Discovered`, `choose`, `prepare`, immutable-confirmation, one `invoke`, and closed-outcome assertions described in the plan. Reject every other disposition for these two rows.

### WR-02: Staged POM dependencies have independent, hard-coded version ownership

**File:** `agent-sdk-host-fixture/build.gradle.kts:84-99`  
**Issue:** The API POM duplicates serialization and coroutine coordinates/versions that are owned by the API module's version catalog (`agent-sdk-api/build.gradle.kts:15-18`, `gradle/libs.versions.toml:8-9,33,35`). A dependency upgrade or a newly added API runtime dependency can leave this manually authored POM stale while local source tests still pass. Consumers then resolve a different runtime graph than the SDK was compiled and tested with.

**Fix:** Generate the staged POM dependencies from the API module's resolved/published runtime configuration (or share one typed coordinate/version source with the version catalog), and add a test that compares all API runtime dependency coordinates and versions to the generated POM rather than asserting one literal entry.

### WR-03: Serialization metadata guard can satisfy its own text search

**File:** `agent-sdk-api/src/test/kotlin/io/github/ole/agentsdk/api/ApiBoundaryTest.kt:124-130`  
**Issue:** `fixtureBuild.contains("kotlinx-serialization-core-jvm")` is not evidence that the consumer declares or resolves serialization core. That exact string is present in the consumer build solely inside `assertArtifactOnlyResolution`'s own assertion (`isolated-artifact-consumer/build.gradle.kts:42`), so the boundary test remains green if the actual dependency-resolution assertion is deleted or disconnected. This is a test reliability gap in the regression guard.

**Fix:** Assert the declaration and resolution structure directly—for example, require the `directApiArtifacts("io.github…agent-sdk-api:2.3.0")` configuration and inspect the staged POM XML/dependency graph in the test. Prefer a task-level test that fails when the direct configuration no longer resolves `kotlinx-serialization-core-jvm:1.8.1`.

---

_Reviewed: 2026-08-04T07:54:20Z_  
_Reviewer: the agent (gsd-code-reviewer)_  
_Depth: standard_
