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
| TBD-AOSP-01 | TBD | TBD | AOSP-01 | — | Explorer has no provider/Todo code dependency | unit + build contract | `./gradlew :explorer:assembleDebug :explorer:dependencies` plus independence assertions | ❌ W0 | ⬜ pending |
| TBD-AOSP-02 | TBD | TBD | AOSP-02 | T-06-03 | Only current unsigned prebuilts and the exact same-partition allowlist are staged | shell contract + AOSP integration | `./gradlew :explorer:stageAospPrebuilts && ./scripts/validate-phase6-aosp-bundle.sh` | ❌ W0 | ⬜ pending |
| TBD-AOSP-03 | TBD | TBD | AOSP-03 | T-06-01 / T-06-05 | Readiness gates fail closed and expose bounded, actionable evidence | unit + Robolectric + Compose | `./gradlew :explorer:testDebugUnitTest :explorer:compileDebugAndroidTestKotlin` | ❌ W0 | ⬜ pending |
| TBD-AOSP-04 | TBD | TBD | AOSP-04 | T-06-01 / T-06-02 / T-06-04 | A fixed cross-package call requires one consumed authorization and returns the exact marker | unit + provider contract + installed image | `./gradlew :explorer-smoke-provider:testDebugUnitTest :explorer:testDebugUnitTest && ./scripts/verify-installed-phase6.sh` | ❌ W0 | ⬜ pending |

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
- [ ] Test/build configuration for the new `:explorer` and `:explorer-smoke-provider` modules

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
- [ ] Planner has replaced all `TBD-*` task mappings with final plan/task IDs
- [ ] Clean Android 16 AOSP branch, lunch target, interactive user, and App Functions flag state are recorded

**Approval:** pending
