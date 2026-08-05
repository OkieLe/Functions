---
phase: 22-public-workflow-authority-reset
verified: 2026-08-05T02:56:31Z
status: passed
score: 8/8 must-haves verified
behavior_unverified: 0
overrides_applied: 0
re_verification:
  previous_status: gaps_found
  previous_score: 7/8
  gaps_closed:
    - "Android-issued handles retain exact issued-descriptor identity through selection, preparation, and one-shot delegation."
    - "Scripted test-support staged invocations preserve one-shot behavior under concurrent use."
    - "Packaged API issuer and Android minter denials name their independently forbidden symbols while legal public fakes compile."
    - "The v2.4 release readiness gate checks ABI, API/Android tests, and the artifact-only consumer probe."
  gaps_remaining: []
  regressions: []
---

# Phase 22: Public Workflow & Authority Reset Verification Report

**Phase Goal:** SDK hosts have one public staged workflow whose authority cannot be minted or exercised outside Android-private implementation.
**Verified:** 2026-08-05T02:56:31Z
**Status:** passed
**Re-verification:** Yes — after both authority-gap closure and final release-readiness closure

## Goal Achievement

### Observable Truths

| # | Truth | Status | Evidence |
| --- | --- | --- | --- |
| 1 | A host can complete discovery, selection, preparation, confirmation, invocation, and diagnostics through one documented public SDK workflow. | ✓ VERIFIED | `DiscoverySession → ChosenFunction → PreparedInvocation` is the only stage route; `sdk-release-evidence.md` and the adoption guide document the ordered same-client flow. Android tracer executes the issued path. |
| 2 | Public contracts are organized around that workflow with no compatibility adapters, direct-operation API, or migration-only guidance. | ✓ VERIFIED | Root-package interfaces are substantive in `DiscoveryModels.kt`, `SelectionModels.kt`, and `PreparationModels.kt`. Active boundary tests require absence of `AppFunctionClient.kt` and `docs/sdk-v2.3-migration.md`; both are absent. |
| 3 | An ordinary API/AAR consumer cannot mint invocation authority, invoke Android internals, or rely on unsupported implementation visibility. | ✓ VERIFIED | The packaged legal fake compiles from the staged API JAR; separate API-issuer and Android-minter compiler probes require a nonzero compile exit and the intended `StagedWorkflowIssuer` / `StagedAndroidClient` diagnostic. The isolated consumer resolves staged API JAR and Android AAR only. |
| 4 | Android selection accepts only the exact descriptor issued in its snapshot; an equal copy is rejected before legacy selection or dispatch. | ✓ VERIFIED | `StagedAndroidClient.choose` checks `===` before `legacy.select`; `CapabilityRegistry` stores descriptor witnesses in `IdentityHashMap`. The named copied-descriptor Robolectric regression passed under `--rerun-tasks`. |
| 5 | A scripted prepared invocation admits one concurrent success and returns `PREPARED_CALL_UNAVAILABLE` to all remaining contenders with accurate accounting. | ✓ VERIFIED | `AtomicBoolean.compareAndSet` consumes the prepared call; attempts and call records are locked. The named 12-contender test passed under `--rerun-tasks`, asserting 1 success, 11 unavailable results, and 12 attempts/calls. |
| 6 | Consumer release documents retain the Android-private boundary and explicitly defer Explorer migration to Phase 25. | ✓ VERIFIED | Both surviving release documents describe the staged route and unsupported implementation details; `agent-sdk-explorer-adoption.md` explicitly fences production Explorer migration to Phase 25. |
| 7 | The v2.4 release-readiness gate checks ABI, API/Android tests, and the artifact-only consumer validation. | ✓ VERIFIED | Root `releaseReadinessCheck` depends on `checkLegacyAbi`, `:agent-sdk-api:test`, Android unit tests, legal/unauthorized packaged probes, isolated consumer probe, and fixture tests. Direct execution succeeded after the Wave 5 API-boundary repair. |
| 8 | API boundary guards use the canonical property-driven v2.4 staged-artifact contract rather than retired v2.3/Phase-21 assertions. | ✓ VERIFIED | `ApiBoundaryTest` reads `sdkArtifactVersion` from `gradle.properties`, asserts `2.4.0`, and traces `stagePhase22ArtifactRepository` plus nested-consumer coordinates/resolution. Direct `:agent-sdk-api:test` succeeded. |

**Score:** 8/8 truths verified (0 present, behavior-unverified)

### Required Artifacts

| Artifact | Expected | Status | Details |
| --- | --- | --- | --- |
| `agent-sdk-api/.../{Discovery,Selection,Preparation,Invocation}Models.kt` | Interface-only staged public contracts | ✓ VERIFIED | Android-free, root-package stage transitions; no public issuer or direct dispatch operation. |
| `agent-sdk-android/.../AppFunctionSdk.kt` | Private authentic issuance and exact identity enforcement | ✓ VERIFIED | Private `StagedAndroidClient`, pre-legacy identity gate, private `CapabilityRegistry` witnesses, and one-shot legacy delegation. |
| `agent-sdk-test-support/.../ScriptedAppFunctionSdkClient.kt` | Atomic scripted staged invocation | ✓ VERIFIED | Private staged implementations, CAS consumption, and lock-protected mutation/accounting. |
| `agent-sdk-host-fixture/build.gradle.kts` | Packaged consumer/control and denial proofs | ✓ VERIFIED | Legal fake prerequisite plus two independent inaccessible-symbol probes against staged artifacts. |
| `agent-sdk-api/.../ApiBoundaryTest.kt` | v2.4 fixture propagation boundary guard | ✓ VERIFIED | No live `2.3.0` or `stagePhase21ArtifactRepository` assertion; checks use the canonical Gradle property and Phase 22 staging. |

