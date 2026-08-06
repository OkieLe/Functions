---
phase: 26-release-privileged-acceptance
plan: 03
subsystem: acceptance
tags: [android-16, aosp, app-functions, todo, evidence, security]
requires:
  - phase: 26-01
    provides: release artifact proof separated from privileged acceptance
  - phase: 26-02
    provides: reusable generic Explorer AOSP bundle
provides:
  - fail-closed installed Todo acceptance verifier and refusal suite
  - privacy-separated one-dispatch reviewer record and identity-bound PASS evidence
affects: [AOSP-02, release-evidence, privileged-acceptance]
tech-stack:
  added: []
  patterns: [path-and-hash-only machine evidence, one-dispatch human authorization]
key-files:
  created:
    - .planning/phases/26-release-privileged-acceptance/26-AOSP-REVIEW-EVIDENCE.template.md
    - .planning/phases/26-release-privileged-acceptance/26-AOSP-ACCEPTANCE.md
    - .planning/phases/26-release-privileged-acceptance/26-AOSP-REVIEW-EVIDENCE.md
  modified:
    - scripts/verify-installed-phase6.sh
    - scripts/test-phase6-validators.sh
key-decisions:
  - "D-08 was approved: exactly one manually reviewed searchTodos dispatch; no retry or replay after review begins."
  - "AOSP-02 passes only with separate machine PASS and human review evidence on an authorized image."
patterns-established:
  - "Keep fixture phrases and opaque Todo IDs exclusively in reviewer-controlled evidence; machine reports retain path and SHA-256 only."
requirements-completed: [AOSP-02]
coverage:
  - id: D1
    description: Fail-closed Todo image preflight and privacy-safe machine report
    requirement: AOSP-02
    verification:
      - kind: integration
        ref: ./scripts/test-phase6-validators.sh
        status: pass
      - kind: integration
        ref: ./scripts/validate-phase6-aosp-bundle.sh
        status: pass
    human_judgment: false
  - id: D2
    description: Authorized-image one-dispatch searchTodos result, Todo-row correlation, and reopened SDK history
    requirement: AOSP-02
    verification:
      - kind: manual_procedural
        ref: .planning/phases/26-release-privileged-acceptance/26-AOSP-ACCEPTANCE.md
        status: pass
      - kind: manual_procedural
        ref: .planning/phases/26-release-privileged-acceptance/26-AOSP-REVIEW-EVIDENCE.md
        status: pass
    human_judgment: true
    rationale: An authorized privileged AOSP runtime and the visually inspected immutable review/Todo/history flow cannot be proven by host tests.
duration: 2h 24m
completed: 2026-08-06
status: complete
---

# Phase 26 Plan 03: Authorized Todo Acceptance Summary

**An authorized Android 16/AOSP Todo journey now proves one reviewed `searchTodos` dispatch, a matching visible Todo row, and reopened SDK history without leaking private review data to the machine report.**

## Performance

- **Duration:** 2h 24m
- **Started:** 2026-08-06T11:53:04+08:00
- **Completed:** 2026-08-06T14:17:05+08:00
- **Tasks:** 3
- **Files modified:** 10

## Accomplishments

- Replaced smoke-only installed acceptance with exact Todo installation, service/metadata, privilege, and D-12 fail-closed checks.
- Enforced a reviewer record for one approval, one result, field-by-field Todo correlation, and matching reopened history correlation.
- Captured the authorized-image PASS report and separate review evidence; their linked SHA-256 values match.

## Task Commits

1. **Task 1: Approve irreversible one-dispatch contract** — product owner selected `approve-contract` before implementation.
2. **Task 2: Implement fail-closed Todo preflight and evidence publication** — `85aff4e` (test), `f2b5f49` (feat).
3. **Task 3: Complete authorized Android 16+/AOSP Todo acceptance** — `fae47b3` (docs evidence).

Supporting acceptance corrections: `e5e1017`, `5e6a524`, `d21c280`, and `3da2a16`.

## Evidence

- Machine PASS: `26-AOSP-ACCEPTANCE.md` records the authorized image identity, package placement, and only the review path/SHA-256.
- Human review: `26-AOSP-REVIEW-EVIDENCE.md` records the one authorization, one result, Todo row, and reopened history facts.
- The report's review SHA-256 matches the review file: `f89eb453a3c02c9bb3afe65057174ee26b147a997b3d5f71326a339c718e84eb`.

## Decisions Made

- Approved D-08 exactly-one-dispatch contract. An interrupted review is invalid and requires a newly prepared flow and review record.
- Treated smoke only as generic preflight; it cannot establish AOSP-02.

## Deviations from Plan

### Auto-fixed Issues

**1. [Rule 1 - Bug] Aligned Todo service/function component notation and response rendering with the installed runtime.**
- **Found during:** Task 3 authorized-image acceptance
- **Fix:** Corrected the acceptance function/service identifiers and surfaced actual invocation response details before preserving evidence.
- **Commits:** `e5e1017`, `5e6a524`, `d21c280`, `3da2a16`

**Total deviations:** 1 auto-fixed issue.

## Self-Check: PASSED

- Verified both acceptance artifacts exist, the machine report declares PASS, and its review SHA-256 equals the separate review file hash.
- Verified automated verifier refusals and reusable AOSP bundle validation pass.

## Next Phase Readiness

AOSP-02 is complete with the authorized-image machine and human evidence. No lower-fidelity substitute was used.
