---
phase: quick
plan: 260807-fh3
subsystem: infra
tags: [android, aosp, git, apk, integrity]
requires:
  - phase: 26
    provides: "Generated Explorer and smoke-provider AOSP prebuilt inputs"
provides:
  - "Explorer prebuilt removed from the Git index while its local bytes remain intact"
  - "Both generated AOSP prebuilt APKs remain ignored and untracked"
affects: [aosp-bundle, explorer-prebuilts, source-control-hygiene]
tech-stack:
  added: []
  patterns: ["Use git rm --cached with SHA-256 before/after checks to untrack generated binary inputs without deleting them"]
key-files:
  created: [".planning/quick/260807-fh3-stop-tracking-aosp-explorer-prebuilt-apk/260807-fh3-SUMMARY.md"]
  modified: ["aosp/packages/apps/funcexplorer/prebuilt/AppFunctionsExplorer-unsigned.apk"]
key-decisions:
  - "Retained both local APKs exactly as-is and removed only the Explorer APK index entry."
requirements-completed: [QUICK-260807-FH3]
coverage:
  - id: D1
    description: "Explorer and smoke-provider prebuilts remain byte-identical and locally present while neither APK is tracked."
    requirement: QUICK-260807-FH3
    verification:
      - kind: integration
        ref: "SHA-256 before/after comparison; git ls-files; git check-ignore"
        status: pass
    human_judgment: false
duration: 2min
completed: 2026-08-07
status: complete
---

# Quick Task 260807-fh3: Stop Tracking AOSP Explorer Prebuilt APK Summary

**The Explorer unsigned AOSP prebuilt left Git tracking through an index-only removal while both local generated APKs retained their exact SHA-256 bytes and ignore-policy protection.**

## Performance

- **Duration:** 2 min
- **Started:** 2026-08-07T03:11:10Z
- **Completed:** 2026-08-07T03:13:00Z
- **Tasks:** 1/1
- **Files modified:** 1 index removal; 1 summary created

## Accomplishments

- Captured SHA-256 digests for both local APKs, then used `git rm --cached` exactly once on the explicit Explorer APK path.
- Confirmed both APKs still exist with byte-identical before/after SHA-256 digests.
- Confirmed no APK remains tracked under the prebuilt directory and both resolve to the unchanged package-owned `*.apk` ignore rule.

## Verification Evidence

| Prebuilt | SHA-256 before | SHA-256 after | Local file | Git state |
| --- | --- | --- | --- | --- |
| `AppFunctionsExplorer-unsigned.apk` | `aa53516af19b8657b8a1d7689d167510c525d80e9ae559546fa6caac465e2da2` | `aa53516af19b8657b8a1d7689d167510c525d80e9ae559546fa6caac465e2da2` | present | ignored, untracked |
| `AppFunctionsExplorerSmokeProvider-unsigned.apk` | `8c47f63240b8c33ca6753b51bf25ac6205f9d0f9fd5b8747bd0f5dcf3d921096` | `8c47f63240b8c33ca6753b51bf25ac6205f9d0f9fd5b8747bd0f5dcf3d921096` | present | ignored, untracked |

- `git ls-files -- aosp/packages/apps/funcexplorer/prebuilt` — no `.apk` paths returned.
- `git check-ignore -v` for both APKs — resolved through `prebuilt/.gitignore:1:*.apk`.
- Required automated verification (`test -f` for both, no tracked APKs, and `git check-ignore -q` for both) — PASS.

## Task Commit

Task 1 uses the focused GSD commit that contains only the Explorer APK index removal and this quick task's planning artifacts.

## Files Created/Modified

- `aosp/packages/apps/funcexplorer/prebuilt/AppFunctionsExplorer-unsigned.apk` — removed from the Git index only; local file was preserved byte-for-byte.
- `.planning/quick/260807-fh3-stop-tracking-aosp-explorer-prebuilt-apk/260807-fh3-SUMMARY.md` — records integrity and Git-policy evidence.

## Decisions Made

- Retained the existing `prebuilt/.gitignore` unchanged; its `*.apk` rule is the durable generated-input boundary.
- Used no deletion, move, regeneration, restoration, or write to either local APK.

## Deviations from Plan

None - plan executed exactly as written.

## Issues Encountered

None.

## User Setup Required

None - no external service configuration required.

## Next Phase Readiness

The AOSP bundle keeps both generated local inputs available while source control now respects the documented ignored-input contract.

## Self-Check: PASSED

- Both required APK paths exist and their before/after SHA-256 values match exactly.
- No prebuilt APK is tracked; both are ignored by the unchanged package-owned ignore policy.
