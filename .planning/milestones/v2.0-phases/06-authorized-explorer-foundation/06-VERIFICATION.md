---
phase: 06-authorized-explorer-foundation
verified: 2026-07-24T06:37:50Z
status: passed
score: 5/5 must-haves verified
behavior_unverified: 0
overrides_applied: 0
---

# Phase 6: Authorized Explorer Foundation Verification Report

**Phase Goal:** Platform developers can build, integrate, authorize, and diagnose an independent Explorer on a generic Android 16 image.
**Verified:** 2026-07-24T06:37:50Z
**Status:** passed
**Re-verification:** No — initial verification

## Verification Boundary

This verification was performed locally and offline. It did not run `adb`, contact or launch an emulator, access the AOSP build host, or repeat the completed clean-image acceptance. Per the developer's explicit restriction, committed report `401b15d` and its recorded human observations are the authoritative installed-device gate. Verification independently audited that report's structure, source binding, hashes, chronology, and consistency with the local implementation and validators.

## Goal Achievement

### Observable Truths

| # | Truth | Status | Evidence |
|---|---|---|---|
| 1 | AOSP-01: A platform developer can build the Explorer independently, without importing Functions Todo code, DTOs, or application internals. | ✓ VERIFIED | `settings.gradle.kts` registers independent `:explorer` and `:explorer-smoke-provider` modules. Their Gradle files declare no project dependencies. `ExplorerIndependenceTest` and `SmokeProviderContractTest` enforce the boundary. The local Explorer/provider build and unit-test gate passed. |
| 2 | AOSP-02: A platform developer can include Explorer in a generic AOSP 16 product using the supplied prebuilt-app, same-partition allowlist, and product-package assets. | ✓ VERIFIED | The substantive bundle contains two product-specific Soong imports, one privileged Explorer, platform signing of unsigned inputs, an exact one-permission allowlist, one `PRODUCT_PACKAGES` fragment, staging automation, and a portable integration guide. Installed report `401b15d` records the expected `/product/priv-app` Explorer path, `/product/app` provider path, granted permission, and exact hashes for both APKs and all three integration assets. |
| 3 | AOSP-03: A developer can open diagnostics and distinguish App Functions availability, execution permission, and package-visibility failures. | ✓ VERIFIED | `ReadinessRepository` implements six ordered fail-closed gates: support, permission, scoped service query, fixture visibility, targeted metadata, and enabled state. `ReadinessScreen` always renders identity plus all gate cards with status, bounded evidence, remediation, semantics, and copy actions. Unit tests exercise every failure classification and short-circuit; UI tests define the card/copy/gating contracts. The installed report records human PASS for the readiness, scoped-visibility, and enabled-state cards. |
| 4 | AOSP-04: On a clean Android 16 image, an authorized Explorer smoke path discovers and executes a function owned by another package. | ✓ VERIFIED | The independent provider exposes exactly one protected zero-argument function returning `APP_FUNCTIONS_EXPLORER_SMOKE_OK_V1`. The Explorer constructs only the fixed package/function request with `AppFunctionData.EMPTY`. Passing state-machine tests exercise token consumption before suspension, duplicate callbacks, recreation, refresh concurrency, wrong-marker failure, and no retry. Installed report `401b15d` records distinct UIDs, exact reviewed identity, one authorization/dispatch, exact marker, duplicate refusal, and fresh-review requirement. |
| 5 | D-17: Host work does not substitute for product authority; an approved product-specific clean-image gate must pass before Phase 6 completes. | ✓ VERIFIED | `06-ACCEPTANCE-AUTHORITY.md` predates the installed gate and records the named approver, pinned manifest/revision, frameworks revision, target, builder environment, interactive-user policy, flag/service viability, integration paths, and bounded 5-second/24-attempt/120-second metadata policy. Commit order is `1b43a55` (authority) → `ffdaec9`/`c506ff1` (product corrections) → `401b15d` (installed report). The report explicitly states that it—not host validation—is the D-17 installed-product contract. |

**Score:** 5/5 truths verified (0 present, behavior-unverified)

### Required Artifacts

