---
phase: 26-release-privileged-acceptance
verified: 2026-08-06T07:28:40Z
status: gaps_found
score: 2/3 must-haves verified
behavior_unverified: 0
overrides_applied: 0
re_verification:
  previous_status: gaps_found
  previous_score: 2/3
  gaps_closed:
    - "Supplied Explorer, smoke-provider, Todo APK, and generic AOSP bundle-policy inputs are now archive/package validated and recorded as SHA-256 fields."
  gaps_remaining:
    - "The reported host APK hashes are not proven to equal the artifacts installed on the authorized target."
    - "The installed verifier can overwrite an immutable historical acceptance or review record through arbitrary --report or --review-evidence paths."
  regressions: []
gaps:
  - truth: "On an authorized Android 16+/AOSP image, a verifier completes package entry, discovery, review, exactly one Todo invocation, visible result correlation, and reopened SDK history."
    status: failed
    reason: "The 26-04 report hashes host-supplied APK paths but never binds them to the APKs installed on the target or to an image-build manifest. A same-package, different-binary target can therefore yield PASS with unrelated hashes. The verifier also permits --report to replace the named immutable historical record, violating the frozen-evidence safety boundary."
    artifacts:
      - path: "scripts/verify-installed-phase6.sh"
        issue: "Lines 28-34 hash only host paths; lines 71-74 establish device package/path/metadata but never compare an installed APK or image-manifest digest. Lines 40-47 and 135 atomically replace any report path without rejecting historical evidence filenames."
      - path: "scripts/test-phase6-validators.sh"
        issue: "Covers host archive/package and report-label checks but has no target-artifact mismatch, image-manifest, historical-path refusal, or preservation regression."
    missing:
      - "For Todo, compare the supplied APK digest with the installed APK obtained from the target; for product Explorer/smoke inputs, validate a build/image manifest that binds their source digests to the flashed target fingerprint."
      - "Canonicalize output paths and reject writes to 26-AOSP-ACCEPTANCE.md and 26-AOSP-REVIEW-EVIDENCE.md before any PASS/BLOCKED publication, with preservation regressions."
---

# Phase 26: Release & Privileged Acceptance Verification Report

**Phase Goal:** The migrated Explorer workflow is verifiably consumable as a release artifact and works on its authorized Android 16+/AOSP path.
**Verified:** 2026-08-06T07:28:40Z
**Status:** gaps_found
**Re-verification:** Yes — after Plan 26-04 gap closure

## Goal Achievement

### Observable Truths

| # | Truth | Status | Evidence |
| --- | --- | --- | --- |
| 1 | An artifact-style consumer can build and exercise the final public API/AAR boundary for the migrated Explorer workflow without source or internal SDK dependencies. | ✓ VERIFIED | `:agent-sdk-host-fixture:phase22IsolatedArtifactConsumerProbe --no-daemon` passed. Its isolated build runs the artifact-resolution and public-only guards, then the staged workflow test completes discovery → selection → preparation → immutable confirmation → one invocation → typed consumed rejection → filtered history. |
| 2 | AOSP integration assets and validation instructions identify the migrated Explorer package, dependencies, privileged permissions, and package-scoped discovery configuration. | ✓ VERIFIED | `test-phase6-validators.sh` and `validate-phase6-aosp-bundle.sh` passed. The latter confirms the exact generic module set, Explorer-only `EXECUTE_APP_FUNCTIONS`, scoped service visibility, ignored unsigned prebuilts, and emits the staged/policy digests. |
| 3 | On an authorized Android 16+/AOSP image, a verifier completes package entry, discovery, review, exactly one Todo invocation, visible result correlation, and reopened SDK history. | ✗ FAILED | The fresh 26-04 report and companion human record assert the journey and contain matching host-file hashes. However, the verifier has no device-side digest/image-manifest link: `pm path` checks only paths/package identity while all SHA-256 values come from host arguments. Its unrestricted report replacement can also overwrite frozen historical evidence. A PASS is therefore not identity-bound proof of the authorized target run. |

**Score:** 2/3 truths verified (0 present, behavior-unverified)

### Required Artifacts

