---
phase: 18-public-contract-reset
verified: 2026-08-03T05:51:35Z
status: passed
score: 4/4 must-haves verified
behavior_unverified: 0
overrides_applied: 0
re_verification:
  previous_status: gaps_found
  previous_score: 3/4
  gaps_closed:
    - "A host can retain immutable function snapshots for presentation while only SDK-issued opaque handles authorize selection and invocation."
  gaps_remaining: []
  regressions: []
---

# Phase 18: Public Contract Reset Verification Report

**Phase Goal:** Hosts can complete an explicit, Android-free discovery-to-confirmed-invocation workflow using immutable presentation snapshots, opaque SDK authority, and closed serializable outcomes.
**Verified:** 2026-08-03T05:51:35Z
**Status:** passed
**Re-verification:** Yes — after gap closure

## Goal Achievement

### Observable Truths

| # | Truth | Status | Evidence |
| --- | --- | --- | --- |
| 1 | A host can discover one package, explicitly choose an offered function, prepare its arguments, and invoke only after the host confirms that prepared call. | ✓ VERIFIED | `PublicHostFlowTest.hostRendersImmutableConfirmationBeforeExplicitApprovalInvokes` reran from source and passed. The Android tracer `issuedDiscoveryChoiceAndPreparedConfirmationDispatchExactlyOnce` also passed; `PreparedInvocation.invoke()` remains the sole dispatch operation. |
| 2 | A host can render every discovery, selection, argument, availability, provider, staleness, and post-dispatch uncertainty outcome from serializable SDK values without interpreting exceptions. | ✓ VERIFIED | `WorkflowOutcomes.kt` and `InvocationModels.kt` expose closed, serializable result families. `StagedWorkflowTest.closedProblemsAndTerminalOutcomesCarrySafeSerializableRecoveryData` reran and passed. |
| 3 | A host can keep immutable function snapshots for display, while only opaque handles issued by the SDK can authorize a selection or invocation. | ✓ VERIFIED | `DiscoverySession`, `ChosenFunction`, and `PreparedInvocation` are sealed classes with protected constructors; issuance is `internal` through `IssuedCapabilities`. The hostile external Kotlin compilation against the API JAR failed for object-expression construction of all three types, as required. `ScriptedAppFunctionSdkClient` uses `===`; its focused test passed with `descriptor.copy()` rejected as `NotIssued`. |
| 4 | A v2.2 host developer can follow a before-and-after breaking-change guide to the v2.3 workflow without encountering ambiguous compatibility shims. | ✓ VERIFIED | `sdk-v2.3-migration.md` maps the retired direct operations to the staged public flow, explicitly states there is no compatibility shim, and documents SDK-issued lifetime. `ApiBoundaryTest.migrationGuideMapsTheRetiredDirectClientToThePublicStagedWorkflow` and `checkLegacyAbi` passed. |

**Score:** 4/4 truths verified (0 present, behavior-unverified)

### Required Artifacts

| Artifact | Expected | Status | Details |
| --- | --- | --- | --- |
| `agent-sdk-api/src/main/kotlin/io/github/ole/agentsdk/api/CapabilityModels.kt` | Non-forgeable staged authority | ✓ VERIFIED | Public sealed authority bases preserve `choose`, `prepare`, and `invoke`; no public concrete constructor or factory exists. |
| `agent-sdk-api/src/main/kotlin/io/github/ole/agentsdk/api/internal/IssuedCapabilities.kt` | SDK-owned issuance | ✓ VERIFIED | Internal callback-bound private implementations are the only minting seam; Android and test support use compiler friend access. |
| `agent-sdk-test-support/src/main/kotlin/io/github/ole/agentsdk/testsupport/ScriptedAppFunctionSdkClient.kt` | Identity-safe pure Kotlin workflow | ✓ VERIFIED | `snapshot.functions.none { it === descriptor }` rejects equal-but-distinct display copies before a choice is issued. |
| `agent-sdk-host-fixture/src/authority-forgery/kotlin/io/github/ole/agentsdk/hostfixture/ForgedAuthorityConsumer.kt` | External consumer negative proof | ✓ VERIFIED | Compiled only against `agent-sdk-api.jar` by `verifyAuthorityForgery`; all three object expressions fail with `anonymous object cannot extend a sealed class`. |
| `agent-sdk-api/api/agent-sdk-api.api` | Reviewed public ABI boundary | ✓ VERIFIED | Baseline records abstract authority classes with only synthetic sealed constructors; `:agent-sdk-api:checkLegacyAbi` passed. |
| `docs/sdk-v2.3-migration.md` | Retained display data versus issued authority guidance | ✓ VERIFIED | Documents immutable snapshots/descriptors, nonpersistable authority, copied-descriptor rejection, and no alternate dispatch route. |

### Key Link Verification

