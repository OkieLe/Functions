---
phase: 22-public-workflow-authority-reset
verified: 2026-08-05T02:37:04Z
status: gaps_found
score: 7/8 must-haves verified
behavior_unverified: 0
overrides_applied: 0
re_verification:
  previous_status: gaps_found
  previous_score: 5/8
  gaps_closed:
    - "Android-issued handles retain exact issued-descriptor identity through selection, preparation, and one-shot delegation."
    - "Scripted test-support staged invocations preserve one-shot behavior under concurrent use."
    - "Packaged API issuer and Android minter denials name their independently forbidden symbols while legal public fakes compile."
  gaps_remaining:
    - "The v2.4 release aggregate cannot complete because live API boundary tests still assert retired v2.3/Phase-21 fixture identifiers."
  regressions: []
gaps:
  - truth: "The v2.4 release readiness gate checks ABI, API/Android tests, and the artifact-only consumer probe."
    status: failed
    reason: "The gate depends on :agent-sdk-api:test, which currently fails two live ApiBoundaryTest cases that require retired 2.3.0 and stagePhase21ArtifactRepository strings rather than the Phase 22 sdkArtifactVersion/staging names."
    artifacts:
      - path: "agent-sdk-api/src/test/kotlin/io/github/ole/agentsdk/api/ApiBoundaryTest.kt"
        issue: "Lines 129, 141, 156, and 158 still encode v2.3/Phase-21 expectations; focused execution reports failures at lines 129 and 159."
    missing:
      - "Update the stale fixture assertions to validate the single sdkArtifactVersion=2.4.0 property and stagePhase22ArtifactRepository, then run :agent-sdk-api:test and releaseReadinessCheck."
---

# Phase 22: Public Workflow & Authority Reset Verification Report

**Phase Goal:** SDK hosts have one public staged workflow whose authority cannot be minted or exercised outside Android-private implementation.
**Verified:** 2026-08-05T02:37:04Z
**Status:** gaps_found
**Re-verification:** Yes — after gap closure

## Goal Achievement

### Observable Truths

| # | Truth | Status | Evidence |
| --- | --- | --- | --- |
| 1 | A host can complete discovery, selection, preparation, confirmation, invocation, and diagnostics through one documented public SDK workflow. | ✓ VERIFIED | `AppFunctionSdkClient` exposes discovery and diagnostics only; `DiscoverySession → ChosenFunction → PreparedInvocation` exposes each next stage. `StagedWorkflowTracerTest` exercises discovery through one dispatch, and both release documents describe the same ordered workflow. |
| 2 | Public contracts are organized around the staged workflow with no compatibility adapters, direct-operation API, or migration-only guidance. | ✓ VERIFIED | Root-package interface declarations are substantive in `DiscoveryModels.kt`, `SelectionModels.kt`, and `PreparationModels.kt`; `AppFunctionClient.kt` and `docs/sdk-v2.3-migration.md` are absent. `ApiBoundaryTest.publicFacadeExposesOnlyTheStagedDiscoveryToDiagnosticsRoute` guards the removals. |
| 3 | An ordinary API/AAR consumer cannot mint invocation authority, invoke Android implementation internals, or depend on unsupported implementation visibility. | ✓ VERIFIED | Public API has interfaces, not an issuer. The legal fake compiles from the staged API JAR; separate packaged probes reject `StagedWorkflowIssuer` and `StagedAndroidClient`, each requiring the corresponding diagnostic symbol. The isolated artifact consumer resolves only the staged API JAR and Android AAR. |
| 4 | Android selection accepts only the exact descriptor issued in its snapshot; an equal copy is rejected before legacy selection or dispatch. | ✓ VERIFIED | `StagedAndroidClient.choose` first checks `===`; `CapabilityRegistry` stores descriptor witnesses in `IdentityHashMap`. Fresh named regression `copiedSnapshotDescriptorIsRejectedBeforeLegacySelectionOrDispatch` passed. |
| 5 | A scripted prepared invocation yields exactly one configured concurrent success and `PREPARED_CALL_UNAVAILABLE` for every remaining contender, with accurate final accounting. | ✓ VERIFIED | `AtomicBoolean.compareAndSet(false, true)` gates invocation; attempts/call writes use `observationLock`. Fresh named contention regression passed with one success, eleven unavailable outcomes, and twelve final attempts/calls. |
| 6 | Consumer-facing release documents preserve the Android-private boundary and keep Explorer migration in Phase 25. | ✓ VERIFIED | `sdk-release-evidence.md` and `agent-sdk-explorer-adoption.md` name the staged route, unsupported Android helpers, same-client diagnostics, and the Phase 25 fence. Documentation guard covers the required/forbidden wording. |
| 7 | The v2.4 release readiness gate checks ABI, API/Android tests, and artifact-only consumer validation. | ✗ FAILED | `releaseReadinessCheck` correctly depends on all required gates, but its mandatory `:agent-sdk-api:test` fails two stale Phase-21 fixture assertions. Therefore the aggregate cannot currently complete. |
| 8 | Packaged probes independently deny the removed API issuer and Android-private minter while legal public fakes compile. | ✓ VERIFIED | `phase22VerifyLegalPublicFakes`, `phase22VerifyUnauthorizedApiIssuerAccess`, and `phase22VerifyUnauthorizedAndroidMinterAccess` all completed successfully. The two negative tasks separately require nonzero compiler exit and diagnostics containing their intended symbol. |

