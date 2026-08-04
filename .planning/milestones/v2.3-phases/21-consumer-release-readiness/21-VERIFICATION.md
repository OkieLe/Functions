---
phase: 21-consumer-release-readiness
verified: 2026-08-04T07:57:09Z
status: passed
score: 11/11 must-haves verified
behavior_unverified: 0
overrides_applied: 0
re_verification:
  previous_status: gaps_found
  previous_score: 8/11
  gaps_closed:
    - "A standalone host fixture can compile and run using only the released API JAR and minified Android AAR and their public APIs."
    - "Explorer owners can assess catalog, confirmation, invocation, diagnostics, and history through checked public-only fixture scenarios."
  gaps_remaining: []
  regressions: []
---

# Phase 21: Consumer Release Readiness Verification Report

**Phase Goal:** SDK maintainers and future Explorer owners can trust the redesigned release artifact, its compatibility baseline, and the evidence supporting its Android runtime claims without migrating Explorer.
**Verified:** 2026-08-04T07:57:09Z
**Status:** passed
**Re-verification:** Yes — after gap closure Plan 21-04

## Goal Achievement

### Observable Truths

| # | Truth | Status | Evidence |
| --- | --- | --- | --- |
| 1 | Maintainers can detect unintended public API or ABI changes against the approved v2.3 baseline. | ✓ VERIFIED | Root `releaseReadinessCheck` depends on `:agent-sdk-api:checkLegacyAbi`; the aggregate passed. The checked API baseline and exact two-factory minified-AAR assertion remain wired. |
| 2 | A standalone host fixture compiles and runs using only released minified artifacts and public APIs. | ✓ VERIFIED | `stagePhase21ArtifactRepository` stages only generated API JAR/minified Android AAR. The isolated build directly resolves `agent-sdk-api:2.3.0`, receives serialization-core from its staged POM, and round-trips public `DiscoveryOutcome.Problem`; the probe passed. |
| 3 | One reliability matrix distinguishes local JVM, Robolectric, API-36 device/emulator, and privileged-AOSP evidence. | ✓ VERIFIED | `docs/sdk-release-evidence.md` supplies all claim × environment rows with controlled status vocabulary, reason, evidence, prerequisite, and disposition. The documentation contract passed. |
| 4 | Explorer owners have checked public-SDK fit evidence for catalog, confirmation, invocation, diagnostics, and history without production migration. | ✓ VERIFIED | The guide truthfully marks Catalog/Diagnostics/History with artifact-only public fixture evidence and Confirmation/Invocation as deferred because no public fixture can obtain a descriptor. Each deferral names the concrete authorized-provider prerequisite; no invalid-package test is claimed as workflow evidence. |
| 5 | Normal release verification uses `checkLegacyAbi`; baseline updates use an explicit reviewed `updateLegacyAbi` procedure. | ✓ VERIFIED | `21-WAVE-0.md` and `ApiBoundaryTest#legacyAbiBaselineHasAnExplicitReviewedUpdateProcedure` require both task names, API-diff review, and migration-guide update. |
| 6 | An isolated Gradle consumer proves generated API-JAR/minified-AAR consumption through fixture-owned staging. | ✓ VERIFIED | Nested settings resolves the fixture-owned repository; `assertArtifactOnlyResolution` restricts SDK artifacts to the two staged coordinates and verifies direct API serialization-core resolution. |
| 7 | The validation map names the phase waves, real commands, and still-unrun device/privileged evidence. | ✓ VERIFIED | `21-VALIDATION.md` retains commands and explicitly manual API-36/privileged entries; it does not promote those evidence classes. |
| 8 | The consumer boundary rejects source-project, implementation, and SDK-test-support leakage. | ✓ VERIFIED | `ApiBoundaryTest` hostile temporary-fixture cases reject SDK `project(...)`, internal-package, and test-support edges; the legitimate published-coordinate direct API fixture passes. |
| 9 | The public compatibility record has an intentional-update path requiring API-diff review and migration guidance. | ✓ VERIFIED | Checked procedure requires review of generated ABI diff and `docs/sdk-v2.3-migration.md` before `updateLegacyAbi`. |
| 10 | Outcome codes, no-replay, and diagnostics privacy/fail-open behavior remain executable release contracts. | ✓ VERIFIED | The green aggregate wires API and Android tests, including no-retry and durable-diagnostics regressions. |
| 11 | Privileged-AOSP evidence remains explicit, unrun, non-blocking deferred integration work. | ✓ VERIFIED | Every Privileged AOSP matrix row is `unrun`, `non-blocking`, with the generic authorized-image/privileged-host prerequisite and `unassigned` disposition; the documentation test enforces it. |

