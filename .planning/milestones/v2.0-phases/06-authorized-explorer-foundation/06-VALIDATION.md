---
phase: 6
slug: authorized-explorer-foundation
status: draft
nyquist_compliant: true
wave_0_complete: false
created: 2026-07-23
---

# Phase 6 — Validation Strategy

> Per-phase validation contract for feedback sampling during execution.

---

## Test Infrastructure

| Property | Value |
|----------|-------|
| **Framework** | JUnit 4.13.2, Robolectric 4.16.1, AndroidX instrumented/Compose tests, and shell contract validators |
| **Config file** | Per-module `build.gradle.kts`; Wave 0 adds configuration for `:explorer` and `:explorer-smoke-provider` |
| **Quick run command** | `JAVA_HOME=/opt/homebrew/opt/openjdk@17/libexec/openjdk.jdk/Contents/Home ./gradlew :explorer:testDebugUnitTest :explorer-smoke-provider:testDebugUnitTest` |
| **Full suite command** | `JAVA_HOME=/opt/homebrew/opt/openjdk@17/libexec/openjdk.jdk/Contents/Home ./gradlew :explorer:assembleDebug :explorer:assembleRelease :explorer:testDebugUnitTest :explorer:compileDebugAndroidTestKotlin :explorer-smoke-provider:assembleRelease :explorer-smoke-provider:testDebugUnitTest && ./scripts/validate-phase6-aosp-bundle.sh` |
| **Estimated runtime** | ~180 seconds locally; installed-image acceptance is product-dependent |

---

## Sampling Rate

- **After every task commit:** Run the smallest relevant module test target or `./scripts/validate-phase6-aosp-bundle.sh`
- **After every plan wave:** Run the full local suite
- **Before `$gsd-verify-work`:** Full local suite plus clean-image installed verification must be green
- **Max feedback latency:** 180 seconds for local checks

---

## Per-Task Verification Map

Task IDs and waves will be finalized by the Phase 6 planner. Every planned task must map to at least one row below and carry its own executable `<automated>` verification.

