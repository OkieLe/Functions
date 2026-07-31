---
phase: 17-explorer-adoption-seam-release-validation
verified: 2026-07-31T09:28:01Z
status: passed
score: 6/6 must-haves verified
behavior_unverified: 0
overrides_applied: 0
re_verification:
  previous_status: passed
  previous_score: 5/5
  gaps_closed:
    - "The fixture now constructs the production client through AppFunctionSdk.create(context, DiagnosticsConfiguration())."
    - "The adoption guide now begins with that supported construction path."
  gaps_remaining: []
  regressions: []
---

# Phase 17: Explorer Adoption Seam & Release Validation Verification Report

**Phase Goal:** A future Explorer migration has an actionable, stable SDK adoption path while v2.2 ships no Explorer migration or dependency.
**Verified:** 2026-07-31T09:28:01Z
**Status:** passed
**Re-verification:** Yes — after the v2.2 milestone-audit gap closure

## Goal Achievement

### Observable Truths

| # | Truth | Status | Evidence |
| --- | --- | --- | --- |
| 1 | An integration guide maps discovery, explicit selection, confirmation inputs, invocation outcomes, diagnostics configuration, and history viewports into Explorer-owned presentation and state. | ✓ VERIFIED | [Guide](../../../docs/agent-sdk-explorer-adoption.md) starts with supported configured-factory construction, then assigns discovery, descriptor choice, preflight, exactly one invocation, all terminal outcomes, diagnostics policy, and typed history/cursor handling to the host. |
| 2 | An adapter-facing SDK seam is compile- and behavior-verified without importing Explorer, Functions Todo, Compose, or Todo/Explorer persistence from either SDK module. | ✓ VERIFIED | Fresh `ApiBoundaryTest` passed. Its real-tree and hostile-input checks reject product dependencies, forbidden imports, and `src/main`/`src/androidTest` in the fixture; current source/build scans found no prohibited coupling. |
| 3 | Release-style tests prove privacy-safe defaults, schema migration behavior, bounded viewport semantics, and unchanged exact one-attempt invocation behavior. | ✓ VERIFIED | The prior API-36 matrix pass remains valid historical evidence: `scripts/verify-phase-17.sh` runs the normal fixture/API/AAR/Android-unit/connected matrix and had passed with `DiagnosticHistoryPersistenceTest` (2/2). The script wiring and normal release AAR remain intact; the optional connected rerun was unavailable today because `adb devices` reported no device. |
| 4 | A future Android host can construct the production portable client through `AppFunctionSdk.create(context, DiagnosticsConfiguration())` at API 36. | ✓ VERIFIED | Fresh API-36 Robolectric `SupportedFactoryConstructionTest` obtained an application `Context`, invoked the public two-argument factory, and asserted the returned object implements public `AppFunctionClient`. |
| 5 | The guide gives a future host that exact supported configured-factory construction before the host-owned workflow. | ✓ VERIFIED | The guide's first executable section imports public types and calls `AppFunctionSdk.create(context, DiagnosticsConfiguration())`; it links this call to the named API-36 test. |
| 6 | The concrete construction proof remains test-only and free of Explorer, Todo, Compose, Room, persistence, and internal SDK coupling. | ✓ VERIFIED | `SupportedFactoryConstructionTest` is under `agent-sdk-host-fixture/src/test`, imports only public factory/API types plus Android test infrastructure, and the fresh isolation suite passed. Fixture has no `src/main` or `src/androidTest`; Gradle declares only test-scoped SDK dependencies. |

**Score:** 6/6 truths verified (0 present, behavior-unverified)

### Required Artifacts

| Artifact | Expected | Status | Details |
| --- | --- | --- | --- |
| `agent-sdk-host-fixture/src/test/kotlin/io/github/ole/agentsdk/hostfixture/SupportedFactoryConstructionTest.kt` | API-36 Robolectric public-factory construction regression. | ✓ VERIFIED | Exists (25 lines), has no stub branches, and its one named test passed fresh through normal fixture test variants. |
| `docs/agent-sdk-explorer-adoption.md` | Complete future-adopter guide beginning with supported client construction. | ✓ VERIFIED | Exists (173 lines); concrete public construction and all mandated host-owned stages are present. |
| `agent-sdk-api/src/test/kotlin/io/github/ole/agentsdk/api/ApiBoundaryTest.kt` | Fixture build/source isolation regression. | ✓ VERIFIED | Exists (306 lines); fresh named class run passed, including hostile dependency/import/source-root cases. |
| `scripts/verify-phase-17.sh` | Qualified release-style validation matrix. | ✓ VERIFIED | Exists, substantive, and invokes fixture, API, normal `bundleReleaseAar`, Android unit, and SDK-owned connected API-36 suites after an exact-device preflight. |

### Key Link Verification