| Artifact | Expected | Status | Details |
| --- | --- | --- | --- |
| `agent-sdk-host-fixture/isolated-artifact-consumer/.../IsolatedExplorerWorkflowReleaseTest.kt` | Artifact-only public workflow tracer | ✓ VERIFIED | Substantive deterministic fake implements only public `AppFunctionSdkClient` flow. The independently run probe exercises it and the public-source guard is wired into `testDebugUnitTest`. |
| `docs/sdk-release-evidence.md` | Truthful REL-01/AOSP-02 separation | ✓ VERIFIED | It explicitly limits `ReleasedPublicWorkflowFixture` to deterministic REL-01 evidence and says it is not Android-AAR or AOSP-runtime proof. |
| `aosp/packages/apps/funcexplorer/README.md` | Generic AOSP integration/preflight instructions | ✓ VERIFIED | Documents Explorer's narrow privilege/scoped discovery, smoke-only preflight, post-boot Todo install, and separate 26-04 evidence. |
| `scripts/validate-phase6-aosp-bundle.sh` | Generic AOSP authorization/generated-artifact guard | ✓ VERIFIED | Substantive checks reject product coupling, broad visibility, invalid package/signing/ignore policy, and emit relevant hashes. |
| `scripts/verify-installed-phase6.sh` | Identity-bound installed Todo acceptance publisher | ✗ PARTIAL | It now fail-closes host archive/package/policy inputs and publishes their hashes, but those hashes are not linked to the target's installed artifacts; arbitrary output paths also permit historical evidence replacement. |
| `26-04-AOSP-ACCEPTANCE.md` + `26-04-AOSP-REVIEW-EVIDENCE.md` | Fresh machine/human authorized-image evidence | ⚠️ PRESENT, NOT IDENTITY-BOUND | Report is PASS, privacy-safe, and all seven recorded hashes equal current host files. Its evidence cannot establish that those files produced the running device image or installed Todo binary. |

### Key Link Verification

| From | To | Via | Status | Details |
| --- | --- | --- | --- | --- |
| Fixture root Gradle build | isolated consumer build | fixture-owned staged Maven repo and exact SDK coordinates | ✓ WIRED | Probe ran `assertArtifactOnlyResolution`, `assertReleaseRuntimeUsesPublicSdkOnly`, and `assertReleaseWorkflowUsesPublicSdkOnly` before unit tests. |
| `Android.bp` | `funcexplorer-product.mk` | three generic product modules | ✓ WIRED | Host validator plus refusal suite confirm Explorer, smoke provider, and allowlist are the complete product set. |
| Privapp XML | Explorer manifest | sole privileged permission and scoped service visibility | ✓ WIRED | Host validator verifies the allowlist and manifest literals; no broad package-visibility policy is allowed. |
| Installed verifier | supplied APK/bundle identity on authorized target | package validation, target comparison, and report provenance | ✗ NOT_WIRED | `validate_supplied_apk` and `capture_provenance` inspect/hash host paths; target checks only obtain `pm path`, package dumps, and metadata. No target APK digest, image-input manifest, or comparison exists. |
| Installed verifier | immutable historical acceptance records | protected output-path handling | ✗ NOT_WIRED | `publish_blocked` and PASS publication use `mv "$tmp" "$report"` for arbitrary paths. No historical-name/path rejection exists. |

### Data-Flow Trace (Level 4)

| Artifact | Data Variable | Source | Produces Real Data | Status |
| --- | --- | --- | --- | --- |
| `IsolatedExplorerWorkflowReleaseTest.kt` | issued descriptor and terminal history record | permitted deterministic staged-public fake | Deliberate test-local data | ✓ FLOWING within REL-01's allowed boundary |
| `verify-installed-phase6.sh` | provenance rows | host `--explorer-apk`, `--provider-apk`, `--todo-apk`, and `--bundle-root` paths | Yes, but only host-file data | ⚠️ STATIC WITH RESPECT TO TARGET — no value originates from the installed APKs/image |
| `verify-installed-phase6.sh` | `explorer_path`, `smoke_path`, `todo_path` | `adb shell pm path` | Device package placement/path strings | ✗ DISCONNECTED FROM PROVENANCE — never hashed or compared to reported artifacts |

### Behavioral Spot-Checks

