---
phase: 06-authorized-explorer-foundation
plan: "07"
subsystem: aosp-installed-acceptance
tags: [android-16, aosp, appfunctions, product-image, binder, human-authorization]

requires:
  - phase: 06-authorized-explorer-foundation
    plan: "05"
    provides: Fixed reviewed one-call smoke dispatch
  - phase: 06-authorized-explorer-foundation
    plan: "06"
    provides: Fail-closed installed verifier and refusal contracts
  - phase: 06-authorized-explorer-foundation
    plan: "08"
    provides: Approved pinned BP4A product authority
  - phase: 06-authorized-explorer-foundation
    plan: "09"
    provides: Reusable AOSP product bundle
provides:
  - Newly built BP4A product image containing both applications and the exact permission allowlist
  - Installed proof of service, placement, grant, scoped visibility, indexed metadata, and distinct UIDs
  - Human-confirmed fixed review, one authorization, exact marker, duplicate refusal, and fresh-review requirement
affects: [phase-07, AOSP-02, AOSP-03, AOSP-04]

tech-stack:
  added: []
  patterns:
    - Exact APK manifest optional uses-libraries mirrored into Soong imports
    - BP4A permission fallback requires an exact unsupported command and explicit dumpsys granted=true evidence
    - Installed evidence binds source authority, artifact hashes, runtime identity, and human authorization

key-files:
  created:
    - .planning/phases/06-authorized-explorer-foundation/06-INSTALLED-REPORT.md
  modified:
    - aosp/packages/apps/funcexplorer/Android.bp
    - scripts/validate-phase6-aosp-bundle.sh
    - scripts/verify-installed-phase6.sh
    - scripts/test-phase6-validators.sh
    - scripts/testdata/phase6/fake-adb.sh

key-decisions:
  - "Preserve the product builder's pre-existing artifact-path and UiAuto package changes while adding only the approved Explorer product inherit."
  - "Declare exactly the optional uses-libraries emitted by each APK manifest rather than weakening AOSP class-loader-context enforcement."
  - "Use dumpsys permission evidence only when BP4A returns the exact unsupported pm check-permission signal."
  - "Bind installed APK evidence to artifact source commit ffdaec990e80bb8ed28ba307b5f58755a9f1e7d9, not the later verifier-only commit."

patterns-established:
  - "Product conflict handling: inspect the owning repo-project, preserve unrelated edits, and add only an explicitly approved line."
  - "Fail-closed compatibility: support exact platform output variants without accepting ambiguous permission or UID evidence."

requirements-completed: [AOSP-02, AOSP-03, AOSP-04]

coverage:
  - id: D1
    description: "The pinned BP4A product builds a newly integrated image with Explorer, smoke provider, and allowlist at their exact /product paths."
    requirement: AOSP-02
    verification:
      - kind: integration
        ref: "AOSP m AppFunctionsExplorer AppFunctionsExplorerSmokeProvider privapp-permissions-funcexplorer.xml && m"
        status: pass
      - kind: manual_procedural
        ref: "06-INSTALLED-REPORT.md#installed-evidence"
        status: pass
    human_judgment: true
    rationale: "Clean-image deployment and product placement require the approved external product-builder environment."
  - id: D2
    description: "Explorer diagnostics expose passing readiness, scoped visibility, enabled-state, and exact copyable dashboard evidence."
    requirement: AOSP-03
    verification:
      - kind: manual_procedural
        ref: "06-INSTALLED-REPORT.md#human-review-and-authorization"
        status: pass
    human_judgment: true
    rationale: "Final dashboard visibility and copy affordances require human observation on the installed product."
  - id: D3
    description: "One fixed reviewed authorization executes the independent provider exactly once with the expected marker and requires fresh review for another call."
    requirement: AOSP-04
    verification:
      - kind: manual_procedural
        ref: "06-INSTALLED-REPORT.md#human-review-and-authorization"
        status: pass
      - kind: integration
        ref: "./scripts/verify-installed-phase6.sh (approved final invocation)"
        status: pass
    human_judgment: true
    rationale: "The explicit authorization, visible result, rotation behavior, and fresh-review requirement are human-controlled acceptance gates."

duration: 1h 32m
completed: 2026-07-24
status: complete
---

# Phase 6 Plan 7: Clean-Image Installed Acceptance Summary

**Pinned BP4A product image with exact `/product` authorization, indexed cross-package metadata, and one human-reviewed Binder smoke result**

## Performance

- **Duration:** 1h 32m
- **Started:** 2026-07-24T04:34:51Z
- **Completed:** 2026-07-24T06:07:42Z
- **Tasks:** 1
- **Files modified:** 6

## Accomplishments

- Integrated the validated bundle into the approved `sdk_phone64_arm64-bp4a-userdebug` product while preserving unrelated product-builder edits, then produced fresh product and super images.
- Proved exact `/product/priv-app` Explorer placement, `/product/app` fixture placement, same-partition allowlist, restricted permission grant, scoped visibility without `QUERY_ALL_PACKAGES`, distinct UIDs, service availability, and exact indexed provider/function metadata.
- Bound the installed result to the pinned Android source authority, BP4A fingerprint, interactive user 0, artifact source commit, and SHA-256 values for both APKs and all integration inputs.
- Recorded human PASS for the always-visible readiness dashboard and one exact fixed zero-argument authorization returning `APP_FUNCTIONS_EXPLORER_SMOKE_OK_V1`, with rotation blocking duplicate dispatch and a fresh review required for another call.