### Key Link Verification

| From | To | Via | Status | Details |
| --- | --- | --- | --- | --- |
| Snapshot descriptor instance | `CapabilityRegistry` → `StagedAndroidClient.choose` → `LegacyAndroidClient.select` | Reference identity | ✓ WIRED | A reconstructed equal descriptor returns `NotIssued` before selection/dispatch; named test passes. |
| Scripted `PreparedInvocation` | Terminal outcome and observations | CAS plus `observationLock` | ✓ WIRED | Exactly one contender receives the configured outcome; all contenders are accounted for in the named test. |
| Staged API JAR / Android AAR | Legal fake plus independent API-issuer / Android-minter probes | Separate compiler source/classpaths and diagnostics | ✓ WIRED | Aggregate ran all four fixture controls successfully. |
| `sdkArtifactVersion` | Stage repository → nested consumer → `ApiBoundaryTest` → release gate | Property interpolation and Gradle dependencies | ✓ WIRED | `sdkArtifactVersion=2.4.0` propagates through paths, dependencies, resolution expectation, and the now-green API suite. |

### Data-Flow Trace (Level 4)

| Artifact | Data Variable | Source | Produces Real Data | Status |
| --- | --- | --- | --- | --- |
| Android staged client | Snapshot descriptor / raw metadata witness | Platform discovery snapshot → private identity maps → selection → legacy invocation | Issued descriptor instances and matching raw metadata | ✓ FLOWING |
| Artifact-only fixture | `sdkArtifactVersion` | `gradle.properties` → host-fixture staging → nested consumer dependencies | Canonical `2.4.0` coordinate | ✓ FLOWING |

### Behavioral Spot-Checks

| Behavior | Command | Result | Status |
| --- | --- | --- | --- |
| API boundary suite / stale-fixture closure | `./gradlew :agent-sdk-api:test` | BUILD SUCCESSFUL | ✓ PASS |
| Complete ABI, API/Android, artifact gate | `./gradlew releaseReadinessCheck` | BUILD SUCCESSFUL; staged repository, isolated consumer, legal fake, both denial probes and aggregate completed | ✓ PASS |
| Exact descriptor authority | `./gradlew :agent-sdk-android:testDebugUnitTest --tests '...copiedSnapshotDescriptorIsRejectedBeforeLegacySelectionOrDispatch' --rerun-tasks` | BUILD SUCCESSFUL | ✓ PASS |
| Scripted concurrent one-shot | `./gradlew :agent-sdk-test-support:test --tests '...preparedInvocationIsAtomicAndAccurateUnderConcurrentContention' --rerun-tasks` | BUILD SUCCESSFUL | ✓ PASS |

### Requirements Coverage

| Requirement | Source Plans | Status | Evidence |
| --- | --- | --- | --- |
| SDK-01 | 22-01, 22-02 | ✓ SATISFIED | Staged-only root public interfaces, removal guards, and the documented discovery-to-diagnostics workflow. |
| SDK-02 | 22-01, 22-03, 22-04, 22-05 | ✓ SATISFIED | No API issuer, Android-private authentic authority, exact-descriptor and one-shot behavioral proof, property-driven consumer artifacts. |
| SDK-05 | 22-03, 22-04, 22-05 | ✓ SATISFIED | Successful legal control, independently diagnosed denial probes, isolated AAR/JAR consumer, and green release aggregate. |

### Anti-Patterns Found

| File | Line | Pattern | Severity | Impact |
| --- | --- | --- | --- | --- |
| `agent-sdk-test-support/.../ScriptedAppFunctionSdkClient.kt` | 44–45, 111 | Public mutable observation lists are mutated under a lock but exposed directly. | ⚠️ Warning | Concurrent external iteration can observe an inconsistent list or throw `ConcurrentModificationException`; it does not bypass staged authority, alter terminal outcomes, or invalidate the Phase 22 goal. |

The warning is proportionate follow-up work, not a Phase 22 blocker: its source of risk is a host test reading diagnostics live while a contender writes. The Phase 22 behavior contract records and validates post-contention accounting, and all authority/private-visibility requirements are independently satisfied. A future hardening change should expose lock-protected immutable snapshots and add a concurrent-reader regression.

### Gaps Summary

None. The prior Wave 4 authority gaps and the Wave 5 stale v2.3/Phase-21 API-boundary fixture failure are closed. No override was applied.

---

_Verified: 2026-08-05T02:56:31Z_
_Verifier: the agent (gsd-verifier)_