**Score:** 11/11 truths verified (0 present, behavior-unverified)

### Required Artifacts

| Artifact | Expected | Status | Details |
| --- | --- | --- | --- |
| `agent-sdk-api/api/agent-sdk-api.api` | Android-free ABI baseline | ✓ VERIFIED | Exists and `checkLegacyAbi` completed in the aggregate. |
| `agent-sdk-host-fixture/build.gradle.kts` | Fixture-owned artifact staging | ✓ VERIFIED | Stages only produced JAR/AAR and writes API metadata for `kotlinx-serialization-core:1.8.1` and coroutines core. |
| `isolated-artifact-consumer/build.gradle.kts` | Direct artifact-only consumer | ✓ VERIFIED | Declares direct API coordinate and validates the staged SDK set plus transitive serialization-core. |
| `IsolatedArtifactConsumerProbeTest.kt` | Public serialization and Android facade observation | ✓ VERIFIED | Uses public types only; serialization round trip and factory/disabled-history smoke passed in the nested build. |
| `PublicHostFlowTest.kt` | Honest artifact-only Explorer evidence | ✓ VERIFIED | Contains catalog invalid-package observation, diagnostics configuration, and history observation only; retired false confirmation/invocation scenario names are absent. |
| `ReleaseReadinessDocumentationTest.kt` | Enforce matrix and guide dispositions | ✓ VERIFIED | Requires rows, deferred privileged wording, five assessed flows, concrete confirmation/invocation prerequisites, and no misleading fixture links. |
| `docs/sdk-release-evidence.md` / `docs/agent-sdk-explorer-adoption.md` | Consumer release record and Explorer handoff | ✓ VERIFIED | Documentation matches the public fixture scope, excludes Explorer migration, and does not overstate privileged runtime proof. |

### Key Link Verification

| From | To | Via | Status | Details |
| --- | --- | --- | --- | --- |
| Root `releaseReadinessCheck` | ABI, API, Android, fixture, and document contracts | Gradle `dependsOn` | ✓ WIRED | Full aggregate completed successfully: 96 actionable tasks, 5 executed. |
| Staged API POM | Direct API consumer | Maven metadata → `directApiArtifacts` | ✓ WIRED | POM declares serialization-core; nested `assertArtifactOnlyResolution` resolves `kotlinx-serialization-core-jvm:1.8.1`. |
| Direct API classpath | Public serialization behavior | `Json.encodeToString` / `decodeFromString` | ✓ WIRED | `IsolatedArtifactConsumerProbeTest` round-trips `DiscoveryOutcome.Problem`, proving the runtime is usable instead of merely declared. |
| Guide Confirmation/Invocation rows | Honest public evidence disposition | `ReleaseReadinessDocumentationTest` | ✓ WIRED | Deferred rows must carry the authorized-provider public-descriptor prerequisite and cannot link invalid-package rejection. |
| Reliability matrix | Privileged-runtime boundary | documentation contract | ✓ WIRED | Tests reject a promoted or assigned privileged-AOSP row. |

### Data-Flow Trace (Level 4)

| Artifact | Data Variable | Source | Produces Real Data | Status |
| --- | --- | --- | --- | --- |
| Direct API probe | Encoded/decoded `DiscoveryOutcome.Problem` | Direct staged API coordinate → transitive serialization-core → `Json` | Yes | ✓ FLOWING |
| Android facade probe | Disabled diagnostic history | Minified staged AAR → public `AppFunctionSdk.create` → public client history | Yes | ✓ FLOWING |
| Explorer handoff | Flow disposition | Public fixture source plus documented authorized-provider limitation | Yes | ✓ FLOWING; Confirmation/Invocation are intentionally deferred, not hollow support claims. |