| Artifact | Expected | Status | Details |
|---|---|---|---|
| `explorer/build.gradle.kts`, `settings.gradle.kts` | Independent build plus deterministic AOSP staging | ✓ VERIFIED | Substantive configuration, no `:app` dependency, registered module, unsigned-input checks, stable staged names. |
| `explorer/src/main/AndroidManifest.xml`, `MainActivity.kt` | Independent launcher, restricted permission, scoped visibility, dashboard entry | ✓ VERIFIED | Launcher is exported as App Functions Explorer; only `EXECUTE_APP_FUNCTIONS` and scoped App Function service query are declared; activity constructs repository/gateway and renders `ReadinessScreen`. |
| `ReadinessModels.kt`, `ReadinessRepository.kt`, `AndroidIdentityGateway.kt`, `AppFunctionGateway.kt` | Bounded fail-closed platform diagnostics | ✓ VERIFIED | All files are substantive; gateways feed the repository in dependency order, and preview APIs remain isolated in the AndroidX gateway. |
| `ReadinessViewModel.kt`, `ReadinessScreen.kt` | Always-visible diagnostic cards and ready-only smoke route | ✓ VERIFIED | Repository snapshots flow through immutable UI state to eight visible cards; blocked state has no review action. |
| `ExplorerIndependenceTest.kt`, `ReadinessRepositoryTest.kt`, `ReadinessViewModelTest.kt`, `ReadinessScreenTest.kt` | Boundary, failure, state, and UI contracts | ✓ VERIFIED | Tests are substantive and cover independence, all readiness failures, short-circuiting, immutable refresh, blocked routing, copy payloads, semantics, large text, and fixed review. |
| Smoke provider sources, manifest, and `SmokeProviderContractTest.kt` | One protected, deterministic independent App Function | ✓ VERIFIED | Exactly one zero-argument global function; exported service is protected by `BIND_APP_FUNCTION_SERVICE`; deterministic bounded marker and generated metadata are tested. |
| `SmokeContract.kt`, `SmokeStateMachine.kt`, `SmokeStateMachineTest.kt` | Frozen review and consumed one-call authorization | ✓ VERIFIED | State machine consumes a unique token before suspension, blocks replay/duplicates, and has passing transition/invariant tests. |
| `validate-phase6-aosp-bundle.sh`, `verify-installed-phase6.sh`, `test-phase6-validators.sh` | Fail-closed host/installed contracts | ✓ VERIFIED | Shell syntax passed. Exact refusal suite passed, including independent exit/stage/message assertions and BP4A permission/UID compatibility cases. |
| `aosp/packages/apps/funcexplorer/` | Reusable product bundle | ✓ VERIFIED | `Android.bp`, product fragment, exact allowlist, README, and ignored staged APKs exist and are substantive. |
| `06-ACCEPTANCE-AUTHORITY.md` | Approved D-17 product authority | ✓ VERIFIED | Product, source, user, flag/service, build, integration, indexing, and named-approval content is populated and internally consistent. |
| `06-INSTALLED-REPORT.md` | Clean-image machine and human evidence | ✓ VERIFIED | Exists as commit `401b15d`; records PASS, product identity, placement, grant, distinct UIDs, service, artifact hashes, and exact human review/authorization observations. |

All 23 PLAN-frontmatter artifacts passed existence and substance checks. Automated key-link misses for Plans 06-02 through 06-05 were caused by basename-only `from:` values in PLAN frontmatter; manual path resolution verified the actual links below.

### Key Link Verification

| From | To | Via | Status | Details |
|---|---|---|---|---|
| `settings.gradle.kts` | `explorer/build.gradle.kts` | `include(":explorer")` | ✓ WIRED | Module is registered and built by the successful local gate. |
| `MainActivity.kt` | readiness repository/gateways/screen | ViewModel factory and Compose content | ✓ WIRED | One AndroidX gateway serves readiness and fixed dispatch; repository feeds `ReadinessViewModel`; activity renders `ReadinessScreen`. |
| `ReadinessRepository.kt` | identity/App Functions gateways | Ordered platform probes | ✓ WIRED | Each gateway method is called only after its prerequisite and its result populates a complete snapshot. |
| `ReadinessViewModel.kt` | `SmokeStateMachine.kt` | Ready-only review, authorization, refresh coordination | ✓ WIRED | UI actions call state-machine transitions; state is collected into `ReadinessUiState`. |
| `SmokeStateMachine.kt` | `AppFunctionGateway.kt` | `SmokeDispatcher.executeSmoke()` after atomic token consumption | ✓ WIRED | Production gateway is injected by `MainActivity`; request target and arguments are fixed. |
| Provider source | generated protected service/metadata | `@AppFunctionServiceEntryPoint` and manifest | ✓ WIRED | KSP builds the generated service and metadata; provider contract tests pass. |
| `stageAospPrebuilts` | `Android.bp` | Stable unsigned APK names | ✓ WIRED | Soong filenames match the staging outputs and report-bound staged files. |
| Permission XML | Explorer manifest/Soong | Exact package, permission, and `/product` policy | ✓ WIRED | Package and permission agree across all layers; installed report records the resulting grant. |
| Product fragment | installed artifacts | Three `PRODUCT_PACKAGES` modules | ✓ WIRED | Installed report records both application paths; allowlist hash and restricted grant bind the third input operationally. |
| Acceptance authority | installed report | Exact source/target/user/service/indexing contract | ✓ WIRED | Branch revision, manifest hash, target, user, service, and polling bounds agree. |
| Installed verifier | installed report | Fail-closed checks then atomic temporary-file publication | ✓ WIRED | Script writes the same report schema and moves it atomically only after all machine and exact human-evidence gates. |

### Data-Flow Trace (Level 4)

| Artifact | Data Variable | Source | Produces Real Data | Status |
|---|---|---|---|---|
| `ReadinessScreen.kt` | `ReadinessUiState.cards` | PackageManager identity/permission/visibility plus AndroidX App Functions search/enabled probes through `ReadinessRepository` | Yes | ✓ FLOWING |
| Smoke result UI | `SmokeState` | AndroidX `executeAppFunction` response normalized by the gateway and exact-marker comparison in the state machine | Yes; fixed bounded result only | ✓ FLOWING |
| `06-INSTALLED-REPORT.md` | Product identity, placement, grant, UIDs, hashes, human observations | Fail-closed installed verifier plus exact human review file | Yes; committed evidence is authoritative under the stated boundary | ✓ FLOWING |