| From | To | Via | Status | Details |
| --- | --- | --- | --- | --- |
| `SupportedFactoryConstructionTest` | `AppFunctionSdk.create(Context, DiagnosticsConfiguration)` | Public Android SDK import and `ApplicationProvider` context. | ✓ WIRED | The test directly calls the exported two-argument factory, and `AppFunctionSdk` returns `AndroidDiscoveryClient` as `AppFunctionClient`; fresh test execution proves compilation and construction. |
| Adoption guide | Supported factory | First executable host setup step. | ✓ WIRED | Guide code uses the exact public construction call before host state/discovery sections and names the companion test. |
| `ApiBoundaryTest` | Fixture build and source trees | Real-tree plus hostile-fixture scans. | ✓ WIRED | The test scans the actual fixture and exercises rejected Explorer dependency, internal import, and Android-test-root inputs. |
| `scripts/verify-phase-17.sh` | Release validation suites | One qualified Gradle matrix. | ✓ WIRED | Lines 39–44 invoke all five normal tasks; no artifact rewrite/substitution path is present. |

### Data-Flow Trace (Level 4)

| Artifact | Data Variable | Source | Produces Real Data | Status |
| --- | --- | --- | --- | --- |
| `SupportedFactoryConstructionTest.kt` | `client` | Public production factory with real application context and diagnostics configuration. | Production `AndroidDiscoveryClient`, verified by runtime type-contract assertion. | ✓ FLOWING |
| Adoption guide | Host-selected state and history page | Public `AppFunctionClient` calls documented for a future host. | Documentation/consumer protocol, not a product renderer; companion fixture exercises the factory entry path. | ✓ VERIFIED |

### Behavioral Spot-Checks

| Behavior | Command | Result | Status |
| --- | --- | --- | --- |
| API-36 configured public-factory construction | `./gradlew :agent-sdk-host-fixture:testDebugUnitTest --tests 'io.github.ole.agentsdk.hostfixture.SupportedFactoryConstructionTest' --rerun-tasks` | Build successful; named Robolectric test passed. | ✓ PASS |
| Fixture isolation and API boundary enforcement | `./gradlew :agent-sdk-api:test --tests 'io.github.ole.agentsdk.api.ApiBoundaryTest' --rerun-tasks` | Build successful; named boundary suite passed. | ✓ PASS |
| Normal fixture member | `./gradlew :agent-sdk-host-fixture:testDebugUnitTest --rerun-tasks` | Build successful; 47 actionable tasks executed. | ✓ PASS |
| SDK-owned API-36 migration matrix | `bash scripts/verify-phase-17.sh` | Previously passed on API 36; not rerun today because `adb devices` listed no devices. | ✓ PRIOR PASS / CURRENT SKIP |

### Probe Execution

Step 7c: SKIPPED — no phase-declared or conventional `scripts/*/tests/probe-*.sh` probe exists. `scripts/verify-phase-17.sh` is the release matrix, covered above.

### Requirements Coverage

| Requirement | Source Plan | Description | Status | Evidence |
| --- | --- | --- | --- | --- |
| SDKE-01 | 17-01, 17-03 | Future Explorer adopter has an explicit host-owned integration guide covering discovery, selection, confirmation, invocation outcomes, diagnostics, history, and supported construction. | ✓ SATISFIED | Guide plus fresh concrete factory regression close the prior fake-only audit finding. |
| SDKE-02 | 17-01, 17-02, 17-03 | Stable public adoption seam is independent of Explorer/Todo/Compose/persistence and has release-style verification. | ✓ SATISFIED | Fresh construction and isolation tests; unchanged qualified normal-AAR/API-36 release matrix contract. |

No orphaned Phase 17 requirements were found in `REQUIREMENTS.md`.

### Anti-Patterns Found

| File | Line | Pattern | Severity | Impact |
| --- | --- | --- | --- |
| SDK compilation | compiler output | Pre-existing Kotlin 2.3 copy-visibility warnings in discovery models/tests. | ℹ️ Info | No Phase 17 behavior failure; address before a Kotlin language-version upgrade. |

No Phase-17 `TBD`, `FIXME`, or `XXX` markers, placeholders, empty handlers, forbidden production dependencies, Explorer migration code, adapter type, or release-artifact rewrite/substitution was found.

### Disconfirmation Pass

- **Partial-requirement check:** The old fake-only fixture gap is no longer present: `SupportedFactoryConstructionTest` calls the production factory and never substitutes `PublicHostFake` for this proof.
- **Misleading-test check:** The construction assertion alone could be shallow, so the independent `ApiBoundaryTest` was also rerun; it confirms the test remains an isolated unit-test-only consumer and rejects hostile coupling.
- **Uncovered-error-path check:** No device is attached for another connected migration run. This does not invalidate the factory proof (Robolectric API 36) or the previous matrix pass, but the report explicitly preserves that distinction rather than treating today as a connected pass.

---

_Verified: 2026-07-31T09:28:01Z_
_Verifier: the agent (gsd-verifier)_
