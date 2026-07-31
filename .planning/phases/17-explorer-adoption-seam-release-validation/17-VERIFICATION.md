---
phase: 17-explorer-adoption-seam-release-validation
verified: 2026-07-31T08:35:00Z
status: passed
score: 5/5 must-haves verified
behavior_unverified: 0
overrides_applied: 0
---

# Phase 17: Explorer Adoption Seam & Release Validation Verification Report

**Phase Goal:** A future Explorer migration has an actionable, stable SDK adoption path while v2.2 ships no Explorer migration or dependency.
**Verified:** 2026-07-31T08:35:00Z
**Status:** passed
**Re-verification:** No — initial verification

## Goal Achievement

### Observable Truths

| # | Truth | Status | Evidence |
| --- | --- | --- | --- |
| 1 | An integration guide maps discovery, explicit selection, confirmation inputs, invocation outcomes, diagnostics configuration, and history viewports into Explorer-owned presentation and state. | ✓ VERIFIED | [Guide](../../../docs/agent-sdk-explorer-adoption.md) explicitly keeps host state/presentation outside the SDK; it renders every `DiscoveryResult`, requires host-selected snapshot descriptors, preflights confirmation inputs, renders all six terminal `InvocationOutcome` families once, uses disabled-by-default diagnostics, and restarts an invalid history cursor with unchanged filters. Fresh `PublicHostFlowTest` passed all three matching behavior tests. |
| 2 | An adapter-facing SDK seam is compile- and behavior-verified without importing Explorer, Functions Todo, Compose, or Todo/Explorer persistence from either SDK module. | ✓ VERIFIED | `:agent-sdk-host-fixture` is a test-only Android library with only `testImplementation` edges to `:agent-sdk-api` and `:agent-sdk-android`; it has no `src/main` or `src/androidTest`. Fresh `ApiBoundaryTest` passed its real-tree plus hostile dependency/import/source-root assertions. Source/build scans found no Explorer, Todo, or Compose coupling in either SDK module, and no public Explorer adapter or production migration. |
| 3 | Release-style tests prove privacy-safe defaults, schema migration behavior, bounded viewport semantics, and unchanged exact one-attempt invocation behavior. | ✓ VERIFIED | `scripts/verify-phase-17.sh` requires exactly one booted API-36 device and runs fixture, API, normal `bundleReleaseAar`, Android unit, and connected suites. The verifier ran it successfully on API 36 (`123 actionable tasks`, connected `DiagnosticHistoryPersistenceTest` 2/2 passed). Existing targeted owners include `AndroidSdkAbiTest`, `DiagnosticHistoryStorageTest`, and `AndroidInvocationNoRetryTest`; the matrix retained them without artifact rewriting or binary substitution. |
| 4 | The test-only fixture needs no connected-device execution; API-36 migration proof remains SDK-owned. | ✓ VERIFIED | Fixture has only `src/test` and the build declares no Android-test dependencies/configuration. The release script runs `:agent-sdk-android:connectedDebugAndroidTest`, and its fresh API-36 report names `DiagnosticHistoryPersistenceTest` only. |
| 5 | The matrix consumes normal project test variants and verifies a normally assembled AAR without altering it. | ✓ VERIFIED | Fixture uses standard Gradle `testImplementation(project(...))` variants; the script invokes `bundleReleaseAar`, and `AndroidSdkAbiTest` reads that output with `ZipFile`. Boundary test rejects `zipTree`/`rewriteAar`; no artifact mutation/substitution code exists. |

**Score:** 5/5 truths verified (0 present, behavior-unverified)

### Required Artifacts

| Artifact | Expected | Status | Details |
| --- | --- | --- | --- |
| `agent-sdk-host-fixture/build.gradle.kts` | Test-only Android host-fixture configuration with test-scoped SDK dependencies. | ✓ VERIFIED | Exists; substantive Android-library configuration has API 36 minimum, Android-resources unit tests, and only test-scoped SDK project dependencies. Included by `settings.gradle.kts`; no production/device test tree exists. |
| `agent-sdk-host-fixture/src/test/kotlin/io/github/ole/agentsdk/hostfixture/PublicHostFlowTest.kt` | Public-only host adoption protocol regression. | ✓ VERIFIED | Exists (205 lines); fake implements public `AppFunctionClient` only. Fresh named class run passed discovery → user selection → preflight → exactly one invocation, all outcome families, diagnostics opt-in, page rendering, and invalid-cursor restart tests. |
| `docs/agent-sdk-explorer-adoption.md` | Complete future-adopter Kotlin-style flow and state ownership guidance. | ✓ VERIFIED | Exists (152 lines); linked companion fixture and all mandated adoption stages/negative constraints are present. |
| `agent-sdk-api/src/test/kotlin/io/github/ole/agentsdk/api/ApiBoundaryTest.kt` | Fixture build/source isolation regressions alongside portability checks. | ✓ VERIFIED | Exists (306 lines); fresh named class run passed real-tree isolation and hostile inputs for an Explorer dependency, Android-internal import, and connected-test source tree. |
| `scripts/verify-phase-17.sh` | Named end-of-phase release-style Gradle matrix. | ✓ VERIFIED | Exists, executable, `bash -n` clean; checks an API-36 device before invoking every required matrix task. Verifier executed it successfully. |

### Key Link Verification