## Task Commits

1. **Rule-3 build correction: align optional uses-libraries** - `ffdaec9` (fix)
2. **Rule-3 verifier compatibility: support BP4A package evidence** - `c506ff1` (fix)
3. **Task 1 installed acceptance evidence** - `401b15d` (docs)

## Files Created/Modified

- `.planning/phases/06-authorized-explorer-foundation/06-INSTALLED-REPORT.md` - Canonical clean-image machine and human acceptance evidence.
- `aosp/packages/apps/funcexplorer/Android.bp` - Declares exact optional uses-libraries for both imported APKs.
- `scripts/validate-phase6-aosp-bundle.sh` - Enforces exact ordered optional-library declarations.
- `scripts/verify-installed-phase6.sh` - Supports fail-closed BP4A permission and package-ID evidence.
- `scripts/test-phase6-validators.sh` - Covers optional-library mismatch and BP4A compatibility refusal contracts.
- `scripts/testdata/phase6/fake-adb.sh` - Models exact granted, denied, absent, unexpected, and identity evidence.

## Decisions Made

- Existing product makefile modifications were treated as user work. The exact Explorer inherit was added only after explicit approval and no other product line was changed.
- AOSP uses-library validation remained enabled. The reusable Soong bundle was corrected to match each APK manifest exactly.
- `pm check-permission` fallback is narrowly bound to the exact BP4A unsupported-command output and cannot accept a missing, denied, or ambiguous dumpsys result.
- The installed report records `ffdaec990e80bb8ed28ba307b5f58755a9f1e7d9` because that commit produced the staged APK inputs; `c506ff1` changed only verifier compatibility afterward.

## Deviations from Plan

### Auto-fixed Issues

**1. [Rule 3 - Blocking] Added exact Soong optional uses-libraries**
- **Found during:** Task 1 module build
- **Issue:** AOSP rejected both APK imports because their manifest-declared optional libraries were absent from `Android.bp`.
- **Fix:** Added exact ordered arrays for App Functions and Window extension libraries, enforced them in the host validator, and added an exact mismatch refusal case.
- **Files modified:** `aosp/packages/apps/funcexplorer/Android.bp`, `scripts/validate-phase6-aosp-bundle.sh`, `scripts/test-phase6-validators.sh`
- **Verification:** Local host/refusal validators passed; the normal AOSP module and full product builds passed without relaxation flags.
- **Committed in:** `ffdaec9`

**2. [Rule 3 - Blocking] Supported exact BP4A permission and UID output**
- **Found during:** Task 1 installed verification
- **Issue:** BP4A lacks `pm check-permission` and reports package identity as `appId=`, while the verifier expected the command and `userId=`.
- **Fix:** Added a fallback only for the exact unsupported-command result, required explicit permission `granted=true` in the package dump, and accepted only anchored numeric `appId=` or `userId=` identities.
- **Files modified:** `scripts/verify-installed-phase6.sh`, `scripts/test-phase6-validators.sh`, `scripts/testdata/phase6/fake-adb.sh`
- **Verification:** Syntax checks and positive/negative exact refusal contracts passed; the single approved final verifier invocation passed.
- **Committed in:** `c506ff1`

---

**Total deviations:** 2 auto-fixed (2 blocking issues).
**Impact on plan:** Both fixes preserve fail-closed validation and make the reusable bundle/verifier truthful for the approved product without weakening authorization, visibility, indexing, or human-review gates.

## Issues Encountered

- The approved product makefile contained unrelated uncommitted changes. Execution paused, received explicit approval, and preserved them exactly.
- The local x86_64 AOSP emulator binary initially rejected the ARM64 image. Device deployment and human steps resumed only through individually approved orchestration; no alternate product, sideload, or existing image was substituted.

## Authentication Gates

None.

## Known Stubs

None.

## Verification

- Full local Explorer/provider build, unit tests, Android-test compilation, bundle validation, verifier syntax, and refusal contracts passed.
- Corrected AOSP module build and full `m` product build passed without `RELAX_USES_LIBRARY_CHECK`, `PRODUCT_BROKEN_VERIFY_USES_LIBRARIES`, or another bypass.
- The single explicitly approved final installed verifier invocation passed and published `06-INSTALLED-REPORT.md` atomically.
- The report records the pinned source, BP4A target/fingerprint, user 0, service, exact placements, permission, distinct UIDs, artifact hashes, and complete human review contract.

## User Setup Required

None.

## Next Phase Readiness

- Phase 6 clean-image acceptance is complete for AOSP-02, AOSP-03, and AOSP-04.
- The independent authorized Explorer foundation is ready for provider-neutral catalog work in Phase 7.
- Evidence is specific to the recorded BP4A product, source authority, artifact hashes, and human authorization; it does not claim portability to another product.

## Self-Check: PASSED

- All six created/modified local files exist.
- Commits `ffdaec9`, `c506ff1`, and `401b15d` exist in repository history.
- `06-INSTALLED-REPORT.md` contains PASS, the exact product paths, distinct UIDs, artifact source commit, hashes, and all ten human-review contract lines.
- No installed claim was derived from host validation or a pre-integration image.

---
*Phase: 06-authorized-explorer-foundation*
*Completed: 2026-07-24*
