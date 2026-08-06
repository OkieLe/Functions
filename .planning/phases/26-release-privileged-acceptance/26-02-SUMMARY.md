---
phase: 26-release-privileged-acceptance
plan: 02
subsystem: aosp-product-integration
tags: [android, aosp, app-functions, privileged-permission, shell-validation, sha-256]
requires:
  - phase: 25-public-sdk-explorer-migration
    provides: public-SDK-only Explorer application
provides:
  - provider-neutral AOSP Explorer product bundle
  - restricted Explorer-only App Functions permission policy
  - executable generated-artifact and product-boundary refusal contracts
affects: [phase-26-aosp-acceptance, aosp-02]
tech-stack:
  added: []
  patterns: [exact shell refusal contracts, generic product fragment, evidence-input SHA-256 provenance]
key-files:
  created: []
  modified:
    - aosp/packages/apps/funcexplorer/Android.bp
    - aosp/packages/apps/funcexplorer/funcexplorer-product.mk
    - aosp/packages/apps/funcexplorer/permissions/privapp-permissions-funcexplorer.xml
    - aosp/packages/apps/funcexplorer/README.md
    - scripts/validate-phase6-aosp-bundle.sh
    - scripts/test-phase6-validators.sh
key-decisions:
  - "The generic AOSP fragment remains limited to Explorer, the non-privileged smoke preflight provider, and the Explorer-only allowlist; Todo is manually installed after boot."
  - "Host validation reports artifact and policy SHA-256 values as later evidence inputs but does not claim installed-image acceptance."
requirements-completed: [AOSP-01]
coverage:
  - id: D1
    description: Generic AOSP bundle preserves Explorer-only privileged execution and scoped visibility without a Todo product dependency.
    requirement: AOSP-01
    verification:
      - kind: integration
        ref: ./scripts/validate-phase6-aosp-bundle.sh
        status: pass
    human_judgment: false
  - id: D2
    description: Refusal contracts reject product coupling, broad authorization, named checkout paths, tracked generated APKs, and missing provenance.
    requirement: AOSP-01
    verification:
      - kind: integration
        ref: ./scripts/test-phase6-validators.sh
        status: pass
    human_judgment: false
metrics:
  duration: 6m
  completed: 2026-08-06
  tasks_completed: 2
  files_modified: 6
status: complete
---

# Phase 26 Plan 02: Reusable AOSP Bundle Summary

**A provider-neutral AOSP Explorer bundle now confines privileged App Functions execution to Explorer, keeps smoke as platform preflight, and records generated-artifact provenance for separate Todo acceptance.**

## Performance

- **Duration:** 6m
- **Completed:** 2026-08-06T03:48:06Z
- **Tasks:** 2/2
- **Files modified:** 6

## Accomplishments

- Reframed the package-owned AOSP integration guide around generic platform preflight and an explicit post-boot Todo install/metadata preflight.
- Preserved `/product/priv-app` placement, platform signing input, scoped service visibility, and the sole Explorer `EXECUTE_APP_FUNCTIONS` grant.
- Added exact refusal contracts for coupling, broad authorization, checkout leakage, generated APK tracking, and artifact SHA-256 provenance.

## Task Commits

1. **Task 1: Migrate generic product documentation and restricted AOSP policy** - `e0870be`
2. **Task 2: Enforce reusable bundle and generated-artifact contracts** - `f930079` (RED), `3168071` (GREEN)

## Files Created/Modified

- `aosp/packages/apps/funcexplorer/Android.bp` - Canonical Explorer optional-library order while retaining product-specific privileged placement.
- `aosp/packages/apps/funcexplorer/funcexplorer-product.mk` - Explicitly labels the three-module product fragment as provider-neutral.
- `aosp/packages/apps/funcexplorer/permissions/privapp-permissions-funcexplorer.xml` - Documents the sole Explorer privileged caller boundary.
- `aosp/packages/apps/funcexplorer/README.md` - Separates generic smoke preflight from manual Todo acceptance and evidence collection.
- `scripts/validate-phase6-aosp-bundle.sh` - Enforces generic module, ignore, identity, freshness, permission, and SHA-256 evidence contracts.
- `scripts/test-phase6-validators.sh` - Executes exact refusal cases for the reusable bundle boundary.

## Verification

- Passed: `./scripts/validate-phase6-aosp-bundle.sh`
- Passed: `./scripts/test-phase6-validators.sh`

## Decisions Made

- Keep Todo out of the generic product fragment; only a recorded post-boot manual installation may supply it to final acceptance.
- Treat SHA-256 output and optional current-release comparison as evidence inputs, not substitutes for installed AOSP proof.

## Deviations from Plan

### Auto-fixed Issues

**1. [Rule 1 - Bug] Corrected Explorer optional-library ordering to match the enforced product contract.**
- **Found during:** Task 1
- **Issue:** The existing `Android.bp` library order failed the repository validator despite declaring the expected libraries.
- **Fix:** Put the App Functions extension library first, matching the validator's canonical module contract.
- **Files modified:** `aosp/packages/apps/funcexplorer/Android.bp`
- **Verification:** `./scripts/validate-phase6-aosp-bundle.sh`
- **Committed in:** `e0870be`

**Total deviations:** 1 auto-fixed (Rule 1).

## Known Stubs

None. The `Todo` text in the validator test is an intentionally forbidden fixture value, not a runtime placeholder.

## Next Phase Readiness

The generic product boundary and host evidence inputs are ready. Final AOSP-02 remains an authorized-image and human-review gate; host validation and smoke preflight do not clear it.

## Self-Check: PASSED

- Verified all six implementation files exist and commits `e0870be`, `f930079`, and `3168071` exist in Git history.
