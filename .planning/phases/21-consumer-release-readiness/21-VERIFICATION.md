---
phase: 21-consumer-release-readiness
verified: 2026-08-04T07:32:08Z
status: gaps_found
score: 8/11 must-haves verified
behavior_unverified: 0
overrides_applied: 0
gaps:
  - truth: "A standalone host fixture can compile and run using only the released API JAR and minified Android AAR and their public APIs."
    status: failed
    reason: "The staged agent-sdk-api POM contains no dependencies, although the public API ABI exposes kotlinx.serialization-generated types and the API module declares kotlinx-serialization-core. The sole independent probe consumes agent-sdk-android, whose hand-written POM masks this metadata omission; no direct API-artifact consumer is exercised."
    artifacts:
      - path: "agent-sdk-host-fixture/build.gradle.kts"
        issue: "stagePhase21ArtifactRepository writes an empty agent-sdk-api POM."
      - path: "agent-sdk-host-fixture/isolated-artifact-consumer/build.gradle.kts"
        issue: "The independent fixture declares only agent-sdk-android, not a direct API-coordinate consumer."
    missing:
      - "Publish/generate complete API artifact dependency metadata, including the serialization runtime required by its public types."
      - "Add a direct staged agent-sdk-api consumer probe that executes a serialization-backed public API."
  - truth: "Explorer owners can assess catalog, confirmation, invocation, diagnostics, and history through checked public-only fixture scenarios."
    status: failed
    reason: "The claimed confirmation and invocation scenarios only call discover(\"not a package\") and observe INVALID_PACKAGE. They never receive a DiscoverySession or call choose, prepare, or PreparedInvocation.invoke, so the guide's two flow dispositions are not backed by the named tests."
    artifacts:
      - path: "agent-sdk-host-fixture/src/test/kotlin/io/github/ole/agentsdk/hostfixture/PublicHostFlowTest.kt"
        issue: "confirmationChooseAndPrepareScenario and invocationOneShotScenario are invalid-package rejection checks rather than their advertised workflows."
      - path: "docs/agent-sdk-explorer-adoption.md"
        issue: "Confirmation and Invocation are presented as checked public fixture flows despite no such exercise."
      - path: "agent-sdk-host-fixture/src/test/kotlin/io/github/ole/agentsdk/hostfixture/ReleaseReadinessDocumentationTest.kt"
        issue: "The contract verifies scenario names and links only; it does not verify that the methods perform the documented flow."
    missing:
      - "Exercise artifact-only discovery success, choose, prepare, explicit confirmation, and one-shot invoke with closed public outcomes; or qualify the guide and its contract as deferred/not exercised."
---

# Phase 21: Consumer Release Readiness Verification Report

**Phase Goal:** SDK maintainers and future Explorer owners can trust the redesigned release artifact, its compatibility baseline, and the evidence supporting its Android runtime claims without migrating Explorer.
**Verified:** 2026-08-04T07:32:08Z
**Status:** gaps_found
**Re-verification:** No — initial verification

## Goal Achievement

### Observable Truths

