---
phase: 26-release-privileged-acceptance
plan: 04
subsystem: acceptance
tags: [android-16, aosp, app-functions, provenance, sha-256, security]
requires:
  - phase: 26-03
    provides: authorized one-dispatch Todo acceptance flow and separate human review contract
provides:
  - fail-closed APK and generic AOSP bundle provenance validation
  - fresh identity-bound AOSP acceptance report with privacy-safe review linkage
affects: [AOSP-02, release-evidence, privileged-acceptance]
tech-stack:
  added: []
  patterns: [package-identified supplied APKs, SHA-256-bound evidence, atomic PASS/BLOCKED reports]
key-files:
  created:
    - .planning/phases/26-release-privileged-acceptance/26-04-AOSP-ACCEPTANCE.md
    - .planning/phases/26-release-privileged-acceptance/26-04-AOSP-REVIEW-EVIDENCE.md
  modified:
    - scripts/verify-installed-phase6.sh
    - scripts/test-phase6-validators.sh
    - aosp/packages/apps/funcexplorer/README.md
    - .planning/phases/26-release-privileged-acceptance/26-AOSP-REVIEW-EVIDENCE.template.md
decisions:
  - "Acceptance reports bind all supplied APK and generic AOSP policy inputs to SHA-256 values before PASS or post-validation BLOCKED publication."
  - "The 26-04 report links the complete reviewer evidence only by path and SHA-256; fixture phrases and Todo stable IDs remain private."
metrics:
  duration: 2m
  completed: 2026-08-06
status: complete
---

# Phase 26 Plan 04: Hardened AOSP Provenance Acceptance Summary

**A fresh authorized Android 16/AOSP acceptance report now binds the exact Explorer, smoke-provider, Todo, and AOSP policy inputs to immutable SHA-256 evidence while retaining the one-dispatch human record separately.**

## Accomplishments

- Refused arbitrary, malformed, uninspectable, and wrongly packaged supplied APKs before acceptance publication.
- Bound the report to the Explorer, smoke-provider, Todo, `Android.bp`, product fragment, and privileged-permission XML SHA-256 values.
- Preserved fresh `26-04` machine and human evidence after exactly one manual `searchTodos` authorization; historical `26-AOSP-*` records were unchanged.

## Task Commits

1. **Task 1: Prove one fail-closed input-to-report provenance path** — `9ea2110` (RED), `a0c72ef` (implementation).
2. **Task 2: Bind the generic AOSP bundle policy and evidence documents to the same report** — `38e0712` (RED), `977d29f` (implementation).
3. **Task 3: Capture one fresh authorized AOSP acceptance with hardened provenance** — `ec4cd03` (fresh report and companion review evidence).

## Verification

- `./scripts/test-phase6-validators.sh` — PASS; refusal coverage includes non-archives, corrupt archives, failed inspection, package mismatches, omitted/tampered provenance, and reviewer-data leakage.
- `./scripts/validate-phase6-aosp-bundle.sh` — PASS; emitted staged Explorer/smoke and required policy SHA-256 values match the fresh report.
- Independently recomputed all six report digests (three APKs, `Android.bp`, product fragment, and permission XML) plus the review hash — PASS.
- Confirmed the fresh report is `PASS`, contains only path/hash linkage to its companion review, and excludes the fixture phrase and Todo stable ID — PASS.
- Confirmed `26-AOSP-ACCEPTANCE.md` and `26-AOSP-REVIEW-EVIDENCE.md` are unchanged — PASS.
- Confirmed the companion review header is `COMPLETE`, records one authorized dispatch, no retry/replay, one matching Todo row, and matching reopened-history correlation — PASS.

## Decisions Made

- Acceptance eligibility is fail-closed on both APK package identity and generic AOSP policy provenance.
- The authorized human journey remains exactly one manual dispatch; this closeout did not invoke, retry, or replay Todo.

## Deviations from Plan

None - plan executed exactly as written.

## Self-Check: PASSED

- All created evidence files exist and every task commit is present in Git history.
- The fresh report's six artifact/policy SHA-256 values and companion-review SHA-256 equal freshly calculated values.
