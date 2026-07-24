---
phase: 06-authorized-explorer-foundation
plan: "09"
subsystem: aosp-integration
tags: [android, aosp, soong, gradle, privileged-permissions]

requires:
  - phase: 06-authorized-explorer-foundation
    plan: "01"
    provides: Independent Explorer and smoke-provider Android application modules
  - phase: 06-authorized-explorer-foundation
    plan: "04"
    provides: Frozen verification-only provider package and harmless function contract
  - phase: 06-authorized-explorer-foundation
    plan: "06"
    provides: Immutable reusable-bundle host validator and installed evidence verifier
provides:
  - Deterministic unsigned APK staging into one reusable AOSP bundle
  - Product-specific Soong imports and exact same-partition privileged allowlist
  - One inherited product fragment and portable product-builder integration guide
affects: [06-08, 06-07, AOSP-02]

tech-stack:
  added: []
  patterns:
    - Gradle-built unsigned APKs staged under stable generated names for Soong import
    - Same-partition product-specific privileged application and permission allowlist

key-files:
  created:
    - aosp/packages/apps/funcexplorer/Android.bp
    - aosp/packages/apps/funcexplorer/funcexplorer-product.mk
    - aosp/packages/apps/funcexplorer/permissions/privapp-permissions-funcexplorer.xml
    - aosp/packages/apps/funcexplorer/prebuilt/.gitignore
    - aosp/packages/apps/funcexplorer/README.md
  modified:
    - explorer/build.gradle.kts
    - .gitignore

key-decisions:
  - "Treat the reusable AOSP bundle and host validation as product-neutral build inputs, not proof of product viability or installed runtime behavior."
  - "Keep AOSP-02 open until the approved clean-image product gate verifies placement, grant, visibility, metadata, and the required human-authorized result under D-17."
  - "Use Soong platform signing only as the generic developer-image policy and require production owners to substitute their approved signing policy."

patterns-established:
  - "Generated prebuilt boundary: assemble both release variants, reject signed or missing inputs, and replace only ignored staged APKs with stable names."
  - "Portable integration boundary: one copied directory and one inherited product fragment, with product-specific authority deferred explicitly."

requirements-completed: []

coverage:
  - id: D1
    description: "The reusable bundle stages exactly two current unsigned APKs and declares product-specific Soong imports plus the exact Explorer permission allowlist."
    requirement: AOSP-02
    verification:
      - kind: integration
        ref: "JAVA_HOME=/opt/homebrew/opt/openjdk@17/libexec/openjdk.jdk/Contents/Home ./gradlew :explorer:stageAospPrebuilts"
        status: pass
      - kind: integration
        ref: "./scripts/validate-phase6-aosp-bundle.sh"
        status: pass
      - kind: integration
        ref: "./scripts/test-phase6-validators.sh"
        status: pass
    human_judgment: true
    rationale: "Host checks prove the reusable bundle contract only; AOSP-02 still requires approved clean-image product evidence under D-17."
  - id: D2
    description: "A product builder has portable copy, inherit, build, boot-evidence, signing, visibility, and installed-verification instructions without product-specific assumptions."
    requirement: AOSP-02
    verification:
      - kind: other
        ref: "./scripts/validate-phase6-aosp-bundle.sh && test -s aosp/packages/apps/funcexplorer/README.md"
        status: pass
    human_judgment: true
    rationale: "The guide intentionally defers branch, target, deployment, and runtime claims to the selected product authority and clean-image review."

duration: 13 min
completed: 2026-07-24
status: complete
---

# Phase 6 Plan 9: Authorized Explorer Foundation Summary

**Product-neutral AOSP `/product` bundle with deterministic unsigned staging, exact privileged allowlisting, and clean-image-aware integration guidance**

## Performance

- **Duration:** 13 min
- **Started:** 2026-07-24T03:22:46Z
- **Completed:** 2026-07-24T03:35:41Z
- **Tasks:** 2
- **Files modified:** 7

## Accomplishments