### Behavioral Spot-Checks

| Behavior | Command | Result | Status |
| --- | --- | --- | --- |
| Direct staged API serialization, fixture boundary, and guide contract | `./gradlew :agent-sdk-host-fixture:phase21IsolatedArtifactConsumerProbe :agent-sdk-api:test --tests 'io.github.ole.agentsdk.api.ApiBoundaryTest' :agent-sdk-host-fixture:testDebugUnitTest --tests 'io.github.ole.agentsdk.hostfixture.PublicHostFlowTest' --tests 'io.github.ole.agentsdk.hostfixture.ReleaseReadinessDocumentationTest'` | BUILD SUCCESSFUL; direct probe's resolution assertion and serialization test passed. | ✓ PASS |
| Complete Phase 21 release gate | `./gradlew releaseReadinessCheck` | BUILD SUCCESSFUL; 96 actionable tasks, 5 executed. | ✓ PASS |

### Probe Execution

| Probe | Command | Result | Status |
| --- | --- | --- | --- |
| Isolated artifact consumer | `./gradlew :agent-sdk-host-fixture:phase21IsolatedArtifactConsumerProbe` | Nested API-36 Robolectric build succeeded; it ran direct API serialization plus minified-AAR public factory smoke. | PASS |

### Requirements Coverage

| Requirement | Source Plans | Description | Status | Evidence |
| --- | --- | --- | --- |
| REL-01 | 21-00, 21-02 | Detect unintended public API/ABI change. | ✓ SATISFIED | ABI baseline, reviewed update procedure, minified-AAR facade assertion, and passing aggregate. |
| REL-02 | 21-00, 21-01, 21-04 | Standalone host compiles/runs only released minified artifact/public APIs. | ✓ SATISFIED | Direct staged API serializes/deserializes a public type with transitive metadata; staged AAR factory test also passes; hostile leakage guards remain green. |
| REL-03 | 21-00, 21-03 | Distinguish local/Robolectric/API-36/privileged runtime evidence. | ✓ SATISFIED | Complete checked matrix preserves device and privileged rows as separate unrun evidence. |
| REL-04 | 21-00, 21-03, 21-04 | Assess five Explorer flows without production migration. | ✓ SATISFIED | Three public fixture-backed flows plus two enforceably deferred rows with a concrete prerequisite; guide excludes production migration and SDK Explorer dependency. |

### Anti-Patterns Found

| File | Line | Pattern | Severity | Impact |
| --- | --- | --- | --- | --- |
| Phase implementation/docs | — | No unreferenced `TBD`, `FIXME`, `XXX`, placeholder, empty user-visible implementation, or hardcoded empty-data stub found. | ℹ️ Info | No blocker. |
| `21-GAP-REVIEW.md` WR-01 | documentation test | Future directly-supported confirmation/invocation branch is not yet accepted by the contract. | ⚠️ Warning, non-blocking | Does not invalidate today's truthful deferred disposition; future descriptor support must extend the test/guide together. |
| `21-GAP-REVIEW.md` WR-02/WR-03 | staging metadata / test guard | Versions are duplicated and one static assertion is weak. | ⚠️ Warning, non-blocking | The current staged POM, direct Maven resolution, and actual public serialization test prove the present release claim. Strengthen maintenance guards on a future publication-hardening change. |

### Privileged Runtime Evidence

No privileged AOSP execution was performed. This is correctly outside the Phase 21 pass condition: the release matrix identifies it as explicit, unrun, non-blocking, unassigned deferred integration work with its authorized-image/privileged-host prerequisite. It is neither silently promoted from Robolectric nor assigned to a production Explorer migration.

### Gaps Summary

The two prior blockers are closed. The release artifact is independently consumed through its direct API coordinate with required serialization metadata and a real serialization round trip, and the Explorer guide no longer represents invalid-package rejection as confirmation or invocation evidence. Existing code-review warnings concern future-proofing of the guards, not a false current release claim; they are recorded above and do not block the phase goal.

---

_Verified: 2026-08-04T07:57:09Z_
_Verifier: the agent (gsd-verifier)_