| # | Truth | Status | Evidence |
| --- | --- | --- | --- |
| 1 | Maintainers can detect unintended public API or ABI changes against the approved v2.3 baseline. | ✓ VERIFIED | `releaseReadinessCheck` depends on `:agent-sdk-api:checkLegacyAbi`; `AndroidSdkAbiTest` extracts the minified release AAR and asserts exactly two public `AppFunctionSdk.create` factories. Aggregate exited 0. |
| 2 | A standalone host fixture compiles and runs using only released minified artifacts and public APIs. | ✗ FAILED | The Android-AAR path compiles, but the staged API-JAR POM is empty and no direct API-coordinate consumer is tested. Its serialization dependency is therefore not released as artifact metadata. |
| 3 | One reliability matrix distinguishes local JVM, Robolectric, API-36 device/emulator, and privileged-AOSP evidence. | ✓ VERIFIED | `docs/sdk-release-evidence.md` has four concrete claim sections with all four environments, a permitted status, reason, evidence, prerequisite, and owner/disposition. |
| 4 | Explorer owners have checked public-SDK fit evidence for catalog, confirmation, invocation, diagnostics, and history without production migration. | ✗ FAILED | The guide links five named tests, but its confirmation and invocation methods only exercise invalid-package discovery—not choose → prepare → invoke. |
| 5 | Normal release verification uses `checkLegacyAbi`; baseline updates use an explicit reviewed `updateLegacyAbi` procedure. | ✓ VERIFIED | Root gate uses `:agent-sdk-api:checkLegacyAbi`; `21-WAVE-0.md` and `ApiBoundaryTest#legacyAbiBaselineHasAnExplicitReviewedUpdateProcedure` name both commands, reviewed diff, and migration guide. |
| 6 | An isolated Gradle consumer proves generated API-JAR/minified-AAR consumption through fixture-owned staging. | ✗ FAILED | The nested build resolves generated coordinates, but the staged direct API artifact has incomplete metadata and is not independently consumed. |
| 7 | The validation map names the phase waves, real commands, and still-unrun device/privileged evidence. | ✓ VERIFIED | `21-VALIDATION.md` names Plans 21-00…21-03, the aggregate command, API-36 manual evidence, and unrun privileged-AOSP evidence. |
| 8 | The consumer boundary rejects source-project, implementation, and SDK-test-support leakage. | ✓ VERIFIED | `ApiBoundaryTest` includes hostile dependency/import fixtures; the fixture build uses released coordinates, while its nested build's `assertArtifactOnlyResolution` checks the two staged SDK modules. Aggregate exited 0. |
| 9 | The public compatibility record has an intentional-update path requiring API-diff review and migration guidance. | ✓ VERIFIED | Checked procedure in `21-WAVE-0.md` requires reviewing the generated diff and updating `docs/sdk-v2.3-migration.md` before `updateLegacyAbi`. |
| 10 | Outcome codes, no-replay, and diagnostics privacy/fail-open behavior remain executable release contracts. | ✓ VERIFIED | Root aggregate wires API and Android test tasks, including `AndroidInvocationNoRetryTest` and `DurableDiagnosticsInvocationTest`; aggregate exited 0. |
| 11 | Privileged-AOSP evidence remains explicit, unrun, non-blocking deferred integration work. | ✓ VERIFIED | Every privileged-AOSP matrix row is `unrun`, names the authorized-image/privileged-host prerequisite, and is unassigned; `ReleaseReadinessDocumentationTest` enforces these fields. |

**Score:** 8/11 truths verified (0 present, behavior-unverified)

### Required Artifacts

| Artifact | Expected | Status | Details |
| --- | --- | --- | --- |
| `agent-sdk-api/api/agent-sdk-api.api` | Checked Android-free ABI baseline | ✓ VERIFIED | Exists and is exercised by `checkLegacyAbi`. |
| `agent-sdk-android/src/test/kotlin/io/github/ole/agentsdk/android/AndroidSdkAbiTest.kt` | Release-AAR facade guard | ✓ VERIFIED | Extracts `classes.jar` and checks the two factories. |
| `agent-sdk-host-fixture/build.gradle.kts` | Release artifact staging and fixture classpath | ⚠️ HOLLOW | Stages the real JAR/AAR and is wired, but writes an empty API POM. |
| `agent-sdk-host-fixture/isolated-artifact-consumer/build.gradle.kts` | Independent artifact-only consumer | ⚠️ PARTIAL | Uses only released Android coordinates but does not directly consume/test the staged API coordinate. |
| `agent-sdk-host-fixture/src/test/kotlin/io/github/ole/agentsdk/hostfixture/PublicHostFlowTest.kt` | Five public Explorer-fit scenarios | ✗ STUB FOR TWO FLOWS | Confirmation and invocation scenario names exist, but their implementations use only invalid-package discovery. |
| `docs/sdk-release-evidence.md` | Claim × environment matrix | ✓ VERIFIED | Complete, version-controlled, and documentation-tested. |
| `docs/agent-sdk-explorer-adoption.md` | Fixture-backed future Explorer handoff | ⚠️ MISLEADING | Correctly excludes production migration, but overstates the two unexercised workflows. |

### Key Link Verification

