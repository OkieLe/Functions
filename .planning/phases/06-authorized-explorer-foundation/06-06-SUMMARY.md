---
phase: 06-authorized-explorer-foundation
plan: "06"
subsystem: validation
tags: [bash, aosp, adb, appfunctions, security, tdd]

requires:
  - phase: 06-authorized-explorer-foundation
    plan: "01"
    provides: Independent Explorer application, scoped manifest, and module boundaries
  - phase: 06-authorized-explorer-foundation
    plan: "04"
    provides: Independent deterministic smoke provider identity and exact marker
provides:
  - Deterministic reusable-AOSP host bundle validator
  - Fail-closed installed Android 16 evidence verifier
  - Exact exit, stage, and message refusal contract suite
affects: [06-07, 06-08, 06-09, AOSP-02, AOSP-04]

tech-stack:
  added: []
  patterns:
    - Stable shell refusal taxonomy with independent exit, stage, and message assertions
    - Atomic normalized evidence publication after all installed gates pass

key-files:
  created:
    - scripts/validate-phase6-aosp-bundle.sh
    - scripts/verify-installed-phase6.sh
    - scripts/test-phase6-validators.sh
    - scripts/testdata/phase6/fake-adb.sh
    - scripts/testdata/phase6/incomplete-aosp/Android.bp
    - scripts/testdata/phase6/incomplete-aosp/funcexplorer-product.mk
    - scripts/testdata/phase6/incomplete-aosp/privapp-permissions-funcexplorer.xml
  modified: []

key-decisions:
  - "Make refusal exit status, stage code, and stable message independently binding contract fields."
  - "Require exact human-produced dashboard and authorization evidence rather than automating around the production Explorer UI."
  - "Keep host validation explicitly non-authoritative for product placement, grants, visibility, indexing, and Binder execution under D-17."

patterns-established:
  - "Host evidence boundary: source, Soong, APK, signing, Git, and policy consistency without installed-product claims."
  - "Installed fail-closed pipeline: identity, target, API, user, service, placement, permission, visibility, metadata, and exact review evidence precede atomic report publication."

requirements-completed: [AOSP-02, AOSP-04]

coverage:
  - id: D1
    description: "The host validator rejects incomplete, mismatched, signed, tracked, stale, over-broad, device-specific, privileged-fixture, and provider-coupled bundle inputs with stable stages."
    requirement: AOSP-02
    verification:
      - kind: integration
        ref: "scripts/test-phase6-validators.sh#incomplete_host"
        status: pass
      - kind: other
        ref: "bash -n scripts/validate-phase6-aosp-bundle.sh"
        status: pass
    human_judgment: false
  - id: D2
    description: "The installed verifier gates evidence on one API-36 target, explicit product identity, service, placement, grant, distinct identity, bounded metadata, and exact human review proof."
    requirement: AOSP-04
    verification:
      - kind: integration
        ref: "scripts/test-phase6-validators.sh#installed refusal scenarios"
        status: pass
      - kind: other
        ref: "bash -n scripts/verify-installed-phase6.sh"
        status: pass
    human_judgment: false
  - id: D3
    description: "Every planned negative fixture requires its exact exit code, stage code, and message; wrong values fail independently."
    requirement: AOSP-04
    verification:
      - kind: integration
        ref: "./scripts/test-phase6-validators.sh"
        status: pass
    human_judgment: false

duration: 7 min
completed: 2026-07-24
status: complete
---

# Phase 6 Plan 6: Authorized Explorer Foundation Summary

**Exact-contract host and installed validators that fail closed without turning host checks into product proof**

## Performance

- **Duration:** 7 min
- **Started:** 2026-07-24T02:40:27Z
- **Completed:** 2026-07-24T02:46:57Z
- **Tasks:** 1
- **Files modified:** 7

## Accomplishments

