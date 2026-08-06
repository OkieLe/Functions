---
phase: 26-release-privileged-acceptance
verified: 2026-08-06T06:36:31Z
status: gaps_found
score: 2/3 must-haves verified
behavior_unverified: 1
overrides_applied: 0
gaps:
  - truth: "On an authorized Android 16+/AOSP image, a verifier completes package entry, discovery, review, exactly one Todo invocation, visible result correlation, and reopened SDK history."
    status: failed
    reason: "The current installed verifier does not bind its PASS result to the supplied Explorer, smoke-provider, Todo APK, or bundle artifacts. It accepts an arbitrary existing non-APK file as --todo-apk and emits no APK/bundle SHA-256 values, so the checked-in PASS report cannot establish the required artifact identity/provenance for the authorized image."
    artifacts:
      - path: "scripts/verify-installed-phase6.sh"
        issue: "Only checks -f for --explorer-apk, --provider-apk, and --todo-apk; it neither validates the inputs nor hashes/records them in the PASS report."
      - path: ".planning/phases/26-release-privileged-acceptance/26-AOSP-ACCEPTANCE.md"
        issue: "Contains review-evidence SHA-256 but no APK or AOSP bundle-policy SHA-256 inputs required by the phase acceptance contract."
    missing:
      - "Validate all supplied APK inputs as the expected unsigned/package-identified artifacts and validate/hash the AOSP bundle inputs."
      - "Publish those immutable SHA-256 values in the machine report, then perform a new authorized-image run with the hardened verifier and preserve its PASS report plus review evidence."
behavior_unverified_items:
  - truth: "The authorized-image Explorer UI completes the reviewed one-dispatch Todo journey and shows matching reopened SDK history."
    test: "On the authorized image, run the hardened installed verifier with actual staged APKs and bundle, then perform the documented Explorer package-entry-to-history flow once."
    expected: "The verifier publishes a report bound to the artifact/bundle hashes; the human record shows one dispatch, one matching Todo row, and matching reopened history correlation."
    why_human: "The checked-in prose evidence asserts visual/runtime observations, but no current executable test or identity-bound report independently exercises that privileged device flow."
---

# Phase 26: Release & Privileged Acceptance Verification Report

**Phase Goal:** The migrated Explorer workflow is verifiably consumable as a release artifact and works on its authorized Android 16+/AOSP path.
**Verified:** 2026-08-06T06:36:31Z
**Status:** gaps_found
**Re-verification:** No — initial verification

## Goal Achievement

### Observable Truths

| # | Truth | Status | Evidence |
| --- | --- | --- | --- |
| 1 | Artifact-style consumer builds and exercises the public API/AAR boundary without source/internal SDK dependencies. | ✓ VERIFIED | `phase22IsolatedArtifactConsumerProbe` passed. The isolated build resolves exactly the staged API/AAR coordinates; `IsolatedExplorerWorkflowReleaseTest` exercises discovery, issued selection, preparation, immutable confirmation, one invoke, typed consumed rejection, and filtered history. |
| 2 | AOSP assets/instructions identify migrated Explorer dependency, sole privilege, and scoped discovery. | ✓ VERIFIED | Current `Android.bp`, product fragment, allowlist, README, and validators pass `validate-phase6-aosp-bundle.sh` and refusal contracts. Explorer is the sole `/product/priv-app` module granted `EXECUTE_APP_FUNCTIONS`; Todo is outside the generic fragment and `QUERY_ALL_PACKAGES` is rejected. |
| 3 | Authorized Android 16+/AOSP Todo journey is identity-bound proof of package entry through reopened SDK history. | ✗ FAILED | The report/review SHA link is intact, but current `verify-installed-phase6.sh` accepts arbitrary existing files as APK inputs and publishes no APK/bundle hashes. A synthetic run passed with `aosp/.../Android.bp` supplied as `--todo-apk`, proving the required artifact provenance is not enforced. |

**Score:** 2/3 truths verified (1 present, behavior-unverified)

### Required Artifacts

| Artifact | Expected | Status | Details |
| --- | --- | --- | --- |
| `.../IsolatedExplorerWorkflowReleaseTest.kt` | Artifact-only public workflow tracer | ✓ VERIFIED | Substantive public-interface fake; wired into `testDebugUnitTest` through `assertReleaseWorkflowUsesPublicSdkOnly`. |
| `docs/sdk-release-evidence.md` | Truthful REL-01/AOSP-02 separation | ✓ VERIFIED | Explicitly says the deterministic fake is not runtime proof and calls the prior AOSP report historical. |
| `aosp/packages/apps/funcexplorer/README.md` | Generic AOSP integration/preflight instructions | ✓ VERIFIED | Explains restricted Explorer privilege, smoke-only preflight, manual Todo install, and evidence boundary. |
| `scripts/validate-phase6-aosp-bundle.sh` | Generic AOSP authorization/generated-artifact guard | ✓ VERIFIED | Validates module/permission/visibility/package/signing/ignore policy and emits policy/staged APK hashes. |
| `scripts/verify-installed-phase6.sh` | Identity-bound installed Todo acceptance publisher | ✗ STUB FOR PROVENANCE | Device checks and human-evidence parsing are substantive, but the required supplied artifact and bundle identity checks are absent. |

