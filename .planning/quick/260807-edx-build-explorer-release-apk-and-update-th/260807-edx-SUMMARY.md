---
phase: quick
plan: 260807-edx
subsystem: infra
tags: [android, aosp, explorer, gradle, apk, validation]
requires:
  - phase: 26
    provides: "Explorer AOSP bundle and its unsigned Soong signing-input contract"
provides:
  - "Fresh unsigned Explorer release APK committed at the AOSP prebuilt path"
  - "Auditable Explorer replacement and smoke-provider preservation hashes"
affects: [aosp-integration, explorer-release, android-16-acceptance]
tech-stack:
  added: []
  patterns: ["Validate package identity and unsigned ZIP metadata before force-staging an ignored Soong input"]
key-files:
  created: [".planning/quick/260807-edx-build-explorer-release-apk-and-update-th/260807-edx-SUMMARY.md"]
  modified: ["aosp/packages/apps/funcexplorer/prebuilt/AppFunctionsExplorer-unsigned.apk"]
key-decisions:
  - "Refresh only Explorer through a repository-private temporary copy; preserve the smoke-provider prebuilt exactly."
requirements-completed: [QUICK-260807-EDX]
coverage:
  - id: D1
    description: "The committed Explorer AOSP prebuilt is byte-identical to the fresh unsigned Explorer release APK with the expected package identity."
    requirement: QUICK-260807-EDX
    verification:
      - kind: integration
        ref: "./gradlew :explorer:assembleRelease; aapt dump badging; unzip -Z1; cmp -s"
        status: pass
    human_judgment: false
  - id: D2
    description: "The smoke-provider prebuilt remains unchanged during the Explorer-only refresh."
    requirement: QUICK-260807-EDX
    verification:
      - kind: integration
        ref: "SHA-256 baseline/final comparison"
        status: pass
    human_judgment: false
duration: 1min
completed: 2026-08-07
status: complete
---

# Quick Task 260807-edx: Build Explorer Release APK and Update the AOSP Prebuilt Summary

**A fresh unsigned `io.github.ole.funcexplorer` release APK now exactly backs the committed Explorer AOSP prebuilt, while the smoke-provider binary remains unchanged.**

## Performance

- **Duration:** 1 min
- **Started:** 2026-08-07T02:24:38Z
- **Completed:** 2026-08-07T02:25:31Z
- **Tasks:** 1/1
- **Files modified:** 3

## Accomplishments

- Built the Explorer release output with `./gradlew :explorer:assembleRelease`.
- Confirmed the release package is `io.github.ole.funcexplorer` and its ZIP contains no legacy APK signing entries (`.RSA`, `.DSA`, `.EC`, or `.SF`) before Soong signing.
- Copied the validated output through a repository-private temporary path to only `AppFunctionsExplorer-unsigned.apk`, then confirmed byte equality.
- Preserved `AppFunctionsExplorerSmokeProvider-unsigned.apk` byte-for-byte and kept the pending SDK API review evidence untracked.

## Verification Evidence

| Artifact | Before SHA-256 | After SHA-256 | Result |
| --- | --- | --- | --- |
| `AppFunctionsExplorer-unsigned.apk` | `2c51c96f02a4082cdc86380271a312e6f4b637eea56b96949381fa19801217d5` | `e712dfc976aa35307049ec7b8733f8e720110953a31e08c0fc90721576315588` | Replaced; equals fresh release output |
| `AppFunctionsExplorerSmokeProvider-unsigned.apk` | `005f4025724681867319865e19e272762705da3fbdd2ac3c509207a1c4b843ef` | `005f4025724681867319865e19e272762705da3fbdd2ac3c509207a1c4b843ef` | Unchanged |

- `./gradlew :explorer:assembleRelease` — PASS
- `aapt dump badging explorer/build/outputs/apk/release/explorer-release-unsigned.apk` — PASS; package `io.github.ole.funcexplorer`
- `unzip -Z1` signature-entry inspection — PASS; no `META-INF/*.{RSA,DSA,EC,SF}` entries
- `cmp -s explorer/build/outputs/apk/release/explorer-release-unsigned.apk aosp/packages/apps/funcexplorer/prebuilt/AppFunctionsExplorer-unsigned.apk` — PASS
- Smoke-provider baseline/final SHA-256 equality — PASS

## Task Commit

Task 1 is recorded in the single scoped commit `chore(quick-260807-edx): refresh Explorer AOSP prebuilt`.

## Files Created/Modified

- `aosp/packages/apps/funcexplorer/prebuilt/AppFunctionsExplorer-unsigned.apk` — forced, validated unsigned Explorer release input for AOSP/Soong.
- `.planning/quick/260807-edx-build-explorer-release-apk-and-update-th/260807-edx-PLAN.md` — approved quick-task plan.
- `.planning/quick/260807-edx-build-explorer-release-apk-and-update-th/260807-edx-SUMMARY.md` — build, identity, unsigned-state, byte-comparison, and hash evidence.

## Decisions Made

- Replaced only the Explorer prebuilt; the dual-artifact `stageAospPrebuilts` task was not invoked.
- Forced the ignored Explorer APK into the scoped commit only after package identity, unsigned-state, and byte-equality validation.

## Deviations from Plan

None - plan executed exactly as written.

## Known Stubs

None.

## Issues Encountered

The sandboxed Gradle invocation could not create its shared-cache lock file. Re-running the same approved build with access to the existing Gradle cache completed successfully; this did not change the build command or task scope.

## User Setup Required

None - no external service configuration is required.

## Next Phase Readiness

The AOSP bundle has a current Explorer signing input with preserved smoke preflight bytes. Product integration remains responsible for Soong platform signing and device-side verification.

## Self-Check: PASSED

- The Explorer prebuilt exists and is byte-identical to the fresh unsigned release output.
- Both required quick-task artifacts exist.
- The smoke-provider final SHA-256 matches its baseline value.