- Added `stageAospPrebuilts`, which assembles both release applications, rejects missing or signed inputs, removes stale generated APKs, and stages exactly two ignored stable filenames.
- Added one reusable AOSP bundle containing product-specific, platform-signed Soong imports, a non-privileged verification provider, and the exact same-partition Explorer privileged-permission allowlist.
- Documented the single-directory copy and single-fragment integration flow while preserving product-owner authority for signing, fixture inclusion, broader visibility, deployment, and clean-image acceptance.

## Task Commits

Each task was committed atomically:

1. **Task 1: Implement unsigned staging and same-partition AOSP bundle** - `c7a2bf1` (feat)
2. **Task 2: Document generic product-builder integration and evidence boundary** - `5196f47` (docs)

## Files Created/Modified

- `explorer/build.gradle.kts` - Registers deterministic unsigned Explorer and smoke-provider staging.
- `.gitignore` - Ignores generated AOSP APK prebuilts at the repository boundary.
- `aosp/packages/apps/funcexplorer/Android.bp` - Imports both APKs and the permission XML onto `/product`.
- `aosp/packages/apps/funcexplorer/funcexplorer-product.mk` - Supplies the single three-module product fragment.
- `aosp/packages/apps/funcexplorer/permissions/privapp-permissions-funcexplorer.xml` - Grants exactly `EXECUTE_APP_FUNCTIONS` to the Explorer package.
- `aosp/packages/apps/funcexplorer/prebuilt/.gitignore` - Keeps generated APKs untracked within the copied bundle.
- `aosp/packages/apps/funcexplorer/README.md` - Defines portable staging, integration, signing, visibility, and evidence instructions.

## Decisions Made

- The bundle is complete as a reusable host-side artifact, but it does not establish any fact about an unselected AOSP product.
- AOSP-02 remains pending because D-17 assigns product placement, permission grant, scoped visibility, metadata, Binder execution, and final human evidence to Plans 06-08 and 06-07.
- The verification-only provider remains included in the developer fragment; production owners must explicitly approve its inclusion or define a replacement acceptance strategy.

## Deviations from Plan

None - plan executed exactly as written.

## Issues Encountered

- The managed sandbox could not access the shared Gradle wrapper cache; approved Gradle execution completed both staging verification runs.
- The managed sandbox could not write Git metadata; approved repository-write execution created both task commits with normal hooks.

## Known Stubs

None. Angle-bracket values in README commands are deliberate product-authority inputs, not implementation placeholders or asserted product facts.

## Threat Flags

None. The new generated-file and privileged-authorization surfaces were explicitly registered in the plan threat model and are enforced by the existing immutable validator contract.

## Verification

- `JAVA_HOME=/opt/homebrew/opt/openjdk@17/libexec/openjdk.jdk/Contents/Home ./gradlew :explorer:stageAospPrebuilts` — passed twice; both release assemblies and staging succeeded.
- `./scripts/validate-phase6-aosp-bundle.sh` — passed after each task with the required non-authority note.
- `./scripts/test-phase6-validators.sh` — passed after each task with the exact refusal contract intact.
- Exactly two staged APK files exist, both are ignored, and `git ls-files` reports neither.
- `test -s aosp/packages/apps/funcexplorer/README.md` and `git diff --check` — passed.

## User Setup Required

None for the reusable bundle. Product authority selection, AOSP tree integration, image deployment, and clean-image human verification remain mandatory work in Plans 06-08 and 06-07.

## Next Phase Readiness

- Plan 06-08 can select and record the exact Android 16 product authority without changing this reusable bundle's contract.
- Plan 06-07 can use the documented inputs and installed verifier only after the product record is approved and a clean image is available.
- No product-specific installation, permission, visibility, metadata, Binder execution, dashboard, or runtime acceptance claim was made.

## Self-Check: PASSED

- All seven created or modified implementation/documentation files exist.
- Task commits `c7a2bf1` and `5196f47` exist in repository history.
- All task acceptance criteria and plan-level verification commands passed.
- Stub and threat-surface scans found no goal-blocking stub or unplanned trust boundary.
- AOSP-02 remains open pending the mandatory D-17 product-specific clean-image gate.

---
*Phase: 06-authorized-explorer-foundation*
*Completed: 2026-07-24*
