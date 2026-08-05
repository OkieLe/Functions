---
phase: 22-public-workflow-authority-reset
verified: 2026-08-05T02:10:56Z
status: gaps_found
score: 5/8 must-haves verified
behavior_unverified: 0
overrides_applied: 0
gaps:
  - truth: "Android-issued handles retain exact issued-descriptor identity through selection, preparation, and one-shot delegation."
    status: failed
    reason: "CapabilityRegistry uses a value-keyed HashMap for descriptor metadata, so an equal FunctionDescriptor.copy() is accepted as authentic authority."
    artifacts:
      - path: "agent-sdk-android/src/main/kotlin/io/github/ole/agentsdk/android/AppFunctionSdk.kt"
        issue: "record() copies descriptor metadata into HashMap and issue() looks it up by equality rather than identity."
    missing:
      - "Use an identity-keyed descriptor witness map and add an Android-path copied-descriptor rejection test."
  - truth: "Scripted test-support staged invocations preserve one-shot behavior."
    status: failed
    reason: "The private PreparedInvocation uses a non-atomic mutable Boolean and unsynchronized mutable collections; simultaneous invocations can both return the scripted success outcome."
    artifacts:
      - path: "agent-sdk-test-support/src/main/kotlin/io/github/ole/agentsdk/testsupport/ScriptedAppFunctionSdkClient.kt"
        issue: "consumed is a plain Boolean; attempts and calls are also unsynchronized."
    missing:
      - "Use AtomicBoolean/concurrency-safe accounting and add a concurrent-invocation regression test."
---

# Phase 22: Public Workflow & Authority Reset Verification Report

**Phase Goal:** SDK hosts have one public staged workflow whose authority cannot be minted or exercised outside Android-private implementation.
**Verified:** 2026-08-05T02:10:56Z
**Status:** gaps_found
**Re-verification:** No — initial verification

## Goal Achievement

### Observable Truths

| # | Truth | Status | Evidence |
| --- | --- | --- | --- |
| 1 | A host can complete discovery, selection, preparation, confirmation, invocation, and diagnostics through one documented public SDK workflow. | ✓ VERIFIED | `AppFunctionSdkClient` exposes discovery and diagnostics; `DiscoverySession → ChosenFunction → PreparedInvocation` is public, and `StagedWorkflowTracerTest` exercises discovery through one dispatch. Docs describe the same route. |
| 2 | Public host contracts are workflow-oriented with no compatibility adapters, direct-operation APIs, or migration-only guidance. | ✓ VERIFIED | Root-package interfaces exist in `DiscoveryModels.kt`, `SelectionModels.kt`, and `PreparationModels.kt`; `AppFunctionClient.kt` and `docs/sdk-v2.3-migration.md` are absent; ABI contains abstract interfaces with no staged-handle constructors. |
| 3 | An ordinary API/AAR consumer cannot mint or exercise authentic invocation authority outside Android-private implementation. | ✗ FAILED | A copied public `FunctionDescriptor` is accepted by Android-private `CapabilityRegistry.issue`, creating authentic `IssuedSelection` and a dispatch-capable prepared call. This breaks the exact-issued-descriptor authority boundary required by D-22-01. |
| 4 | Android-issued staged handles retain identity-based selection, preparation validation, stale rejection, and atomic one-shot legacy delegation. | ✗ FAILED | Preparation validation, stale rejection, and `AtomicBoolean` dispatch consumption exist, but identity selection fails: `HashMap<FunctionDescriptor, AppFunctionMetadata>` authorizes equal copied descriptors. |
| 5 | API-only public fakes, empty snapshots, and deterministic snapshot ordering are covered without an API issuer. | ✓ VERIFIED | `StagedWorkflowTest` implements local interfaces, asserts `NotIssued` for a copied descriptor in its fake, and tests empty snapshots/order; API production sources contain no issuer. |
| 6 | Consumer-facing docs keep Android helpers unsupported and explicitly fence Explorer migration to Phase 25. | ✓ VERIFIED | `sdk-release-evidence.md` and `agent-sdk-explorer-adoption.md` state the staged route, private-helper boundary, and Phase 25 scope fence; documentation test guards those terms. |
| 7 | The v2.4 API/AAR artifacts use one `sdkArtifactVersion=2.4.0` coordinate and the release aggregate executes ABI/API/Android/artifact checks. | ✓ VERIFIED | `gradle.properties`, fixture staging/POMs, nested consumer, and `releaseReadinessCheck` all use the property; the aggregate completed successfully on 2026-08-05. |
| 8 | Test-support retains scripted one-shot staged behavior. | ✗ FAILED | `ScriptedAppFunctionSdkClient` uses `var consumed = false` in `PreparedInvocation.invoke()` without an atomic compare-and-set, so concurrent callers may both pass the guard. |

**Score:** 5/8 truths verified (0 present, behavior-unverified)

### Required Artifacts