| From | To | Via | Status | Details |
| --- | --- | --- | --- | --- |
| Root `releaseReadinessCheck` | ABI, Android semantic, fixture, documentation checks | Gradle `dependsOn` | ✓ WIRED | All owners are dependencies; the executed aggregate exited 0. |
| API baseline | Normal compatibility gate | `:agent-sdk-api:checkLegacyAbi` | ✓ WIRED | Gate completed successfully. |
| Release AAR | Android facade verification | `AndroidSdkAbiTest` archive extraction + `javap` | ✓ WIRED | Test is included in Android unit-test task. |
| Fixture staging | Nested isolated consumer | `stagePhase21ArtifactRepository` → `phase21IsolatedArtifactConsumerProbe` | ⚠️ PARTIAL | AAR consumer works, but API POM metadata/direct consumption is incomplete. |
| Adoption guide flows | Public fixture scenarios | named Markdown links | ✗ NOT_WIRED TO DESCRIBED BEHAVIOR | The documentation test validates names, not choose/prepare/invoke execution. |

### Data-Flow Trace (Level 4)

| Artifact | Data Variable | Source | Produces Real Data | Status |
| --- | --- | --- | --- | --- |
| `PublicHostFlowTest` | `outcome` | `client.discover("not a package")` | Only deterministic invalid-package problem | ✗ HOLLOW for confirmation/invocation |
| `IsolatedArtifactConsumerProbeTest` | `history` | staged Android AAR client | Default empty disabled history | ✓ FLOWING for construction/history smoke only |

### Behavioral Spot-Checks

| Behavior | Command | Result | Status |
| --- | --- | --- | --- |
| Aggregate ABI, facade, semantics, artifact, and document gate | `./gradlew releaseReadinessCheck` | Exit 0; 96 actionable tasks, 4 executed | ✓ PASS |
| Confirmation/invocation scenario behavior | Static trace of named methods | No `choose`, `prepare`, or `invoke` call; only `discover("not a package")` | ✗ FAIL |
| Direct staged API metadata | Inspect staged `agent-sdk-api-2.3.0.pom` | POM has no `<dependencies>`; API module declares serialization core and publishes serializer ABI types | ✗ FAIL |

### Probe Execution

| Probe | Command | Result | Status |
| --- | --- | --- | --- |
| Isolated artifact consumer | `./gradlew :agent-sdk-host-fixture:phase21IsolatedArtifactConsumerProbe` (run by aggregate) | Nested API-36 Robolectric build exited 0 | PASS, limited to Android-AAR route |

### Requirements Coverage

| Requirement | Source Plan | Description | Status | Evidence |
| --- | --- | --- | --- |
| REL-01 | 21-00, 21-02 | Detect unintended public API/ABI change. | ✓ SATISFIED | Checked ABI baseline, reviewed-update procedure, minified AAR two-factory test, and green aggregate. |
| REL-02 | 21-00, 21-01 | Standalone host compiles/runs only released minified artifact/public APIs. | ✗ BLOCKED | The successful AAR route masks an incomplete staged API artifact POM; direct API consumption is absent. |
| REL-03 | 21-00, 21-03 | Distinguish local/Robolectric/API-36/privileged runtime evidence. | ✓ SATISFIED | Structured matrix and enforcement test keep device/privileged evidence visibly unrun. |
| REL-04 | 21-00, 21-03 | Assess five Explorer flows without production migration. | ✗ BLOCKED | Confirmation and invocation evidence does not exercise its claimed public workflows. |

### Anti-Patterns Found

| File | Line | Pattern | Severity | Impact |
| --- | --- | --- | --- | --- |
| `PublicHostFlowTest.kt` | 32–44 | Scenario-name-only coverage / invalid-package substitute | 🛑 Blocker | Falsely represents confirmation and invocation evidence. |
| `agent-sdk-host-fixture/build.gradle.kts` | 82 | Empty direct API release POM | 🛑 Blocker | Artifact-only direct API consumer lacks required dependency metadata. |
| Phase-modified files | — | `TBD`/`FIXME`/`XXX`/placeholder markers | ℹ️ None | No unreferenced debt-marker blocker found. |

### Gaps Summary

The green aggregate proves that the selected tests and documentation-name contracts are wired, but it does not prove the two release claims that matter most here. The artifact route is only complete for the Android AAR's transitive path; the separately staged API JAR has an empty POM despite public serialization ABI. Separately, the adoption guide equates invalid-package rejection with confirmation and invocation coverage. Neither issue is assigned to a later milestone phase, so neither is deferred.

---

_Verified: 2026-08-04T07:32:08Z_
_Verifier: the agent (gsd-verifier)_