### Behavioral Spot-Checks

| Behavior | Command | Result | Status |
|---|---|---|---|
| Explorer/provider compile and behavior suites | `./gradlew :explorer:assembleDebug :explorer:assembleRelease :explorer:testDebugUnitTest :explorer:compileDebugAndroidTestKotlin :explorer-smoke-provider:assembleRelease :explorer-smoke-provider:testDebugUnitTest` | `BUILD SUCCESSFUL`; 175 tasks | ✓ PASS |
| Validator syntax | `bash -n` for all three Phase 6 scripts | Exit 0 | ✓ PASS |
| Exact negative validator contracts | `./scripts/test-phase6-validators.sh` | `PASS: exact Phase 6 validator refusal contracts` | ✓ PASS |
| Installed AOSP/device gate | No command run by verifier | Audited committed report `401b15d` per explicit device restriction | ✓ PASS (recorded authority) |

### Probe Execution

No phase-declared or conventional `probe-*.sh` files exist. Step 7c is not applicable; the phase uses the named Gradle and shell validator contracts above.

### Installed Evidence Provenance Audit

| Check | Result | Status |
|---|---|---|
| Authority precedes installed proof | `1b43a55` is an ancestor of `401b15d` | ✓ PASS |
| Report is a dedicated evidence commit | `401b15d` adds only `06-INSTALLED-REPORT.md` | ✓ PASS |
| Report source commit exists and precedes report | `ffdaec990e80bb8ed28ba307b5f58755a9f1e7d9` exists and is an ancestor | ✓ PASS |
| APK hashes | Both staged APK SHA-256 values exactly match the report | ✓ PASS |
| Integration asset hashes | `Android.bp`, product fragment, and permission XML exactly match the report and the report's source commit | ✓ PASS |
| Product authority consistency | Branch/manifest hash, lunch target, user, service, and metadata bounds agree between authority and report | ✓ PASS |
| Human evidence consistency | Package, function, zero arguments, marker, one dispatch, duplicate block, and fresh review match source constants and verifier contract | ✓ PASS |

### Requirements Coverage

| Requirement | Source Plans | Description | Status | Evidence |
|---|---|---|---|---|
| AOSP-01 | 06-01 | Independent Explorer with no Functions Todo dependency | ✓ SATISFIED | Independent Gradle/source graph, manifest/launcher, passing boundary test and build. |
| AOSP-02 | 06-06, 06-07, 06-08, 06-09 | Generic AOSP integration assets and installed product proof | ✓ SATISFIED | Validated bundle, approved authority, report-bound `/product` installation/grant/hashes. |
| AOSP-03 | 06-02, 06-03, 06-07 | Distinct in-app readiness diagnostics | ✓ SATISFIED | Six-stage repository, always-visible cards, tests, and recorded installed human PASS. |
| AOSP-04 | 06-04, 06-05, 06-06, 06-07, 06-08 | Clean-image cross-package discovery/execution smoke proof | ✓ SATISFIED | Independent provider, fixed one-shot caller, transition tests, D-17 authority, and committed installed/human evidence. |

No Phase 6 requirement is orphaned: all four ROADMAP requirements appear in PLAN frontmatter and have implementation plus acceptance evidence.

### Anti-Patterns Found

| File | Line/Area | Pattern | Severity | Impact |
|---|---|---|---|---|
| Phase implementation set | source scan | No unreferenced `TBD`, `FIXME`, or `XXX`; no production placeholder/empty handler; no broad visibility or Todo coupling | — | No blocker. |
| `06-ACCEPTANCE-AUTHORITY.md` | build environment field | PLAN's literal automated grep expects `Builder environment:` while the substantive record uses `Build environment:` | ℹ️ Info | The literal command fails, but the must-have intent is satisfied by the populated Ubuntu/build-root field and exact commands. |
| staged APKs vs current release outputs | embedded APK metadata | Direct host validation after rebuilding at current HEAD reports `HOST_STALE` | ℹ️ Info | The only inspected Explorer APK content difference is `META-INF/version-control-info.textproto`: staged/installed evidence binds `ffdaec9`, current output binds later docs-only HEAD `0a84149`. Production Explorer/AOSP sources did not change after the report-bound commit. Restaging would intentionally create a new artifact identity requiring new installed evidence; it was not done. |

### Human Verification Required

None. The phase's two blocking human checkpoints were already completed and recorded in the approved acceptance-authority artifact and committed installed report. Repeating them was explicitly prohibited for this verification.

### Gaps Summary

No blocking or unresolved goal-achievement gaps were found. The implementation, local behavioral checks, D-17 authority, committed installed proof, exact artifact hashes, and human review evidence jointly establish AOSP-01 through AOSP-04.

---

_Verified: 2026-07-24T06:37:50Z_
_Verifier: the agent (gsd-verifier)_