### Key Link Verification

| From | To | Via | Status | Details |
| --- | --- | --- | --- | --- |
| Fixture root Gradle build | isolated consumer build | staged Maven repository and exact SDK coordinates | ✓ WIRED | Passing probe executed the source guards plus isolated unit tests. |
| `Android.bp` | `funcexplorer-product.mk` | three generic product modules | ✓ WIRED | Validator and product fragment agree on Explorer, smoke provider, and allowlist only. |
| Privapp XML | Explorer manifest | sole privileged permission and service query | ✓ WIRED | Allowlist grants only `EXECUTE_APP_FUNCTIONS`; manifest requests it and declares App Function service visibility. |
| Installed verifier | supplied APK/bundle identity | argument validation plus PASS report hashes | ✗ NOT_WIRED | Inputs are only existence-checked and do not reach the report as hashes. |

### Data-Flow Trace (Level 4)

| Artifact | Data Variable | Source | Produces Real Data | Status |
| --- | --- | --- | --- | --- |
| `IsolatedExplorerWorkflowReleaseTest.kt` | issued descriptor/history record | deterministic staged-public fake | Deliberate test-local data | ✓ FLOWING within REL-01’s permitted fake seam |
| `verify-installed-phase6.sh` | `todo_apk`, Explorer/provider APK, bundle inputs | command-line paths | Only file existence; not package identity or report hash | ✗ DISCONNECTED provenance |

### Behavioral Spot-Checks

| Behavior | Command | Result | Status |
| --- | --- | --- | --- |
| Staged public workflow executes | `./gradlew :agent-sdk-host-fixture:phase22IsolatedArtifactConsumerProbe --no-daemon` | `BUILD SUCCESSFUL` | ✓ PASS |
| Generic AOSP refusal contracts | `./scripts/test-phase6-validators.sh` | `PASS: exact reusable AOSP validator refusal contracts` | ✓ PASS |
| Generic AOSP bundle validation | `./scripts/validate-phase6-aosp-bundle.sh` | `PASS: reusable AOSP host bundle contract is consistent.` | ✓ PASS |
| Installed verifier rejects non-APK Todo input | Current verifier with `--todo-apk aosp/.../Android.bp` and fake ADB | Exit 0; published PASS | ✗ FAIL |

### Probe Execution

| Probe | Command | Result | Status |
| --- | --- | --- | --- |
| Isolated artifact consumer | `./gradlew :agent-sdk-host-fixture:phase22IsolatedArtifactConsumerProbe --no-daemon` | exit 0 | PASS |
| AOSP validators | `./scripts/test-phase6-validators.sh` | exit 0 | PASS |

### Requirements Coverage

| Requirement | Source Plan | Description | Status | Evidence |
| --- | --- | --- | --- | --- |
| REL-01 | 26-01 | Public staged API JAR/AAR consumer workflow | ✓ SATISFIED | Isolated probe passed with public-only source/dependency guards. |
| AOSP-01 | 26-02 | Migrated generic Explorer package/policy/scoped discovery assets | ✓ SATISFIED | Static bundle validator and mutation/refusal tests passed. |
| AOSP-02 | 26-03 | Authorized Todo discovery-to-history acceptance | ✗ BLOCKED | Historic human record is present, but current verifier does not bind the PASS to supplied APK/bundle identity and cannot prove the preserved report used correct artifacts. |

### Anti-Patterns Found

| File | Line | Pattern | Severity | Impact |
| --- | --- | --- | --- | --- |
| `scripts/verify-installed-phase6.sh` | 28 | `-f` is the sole check for all claimed artifact inputs | 🛑 Blocker | A non-APK can satisfy `--todo-apk`; accepted PASS does not establish artifact provenance. |
| `scripts/verify-installed-phase6.sh` | 101 | PASS report has no supplied APK/bundle SHA-256 fields | 🛑 Blocker | The report fails the plan’s identity-bound SHA-256 evidence contract. |

### Human Verification Required After Gap Closure

### 1. Re-run hardened authorized AOSP acceptance

**Test:** Supply actual identified Explorer, smoke-provider, Todo APKs, and AOSP bundle to the hardened verifier on the recorded Android 16+/AOSP target; then perform the one-dispatch Explorer workflow.
**Expected:** A fresh PASS report includes the validated artifact/bundle hashes and references the matching review-evidence hash; the UI evidence shows one Todo row and reopened matching history correlation.
**Why human:** Real privileged platform placement, Binder invocation, and visual UI behavior cannot be established by host-side static tests or the fake ADB fixture.

### Gaps Summary

REL-01 and AOSP-01 are currently demonstrated. AOSP-02 is not: the hardened verifier’s current PASS condition can be met with a text file masquerading as the Todo APK and does not retain the phase-required APK/bundle hashes. This breaks the identity/provenance link between a claimed authorized-image run and the release artifacts. Fix that enforcement and preserve a fresh authorized-image report before advancing Phase 26.

---

_Verified: 2026-08-06T06:36:31Z_
_Verifier: the agent (gsd-verifier)_