| Task ID | Plan | Wave | Requirement | Threat Ref | Secure Behavior | Test Type | Automated Command | File Exists | Status |
|---------|------|------|-------------|------------|-----------------|-----------|-------------------|-------------|--------|
| 06-01-01 | 06-01 | 1 | AOSP-01 | T-06-04 / T-06-05 | Independent module graph and scoped manifest policy compile | build contract | `./gradlew projects :explorer:assembleDebug :explorer-smoke-provider:assembleDebug` | ❌ W0 | ⬜ pending |
| 06-01-02 | 06-01 | 1 | AOSP-01 | T-06-04 | Explorer launcher identity and no-Todo coupling are executable contracts | unit + build | `./gradlew :explorer:testDebugUnitTest --tests io.github.ole.funcexplorer.ExplorerIndependenceTest :explorer:assembleDebug` | ❌ W0 | ⬜ pending |
| 06-02-01 | 06-02 | 2 | AOSP-03 | T-06-01 / T-06-05 | Red-green readiness task ends with all distinct failures, call-order guards, production orchestration, and build green | unit + build | `./gradlew :explorer:testDebugUnitTest --tests io.github.ole.funcexplorer.platform.ReadinessRepositoryTest :explorer:assembleDebug` | ❌ W0 | ⬜ pending |
| 06-04-01 | 06-04 | 2 | AOSP-04 | T-06-04 / T-06-05 | Red-green provider task ends with exactly one protected zero-argument function, deterministic marker, and release build green | generated-contract unit + build | `./gradlew :explorer-smoke-provider:testDebugUnitTest --tests io.github.ole.funcexplorer.smokeprovider.SmokeProviderContractTest :explorer-smoke-provider:assembleRelease` | ❌ W0 | ⬜ pending |
| 06-03-01 | 06-03 | 3 | AOSP-03 | T-06-01 | Dashboard state never exposes smoke review while blocked | unit | `./gradlew :explorer:testDebugUnitTest --tests io.github.ole.funcexplorer.readiness.ReadinessViewModelTest` | ❌ W0 | ⬜ pending |
| 06-03-02 | 06-03 | 3 | AOSP-03 | T-06-01 / T-06-05 | Always-visible cards expose bounded copyable evidence and blocked routing | unit + Compose compile | `./gradlew :explorer:testDebugUnitTest :explorer:compileDebugAndroidTestKotlin :explorer:assembleDebug` | ❌ W0 | ⬜ pending |
| 06-06-01 | 06-06 | 3 | AOSP-02 / AOSP-04 | T-06-03 / T-06-04 | Fixture contracts assert exact host/instrument refusal exit, stage, and message; arbitrary nonzero exits fail | shell contract | `bash -n scripts/validate-phase6-aosp-bundle.sh && bash -n scripts/verify-installed-phase6.sh && bash -n scripts/test-phase6-validators.sh && ./scripts/test-phase6-validators.sh` | ❌ W0 | ⬜ pending |
| 06-09-01 | 06-09 | 4 | AOSP-02 | T-06-01 / T-06-03 | Only current unsigned prebuilts and exact same-partition allowlist are staged without weakening the validator refusal contracts | shell contract + build | `./gradlew :explorer:stageAospPrebuilts && ./scripts/validate-phase6-aosp-bundle.sh && ./scripts/test-phase6-validators.sh` | ❌ W0 | ⬜ pending |
| 06-09-02 | 06-09 | 4 | AOSP-02 | T-06-03 | Generic product integration and clean-image evidence instructions remain bundle-consistent | shell contract | `./scripts/validate-phase6-aosp-bundle.sh && ./scripts/test-phase6-validators.sh && test -s aosp/packages/apps/funcexplorer/README.md` | ❌ W0 | ⬜ pending |
| 06-05-01 | 06-05 | 4 | AOSP-04 | T-06-01 / T-06-02 | Fixed review consumes one authorization before one dispatch and never retries | unit | `./gradlew :explorer:testDebugUnitTest --tests io.github.ole.funcexplorer.smoke.SmokeStateMachineTest` | ❌ W0 | ⬜ pending |
| 06-05-02 | 06-05 | 4 | AOSP-04 | T-06-01 / T-06-02 / T-06-05 | Fixed alpha10 dispatch and bounded stage evidence are wired to the dashboard | unit + Compose compile + release build | `./gradlew :explorer:testDebugUnitTest :explorer:compileDebugAndroidTestKotlin :explorer:assembleRelease` | ❌ W0 | ⬜ pending |
| 06-08-01 | 06-08 | 5 | AOSP-02 / AOSP-04 | T-06-01 / T-06-03 / T-06-04 | After host-side outputs, product-builder preflight records the exact Android 16 acceptance authority, builder environment, user, flag/service viability, bounded indexing policy, and named approval without invented values | record contract + human | `test -s .planning/phases/06-authorized-explorer-foundation/06-ACCEPTANCE-AUTHORITY.md && grep -Eq '^Android 16 branch:' .planning/phases/06-authorized-explorer-foundation/06-ACCEPTANCE-AUTHORITY.md && grep -Eq '^Immutable revision:' .planning/phases/06-authorized-explorer-foundation/06-ACCEPTANCE-AUTHORITY.md && grep -Eq '^Lunch target:' .planning/phases/06-authorized-explorer-foundation/06-ACCEPTANCE-AUTHORITY.md && grep -Eq '^Builder environment:' .planning/phases/06-authorized-explorer-foundation/06-ACCEPTANCE-AUTHORITY.md && grep -Eq '^Interactive user policy:' .planning/phases/06-authorized-explorer-foundation/06-ACCEPTANCE-AUTHORITY.md && grep -Eq '^Flag viability evidence:' .planning/phases/06-authorized-explorer-foundation/06-ACCEPTANCE-AUTHORITY.md && grep -Eq '^Service viability evidence:' .planning/phases/06-authorized-explorer-foundation/06-ACCEPTANCE-AUTHORITY.md && grep -Eq '^Metadata poll interval seconds: [1-9][0-9]*$' .planning/phases/06-authorized-explorer-foundation/06-ACCEPTANCE-AUTHORITY.md && grep -Eq '^Metadata maximum attempts: [1-9][0-9]*$' .planning/phases/06-authorized-explorer-foundation/06-ACCEPTANCE-AUTHORITY.md && grep -Eq '^Product-builder approval: APPROVED by .+' .planning/phases/06-authorized-explorer-foundation/06-ACCEPTANCE-AUTHORITY.md` | ❌ W0 | ⬜ pending |
| 06-07-01 | 06-07 | 6 | AOSP-02 / AOSP-03 / AOSP-04 | T-06-01 / T-06-02 / T-06-03 / T-06-04 / T-06-05 | Selected clean image proves placement, grant, scoped visibility, diagnostics, and exactly one reviewed Binder call | full local + installed image + human | `./gradlew :explorer:assembleDebug :explorer:assembleRelease :explorer:testDebugUnitTest :explorer:compileDebugAndroidTestKotlin :explorer-smoke-provider:assembleRelease :explorer-smoke-provider:testDebugUnitTest && ./scripts/validate-phase6-aosp-bundle.sh` followed by installed verification and human approval | ❌ W0 | ⬜ pending |

