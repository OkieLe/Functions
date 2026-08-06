---
phase: 26-release-privileged-acceptance
reviewed: 2026-08-06T07:24:45Z
depth: standard
files_reviewed: 5
files_reviewed_list:
  - scripts/verify-installed-phase6.sh
  - scripts/test-phase6-validators.sh
  - scripts/testdata/phase6/fake-adb.sh
  - aosp/packages/apps/funcexplorer/README.md
  - .planning/phases/26-release-privileged-acceptance/26-AOSP-REVIEW-EVIDENCE.template.md
findings:
  critical: 2
  warning: 1
  info: 0
  total: 3
status: issues_found
---

# Phase 26: Code Review Report

**Reviewed:** 2026-08-06T07:24:45Z
**Depth:** standard
**Files Reviewed:** 5
**Status:** issues_found

## Summary

The archive/package refusal checks and private-value report filtering are present, and the host validator contract passes. However, a PASS still does not cryptographically connect any supplied APK to the APK installed on the device, and the command can overwrite the explicitly immutable historical evidence files. The regression suite also does not cover those trust-boundary failures.

## Critical Issues

### CR-01: Provenance hashes are not bound to the packages actually used on the target

**File:** `scripts/verify-installed-phase6.sh:61`
**Issue:** The script validates and hashes host-supplied APKs, but the device checks at lines 71–74 establish only package names, placement, and metadata. Nothing compares the Todo APK hash to the installed `/data/app/.../base.apk`, and nothing establishes that the staged Explorer/smoke APKs were the source inputs for the booted image. A different, valid APK with the same package name can therefore be supplied and hashed while the target runs another build; the resulting PASS report falsely presents those hashes as the artifacts used by acceptance.
**Fix:** Bind each reported input to the target before PASS. For Todo, pull/read the installed APK and compare its SHA-256 with `--todo-apk`. For Explorer and smoke, record a build-manifest or image-input digest generated during the authorized build that binds the staged unsigned inputs to the flashed image, then have this verifier validate that manifest against the supplied hashes and target fingerprint. Add negative tests where fake ADB reports the same package but a different installed artifact/build manifest.

### CR-02: The verifier can overwrite the historical evidence that the contract marks immutable

**File:** `scripts/verify-installed-phase6.sh:40`
**Issue:** `--report` and `--review-evidence` accept arbitrary existing file paths. `publish_blocked` and the PASS path atomically replace `--report`; thus an operator typo or scripted invocation using `26-AOSP-ACCEPTANCE.md` destroys the historical record, despite the README/template requiring it remain immutable. The tool must enforce this safety boundary rather than relying on prose.
**Fix:** Canonicalize paths and reject the historical filenames (or require the exact new `26-04-AOSP-ACCEPTANCE.md` and `26-04-AOSP-REVIEW-EVIDENCE.md` paths) before any call to `publish_blocked`. Add a regression that supplies each historical path and proves its content and hash remain unchanged.

## Warnings

### WR-01: The provenance test only checks labels, not integrity or blocked-report coverage

**File:** `scripts/test-phase6-validators.sh:234`
**Issue:** `assert_pass_report` merely searches for the six label strings. It never recomputes and compares the emitted values with the fixtures, never verifies a post-validation BLOCKED report includes all provenance rows, and never tests the required historical-path refusal. Consequently the suite passes even when report digests are wrong, absent values are substituted, or the immutable-report boundary is regressed.
**Fix:** Parse each report row and compare it to `shasum -a 256` of its fixture; induce a failure after `capture_provenance`/device preflight and assert the BLOCKED report contains identical validated hashes. Add the historical-path preservation and installed-artifact mismatch cases.

---

_Reviewed: 2026-08-06T07:24:45Z_
_Reviewer: the agent (gsd-code-reviewer)_
_Depth: standard_