**Score:** 7/8 truths verified (0 present, behavior-unverified)

### Required Artifacts

| Artifact | Expected | Status | Details |
| --- | --- | --- | --- |
| `agent-sdk-api/.../{Discovery,Selection,Preparation,Invocation}Models.kt` | Public staged contracts | ✓ VERIFIED | Substantive root-package interfaces and closed transport; Android-free and no public constructors/issuers. |
| `agent-sdk-android/.../AppFunctionSdk.kt` | Private authentic issuer with identity witnesses | ✓ VERIFIED | Identity checks occur at both session selection and registry metadata lookup; private legacy delegation remains wired. |
| `agent-sdk-test-support/.../ScriptedAppFunctionSdkClient.kt` | Atomic scripted one-shot model | ✓ VERIFIED | CAS gate and lock-protected final attempt/call accounting; named concurrency test passes. |
| `agent-sdk-host-fixture/build.gradle.kts` | Separate artifact compiler proofs | ✓ VERIFIED | Legal fake is a prerequisite; API-issuer and Android-minter compiler tasks have separate source/classpaths/diagnostic assertions. |
| `agent-sdk-api/.../ApiBoundaryTest.kt` | v2.4 fixture boundary guards | ✗ STUB/STALE | Two active assertions still require `2.3.0` and `stagePhase21ArtifactRepository`, contradicting actual Phase-22 property-driven staging. |

### Key Link Verification

| From | To | Via | Status | Details |
| --- | --- | --- | --- | --- |
| Snapshot descriptor instance | `CapabilityRegistry` → `StagedAndroidClient.choose` → `LegacyAndroidClient.select` | Reference identity | ✓ WIRED | Equal copies fail before `legacy.select`; issued instance proceeds to preflight/dispatch. |
| Scripted `PreparedInvocation` | Terminal outcome and observations | CAS plus `observationLock` | ✓ WIRED | Exactly one contender owns configured outcome; every contender produces final invocation accounting. |
| Staged API JAR / Android AAR | Two unauthorized compiler probes | Separate sources and named diagnostics | ✓ WIRED | Both probes execute successfully from packaged artifacts only. |
| `releaseReadinessCheck` | ABI/API/Android/artifact gates | Gradle `dependsOn` | ✗ BLOCKED | API suite gate is live but failing due to stale v2.3 assertions. |

### Data-Flow Trace (Level 4)