| Artifact | Expected | Status | Details |
| --- | --- | --- | --- |
| `agent-sdk-api/.../DiscoveryModels.kt` | `PackageSnapshot`, `DiscoveryOutcome`, `DiscoverySession` | ✓ VERIFIED | Substantive public models; `DiscoverySession` is wired from Android and test-support issuers. |
| `agent-sdk-api/.../SelectionModels.kt` | `SelectionOutcome`, `ChosenFunction` | ✓ VERIFIED | Interface is substantive and used in Android/test-support workflows. |
| `agent-sdk-api/.../PreparationModels.kt` | `PreparationOutcome`, `PreparedInvocation` | ✓ VERIFIED | Interface is substantive and used by private issuers. |
| `agent-sdk-api/.../InvocationModels.kt` | closed invocation transport | ✓ VERIFIED | Closed `InvocationOutcome` transport is used by prepared invocation implementations. |
| `agent-sdk-api/api/agent-sdk-api.api` | v2.4 abstract-interface ABI | ✓ VERIFIED | ABI lists `DiscoverySession`, `ChosenFunction`, and `PreparedInvocation` as public abstract interfaces, with no constructors. |
| `agent-sdk-android/.../AppFunctionSdk.kt` | Android-private authentic issuer | ✗ HOLLOW | Private issuer is wired to legacy selection/preflight/invoke, but the descriptor witness map is value-keyed, making reconstructed public data authentic. |
| `agent-sdk-test-support/.../ScriptedAppFunctionSdkClient.kt` | private scripted one-shot issuer | ✗ STUB FOR CONCURRENCY | Sequential behavior is implemented, but its plain Boolean is not a valid one-shot gate under concurrent invocation. |
| `agent-sdk-host-fixture/build.gradle.kts` | negative packaged-artifact authority proof | ⚠️ PARTIAL | Stages API JAR/AAR and runs a legal-fake plus unauthorized source, but accepts any compiler failure without asserting a separate denial for each forbidden symbol. |

### Key Link Verification

| From | To | Via | Status | Details |
| --- | --- | --- | --- | --- |
| `StagedAndroidClient` | `LegacyAndroidClient.select/validateArguments/invoke` | private interface implementations | ✗ PARTIAL | Calls are wired and invoke uses `AtomicBoolean`, but `legacy.select` accepts copied descriptors due to registry equality lookup. |
| `ScriptedAppFunctionSdkClient` | public staged outcomes | private local interface implementations | ✗ PARTIAL | Discovery/choice/preparation transitions are wired; invocation consumption is not atomic. |
| `sdkArtifactVersion` | staged JAR/AAR → fixture Maven repository → nested consumer | Gradle property and staging tasks | ✓ WIRED | All inspected paths derive `2.4.0` from the property; nested probe ran successfully. |
| legal fake + unauthorized compilation | authority-boundary proof | fixture Gradle tasks | ⚠️ PARTIAL | Legal fake compiles; unauthorized source currently emits both unresolved names, but the task asserts only nonzero exit, not both denials. |

### Data-Flow Trace (Level 4)

The staged path preserves real Android selection state: `discover` returns `DiscoveryResult.Success`, `StagedAndroidClient` delegates selection/preflight/invoke to `LegacyAndroidClient`, and invocation reaches the platform test double. The authority witness flow is nevertheless hollow for identity enforcement: `CapabilityRegistry.record()` stores metadata in a normal `HashMap`, then `issue()` retrieves it by equality.

### Behavioral Spot-Checks

| Behavior | Command | Result | Status |
| --- | --- | --- | --- |
| Aggregate ABI/API/Android/artifact release gate | `./gradlew releaseReadinessCheck` | BUILD SUCCESSFUL; unauthorized source emitted both expected unresolved references | ✓ PASS, with probe-quality warning |
| Exact issued-descriptor enforcement | Static trace of `CapabilityRegistry.record/issue` | `FunctionDescriptor.copy()` compares equal and is authorized by `HashMap` lookup | ✗ FAIL |
| Scripted one-shot under concurrent use | Static trace of `PreparedInvocation.invoke` | plain `Boolean` check/set has no atomicity or synchronization | ✗ FAIL |

### Requirements Coverage

| Requirement | Source Plan | Description | Status | Evidence |
| --- | --- | --- | --- | --- |
| SDK-01 | 22-01, 22-02 | One staged public workflow; compatibility material removed. | ✓ SATISFIED | Public workflow interfaces, tests, docs, and deletion guards are present. |
| SDK-02 | 22-01, 22-02, 22-03 | Workflow-organized public contracts with no API minting seam. | ✓ SATISFIED | API root-package interfaces/ABI have no issuer; artifact consumer compiles public fakes. |
| SDK-05 | 22-03 | Boundary checks prove consumers cannot mint authority/access internals. | ✗ BLOCKED | Copied descriptor can become authentic Android selection; the negative compiler probe is additionally too weak to prove two distinct denials. |

### Anti-Patterns Found

| File | Line | Pattern | Severity | Impact |
| --- | --- | --- | --- | --- |
| `agent-sdk-android/src/main/kotlin/io/github/ole/agentsdk/android/AppFunctionSdk.kt` | 863–880 | `HashMap` equality witness lookup | 🛑 Blocker | Reconstructed portable descriptor gains authentic authority. |
| `agent-sdk-test-support/src/main/kotlin/io/github/ole/agentsdk/testsupport/ScriptedAppFunctionSdkClient.kt` | 69–79 | plain mutable one-shot Boolean | 🛑 Blocker | Concurrent calls can produce more than one successful scripted invocation. |
| `agent-sdk-host-fixture/build.gradle.kts` | 108–123 | any nonzero compiler exit accepted | ⚠️ Warning | Regression gate can pass on unrelated compiler errors or only one intended denial. |

### Gaps Summary

The phase is not ready to proceed. Its public surface and compatibility cleanup are substantive, and the aggregate task passes, but the primary authority contract is not preserved: Android authenticates descriptor equality rather than the exact object issued by the session. This is not deferred to Phase 23: Phase 23 depends on this phase and may decompose the adapter, but Phase 22 explicitly promised to retain its existing identity/one-shot behavior while relocating the issuer.

The artifact negative probe should also be strengthened after the authority fix: compile two otherwise-valid unauthorized sources (or inspect diagnostics) and require each to fail for its corresponding forbidden API/Android-private symbol.

---

_Verified: 2026-08-05T02:10:56Z_
_Verifier: the agent (gsd-verifier)_