*Status: ⬜ pending · ✅ green · ❌ red · ⚠️ flaky*

Threat references:

- **T-06-01:** Unauthorized or insufficiently gated cross-package execution.
- **T-06-02:** Duplicate dispatch or replay of a one-call authorization.
- **T-06-03:** Stale, replaced, or incorrectly placed AOSP prebuilt/allowlist artifacts.
- **T-06-04:** Same-package or provider-coupled smoke proof presented as independent cross-package evidence.
- **T-06-05:** Provider-controlled or over-broad diagnostic data exposed in UI/logs.

---

## Wave 0 Requirements

- [ ] `explorer/src/test/.../ReadinessRepositoryTest.kt` — support, permission, visibility, discovery, and enabled-state classification for AOSP-03
- [ ] `explorer/src/test/.../SmokeStateMachineTest.kt` — review, single authorization, consumed token, and no-retry contract for AOSP-04
- [ ] `explorer/src/test/.../ExplorerIndependenceTest.kt` or equivalent validator rule — no Functions Todo coupling for AOSP-01
- [ ] `explorer/src/androidTest/.../ReadinessScreenTest.kt` — always-visible evidence cards, blocked routes, copy affordance, semantics, and large text
- [ ] `explorer-smoke-provider/src/test/.../SmokeProviderContractTest.kt` — exactly one zero-argument deterministic global function and protected exported service
- [ ] `scripts/validate-phase6-aosp-bundle.sh` — deterministic host-side bundle, signing-input, allowlist, and forbidden-policy audit for AOSP-02
- [ ] `scripts/verify-installed-phase6.sh` — clean-image package placement, permission, service, visibility, metadata, identity, hash, and smoke evidence for AOSP-02/AOSP-04
- [ ] `scripts/test-phase6-validators.sh` plus deterministic fixtures — exact exit/stage/message contracts for incomplete bundle and installed-verifier refusal scenarios
- [ ] Test/build configuration for the new `:explorer` and `:explorer-smoke-provider` modules
- [ ] `06-ACCEPTANCE-AUTHORITY.md` — approved product-builder preflight after host-side implementation and before clean-image installed acceptance

---

## Manual-Only Verifications

| Behavior | Requirement | Why Manual | Test Instructions |
|----------|-------------|------------|-------------------|
| AOSP product parses the supplied Soong modules and installs both APKs plus permission XML to the required `/product` paths | AOSP-02 | This repository has no selected AOSP checkout, branch, or lunch target | Select and record the Android 16 branch/revision and lunch target; inherit the supplied product fragment; build a clean image; boot it; run `./scripts/verify-installed-phase6.sh`; retain fingerprint and artifact hashes |
| Readiness dashboard clearly distinguishes service availability, permission denial, visibility failure, missing indexed metadata, disabled function, and ready state | AOSP-03 | Final platform grant, visibility, indexing, device semantics, and copy affordances require the installed product | Open Explorer on the clean image; exercise or capture every gated state; confirm exact copyable evidence and remediation; verify discovery/execution routes remain absent until ready |
| Fixed smoke review and one explicit authorization execute exactly one cross-package call with the expected deterministic result | AOSP-04 | Binder execution and human authorization UI cannot be proven by host tests | Confirm Explorer and fixture package/UID differ; review package, function ID, zero arguments, and harmless behavior; authorize once; verify discovery/readiness/dispatch/result stages; confirm repeat taps or recreation do not produce a second dispatch |

---

## Validation Sign-Off

- [x] All requirement areas have an automated verification target or Wave 0 dependency
- [x] Sampling continuity contract forbids three consecutive tasks without automated verification
- [x] Wave 0 covers every currently missing test or validator
- [x] No watch-mode flags
- [x] Local feedback latency target is below 180 seconds
- [x] `nyquist_compliant: true` set in frontmatter
- [x] Planner has replaced all `TBD-*` task mappings with final plan/task IDs
- [ ] Plan 06-08 records and approves the clean Android 16 branch/revision, lunch target, builder environment, interactive user, App Functions flag/service viability, bounded indexing policy, and named approval after host-side work and before Plan 06-07; no value is inferred from host tests

**Approval:** pending