The Android discovery client records raw metadata against the exact snapshot descriptor instances. The public session returns that snapshot, `choose` rejects any non-identical descriptor, and an authentic choice retains the private selection through preflight to `legacy.invoke`. The scripted fake has no Android data source or dispatch path; it returns only configured closed outcomes.

### Behavioral Spot-Checks

| Behavior | Command | Result | Status |
| --- | --- | --- | --- |
| Exact descriptor authority | `./gradlew :agent-sdk-android:testDebugUnitTest --tests '...StagedWorkflowTracerTest.copiedSnapshotDescriptorIsRejectedBeforeLegacySelectionOrDispatch' --rerun-tasks` | BUILD SUCCESSFUL | ✓ PASS |
| Concurrent scripted one-shot | `./gradlew :agent-sdk-test-support:test --tests '...ScriptedAppFunctionSdkClientTest.preparedInvocationIsAtomicAndAccurateUnderConcurrentContention' --rerun-tasks` | BUILD SUCCESSFUL | ✓ PASS |
| Legal fake and independent artifact denials | `./gradlew :agent-sdk-host-fixture:phase22VerifyLegalPublicFakes :agent-sdk-host-fixture:phase22VerifyUnauthorizedArtifactAccess :agent-sdk-host-fixture:phase22IsolatedArtifactConsumerProbe` | BUILD SUCCESSFUL | ✓ PASS |
| API release gate component | `./gradlew :agent-sdk-api:test --tests 'io.github.ole.agentsdk.api.ApiBoundaryTest'` | 17 tests; 2 failed | ✗ FAIL |

### Requirements Coverage

| Requirement | Source Plan | Description | Status | Evidence |
| --- | --- | --- | --- | --- |
| SDK-01 | 22-01, 22-02 | One staged public workflow; compatibility material removed. | ✓ SATISFIED | Interface-only stage transitions, removal guards, docs, and Android tracer evidence. |
| SDK-02 | 22-01, 22-03, 22-04 | Workflow-organized contracts with no API-side minting seam. | ✓ SATISFIED | No API issuer; identity-held Android authority; legal fake and artifact-only flows succeed. |
| SDK-05 | 22-03, 22-04 | Release/API boundary tests prove consumer isolation. | ✗ BLOCKED | Core artifact probes pass, but the mandated API test suite is red, so the release gate cannot certify the boundary. |

### Anti-Patterns Found

| File | Line | Pattern | Severity | Impact |
| --- | --- | --- | --- | --- |
| `agent-sdk-api/src/test/kotlin/io/github/ole/agentsdk/api/ApiBoundaryTest.kt` | 129, 141, 156, 158 | Retired `2.3.0` / `stagePhase21ArtifactRepository` assertions | 🛑 Blocker | Fails `:agent-sdk-api:test`, which blocks `releaseReadinessCheck`. |
| `agent-sdk-test-support/src/main/kotlin/io/github/ole/agentsdk/testsupport/ScriptedAppFunctionSdkClient.kt` | 44–45 | Mutable observation lists are exposed directly | ⚠️ Warning | A caller iterating `calls` or `historyQueries` during a concurrent write can race. Final-accounting behavior required by Phase 22 is proven; return lock-protected immutable snapshots before promising safe live observation. |

### Gaps Summary

The original authority and concurrency blockers are closed: copied descriptors cannot acquire Android authority, concurrent scripted invocation has exactly one success, and each artifact denial is symbol-specific with a legal fake control. However, Phase 22 cannot pass because its own release aggregate necessarily runs a failing API test suite. The stale Phase-21 assertions must be converted to the Phase-22 `sdkArtifactVersion` and staging contract, then the API suite and `releaseReadinessCheck` must pass.

The code-review warning is retained as a proportional warning rather than a second phase blocker: the verified requirement is final concurrent invocation accounting, which the named test proves. It does not make externally iterated live observation lists safe.

---

_Verified: 2026-08-05T02:37:04Z_
_Verifier: the agent (gsd-verifier)_