- Added a reusable host validator covering stable APK names, package identities, unsigned inputs, Soong `/product` policy, exact allowlisting, Git state, source boundaries, and forbidden broad/device/provider coupling.
- Added an installed verifier that binds one explicit Android 16 product and user to service, placement, permission, scoped visibility, distinct package/UID, bounded metadata, artifact hashes, and exact human review evidence before atomically publishing a PASS report.
- Added deterministic incomplete-bundle and fake-ADB fixtures whose harness rejects any wrong exit, stage, or message rather than accepting arbitrary failure.

## Task Commits

The TDD task was committed atomically:

1. **Task 1 RED: Add failing validator refusal contracts** - `8769a19` (test)
2. **Task 1 GREEN: Implement fail-closed Phase 6 validators** - `3f6753d` (feat)

## Files Created/Modified

- `scripts/validate-phase6-aosp-bundle.sh` - Audits the reusable unsigned AOSP bundle and preserves the host-versus-installed evidence boundary.
- `scripts/verify-installed-phase6.sh` - Collects fail-closed clean-image evidence and publishes a normalized report atomically.
- `scripts/test-phase6-validators.sh` - Asserts every planned refusal's stdout, stderr, exit, stage, and message contract.
- `scripts/testdata/phase6/fake-adb.sh` - Supplies deterministic zero-device, multi-device, wrong-API, and missing-service scenarios.
- `scripts/testdata/phase6/incomplete-aosp/Android.bp` - Deliberately incomplete Soong fixture.
- `scripts/testdata/phase6/incomplete-aosp/funcexplorer-product.mk` - Deliberately incomplete product fragment.
- `scripts/testdata/phase6/incomplete-aosp/privapp-permissions-funcexplorer.xml` - Misplaced allowlist fixture that drives the stable host layout refusal.

## Decisions Made

- Refusal codes are a public evidence contract: numeric exit status, symbolic stage, and message must all match.
- Installed proof requires an exact human-produced review-evidence file. The verifier validates the fixed package, function, zero arguments, single authorization, expected marker, duplicate blocking, and fresh-review requirement but never drives the UI.
- A successful host validator will state that it cannot prove image placement, grants, visibility, indexing, or Binder execution. Only the later approved clean-image gate can create an installed PASS report.

## Deviations from Plan

None - plan executed exactly as written.

## Issues Encountered

- The managed sandbox could not write Git metadata; approved repository-write execution created the required RED and GREEN commits with normal hooks.

## Known Stubs

None. Empty shell variables are intentional argument/result initialization and do not feed a UI. No product identity or installed PASS evidence was invented.

## TDD Gate Compliance

- RED commit `8769a19` failed because the host validator did not exist and returned the wrong refusal contract.
- GREEN commit `3f6753d` made all syntax checks and exact host/installed refusal scenarios pass.
- The harness self-tests wrong exit, wrong stage, and wrong message independently.
- No refactor commit was necessary.

## Verification

- `bash -n scripts/validate-phase6-aosp-bundle.sh` — passed.
- `bash -n scripts/verify-installed-phase6.sh` — passed.
- `bash -n scripts/test-phase6-validators.sh` — passed.
- `./scripts/test-phase6-validators.sh` — passed with `PASS: exact Phase 6 validator refusal contracts`.
- Direct incomplete-bundle execution returned exit `20` and exactly `ERROR[HOST_LAYOUT]: Required bundle path is missing: permissions/privapp-permissions-funcexplorer.xml`.
- Source scan found no App Function execution command or UI-driving automation in the installed verifier.

## User Setup Required

None for the validator contracts. Real installed acceptance still requires the approved product authority and clean-image human gate in later Phase 6 plans.

## Next Phase Readiness

- Plan 06-09 can implement staging and the generic bundle against the immutable host-validator contract.
- Plans 06-08 and 06-07 must supply real product authority and clean-image evidence; this plan intentionally makes no claim that any product passed.

## Self-Check: PASSED

- All seven created files exist and the four executable scripts have executable mode.
- Commits `8769a19` and `3f6753d` exist in repository history.
- All task acceptance criteria and the plan-level verification command pass.
- No unplanned network endpoint, authorization path, schema boundary, or file-access surface was introduced; both planned trust boundaries are covered by the validators.

---
*Phase: 06-authorized-explorer-foundation*
*Completed: 2026-07-24*