| From | To | Via | Status | Details |
| --- | --- | --- | --- |
| `PublicHostFlowTest` | `AppFunctionClient` and public API models | Test-scoped SDK dependencies and a public fake client implementing the host protocol. | ✓ WIRED | Fixture imports `io.github.ole.agentsdk.api.*` public models and implements `AppFunctionClient`; Gradle compiles the class with `:agent-sdk-api`/`:agent-sdk-android` as `testImplementation` dependencies. |
| Adoption guide | Explorer-owned presentation/state | Explicit descriptor selection, confirmation validation, one call, outcome branches, diagnostics policy, and typed history result handling. | ✓ WIRED | Guide code branches over discovery, selection, preflight, all invocation outcomes, `Page`, and `InvalidCursor`; prose prohibits SDK-owned selection, UI, state, retry, replay, batching, and fallback. |
| `ApiBoundaryTest` | Host-fixture build and test trees | Deterministic real-tree and hostile-fixture scans. | ✓ WIRED | Test resolves repository root, reads fixture Gradle/source paths, and executes the scanner against both real and temporary hostile inputs. |
| `scripts/verify-phase-17.sh` | Fixture, API, AAR, Android unit, and connected test tasks | One explicit Gradle matrix command. | ✓ WIRED | Script lines 39–44 invoke all five qualified Gradle tasks; Android unit suite owns ABI/privacy/cursor/no-retry tests and the connected suite owns the API-36 migration proof. |

### Data-Flow Trace (Level 4)

| Artifact | Data Variable | Source | Produces Real Data | Status |
| --- | --- | --- | --- | --- |
| `PublicHostFlowTest.kt` | Discovery snapshot, selected function, diagnostics configuration, history page | Host-local `PublicHostFake` implementing public SDK types | Test-controlled public protocol values, intentionally not production data | ✓ VERIFIED — this is a consumer contract fixture, not a product data renderer. |
| Adoption guide | Host state / history viewport | `AppFunctionClient` public calls | Documents public SDK output flow rather than rendering a product UI | ✓ VERIFIED — documentation artifact; behavior is exercised by the fixture and SDK suites. |

### Behavioral Spot-Checks

| Behavior | Command | Result | Status |
| --- | --- | --- | --- |
| Public discovery-to-history host protocol, including exact-one invocation | `./gradlew :agent-sdk-host-fixture:testDebugUnitTest --tests 'io.github.ole.agentsdk.hostfixture.PublicHostFlowTest' --rerun-tasks` | 3 named test cases passed. | ✓ PASS |
| Fixture boundary rejects forbidden dependency/import/source roots | `./gradlew :agent-sdk-api:test --tests 'io.github.ole.agentsdk.api.ApiBoundaryTest' --rerun-tasks` | 9 named test cases passed, including hostile-fixture assertions. | ✓ PASS |
| Qualified release validation and API-36 migration | `bash scripts/verify-phase-17.sh` | Passed on attached `emulator-5554`, API 36; `DiagnosticHistoryPersistenceTest` reported 2 tests, 0 failures/errors. | ✓ PASS |

### Probe Execution

Step 7c: SKIPPED — no phase-declared or conventional `scripts/*/tests/probe-*.sh` probe exists. `scripts/verify-phase-17.sh` is the declared release matrix and was executed above.

### Requirements Coverage

| Requirement | Source Plan | Description | Status | Evidence |
| --- | --- | --- | --- | --- |
| SDKE-01 | 17-01 | Future Explorer adopter has an explicit host-owned integration guide covering discovery, selection, confirmation, invocation outcomes, diagnostics, and history. | ✓ SATISFIED | Guide and fresh public-host flow test provide matching protocol evidence. |
| SDKE-02 | 17-01, 17-02 | Stable public adoption seam remains independent of Explorer/Todo/Compose/persistence and has release-style verification. | ✓ SATISFIED | Fixture isolation regression, normal AAR inspection, Android unit ownership, and successful API-36 migration matrix. |

No orphaned Phase 17 requirements were found in `REQUIREMENTS.md`.

### Anti-Patterns Found

| File | Line | Pattern | Severity | Impact |
| --- | --- | --- | --- |
| SDK compilation | compiler output | Kotlin 2.3 future copy-visibility warnings in pre-existing discovery models/tests | ℹ️ Info | No Phase 17 behavior failure; unrelated warning should be addressed before a Kotlin language-version upgrade. |

No Phase-17 `TBD`, `FIXME`, or `XXX` markers, placeholders, empty handlers, forbidden production dependencies, Explorer migration code, adapter type, or release-artifact rewrite/substitution was found.

### Disconfirmation Pass

- **Partial-requirement check:** The fixture does not invoke a real platform service, but that is intentional and correct: it verifies the public host protocol only; the SDK-owned Android suite remains the platform/migration authority and was executed on API 36.
- **Misleading-test check:** The matrix is not accepted merely because a shell script exists. The verifier ran the script and inspected the API-36 connected-test XML, which reports both migration tests with zero failures/errors.
- **Uncovered-error-path check:** `InvalidCursor` and terminal outcomes are covered in `PublicHostFlowTest`; hostile build/import/source-root paths are exercised by `ApiBoundaryTest`. No uncovered Phase 17 error path that would block the stated goal was found.

---

_Verified: 2026-07-31T08:35:00Z_
_Verifier: the agent (gsd-verifier)_