| From | To | Via | Status | Details |
| --- | --- | --- | --- | --- |
| Android and scripted clients | API issuance factories | compiler friend paths → `IssuedCapabilities` | ✓ WIRED | Both module build files grant friend access to the API JAR; production and scripted source invoke the internal issuance methods. |
| Session snapshot | selection authority | referential identity check in `choose` | ✓ WIRED | Scripted client compares each offered descriptor with `===`; the focused regression verifies an equal `copy()` returns `NotIssued`. |
| Prepared authority | Android dispatch | `IssuedCapabilities.prepared` callback → `legacy.invoke` | ✓ WIRED | `StagedAndroidClient` atomically consumes the prepared call before `legacy.invoke`; Android tracer exercised exactly-one dispatch. |
| Hostile source | released public contract | `verifyAuthorityForgery` → Kotlin compiler against API JAR | ✓ WIRED | Fixture test lifecycle depends on the expected-negative compile task and fails if hostile construction ever compiles. |

### Data-Flow Trace (Level 4)

| Artifact | Data Variable | Source | Produces Real Data | Status |
| --- | --- | --- | --- | --- |
| `StagedAndroidClient` | issued snapshot, choice, and prepared callback | Android discovery result → `CapabilityRegistry` witness → `IssuedCapabilities` | Platform-derived snapshot and private witness, not static data | ✓ FLOWING |
| `ScriptedAppFunctionSdkClient` | session snapshot descriptors | configured deterministic test descriptors → `PackageSnapshot.create` | Intentional deterministic fixture data, with identity retained in the issued snapshot | ✓ FLOWING (fixture) |

### Behavioral Spot-Checks

| Behavior | Command | Result | Status |
| --- | --- | --- | --- |
| External Kotlin cannot forge any staged authority | `./gradlew :agent-sdk-host-fixture:test :agent-sdk-api:checkLegacyAbi` | Hostile compiler emitted sealed-class errors for `DiscoverySession`, `ChosenFunction`, and `PreparedInvocation`; task/build succeeded only because rejection was expected. ABI check passed. | ✓ PASS |
| Equal copied descriptor cannot advance scripted selection | `./gradlew :agent-sdk-test-support:test --tests '...ScriptedAppFunctionSdkClientTest.choicesRequireTheirIssuedSessionAndPreparedCallsAreIndependentAndOneShot' --rerun-tasks` | Passed; the test asserts `descriptor.copy()` returns `SelectionOutcome.NotIssued`. | ✓ PASS |
| Host confirmation precedes dispatch | `./gradlew :agent-sdk-host-fixture:testDebugUnitTest --tests '...PublicHostFlowTest.hostRendersImmutableConfirmationBeforeExplicitApprovalInvokes' --rerun-tasks` | Passed; the same lifecycle reran the hostile compiler gate. | ✓ PASS |
| Issued Android stages dispatch exactly once | `./gradlew :agent-sdk-android:testDebugUnitTest --tests '...StagedWorkflowTracerTest' --rerun-tasks` | Passed: `issuedDiscoveryChoiceAndPreparedConfirmationDispatchExactlyOnce`. | ✓ PASS |
| Closed serializable outcomes and migration boundary | `./gradlew :agent-sdk-api:test --tests '...StagedWorkflowTest.closedProblemsAndTerminalOutcomesCarrySafeSerializableRecoveryData' --tests '...ApiBoundaryTest.migrationGuideMapsTheRetiredDirectClientToThePublicStagedWorkflow' --rerun-tasks` | Both named tests passed. | ✓ PASS |

### Probe Execution

Step 7c: SKIPPED — Phase 18 declares no shell probe and no `scripts/*/tests/probe-*.sh` probe exists.

### Requirements Coverage

| Requirement | Source Plan | Description | Status | Evidence |
| --- | --- | --- | --- | --- |
| API-01 | 18-01 through 18-04 | Explicit Android-free discovery → choice → preparation → confirmation → invocation | ✓ SATISFIED | Public-host confirmation test and Android issued-stage tracer both pass. |
| API-02 | 18-02 | Closed serializable renderable outcomes | ✓ SATISFIED | Focused staged-outcome serialization/recovery-data test passes. |
| API-03 | 18-06 | Immutable presentation snapshots and SDK-issued-only opaque authority | ✓ SATISFIED | Negative external Kotlin compilation rejects all three forgery attempts; scripted identity regression rejects descriptor copies; Android issuance path remains exercised. |
| API-04 | 18-00, 18-05 | v2.2-to-v2.3 migration guide with no ambiguous shim | ✓ SATISFIED | Guide boundary test and checked ABI baseline pass. |

No Phase-18 requirements are orphaned: all four roadmap IDs are claimed across the phase plans and have implementation evidence.

### Anti-Patterns Found

No blocker or warning anti-patterns were found in the Phase 18-06 implementation files. The expected-negative compiler emits sealed-inheritance errors by design; its Gradle task fails if that source ever compiles, so those diagnostics are positive boundary evidence, not debt.

### Gaps Summary

The previous API-03 blocker is closed. The public authority types are no longer externally implementable by Kotlin hosts, their concrete issuer and callbacks remain internal to the API module, and a structurally equal descriptor no longer advances the scripted selection workflow. No later-phase deferral or human verification is required.

---

_Verified: 2026-08-03T05:51:35Z_
_Verifier: the agent (gsd-verifier)_
