---
phase: quick
plan: 260806-djh
subsystem: infra
tags: [android, aosp, gradle, apk, validation]
requires:
  - phase: 25
    provides: "Current Explorer source for Android 16+/AOSP verification"
provides:
  - "Current unsigned Explorer and smoke-provider APK inputs at stable ignored AOSP prebuilt paths"
  - "Passing repository-host AOSP bundle and refusal-contract validation evidence"
affects: [phase-26, android-16-aosp-acceptance, emulator-verification]
tech-stack:
  added: []
  patterns: ["Soong signs generated unsigned Gradle APK inputs; generated prebuilts remain ignored"]
key-files:
  created: [".planning/quick/260806-djh-stage-current-unsigned-aosp-prebuilts-fo/260806-djh-SUMMARY.md"]
  modified: []
key-decisions:
  - "Refresh both AOSP inputs with the existing staging task and keep APK binaries ignored and untracked."
patterns-established:
  - "Validate staged AOSP inputs with byte comparisons, host-policy checks, refusal-contract tests, and Git-ignore checks before emulator work."
requirements-completed: [QUICK-260806-DJH]
coverage:
  - id: D1
    description: "Current unsigned Explorer and verification-only smoke-provider APKs are staged under stable AOSP names."
    requirement: QUICK-260806-DJH
    verification:
      - kind: integration
        ref: "./gradlew :explorer:stageAospPrebuilts plus both cmp -s byte comparisons"
        status: pass
    human_judgment: false
  - id: D2
    description: "The reusable AOSP host bundle and generated-artifact boundary are valid before copy into a selected product tree."
    requirement: QUICK-260806-DJH
    verification:
      - kind: integration
        ref: "./scripts/validate-phase6-aosp-bundle.sh; ./scripts/test-phase6-validators.sh; git check-ignore"
        status: pass
    human_judgment: false
duration: 5min
completed: 2026-08-06
status: complete
---

# Quick Task 260806-djh: Stage Current Unsigned AOSP Prebuilts Summary

**Current unsigned Explorer and smoke-provider release APKs are staged at stable ignored AOSP paths, with byte identity and host-bundle contracts passing.**

## Performance

- **Duration:** 5 min
- **Started:** 2026-08-06T01:47:52Z
- **Completed:** 2026-08-06T01:52:00Z
- **Tasks:** 2/2
- **Files modified:** 0 tracked source files; 2 ignored generated APKs

## Accomplishments

- Ran `:explorer:stageAospPrebuilts`, producing both current unsigned release inputs under their documented stable AOSP names.
- Confirmed each staged APK byte-matches its matching Gradle release output.
- Passed the Phase 6 host-bundle validator and its refusal-contract suite.
- Confirmed both generated APKs match `prebuilt/.gitignore` and are untracked.

## Verification Evidence

- `./gradlew :explorer:stageAospPrebuilts` — PASS
- `cmp -s` for Explorer and smoke-provider release outputs — PASS
- `./scripts/validate-phase6-aosp-bundle.sh` — PASS
- `./scripts/test-phase6-validators.sh` — PASS
- `git check-ignore -v` and `git ls-files --error-unmatch` for both prebuilts — PASS

| Generated prebuilt | SHA-256 | Size |
| --- | --- | ---: |
| `AppFunctionsExplorer-unsigned.apk` | `d8d7ca4475407aa6e88d5bed1f3a4825ed1cebfd3a34fb7be373abedbce801c7` | 48,875,769 bytes |
| `AppFunctionsExplorerSmokeProvider-unsigned.apk` | `802f95ad019af01941d5837ce10eb5148db510638360807a8e89cc11019e6c6e` | 7,527,004 bytes |

## Task Commits

No task commit was created: the only task outputs are intentionally ignored generated APKs and must not enter source control. The documentation/state metadata commit records completion.

## Files Created/Modified

- `aosp/packages/apps/funcexplorer/prebuilt/AppFunctionsExplorer-unsigned.apk` — ignored generated Explorer prebuilt; not committed.
- `aosp/packages/apps/funcexplorer/prebuilt/AppFunctionsExplorerSmokeProvider-unsigned.apk` — ignored generated smoke-provider prebuilt; not committed.

## Decisions Made

- Used the existing staging task unchanged so Gradle supplies unsigned APKs and Soong remains responsible for product signing.
- Preserved the binary source-control boundary; neither generated prebuilt was staged or tracked.

## Deviations from Plan

None - plan executed exactly as written.

## Issues Encountered

None.

## User Setup Required

An Android 16+/AOSP emulator or selected product image is still required for installed-product verification; the host checks do not establish product placement, permission grants, visibility, indexing, or Binder execution.

## Next Phase Readiness

The reusable AOSP bundle can now be copied as a unit into the selected AOSP checkout once the emulator/product environment is ready.

## Self-Check: PASSED

- Summary exists at the documented quick-task path.
- Both ignored APK paths exist, byte-match current release outputs, and are not tracked.
- No application or AOSP policy/configuration source files were modified.