| Behavior | Command | Result | Status |
| --- | --- | --- | --- |
| Staged public workflow executes through artifact-only boundary | `./gradlew :agent-sdk-host-fixture:phase22IsolatedArtifactConsumerProbe --no-daemon` | `BUILD SUCCESSFUL`; all three isolated boundary guards executed | ✓ PASS |
| Generic AOSP refusal contracts | `./scripts/test-phase6-validators.sh` | `PASS: exact reusable AOSP validator refusal contracts` | ✓ PASS |
| Generic AOSP bundle validation | `./scripts/validate-phase6-aosp-bundle.sh` | `PASS`; output hashes exactly match 26-04 report | ✓ PASS |
| Fresh report hash integrity | `shasum -a 256` over three APKs, three bundle policy files, and 26-04 review evidence | All seven recomputed digests equal the report fields | ✓ PASS (host files only) |
| Reported APK hashes are proven to match target artifacts | Static trace of `verify-installed-phase6.sh` | No `adb pull`/`exec-out`, device-side hash, build manifest, or comparison after `pm path` | ✗ FAIL |
| Historical reports are write-protected | Static trace of `verify-installed-phase6.sh` | Arbitrary `--report` reaches `mv` on both BLOCKED and PASS paths; no refusal test exists | ✗ FAIL |

### Probe Execution

| Probe | Command | Result | Status |
| --- | --- | --- | --- |
| Isolated artifact consumer | `./gradlew :agent-sdk-host-fixture:phase22IsolatedArtifactConsumerProbe --no-daemon` | exit 0 | PASS |
| AOSP validator suite | `./scripts/test-phase6-validators.sh` | exit 0 | PASS |

### Requirements Coverage

| Requirement | Source Plan | Description | Status | Evidence |
| --- | --- | --- | --- | --- |
| REL-01 | 26-01 | Staged public API JAR/AAR consumer workflow | ✓ SATISFIED | Independently executed staged probe confirms public-only discovery-to-history workflow. |
| AOSP-01 | 26-02 | Migrated generic Explorer package/policy/scoped discovery assets | ✓ SATISFIED | Static validator and refusal suite pass against the generic bundle. |
| AOSP-02 | 26-03, 26-04 | Authorized Todo discovery-to-history acceptance | ✗ BLOCKED | Existing 26-04 human/machine documents are not enough: the implementation does not cryptographically bind their host hashes to the binaries used by the target, and it does not preserve immutable historical records. |

### Anti-Patterns Found

| File | Line | Pattern | Severity | Impact |
| --- | --- | --- | --- | --- |
| `scripts/verify-installed-phase6.sh` | 28-34, 71-74 | Host-only provenance with no installed-artifact/image-manifest comparison | 🛑 BLOCKER | A different APK sharing the expected package can be installed on the target while a report records the hash of another host APK. This fails the plan's identity-bound acceptance claim (CR-01). |
| `scripts/verify-installed-phase6.sh` | 40-47, 135 | Arbitrary `--report` atomically replaces any file | 🛑 BLOCKER | Violates the locked README/Plan 26-04 immutable-historical-record boundary; a typo or automation can destroy the accepted historical record (CR-02). |
| `scripts/test-phase6-validators.sh` | 234-250 | Presence-only report assertions | ⚠️ Warning | It checks labels but neither target-artifact binding nor historical-path preservation, allowing both CR-01 and CR-02 regressions to pass. |

### Gaps Summary

Plan 26-04 successfully fixed the original gap: host inputs are now real archives with correct manifest packages, bundle policy inputs are validated, and the machine report records SHA-256 values without leaking reviewer-only values. The old historical files are also unchanged in the current Git history.

That is not sufficient for AOSP-02. The claimed hashes are not tied to the software that actually ran on the authorized Android target. A verifier must compare the Todo input against a target-derived installed APK digest and must validate Explorer/smoke staging through a build/image manifest bound to the target fingerprint. Additionally, the output path must reject the two historical record paths before any atomic publication. Until both controls and their negative regressions exist, the authorized acceptance report is evidence of an asserted run, not verifiable identity-bound proof of that run.

---

_Verified: 2026-08-06T07:28:40Z_
_Verifier: the agent (gsd-verifier)_
